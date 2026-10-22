package com.myduit.app.data

import android.content.Context
import android.net.Uri
import java.io.File

/**
 * Stores transaction/goal photos under app-private filesDir/uploads.
 * Returns relative path like "/uploads/1234abcd.jpg" so legacy web paths match.
 */
object PhotoStore {
    private fun dir(ctx: Context): File =
        File(ctx.filesDir, "uploads").apply { if (!exists()) mkdirs() }

    suspend fun copyFromUri(ctx: Context, source: Uri): String {
        val ext = when (ctx.contentResolver.getType(source)?.lowercase()) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            else -> "jpg"
        }
        val name = "${System.currentTimeMillis()}-${randomHex(6)}.$ext"
        val out = File(dir(ctx), name)
        ctx.contentResolver.openInputStream(source).use { input ->
            requireNotNull(input) { "Tidak bisa membuka foto" }
            out.outputStream().use { input.copyTo(it) }
        }
        return "/uploads/$name"
    }

    fun fileForPath(ctx: Context, path: String?): File? {
        if (path.isNullOrBlank()) return null
        if (!path.startsWith("/uploads/")) return null
        return File(dir(ctx), path.removePrefix("/uploads/"))
    }

    fun deleteByPath(ctx: Context, path: String?) {
        fileForPath(ctx, path)?.takeIf { it.exists() }?.delete()
    }

    private fun randomHex(n: Int): String {
        val sb = StringBuilder()
        val chars = "0123456789abcdef"
        repeat(n) { sb.append(chars.random()) }
        return sb.toString()
    }
}
