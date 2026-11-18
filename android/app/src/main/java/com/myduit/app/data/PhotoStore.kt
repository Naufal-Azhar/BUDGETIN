package com.myduit.app.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Stores transaction/goal photos under app-private filesDir/uploads.
 * Returns relative path like "/uploads/1234abcd.jpg" so legacy web paths match.
 */
object PhotoStore {
    private fun dir(ctx: Context): File = File(ctx.filesDir, "uploads")

    private fun ensureDir(ctx: Context): File =
        dir(ctx).apply { if (!exists()) mkdirs() }

    suspend fun copyFromUri(ctx: Context, source: Uri): String = withContext(Dispatchers.IO) {
        val ext = when (ctx.contentResolver.getType(source)?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val name = "${System.currentTimeMillis()}-${randomHex(6)}.$ext"
        val out = File(ensureDir(ctx), name)
        try {
            ctx.contentResolver.openInputStream(source).use { input ->
                requireNotNull(input) { "Tidak bisa membuka foto" }
                out.outputStream().use { input.copyTo(it) }
            }
            "/uploads/$name"
        } catch (e: Throwable) {
            out.delete()
            throw e
        }
    }

    internal fun isValidPath(path: String): Boolean {
        if (!path.startsWith("/uploads/")) return false
        val name = path.removePrefix("/uploads/")
        return name.isNotBlank() && name != "." && name != ".." &&
            '/' !in name && '\\' !in name && '\u0000' !in name
    }

    fun fileForPath(ctx: Context, path: String?): File? {
        if (path == null || !isValidPath(path)) return null
        val root = dir(ctx).canonicalFile
        return File(root, path.removePrefix("/uploads/")).canonicalFile
            .takeIf { it.parentFile == root }
    }

    suspend fun deleteByPath(ctx: Context, path: String?) = withContext(Dispatchers.IO) {
        fileForPath(ctx, path)?.takeIf { it.exists() }?.delete()
        Unit
    }

    private fun randomHex(n: Int): String {
        val sb = StringBuilder()
        val chars = "0123456789abcdef"
        repeat(n) { sb.append(chars.random()) }
        return sb.toString()
    }
}
