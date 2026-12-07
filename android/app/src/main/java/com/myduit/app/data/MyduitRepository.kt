package com.myduit.app.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.myduit.app.backup.BackupManager
import com.myduit.app.backup.CsvExporter
import com.myduit.app.core.security.BackupCrypto
import com.myduit.app.domain.model.ReceiptDetails
import com.myduit.app.domain.model.ReceiptItem
import com.myduit.app.domain.model.ReceiptLearning
import com.myduit.app.domain.model.allocateReceiptAmount
import com.myduit.app.domain.model.MAX_RECEIPT_ITEMS
import com.myduit.app.intelligence.classifier.ReceiptClassifier
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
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
    private val receiptDao = db.receiptDao()
    private val debtDao = db.debtDao()

    // ---- Categories ----
    fun observeCategories(): Flow<List<Category>> = catDao.observeAll()

    suspend fun addCategory(name: String, type: String): Long {
        require(name.isNotBlank()) { "Nama kategori tidak boleh kosong" }
        require(type == "income" || type == "expense") { "Jenis tidak valid" }
        if (catDao.dupCount(name.trim(), type) > 0)
            throw IllegalStateException("Kategori sudah ada")
        return catDao.insert(Category(name = name.trim(), type = type))
    }

    suspend fun deleteCategory(c: Category) = db.withTransaction {
        val used = catDao.usageCount(c.id) +
            budgetDao.usageCount(c.id) +
            recurringDao.categoryCount(c.id) +
            subscriptionDao.categoryCount(c.id) +
            receiptDao.categoryUse(c.id)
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

    suspend fun hasSimilarTransaction(id: Long, type: String, amount: Long, walletId: Long?, date: LocalDate): Boolean =
        trxDao.hasSimilarTransaction(id, type, amount, walletId, date.toString())

    suspend fun getReceiptDetails(transactionId: Long): ReceiptDetails? = db.withTransaction { readReceipt(transactionId) }

    private suspend fun readReceipt(transactionId: Long): ReceiptDetails? {
        val header = receiptDao.get(transactionId) ?: return null
        val items = receiptDao.items(transactionId)
        return ReceiptDetails(header.merchant, items.map {
            ReceiptItem(it.name, it.quantity, it.unitPrice, it.lineTotal, it.categoryId)
        }, allocateCategories = items.any { it.allocatedAmount != null })
    }

    suspend fun findReceiptCorrections(products: List<String>): Map<String, ReceiptCorrection> {
        val keys = products.mapNotNull(ReceiptClassifier::productKey).distinct().take(MAX_RECEIPT_ITEMS)
        return if (keys.isEmpty()) emptyMap() else receiptDao.corrections(keys).associateBy(ReceiptCorrection::productKey)
    }

    suspend fun clearReceiptCorrections(): Int = receiptDao.clearCorrections()

    /**
     * Hapus seluruh data keuangan + foto. Pengaturan, PIN, dan tema tetap.
     * Dipakai hanya lewat konfirmasi eksplisit di layar Privasi.
     */
    suspend fun clearAllFinancialData() = withContext(Dispatchers.IO) {
        db.withTransaction {
            listOf(
                "receipt_items", "receipts", "receipt_corrections", "debt_payments", "debts",
                "subscriptions", "recurring_templates", "transfers", "budgets",
                "goal_deposits", "goals", "transactions", "wallets", "categories"
            ).forEach { db.openHelper.writableDatabase.execSQL("DELETE FROM $it") }
            db.openHelper.writableDatabase.execSQL("DELETE FROM sqlite_sequence")
        }
        val uploads = File(ctx.filesDir, "uploads")
        uploads.listFiles()?.forEach { it.delete() }
        MyduitDatabase.seedIfEmptyFor(db)
    }

    suspend fun saveTrx(
        t: Transaction,
        receipt: ReceiptDetails? = null,
        learning: ReceiptLearning? = null
    ): Long = db.withTransaction {
        validateTrx(t)
        val previous = if (receipt == null && t.id != 0L) trxDao.get(t.id) else null
        val revisedReceipt = receipt ?: previous?.takeIf { it.amount != t.amount || it.type != t.type }?.let {
            readReceipt(t.id)?.takeIf { it.allocateCategories }?.let { saved ->
                saved.copy(allocateCategories = t.type == "expense")
            }
        }
        revisedReceipt?.validate()
        val amounts = revisedReceipt?.takeIf { it.allocateCategories }?.let {
            require(t.type == "expense") { "Alokasi struk hanya berlaku untuk pengeluaran." }
            allocateReceiptAmount(t.amount, it.items)
        }
        revisedReceipt?.items?.mapNotNull(ReceiptItem::categoryId)?.distinct()?.forEach { categoryId ->
            require(catDao.get(categoryId)?.type == "expense") { "Kategori barang tidak ditemukan." }
        }
        val id = if (t.id == 0L) trxDao.insert(t) else {
            require(trxDao.update(t) > 0) { "Transaksi tidak ditemukan" }
            t.id
        }
        if (revisedReceipt != null) {
            receiptDao.delete(id)
            receiptDao.insert(ReceiptRecord(id, revisedReceipt.merchant))
            receiptDao.insertItems(revisedReceipt.items.mapIndexed { index, item ->
                ReceiptItemRecord(id, index, item.name, item.quantity, item.unitPrice, item.lineTotal,
                    item.categoryId, amounts?.get(index))
            })
        }
        if (learning != null) {
            val keys = learning.names.keys + listOfNotNull(learning.categoryProduct)
            require(receipt != null && keys.size <= MAX_RECEIPT_ITEMS)
            require(keys.all { ReceiptClassifier.productKey(it) == it })
            require(learning.names.values.all { name -> receipt.items.any { it.name == name } })
            if (learning.categoryProduct != null) {
                require(t.type == "expense" && catDao.get(t.categoryId)?.type == "expense") { "Kategori pengeluaran tidak ditemukan." }
            }
            val existing = findReceiptCorrections(keys.toList())
            receiptDao.saveCorrections(keys.map { key ->
                ReceiptCorrection(
                    key,
                    learning.names[key] ?: existing[key]?.correctedName,
                    if (key == learning.categoryProduct) t.categoryId else existing[key]?.categoryId
                )
            })
        }
        id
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
        createdAt: String = "",
        receipt: ReceiptDetails? = null,
        learning: ReceiptLearning? = null
    ): Long {
        receipt?.validate()
        val existing = if (id != 0L) trxDao.get(id) else null
        val path = if (newPhoto != null) PhotoStore.copyFromUri(ctx, newPhoto) else photoPath
        val savedId = try {
            currentCoroutineContext().ensureActive()
            // Keep cancellation from confusing a committed row with a failed write during photo cleanup.
            withContext(NonCancellable) {
                saveTrx(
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
                    ),
                    receipt,
                    learning
                )
            }
        } catch (e: Throwable) {
            if (newPhoto != null && path != null) withContext(NonCancellable) { PhotoStore.deleteByPath(ctx, path) }
            throw e
        }
        if (existing?.photo != null && existing.photo != path) deletePhotoIfUnused(existing.photo)
        return savedId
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
            walletDao.subscriptionCount(wallet.id) +
            debtDao.walletUse(wallet.id)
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
    ): Long = db.withTransaction {
        check(subscription.active && subscriptionDao.get(subscription.id) == subscription) {
            "Langganan sudah berubah. Periksa jadwal sebelum mencatat pembayaran."
        }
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

    // ---- Debts & receivables ----
    fun observeDebts(): Flow<List<DebtWithProgress>> = debtDao.observeAll()

    fun observeDebtPayments(debtId: Long): Flow<List<DebtPayment>> = debtDao.observePayments(debtId)

    suspend fun addDebt(debt: Debt, moveCash: Boolean): Long = db.withTransaction {
        validateDebt(debt)
        require(!moveCash || debt.walletId != null) { "Pilih dompet untuk mencatat perpindahan saldo" }
        val id = debtDao.insert(debt.copy(cashMoved = moveCash, createdAt = nowIso()))
        if (moveCash) {
            val type = if (debt.kind == "payable") "income" else "expense"
            trxDao.insert(
                Transaction(
                    type = type,
                    amount = debt.principal,
                    categoryId = fallbackCategory(type).id,
                    walletId = debt.walletId,
                    note = if (debt.kind == "payable") "Pinjaman dari ${debt.counterparty}"
                    else "Pinjaman untuk ${debt.counterparty}",
                    date = debt.date,
                    flowKind = if (debt.kind == "payable") FLOW_DEBT_PRINCIPAL else FLOW_RECEIVABLE_PRINCIPAL,
                    createdAt = nowIso()
                )
            )
        }
        id
    }

    suspend fun addDebtPayment(
        debtId: Long,
        principal: Long,
        interest: Long,
        fee: Long,
        date: String,
        note: String
    ): Long = db.withTransaction {
        val debt = requireNotNull(debtDao.get(debtId)) { "Hutang/piutang tidak ditemukan" }
        require(principal >= 0 && interest >= 0 && fee >= 0) { "Nominal tidak boleh negatif" }
        val total = listOf(principal, interest, fee)
            .fold(java.math.BigInteger.ZERO) { sum, v -> sum + v.toBigInteger() }
        require(total.signum() > 0) { "Nominal pembayaran harus lebih dari nol" }
        require(total <= java.math.BigInteger.valueOf(Long.MAX_VALUE)) { "Nominal terlalu besar" }
        requireIsoDate(date, "Tanggal pembayaran")
        require(note.length <= 300) { "Catatan maksimal 300 karakter" }
        val remaining = debt.principal - debtDao.paid(debtId)
        require(principal <= remaining) { "Pokok melebihi sisa kewajiban" }
        val paymentId = debtDao.insertPayment(
            DebtPayment(
                debtId = debtId,
                amount = principal,
                interest = interest,
                fee = fee,
                date = date,
                note = note.trim(),
                createdAt = nowIso()
            )
        )
        if (debt.walletId != null) {
            val type = if (debt.kind == "payable") "expense" else "income"
            val principalFlow = if (debt.kind == "payable") FLOW_DEBT_PRINCIPAL else FLOW_RECEIVABLE_PRINCIPAL
            if (principal > 0) {
                trxDao.insert(
                    Transaction(
                        type = type,
                        amount = principal,
                        categoryId = fallbackCategory(type).id,
                        walletId = debt.walletId,
                        note = if (debt.kind == "payable") "Pembayaran pokok ke ${debt.counterparty}"
                        else "Penerimaan pokok dari ${debt.counterparty}",
                        date = date,
                        flowKind = principalFlow,
                        debtPaymentId = paymentId,
                        createdAt = nowIso()
                    )
                )
            }
            val extra = interest + fee
            if (extra > 0) {
                trxDao.insert(
                    Transaction(
                        type = type,
                        amount = extra,
                        categoryId = fallbackCategory(type).id,
                        walletId = debt.walletId,
                        note = if (debt.kind == "payable") "Bunga & biaya hutang ${debt.counterparty}"
                        else "Bunga & biaya piutang ${debt.counterparty}",
                        date = date,
                        flowKind = FLOW_OPERATING,
                        debtPaymentId = paymentId,
                        createdAt = nowIso()
                    )
                )
            }
        }
        paymentId
    }

    suspend fun voidDebtPayment(payment: DebtPayment) = db.withTransaction {
        require(!payment.voided) { "Pembayaran sudah dibatalkan" }
        require(debtDao.voidPayment(payment.id) == 1) { "Pembayaran tidak ditemukan" }
        trxDao.deleteByDebtPayment(payment.id)
    }

    suspend fun deleteDebt(debt: Debt) = deleteDebt(debt.id, debt.cashMoved)

    /** Edit metadata catatan; nominal pokok dan dompet tidak diubah agar audit kas tetap valid. */
    suspend fun updateDebtDetails(debt: Debt) {
        require(debt.counterparty.isNotBlank() && debt.counterparty.length <= 100) { "Nama pihak wajib diisi" }
        debt.dueDate?.takeIf { it.isNotBlank() }?.let { requireIsoDate(it, "Jatuh tempo") }
        require(debt.note.length <= 300) { "Catatan maksimal 300 karakter" }
        require(db.debtDao().updateDetails(debt.id, debt.counterparty.trim(), debt.dueDate, debt.note.trim()) == 1) {
            "Hutang/piutang tidak ditemukan"
        }
    }

    suspend fun deleteDebt(debtId: Long, cashMoved: Boolean) = db.withTransaction {
        require(!cashMoved) {
            "Hutang/piutang yang sudah memindahkan saldo tidak bisa dihapus. Biarkan sebagai riwayat."
        }
        require(debtDao.activePaymentCount(debtId) == 0) { "Batalkan pembayaran terlebih dahulu" }
        debtDao.delete(debtId)
    }

    private fun validateDebt(debt: Debt) {
        require(debt.kind == "payable" || debt.kind == "receivable") { "Jenis tidak valid" }
        require(debt.counterparty.isNotBlank() && debt.counterparty.length <= 100) { "Nama pihak wajib diisi" }
        require(debt.principal > 0) { "Nominal awal harus > 0" }
        requireIsoDate(debt.date, "Tanggal pinjaman")
        debt.dueDate?.takeIf { it.isNotBlank() }?.let { requireIsoDate(it, "Jatuh tempo") }
        require(debt.note.length <= 300) { "Catatan maksimal 300 karakter" }
    }

    private suspend fun fallbackCategory(type: String): Category =
        catDao.getAll().firstOrNull { it.name == "Lain-lain" && it.type == type }
            ?: catDao.getAll().firstOrNull { it.type == type }
            ?: throw IllegalStateException("Kategori $type tidak tersedia")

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

    /** Buat ZIP di cache, enkripsi AES-GCM, lalu salin ke URI tujuan. */
    suspend fun exportEncryptedBackup(target: Uri, passphrase: CharArray) = withContext(Dispatchers.IO) {
        val tmpZip = File.createTempFile("myduit_enc_", ".zip", ctx.cacheDir)
        val tmpEnc = File.createTempFile("myduit_enc_", ".bin", ctx.cacheDir)
        try {
            BackupManager.exportTo(ctx, db, Uri.fromFile(tmpZip))
            require(tmpZip.length() <= MAX_BACKUP_BYTES) { "Backup terlalu besar untuk dienkripsi di perangkat ini" }
            val encrypted = BackupCrypto.encrypt(tmpZip.readBytes(), passphrase)
            tmpEnc.writeBytes(encrypted)
            ctx.contentResolver.openOutputStream(target, "wt").use { os ->
                requireNotNull(os) { "Tidak bisa menulis backup terenkripsi" }
                tmpEnc.inputStream().use { it.copyTo(os) }
            }
        } finally {
            tmpZip.delete()
            tmpEnc.delete()
        }
    }

    /** Dekripsi berkas lalu restore; passphrase salah tidak menyentuh data hidup. */
    suspend fun restoreEncryptedBackup(source: Uri, passphrase: CharArray) {
        val zip = withContext(Dispatchers.IO) {
            val encrypted = ctx.contentResolver.openInputStream(source).use { input ->
                requireNotNull(input) { "Tidak bisa membaca berkas backup" }
                    .readBytesLimited(MAX_BACKUP_BYTES)
            }
            BackupCrypto.decrypt(encrypted, passphrase)
        }
        val tmp = File.createTempFile("myduit_dec_", ".zip", ctx.cacheDir)
        try {
            tmp.writeBytes(zip)
            BackupManager.importFrom(ctx, db, Uri.fromFile(tmp))
        } finally {
            tmp.delete()
        }
    }

    suspend fun exportCsv(target: Uri) {
        val snapshot = db.withTransaction {
            CsvExporter.Snapshot(trxDao.getAll(), catDao.getAll(), walletDao.getAll(), receiptDao.splits())
        }
        CsvExporter.export(ctx, snapshot, target)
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

    private fun InputStream.readBytesLimited(limit: Long): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read == -1) break
            total += read
            require(total <= limit) { "Berkas backup melebihi batas ukuran" }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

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
        const val FLOW_OPERATING = "operating"
        const val FLOW_DEBT_PRINCIPAL = "debt_principal"
        const val FLOW_RECEIVABLE_PRINCIPAL = "receivable_principal"
        const val MAX_BACKUP_BYTES = 1_500_000_000L
    }
}
