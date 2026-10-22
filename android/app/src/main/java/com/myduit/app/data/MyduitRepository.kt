package com.myduit.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.myduit.app.backup.BackupManager
import com.myduit.app.backup.LegacyImporter
import kotlinx.coroutines.flow.Flow

/**
 * Single source of truth for the UI. Wraps DAOs + photo file ops + backup/import.
 *
 * shortcut: barcode not validated here (v1 has no barcode UI); field stored as-is when set.
 */
class MyduitRepository(
    private val db: MyduitDatabase,
    private val ctx: Context
) {
    private val catDao = db.categoryDao()
    private val trxDao = db.transactionDao()
    private val goalDao = db.goalDao()

    // ---- Categories ----
    fun observeCategories(): Flow<List<Category>> = catDao.observeAll()
    fun observeCategoriesByType(type: String): Flow<List<Category>> = catDao.observeByType(type)

    suspend fun addCategory(name: String, type: String): Long {
        require(name.isNotBlank()) { "Nama kategori tidak boleh kosong" }
        require(type == "income" || type == "expense") { "Jenis tidak valid" }
        if (catDao.dupCount(name.trim(), type) > 0)
            throw IllegalStateException("Kategori sudah ada")
        return catDao.insert(Category(name = name.trim(), type = type))
    }

    suspend fun deleteCategory(c: Category) {
        if (catDao.usageCount(c.id) > 0)
            throw IllegalStateException("Kategori masih dipakai transaksi")
        catDao.delete(c)
    }

    // ---- Transactions ----
    fun observeTrx(
        month: String?, year: String?, type: String?, categoryId: Long?, q: String?
    ): Flow<List<Transaction>> = trxDao.observeFiltered(month, year, type, categoryId, q)

    fun observeTotals(month: String?, year: String?): Flow<TrxTotals> =
        trxDao.totals(month, year)

    fun observeCategoryBreakdown(year: String, month: String?): Flow<List<CategoryTotal>> =
        trxDao.categoryBreakdown(year, month)

    suspend fun getTrx(id: Long): Transaction? = trxDao.get(id)

    suspend fun saveTrx(t: Transaction): Long {
        validateTrx(t)
        return if (t.id == 0L) trxDao.insert(t)
        else { trxDao.update(t); t.id }
    }

    suspend fun deleteTrx(t: Transaction) {
        trxDao.delete(t)
        // Garbage-collect orphan photo file (web version skips this).
        t.photo?.let { PhotoStore.deleteByPath(ctx, it) }
    }

    private fun validateTrx(t: Transaction) {
        require(t.type == "income" || t.type == "expense") { "Jenis tidak valid" }
        require(t.amount > 0) { "Nominal harus > 0" }
        require(t.date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Tanggal tidak valid" }
        cleanPhoto(t.photo)
        cleanBarcode(t.barcode)
    }

    // ---- Goals ----
    fun observeGoals(): Flow<List<GoalWithProgress>> = goalDao.observeAll()
    fun observeDeposits(goalId: Long): Flow<List<GoalDeposit>> = goalDao.observeDeposits(goalId)

    suspend fun getGoal(id: Long): Goal? = goalDao.get(id)
    suspend fun deposited(id: Long): Long = goalDao.deposited(id)

    suspend fun saveGoal(g: Goal): Long {
        require(g.title.isNotBlank()) { "Judul target tidak boleh kosong" }
        require(g.targetAmount > 0) { "Target harus > 0" }
        require(g.period == "monthly" || g.period == "yearly") { "Periode tidak valid" }
        require(g.deadline.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Tenggat tidak valid" }
        cleanPhoto(g.photo)
        cleanBarcode(g.barcode)
        return if (g.id == 0L) goalDao.insert(g)
        else { goalDao.update(g); g.id }
    }

    suspend fun deleteGoal(g: Goal) {
        goalDao.delete(g)
        g.photo?.let { PhotoStore.deleteByPath(ctx, it) }
    }

    suspend fun markGoalDone(id: Long) = goalDao.markDone(id)

    suspend fun addDeposit(d: GoalDeposit): Long {
        require(d.amount > 0) { "Setoran harus > 0" }
        require(d.date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "Tanggal tidak valid" }
        return goalDao.insertDeposit(d)
    }

    suspend fun deleteDeposit(d: GoalDeposit) = goalDao.deleteDeposit(d)
    suspend fun getDeposit(id: Long): GoalDeposit? = goalDao.getDeposit(id)

    // ---- Backup / restore / legacy import ----
    suspend fun exportBackup(target: Uri) =
        BackupManager.exportTo(ctx, db, target)

    /** Replace local data with contents of a Myduit backup zip. */
    suspend fun restoreBackup(zip: Uri) {
        BackupManager.importFrom(ctx, db, zip)
    }

    /** Import old web app data: money.db + uploads/ folder packed into a zip. */
    suspend fun importLegacy(zip: Uri) {
        LegacyImporter.importFromZip(ctx, db, zip)
    }

    // ---- Photo helpers ----
    suspend fun savePhoto(source: Uri): String =
        PhotoStore.copyFromUri(ctx, source)

    private fun cleanPhoto(p: String?) {
        if (p == null) return
        require(p.isBlank() || p.startsWith("/uploads/")) { "Path foto tidak valid" }
    }

    private fun cleanBarcode(b: String?) {
        if (b == null || b.isBlank()) return
        require(b.length <= 64) { "Barcode maksimal 64 karakter" }
    }
}
