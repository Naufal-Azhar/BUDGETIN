package com.myduit.app.backup

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.provider.OpenableColumns
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.myduit.app.data.MyduitDatabase
import com.myduit.app.data.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.nio.file.Files
import java.time.Instant
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Ringkasan isi ZIP backup tanpa menyentuh data live. */
data class BackupPreview(
    val fileName: String?,
    val sizeBytes: Long?,
    val dbBytes: Long,
    val photoCount: Int,
    val categories: Int,
    val transactions: Int,
    val goals: Int,
    val deposits: Int,
    val wallets: Int,
    val budgets: Int,
    val transfers: Int,
    val recurring: Int,
    val subscriptions: Int,
    val receipts: Int,
    val receiptItems: Int,
    val debts: Int,
    val debtPayments: Int,
    val exportedAt: String?,
    val version: Int
)

/** ZIP berisi snapshot myduit.db, uploads/<nama file>, dan manifest.json. */
object BackupManager {
    private val operation = Mutex()

    suspend fun exportTo(ctx: Context, db: MyduitDatabase, target: Uri) = withContext(Dispatchers.IO) {
        operation.withLock {
            val snapshot = File.createTempFile("backup_export_", ".db", ctx.cacheDir)
            try {
                createSnapshot(db, snapshot)
                val photos = File(ctx.filesDir, "uploads").listFiles().orEmpty().filter { it.isFile }
                SQLiteDatabase.openDatabase(snapshot.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { src ->
                    src.rawQuery("SELECT photo FROM transactions UNION SELECT photo FROM goals", null).use { c ->
                        while (c.moveToNext()) {
                            val path = c.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                            val photo = PhotoStore.fileForPath(ctx, path)
                            require(photo != null && photo.isFile && photos.any { it.name == photo.name }) {
                                "Foto tidak ditemukan: $path"
                            }
                        }
                    }
                }
                ctx.contentResolver.openOutputStream(target, "wt").use { os ->
                    requireNotNull(os) { "Tidak bisa menulis ke file backup" }
                    ZipOutputStream(os).use { zip ->
                        addFile(zip, snapshot, "myduit.db")
                        photos.forEach { addFile(zip, it, "uploads/${it.name}") }
                        zip.putNextEntry(ZipEntry("manifest.json"))
                        val exportedAt = Instant.now().toString()
                        zip.write(
                            """{"format":"myduit-backup","version":2,"exportedAt":"$exportedAt"}"""
                                .toByteArray()
                        )
                        zip.closeEntry()
                    }
                }
            } finally {
                snapshot.delete()
            }
        }
    }

    // VACUUM INTO requires SQLite 3.27; Android 8/9 can ship older versions.
    // Read schema and rows through one Room transaction, never copy live WAL files.
    private suspend fun createSnapshot(db: MyduitDatabase, file: File) {
        SQLiteDatabase.openOrCreateDatabase(file, null).use { dst ->
            db.withTransaction {
                val src = db.openHelper.writableDatabase
                dst.beginTransaction()
                try {
                    val tables = mutableListOf<String>()
                    src.query("SELECT name, sql FROM sqlite_master WHERE type='table' AND sql IS NOT NULL AND name NOT LIKE 'sqlite_%' AND name != 'android_metadata'").use { c ->
                        while (c.moveToNext()) {
                            dst.execSQL(c.getString(1))
                            tables.add(c.getString(0))
                        }
                    }
                    tables.forEach { copyRows(src, dst, it) }
                    src.query("SELECT 1 FROM sqlite_master WHERE name='sqlite_sequence'").use { c ->
                        if (c.moveToFirst()) {
                            dst.execSQL("DELETE FROM sqlite_sequence")
                            copyRows(src, dst, "sqlite_sequence")
                        }
                    }
                    src.query("SELECT sql FROM sqlite_master WHERE type IN ('index','view','trigger') AND sql IS NOT NULL AND name NOT LIKE 'sqlite_%'").use { c ->
                        while (c.moveToNext()) dst.execSQL(c.getString(0))
                    }
                    dst.version = src.version
                    dst.setTransactionSuccessful()
                } finally {
                    dst.endTransaction()
                }
            }
        }
    }

    private fun copyRows(src: SupportSQLiteDatabase, dst: SQLiteDatabase, table: String) {
        fun quoted(name: String) = "\"${name.replace("\"", "\"\"")}\""
        src.query("SELECT * FROM ${quoted(table)}").use { c ->
            val columns = c.columnNames.joinToString(",") { quoted(it) }
            val placeholders = List(c.columnCount) { "?" }.joinToString(",")
            val sql = "INSERT INTO ${quoted(table)} ($columns) VALUES ($placeholders)"
            while (c.moveToNext()) {
                val values = Array<Any?>(c.columnCount) { i ->
                    when (c.getType(i)) {
                        Cursor.FIELD_TYPE_NULL -> null
                        Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                        Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                        Cursor.FIELD_TYPE_BLOB -> c.getBlob(i)
                        else -> c.getString(i)
                    }
                }
                dst.execSQL(sql, values)
            }
        }
    }

    suspend fun importFrom(ctx: Context, db: MyduitDatabase, zip: Uri) = withContext(Dispatchers.IO) {
        operation.withLock {
            // Same filesystem as uploads: installation uses renames, not a second copy.
            val tmpDir = Files.createTempDirectory(ctx.filesDir.toPath(), "backup_restore_").toFile()
            val uploadsDir = File(ctx.filesDir, "uploads")
            val installed = mutableListOf<File>()
            var committed = false
            try {
                val tmpDb = File(tmpDir, "myduit.db")
                val photos = mutableMapOf<String, String>()
                val seen = mutableSetOf<String>()
                var extractedBytes = 0L
                var entryCount = 0
                fun restoredPath(path: String): String {
                    val ext = File(path).extension.takeIf { it.length in 1..8 && it.all(Char::isLetterOrDigit) }
                    return "/uploads/${UUID.randomUUID()}" + (ext?.let { ".$it" } ?: "")
                }
                ctx.contentResolver.openInputStream(zip).use { input ->
                    requireNotNull(input) { "Tidak bisa membaca file backup" }
                    ZipInputStream(input).use { zin ->
                        var entry = zin.nextEntry
                        while (entry != null) {
                            require(++entryCount <= 100_000) { "Terlalu banyak file dalam backup" }
                            val name = entry.name.replace('\\', '/')
                            val output = when {
                                name == "myduit.db" || name == "money.db" -> {
                                    require(seen.add("database")) { "Database duplikat dalam backup" }
                                    require(!entry.isDirectory) { "Database backup tidak valid" }
                                    tmpDb
                                }
                                name.startsWith("uploads/") && !entry.isDirectory -> {
                                    require(PhotoStore.isValidPath("/$name")) { "Path foto backup tidak valid" }
                                    require(seen.add(name)) { "Foto duplikat dalam backup" }
                                    val path = restoredPath("/$name")
                                    photos["/$name"] = path
                                    File(tmpDir, path.substringAfterLast('/'))
                                }
                                else -> null
                            }
                            // Count even ignored entries; ZIP sizes may be absent or forged.
                            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                            val out = output?.outputStream()
                            try {
                                var count = zin.read(buffer)
                                while (count != -1) {
                                    currentCoroutineContext().ensureActive()
                                    extractedBytes += count
                                    require(extractedBytes <= 4L * 1024 * 1024 * 1024) { "Backup melebihi batas 4 GiB" }
                                    out?.write(buffer, 0, count)
                                    count = zin.read(buffer)
                                }
                            } finally {
                                out?.close()
                            }
                            zin.closeEntry()
                            entry = zin.nextEntry
                        }
                    }
                }
                require(tmpDb.isFile && tmpDb.length() > 0) { "Backup tidak berisi database" }
                check(uploadsDir.isDirectory || uploadsDir.mkdirs()) { "Tidak bisa membuat folder foto" }
                val oldPhotos = uploadsDir.listFiles().orEmpty().toList()
                SQLiteDatabase.openDatabase(tmpDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { src ->
                    val legacy = validateBackupDatabase(src)
                    // Fresh names keep existing photos intact until the DB commits. A crash
                    // can leave orphan files, but never replaces/deletes a live photo early.
                    photos.values.forEach { path ->
                        val staged = File(tmpDir, path.substringAfterLast('/'))
                        val target = File(uploadsDir, staged.name)
                        check(!target.exists() && staged.renameTo(target)) { "Tidak bisa memasang foto backup" }
                        installed.add(target)
                    }
                    currentCoroutineContext().ensureActive()
                    // Cancellation must not delete installed photos after SQLite commits
                    // but before withTransaction resumes on this dispatcher.
                    withContext(NonCancellable) {
                        db.withTransaction {
                            val w = db.openHelper.writableDatabase
                            w.execSQL("DELETE FROM subscriptions")
                            w.execSQL("DELETE FROM recurring_templates")
                            w.execSQL("DELETE FROM debt_payments")
                            w.execSQL("DELETE FROM debts")
                            w.execSQL("DELETE FROM transfers")
                            w.execSQL("DELETE FROM budgets")
                            w.execSQL("DELETE FROM wallets")
                            w.execSQL("DELETE FROM goal_deposits")
                            w.execSQL("DELETE FROM goals")
                            w.execSQL("DELETE FROM receipt_items")
                            w.execSQL("DELETE FROM receipts")
                            w.execSQL("DELETE FROM transactions")
                            w.execSQL("DELETE FROM receipt_corrections")
                            w.execSQL("DELETE FROM categories")
                            DataCopier.copyAll(src, w) { path ->
                                require(PhotoStore.isValidPath(path)) { "Path foto database tidak valid" }
                                requireNotNull(photos[path]) { "Foto database tidak ditemukan dalam backup" }
                            }
                            if (legacy) {
                                w.execSQL(
                                    """INSERT INTO wallets (name,type,initial_balance,color_index,archived,created_at)
                                       VALUES ('Tunai','cash',0,0,0,'')"""
                                )
                                w.execSQL("UPDATE transactions SET wallet_id=(SELECT id FROM wallets)")
                            }
                        }
                        committed = true
                    }
                }
                oldPhotos.forEach { it.delete() }
            } finally {
                if (!committed) installed.forEach { it.delete() }
                tmpDir.deleteRecursively()
            }
        }
    }

    /** Baca isi backup untuk pratinjau; tidak mengubah database atau foto live. */
    suspend fun inspectFrom(ctx: Context, zip: Uri): BackupPreview = withContext(Dispatchers.IO) {
        operation.withLock {
            val tmpDb = File.createTempFile("backup_preview_", ".db", ctx.cacheDir)
            try {
                var dbBytes = 0L
                var photoCount = 0
                var foundDb = false
                var foundManifest = false
                var entryCount = 0
                var totalBytes = 0L
                val manifestText = StringBuilder()

                ctx.contentResolver.openInputStream(zip).use { input ->
                    requireNotNull(input) { "Tidak bisa membaca file backup" }
                    ZipInputStream(input).use { zin ->
                        var entry = zin.nextEntry
                        while (entry != null) {
                            require(++entryCount <= 100_000) { "Terlalu banyak file dalam backup" }
                            val name = entry.name.replace('\\', '/')
                            val isDb = name == "myduit.db" || name == "money.db"
                            val isManifest = name == "manifest.json"
                            val isPhoto = name.startsWith("uploads/") && !entry.isDirectory
                            if (isPhoto) {
                                require(PhotoStore.isValidPath("/$name")) { "Path foto backup tidak valid" }
                                photoCount++
                            }
                            if (isDb) {
                                require(!entry.isDirectory && !foundDb) { "Database backup tidak valid" }
                                foundDb = true
                                dbBytes = entry.size.coerceAtLeast(0L)
                            }
                            if (isManifest) {
                                require(!entry.isDirectory && !foundManifest) { "Manifest backup tidak valid" }
                                foundManifest = true
                            }

                            val out: OutputStream? = if (isDb) tmpDb.outputStream() else null
                            try {
                                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                                var count = zin.read(buffer)
                                while (count != -1) {
                                    totalBytes += count
                                    require(totalBytes <= 4L * 1024 * 1024 * 1024) {
                                        "Backup melebihi batas 4 GiB"
                                    }
                                    out?.write(buffer, 0, count)
                                    if (isManifest && manifestText.length < 4096) {
                                        val take = minOf(count, 4096 - manifestText.length)
                                        manifestText.append(String(buffer, 0, take, Charsets.UTF_8))
                                    }
                                    count = zin.read(buffer)
                                }
                            } finally {
                                out?.close()
                            }
                            zin.closeEntry()
                            entry = zin.nextEntry
                        }
                    }
                }

                require(foundDb && tmpDb.isFile && tmpDb.length() > 0) { "Backup tidak berisi database" }
                if (dbBytes == 0L) dbBytes = tmpDb.length()

                var categories = 0
                var transactions = 0
                var goals = 0
                var deposits = 0
                var wallets = 0
                var budgets = 0
                var transfers = 0
                var recurring = 0
                var subscriptions = 0
                var receipts = 0
                var receiptItems = 0
                var debts = 0
                var debtPayments = 0
                SQLiteDatabase.openDatabase(tmpDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY).use { db ->
                    val legacy = validateBackupDatabase(db)
                    fun count(table: String): Int =
                        db.rawQuery("SELECT COUNT(*) FROM $table", null).use { c ->
                            check(c.moveToFirst()) { "Isi tabel backup tidak bisa dibaca" }
                            c.getInt(0)
                        }
                    categories = count("categories")
                    transactions = count("transactions")
                    goals = count("goals")
                    deposits = count("goal_deposits")
                    if (!legacy) {
                        wallets = count("wallets")
                        budgets = count("budgets")
                        transfers = count("transfers")
                        recurring = count("recurring_templates")
                        subscriptions = count("subscriptions")
                    }
                    if (db.version >= 3) {
                        receipts = count("receipts")
                        receiptItems = count("receipt_items")
                    }
                    if (db.version >= 6) {
                        debts = count("debts")
                        debtPayments = count("debt_payments")
                    }
                }

                val manifest = runCatching { JSONObject(manifestText.toString()) }.getOrNull()
                var displayName: String? = null
                var displaySize: Long? = null
                ctx.contentResolver.query(
                    zip,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null, null, null
                )?.use { c ->
                    if (c.moveToFirst()) {
                        displayName = c.getString(0)
                        if (!c.isNull(1)) displaySize = c.getLong(1)
                    }
                }

                BackupPreview(
                    fileName = displayName,
                    sizeBytes = displaySize,
                    dbBytes = dbBytes,
                    photoCount = photoCount,
                    categories = categories,
                    transactions = transactions,
                    goals = goals,
                    deposits = deposits,
                    wallets = wallets,
                    budgets = budgets,
                    transfers = transfers,
                    recurring = recurring,
                    subscriptions = subscriptions,
                    receipts = receipts,
                    receiptItems = receiptItems,
                    debts = debts,
                    debtPayments = debtPayments,
                    exportedAt = manifest?.optString("exportedAt")?.takeIf { it.isNotBlank() },
                    version = manifest?.optInt("version", 1) ?: 1
                )
            } finally {
                tmpDb.delete()
            }
        }
    }

    private fun validateBackupDatabase(db: SQLiteDatabase): Boolean {
        val tables = db.rawQuery(
            """SELECT name FROM sqlite_master WHERE type='table'
               AND name NOT GLOB 'sqlite_*' AND name NOT IN ('android_metadata', 'room_master_table')""",
            null
        ).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }
        val legacy = isLegacyBackup(db.version, tables)
        db.rawQuery("PRAGMA quick_check", null).use { c ->
            require(c.moveToFirst() && c.getString(0) == "ok" && !c.moveToNext()) {
                "Database backup rusak"
            }
        }
        return legacy
    }

    private fun addFile(zip: ZipOutputStream, file: File, entryName: String) {
        zip.putNextEntry(ZipEntry(entryName))
        file.inputStream().use { it.copyTo(zip) }
        zip.closeEntry()
    }
}
