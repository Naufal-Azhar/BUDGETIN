package com.myduit.app.backup

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.room.withTransaction
import com.myduit.app.data.MyduitDatabase
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Import data dari aplikasi web lama (DuitKu).
 *
 * Zip harus berisi:
 *   money.db          - SQLite dari node:sqlite
 *   uploads/<file>    - foto bukti barang
 *
 * Data dibaca lewat SQLite biasa lalu dimasukkan ke tabel Room (DataCopier).
 * Tidak raw-copy file DB: skema node:sqlite beda di constraint DEFAULT,
 * Room akan menolaknya sebagai "invalid schema".
 */
object LegacyImporter {

    suspend fun importFromZip(ctx: Context, db: MyduitDatabase, zip: Uri) {
        val tmpDir = File(ctx.cacheDir, "legacy_import").apply {
            deleteRecursively()
            mkdirs()
        }
        val uploadsDir = File(ctx.filesDir, "uploads").apply {
            deleteRecursively()
            mkdirs()
        }
        val tmpDb = File(tmpDir, "money.db")

        ctx.contentResolver.openInputStream(zip).use { ins ->
            requireNotNull(ins) { "Tidak bisa membaca file import" }
            ZipInputStream(ins).use { zin ->
                var entry = zin.nextEntry
                var foundDb = false
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    when {
                        name == "money.db" || name.endsWith("/money.db") -> {
                            tmpDb.outputStream().use { zin.copyTo(it) }
                            foundDb = true
                        }
                        name.startsWith("uploads/") -> {
                            val fname = name.removePrefix("uploads/")
                            if (fname.isNotBlank() && !entry.isDirectory) {
                                File(uploadsDir, fname).outputStream().use { zin.copyTo(it) }
                            }
                        }
                    }
                    zin.closeEntry()
                    entry = zin.nextEntry
                }
                require(foundDb) { "Zip tidak berisi money.db" }
            }
        }

        val src = SQLiteDatabase.openDatabase(
            tmpDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY
        )
        try {
            db.withTransaction {
                val w = db.openHelper.writableDatabase
                w.execSQL("DELETE FROM goal_deposits")
                w.execSQL("DELETE FROM goals")
                w.execSQL("DELETE FROM transactions")
                w.execSQL("DELETE FROM categories")
                DataCopier.copyAll(src, w)
            }
        } finally {
            src.close()
            tmpDir.deleteRecursively()
        }
    }
}
