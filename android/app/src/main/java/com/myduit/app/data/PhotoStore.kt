package com.myduit.app.data

import android.content.Context
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.system.Os
import android.system.OsConstants
import android.util.Log
import com.myduit.app.core.security.BackupCrypto
import com.myduit.app.core.security.GcmRecords
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.KeyStore
import java.util.UUID
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/**
 * Stores transaction/goal photos under app-private filesDir/uploads.
 * Returns relative path like "/uploads/1234abcd.jpg" so legacy web paths match.
 */
object PhotoStore {
    private const val ALIAS = "myduit.photo.v1"
    // shortcut: preview/OCR holds at most 24 MiB of compressed image in RAM; use a streaming decoder for larger images.
    private const val PREVIEW_LIMIT = 24L * 1024 * 1024
    private val operation = Mutex()
    private fun legacy(ctx: Context) = File(ctx.filesDir, "uploads")
    private fun sealed(ctx: Context) = File(ctx.filesDir, "sealed_uploads")

    suspend fun copyFromUri(ctx: Context, source: Uri): String = withContext(Dispatchers.IO) {
        val ext = when (ctx.contentResolver.getType(source)?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val path = "/uploads/${UUID.randomUUID()}.$ext"
        operation.withLock {
            ctx.contentResolver.openInputStream(source).use { input ->
                requireNotNull(input) { "Tidak bisa membuka foto" }
                writeNew(ctx, input, path, PREVIEW_LIMIT)
            }
        }
        path
    }

    internal fun isValidPath(path: String): Boolean {
        if (!path.startsWith("/uploads/")) return false
        val name = path.removePrefix("/uploads/")
        return name.isNotBlank() && name != "." && name != ".." &&
            '/' !in name && '\\' !in name && '\u0000' !in name
    }

    private fun fileForPath(rootDir: File, path: String?): File? {
        if (path == null || !isValidPath(path)) return null
        val root = rootDir.canonicalFile
        return File(root, path.removePrefix("/uploads/")).canonicalFile
            .takeIf { it.parentFile == root }
    }

    internal fun sealedFile(ctx: Context, path: String): File = checkNotNull(fileForPath(sealed(ctx), path))

    internal suspend fun sealInto(ctx: Context, input: InputStream, out: File, path: String, limit: Long): Long =
        out.outputStream().use { stream ->
            GcmRecords.seal(input, stream, key(ctx, mayCreate = true), path.toByteArray(), limit)
                .also { stream.fd.sync() }
        }

    internal fun publish(ctx: Context, staged: File, path: String): File {
        val out = sealedFile(ctx, path)
        val dir = checkNotNull(out.parentFile)
        check(dir.isDirectory || dir.mkdirs() || dir.isDirectory) { "Tidak bisa membuat penyimpanan foto" }
        check(!out.exists()) { "Nama foto sudah ada" }
        Files.move(staged.toPath(), out.toPath(), StandardCopyOption.ATOMIC_MOVE)
        return out
    }

    internal fun syncPublished(ctx: Context) {
        val dir = Os.open(sealed(ctx).path, OsConstants.O_RDONLY, 0)
        try { Os.fsync(dir) } finally { Os.close(dir) }
    }

    internal fun paths(ctx: Context): Set<String> = (legacy(ctx).listFiles().orEmpty().asList() +
        sealed(ctx).listFiles().orEmpty().asList())
        .asSequence().filter { it.isFile }.map { "/uploads/${it.name}" }.filter(::isValidPath).toSet()

    internal suspend fun copyTo(ctx: Context, path: String, output: OutputStream, limit: Long) {
        operation.withLock { readInto(ctx, path, output, limit) }
    }

    suspend fun load(ctx: Context, path: String): ByteArray = withContext(Dispatchers.IO) {
        ByteArrayOutputStream().apply { copyTo(ctx, path, this, PREVIEW_LIMIT) }.toByteArray()
    }

    internal suspend fun migrateLegacy(ctx: Context) {
        legacy(ctx).listFiles().orEmpty().forEach { old ->
            val path = "/uploads/${old.name}"
            if (!old.isFile || !isValidPath(path)) return@forEach
            operation.withLock {
                if (!old.isFile) return@withLock
                try {
                    val encrypted = sealedFile(ctx, path)
                    if (encrypted.exists()) {
                        // A previous process may have stopped between publishing and removing the old file.
                        encrypted.inputStream().use {
                            GcmRecords.open(it, Discard, key(ctx), path.toByteArray(), BackupCrypto.MAX_BYTES)
                        }
                    } else old.inputStream().use { writeNew(ctx, it, path, BackupCrypto.MAX_BYTES) }
                    syncPublished(ctx)
                    check(old.delete()) { "Tidak bisa membuang foto lama" }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("PhotoStore", "Migrasi foto ditunda; salinan lama dipertahankan", e)
                }
            }
        }
    }

    suspend fun deleteByPath(ctx: Context, path: String?) = withContext(Dispatchers.IO) {
        operation.withLock {
            fileForPath(legacy(ctx), path)?.delete()
            fileForPath(sealed(ctx), path)?.delete()
            Unit
        }
    }

    private suspend fun writeNew(ctx: Context, input: InputStream, path: String, limit: Long) {
        val staged = File.createTempFile("sealed_photo_", ".tmp", ctx.cacheDir)
        try {
            sealInto(ctx, input, staged, path, limit)
            currentCoroutineContext().ensureActive()
            publish(ctx, staged, path)
            syncPublished(ctx)
        } finally {
            staged.delete()
        }
    }

    private suspend fun readInto(ctx: Context, path: String, output: OutputStream, limit: Long) {
        val encrypted = sealedFile(ctx, path)
        if (encrypted.isFile) {
            encrypted.inputStream().use { GcmRecords.open(it, output, key(ctx), path.toByteArray(), limit) }
        } else {
            val file = fileForPath(legacy(ctx), path)
            require(file != null && file.isFile) { "Foto tidak ditemukan" }
            require(file.length() <= limit) { "Foto melebihi batas ukuran" }
            file.inputStream().use { it.copyTo(output) }
        }
    }

    @Synchronized
    private fun key(ctx: Context, mayCreate: Boolean = false): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as SecretKey?)?.let { return it }
        check(mayCreate && sealed(ctx).listFiles().isNullOrEmpty()) { "Kunci foto tidak tersedia" }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build())
            generateKey()
        }
    }

    private object Discard : OutputStream() {
        override fun write(b: Int) = Unit
        override fun write(b: ByteArray, off: Int, len: Int) = Unit
    }
}
