package com.myduit.app.backup

import android.content.Context
import android.net.Uri
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.myduit.app.data.MyduitDatabase
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup format (single ZIP):
 *   myduit.db       - sqlite hasil checkpoint
 *   uploads/...     - semua foto
 *   manifest.json   - {"format":"myduit-backup","version":1}
 *
 * Restore = baca tabel dari DB backup lalu tulis lewat Room (bukan raw-copy file,
 * agar skema selalu ikut versi Room yang terpasang).
 */
object BackupManager {

    suspend fun exportTo(ctx: Context, db: MyduitDatabase, target: Uri) {
        db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()

        val dbFile = ctx.getDatabasePath("money.db")
        val uploadsDir = File(ctx.filesDir, "uploads")

        ctx.contentResolver.openOutputStream(target, "w").use { os ->
            requireNotNull(os) { "Tidak bisa menulis ke file backup" }
            ZipOutputStream(os).use { zip ->
                if (dbFile.exists()) addFile(zip, dbFile, "myduit.db")
                if (uploadsDir.exists()) {
                    uploadsDir.listFiles().orEmpty().forEach { f ->
                        addFile(zip, f, "uploads/${f.name}")
                    }
                }
                zip.putNextEntry(ZipEntry("manifest.json"))
                zip.write("""{"format":"myduit-backup","version":1}""".toByteArray())
                zip.closeEntry()
            }
        }
    }

    suspend fun importFrom(ctx: Context, db: MyduitDatabase, zip: Uri) {
        val tmpDir = File(ctx.cacheDir, "backup_restore").apply {
            deleteRecursively()
            mkdirs()
        }
        val uploadsDir = File(ctx.filesDir, "uploads").apply {
            deleteRecursively()
            mkdirs()
        }
        val tmpDb = File(tmpDir, "myduit.db")

        ctx.contentResolver.openInputStream(zip).use { ins ->
            requireNotNull(ins) { "Tidak bisa membaca file backup" }
            ZipInputStream(ins).use { zin ->
                var entry = zin.nextEntry
                var foundDb = false
                while (entry != null) {
                    val name = entry.name.replace('\\', '/')
                    when {
                        name == "myduit.db" || name == "money.db" -> {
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
                require(foundDb) { "Backup tidak berisi database" }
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

    private fun addFile(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }
}
