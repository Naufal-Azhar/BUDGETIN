package com.myduit.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.myduit.app.backup.BackupManager
import com.myduit.app.backup.CsvExporter
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth

/**
 * Single source of truth for the UI. Wraps DAOs + photo file ops + backup/restore.
 */
class MyduitRepository(
    private val db: MyduitDatabase,
    private val ctx: Context
) {
    private val catDao = db.categoryDao()
    private val trxDao = db.transactionDao()
    private val goalDao = db.goalDao()
    private val walletDao = db.walletDao()
    private val budgetDao = db.budgetDao()
    private val transferDao = db.transferDao()
    private val recurringDao = db.recurringDao()
    private val subscriptionDao = db.subscriptionDao()

    // ---- Categories ----
    fun observeCategories(): Flow<List<Category>> = catDao.observeAll()

    suspend fun addCategory(name: String, type: String): Long {
        require(name.isNotBlank()) { "Nama kategori tidak boleh kosong" }
        require(type == "income" || type == "expense") { "Jenis tidak valid" }
        if (catDao.dupCount(name.trim(), type) > 0)
            throw IllegalStateException("Kategori sudah ada")
        return catDao.insert(Category(name = name.trim(), type = type))
    }

    suspend fun deleteCategory(c: Category) {
        val used = catDao.usageCount(c.id) +
            budgetDao.usageCount(c.id) +
            recurringDao.categoryCount(c.id) +
            subscriptionDao.categoryCount(c.id)
        if (used > 0)
            throw IllegalStateException("Kategori masih dipakai transaksi, budget, atau fitur lain")
        catDao.delete(c)
    }

    // ---- Transactions ----
    fun observeTotals(month: String?, year: String?): Flow<TrxTotals> =
        trxDao.totals(month, year)

    fun observeAllTimeTotals(): Flow<TrxTotals> = trxDao.totals(null, null)

    fun observeMonthlyTotals(): Flow<List<MonthlyTotal>> = trxDao.observeMonthlyTotals()

    fun observeDailyExpense(month: String): Flow<List<DailyTotal>> =
        trxDao.observeDailyExpense(month)

    fun observeTransactions(
        month: String?, year: String?, type: String?, categoryId: Long?, q: String?
    ): Flow<List<Transaction>> = trxDao.observeFiltered(month, year, type, categoryId, q)

    fun observeCategoryBreakdown(year: String, month: String?): Flow<List<CategoryTotal>> =
        trxDao.categoryBreakdown(year, month)

    suspend fun saveTrx(t: Transaction): Long {
        validateTrx(t)
        return if (t.id == 0L) trxDao.insert(t)
        else {
            require(trxDao.update(t) > 0) { "Transaksi tidak ditemukan" }
            t.id
        }
    }

    suspend fun saveTrxWithPhoto(
        id: Long,
        type: String,
        amount: Long,
        categoryId: Long,
        date: String,
        note: String,
        photoPath: String?,
        newPhoto: Uri?,
        walletId: Long? = null,
        barcode: String? = null,
        createdAt: String = ""
    ): Long {
        val existing = if (id != 0L) trxDao.get(id) else null
        val path = if (newPhoto != null) PhotoStore.copyFromUri(ctx, newPhoto) else photoPath
        return try {
            val savedId = saveTrx(
                Transaction(
                    id = id,
                    type = type,
                    amount = amount,
                    categoryId = categoryId,
                    walletId = walletId,
                    note = note,
                    date = date,
                    photo = path,
                    barcode = barcode,
                    createdAt = createdAt
                )
            )
            if (existing?.photo != null && existing.photo != path) {
                deletePhotoIfUnused(existing.photo)
            }
            savedId
        } catch (e: Throwable) {
            if (newPhoto != null && path != null) PhotoStore.deleteByPath(ctx, path)
            throw e
        }
    }

    suspend fun deleteTrx(t: Transaction) {
        trxDao.delete(t)
        deletePhotoIfUnused(t.photo)
    }

    private suspend fun validateTrx(t: Transaction) {
        require(t.type == "income" || t.type == "expense") { "Jenis tidak valid" }
        require(t.amount > 0) { "Nominal harus > 0" }
        requireIsoDate(t.date, "Tanggal")
        val walletId = t.walletId
        if (walletId != null) {
            require(walletDao.get(walletId) != null) { "Dompet tidak ditemukan" }
        }
        cleanPhoto(t.photo)
        cleanBarcode(t.barcode)
    }

    // ---- Wallets & transfers ----
    fun observeWallets(): Flow<List<WalletWithBalance>> = walletDao.observeAll()

    fun observeWalletOptions(): Flow<List<Wallet>> = walletDao.observeOptions()

    suspend fun addWallet(name: String, type: String, initialBalance: Long): Long {
        require(name.isNotBlank()) { "Nama dompet tidak boleh kosong" }
        require(type in WALLET_TYPES) { "Jenis dompet tidak valid" }
        return walletDao.insert(
            Wallet(
                name = name.trim(),
                type = type,
                initialBalance = initialBalance,
                colorIndex = walletDao.count() % 5,
                createdAt = nowIso()
            )
        )
    }

    suspend fun updateWallet(wallet: Wallet) {
        require(wallet.name.isNotBlank()) { "Nama dompet tidak boleh kosong" }
        require(wallet.type in WALLET_TYPES) { "Jenis dompet tidak valid" }
        walletDao.update(wallet.copy(name = wallet.name.trim()))
    }

    suspend fun deleteWallet(wallet: Wallet) {
        val used = walletDao.transactionCount(wallet.id) +
            walletDao.transferCount(wallet.id) +
            walletDao.recurringCount(wallet.id) +
            walletDao.subscriptionCount(wallet.id)
        if (used > 0) throw IllegalStateException("Dompet masih dipakai transaksi atau fitur lain")
        if (walletDao.count() <= 1) throw IllegalStateException("Minimal satu dompet harus ada")
        walletDao.delete(wallet)
    }

    suspend fun setWalletArchived(id: Long, archived: Boolean) {
        if (archived && walletDao.activeCount() <= 1)
            throw IllegalStateException("Minimal satu dompet aktif harus ada")
        walletDao.setArchived(id, archived)
    }

    fun observeTransfers(): Flow<List<Transfer>> = transferDao.observeAll()

    suspend fun addTransfer(
        fromWalletId: Long,
        toWalletId: Long,
        amount: Long,
        date: String,
        note: String
    ): Long {
        require(fromWalletId != toWalletId) { "Dompet asal dan tujuan harus berbeda" }
        require(amount > 0) { "Nominal transfer harus > 0" }
        requireIsoDate(date, "Tanggal")
        require(walletDao.get(fromWalletId) != null) { "Dompet asal tidak ditemukan" }
        require(walletDao.get(toWalletId) != null) { "Dompet tujuan tidak ditemukan" }
        return transferDao.insert(
            Transfer(
                fromWalletId = fromWalletId,
                toWalletId = toWalletId,
                amount = amount,
                date = date,
                note = note.trim(),
                createdAt = nowIso()
            )
        )
    }

    suspend fun deleteTransfer(transfer: Transfer) = transferDao.delete(transfer)

    // ---- Budgets ----
    fun observeBudgets(month: String): Flow<List<BudgetWithSpent>> =
        budgetDao.observeForMonth(month)

    suspend fun upsertBudget(categoryId: Long, month: String, limitAmount: Long) {
        require(categoryId > 0) { "Pilih kategori" }
        runCatching { YearMonth.parse(month) }
            .getOrElse { throw IllegalArgumentException("Periode budget tidak valid") }
        require(limitAmount > 0) { "Batas budget harus > 0" }
        val existing = budgetDao.find(categoryId, month)
        budgetDao.upsert(
            Budget(
                id = existing?.id ?: 0L,
                categoryId = categoryId,
                month = month,
                limitAmount = limitAmount,
                createdAt = existing?.createdAt ?: nowIso()
            )
        )
    }

    suspend fun deleteBudget(budget: Budget) = budgetDao.delete(budget)

    // ---- Recurring templates ----
    fun observeRecurring(): Flow<List<RecurringTemplate>> = recurringDao.observeAll()

    suspend fun upsertRecurring(template: RecurringTemplate) {
        require(template.type == "income" || template.type == "expense") { "Jenis tidak valid" }
        require(template.amount > 0) { "Nominal harus > 0" }
        require(template.categoryId > 0) { "Pilih kategori" }
        require(template.frequency in RECURRING_FREQUENCIES) { "Frekuensi tidak valid" }
        requireIsoDate(template.nextDue, "Tanggal jatuh tempo")
        if (template.id == 0L) recurringDao.insert(template.copy(createdAt = nowIso()))
        else recurringDao.update(template)
    }

    suspend fun deleteRecurring(template: RecurringTemplate) = recurringDao.delete(template)

    suspend fun setRecurringActive(id: Long, active: Boolean) =
        recurringDao.setActive(id, active)

    /** Creates one transaction per due template and advances its schedule past today. */
    suspend fun runDueRecurring(today: LocalDate = LocalDate.now()): Int = db.withTransaction {
        val due = recurringDao.due(today.toString())
        due.forEach { template ->
            trxDao.insert(
                Transaction(
                    type = template.type,
                    amount = template.amount,
                    categoryId = template.categoryId,
                    walletId = template.walletId,
                    note = template.note.ifBlank { "Transaksi berulang" },
                    date = today.toString(),
                    createdAt = nowIso()
                )
            )
            val next = nextAfter(template.nextDue, template.frequency, today)
            recurringDao.updateNextDue(template.id, next.toString(), true)
        }
        due.size
    }

    // ---- Subscriptions ----
    fun observeSubscriptions(): Flow<List<Subscription>> = subscriptionDao.observeAll()

    suspend fun upsertSubscription(subscription: Subscription) {
        require(subscription.name.isNotBlank()) { "Nama langganan wajib diisi" }
        require(subscription.amount > 0) { "Nominal harus > 0" }
        require(subscription.cycle in SUBSCRIPTION_CYCLES) { "Siklus tidak valid" }
        require(subscription.categoryId > 0) { "Pilih kategori" }
        requireIsoDate(subscription.nextDue, "Tanggal jatuh tempo")
        if (subscription.id == 0L) subscriptionDao.insert(subscription.copy(createdAt = nowIso()))
        else subscriptionDao.update(subscription)
    }

    suspend fun deleteSubscription(subscription: Subscription) =
        subscriptionDao.delete(subscription)

    suspend fun setSubscriptionActive(id: Long, active: Boolean) =
        subscriptionDao.setActive(id, active)

    /** Marks a subscription paid, creates an expense transaction, and advances nextDue. */
    suspend fun markSubscriptionPaid(
        subscription: Subscription,
        today: LocalDate = LocalDate.now()
    ): Long? = db.withTransaction {
        if (!subscription.active) return@withTransaction null
        val trxId = trxDao.insert(
            Transaction(
                type = "expense",
                amount = subscription.amount,
                categoryId = subscription.categoryId,
                walletId = subscription.walletId,
                note = "Langganan: ${subscription.name}",
                date = today.toString(),
                createdAt = nowIso()
            )
        )
        var next = runCatching { LocalDate.parse(subscription.nextDue) }.getOrDefault(today)
        next = if (next.isAfter(today)) advance(next, subscription.cycle)
        else {
            while (!next.isAfter(today)) next = advance(next, subscription.cycle)
            next
        }
        subscriptionDao.updateNextDue(subscription.id, next.toString(), true)
        trxId
    }

    // ---- Goals ----
    fun observeGoals(): Flow<List<GoalWithProgress>> = goalDao.observeAll()
    fun observeDeposits(goalId: Long): Flow<List<GoalDeposit>> = goalDao.observeDeposits(goalId)

    suspend fun saveGoal(g: Goal): Long {
        require(g.title.isNotBlank()) { "Judul target tidak boleh kosong" }
        require(g.targetAmount > 0) { "Target harus > 0" }
        require(g.period == "monthly" || g.period == "yearly") { "Periode tidak valid" }
        requireIsoDate(g.deadline, "Tenggat")
        cleanPhoto(g.photo)
        cleanBarcode(g.barcode)
        return if (g.id == 0L) goalDao.insert(g)
        else {
            require(goalDao.update(g) > 0) { "Target tidak ditemukan" }
            g.id
        }
    }

    suspend fun saveGoalWithPhoto(goal: Goal, newPhoto: Uri?): Long {
        val existing = if (goal.id != 0L) goalDao.get(goal.id) else null
        val path = if (newPhoto != null) PhotoStore.copyFromUri(ctx, newPhoto) else goal.photo
        return try {
            val savedId = saveGoal(goal.copy(photo = path))
            if (existing?.photo != null && existing.photo != path) {
                deletePhotoIfUnused(existing.photo)
            }
            savedId
        } catch (e: Throwable) {
            if (newPhoto != null && path != null) PhotoStore.deleteByPath(ctx, path)
            throw e
        }
    }

    suspend fun deleteGoal(g: Goal) {
        db.withTransaction {
            goalDao.deleteDepositsForGoal(g.id)
            goalDao.delete(g)
        }
        deletePhotoIfUnused(g.photo)
    }

    suspend fun markGoalDone(id: Long) = goalDao.markDone(id)

    suspend fun addDeposit(d: GoalDeposit): Long {
        require(d.amount > 0) { "Setoran harus > 0" }
        requireIsoDate(d.date, "Tanggal setoran")
        require(goalDao.get(d.goalId) != null) { "Target tidak ditemukan" }
        return goalDao.insertDeposit(d)
    }

    suspend fun deleteDeposit(d: GoalDeposit) = goalDao.deleteDeposit(d)

    // ---- Backup / restore ----
    suspend fun exportBackup(target: Uri) = BackupManager.exportTo(ctx, db, target)

    suspend fun inspectBackup(zip: Uri) = BackupManager.inspectFrom(ctx, zip)

    suspend fun restoreBackup(zip: Uri) {
        BackupManager.importFrom(ctx, db, zip)
    }

    suspend fun exportCsv(target: Uri) {
        CsvExporter.export(
            ctx = ctx,
            transactions = trxDao.getAll(),
            categories = catDao.getAll(),
            wallets = walletDao.getAll(),
            target = target
        )
    }

    // ---- Photo helpers ----
    private suspend fun deletePhotoIfUnused(path: String?) {
        if (path == null) return
        val used = trxDao.photoUsage(path) + goalDao.photoUsage(path)
        if (used == 0) PhotoStore.deleteByPath(ctx, path)
    }

    private fun cleanPhoto(p: String?) {
        if (p == null) return
        require(p.isBlank() || PhotoStore.isValidPath(p)) { "Path foto tidak valid" }
    }

    private fun cleanBarcode(b: String?) {
        if (b == null || b.isBlank()) return
        require(b.length <= 64) { "Barcode maksimal 64 karakter" }
    }

    private fun nowIso(): String = Instant.now().toString()

    private fun advance(date: LocalDate, interval: String): LocalDate = when (interval) {
        "daily" -> date.plusDays(1)
        "weekly" -> date.plusWeeks(1)
        "yearly" -> date.plusYears(1)
        else -> date.plusMonths(1)
    }

    private fun nextAfter(fromIso: String, interval: String, today: LocalDate): LocalDate {
        var next = runCatching { LocalDate.parse(fromIso) }.getOrDefault(today)
        while (!next.isAfter(today)) next = advance(next, interval)
        return next
    }

    private companion object {
        val WALLET_TYPES = setOf("cash", "bank", "ewallet", "savings")
        val RECURRING_FREQUENCIES = setOf("daily", "weekly", "monthly")
        val SUBSCRIPTION_CYCLES = setOf("weekly", "monthly", "yearly")
    }
}
