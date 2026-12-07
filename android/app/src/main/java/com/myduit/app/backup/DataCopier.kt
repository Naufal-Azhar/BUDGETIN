package com.myduit.app.backup

import android.database.sqlite.SQLiteDatabase
import android.database.Cursor
import androidx.sqlite.db.SupportSQLiteDatabase
import com.myduit.app.domain.model.MAX_RECEIPT_ITEMS
import com.myduit.app.domain.model.ReceiptDetails
import com.myduit.app.domain.model.ReceiptItem
import com.myduit.app.intelligence.classifier.ReceiptClassifier

/**
 * Copies tables from a backup / legacy SQLite into the Room database.
 * Missing tables and columns from older backups are handled gracefully.
 */
internal object DataCopier {
    private val FLOW_KINDS = setOf("operating", "debt_principal", "receivable_principal")

    fun copyAll(src: SQLiteDatabase, dst: SupportSQLiteDatabase, photoPath: (String) -> String) {
        copyCategories(src, dst)
        copyCorrections(src, dst)
        copyWallets(src, dst)
        copyTransactions(src, dst, photoPath)
        copyReceipts(src, dst)
        copyDebts(src, dst)
        copyDebtPayments(src, dst)
        copyTransfers(src, dst)
        copyBudgets(src, dst)
        copyRecurring(src, dst)
        copySubscriptions(src, dst)
        copyGoals(src, dst, photoPath)
        copyDeposits(src, dst)
    }

    private fun copyCorrections(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "receipt_corrections")) return
        src.rawQuery(
            """SELECT r.product_key, r.corrected_name, r.category_id, c.type
               FROM receipt_corrections r LEFT JOIN categories c ON c.id = r.category_id""", null
        ).use { c ->
            while (c.moveToNext()) {
                val key = c.getString(0)
                val name = nullable(c, 1)
                require(key != null && ReceiptClassifier.productKey(key) == key)
                require(name == null || (name.isNotBlank() && name.length <= 150))
                require(c.isNull(2) || (c.getType(2) == Cursor.FIELD_TYPE_INTEGER && c.getString(3) == "expense")) {
                    "Kategori koreksi backup tidak valid"
                }
                dst.execSQL("INSERT INTO receipt_corrections (product_key, corrected_name, category_id) VALUES (?, ?, ?)",
                    arrayOf<Any?>(key, name, if (c.isNull(2)) null else c.getLong(2)))
            }
        }
    }

    private fun copyReceipts(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "receipts")) return
        src.rawQuery("SELECT transaction_id, merchant FROM receipts", null).use { c ->
            while (c.moveToNext()) {
                val merchant = nullable(c, 1)
                ReceiptDetails(merchant, emptyList()).validate()
                dst.execSQL("INSERT INTO receipts (transaction_id, merchant) VALUES (?, ?)",
                    arrayOf<Any?>(c.getLong(0), merchant))
            }
        }
        val allocationColumns = if (src.version >= 5) "category_id, allocated_amount" else "NULL, NULL"
        src.rawQuery(
            """SELECT transaction_id, position, name, quantity, unit_price, line_total, $allocationColumns
               FROM receipt_items ORDER BY transaction_id, position""",
            null
        ).use { c ->
            var previousId: Long? = null
            var position = 0
            while (c.moveToNext()) {
                require((0..4).all { it == 2 || c.getType(it) == Cursor.FIELD_TYPE_INTEGER } &&
                    !c.isNull(2) && (c.isNull(5) || c.getType(5) == Cursor.FIELD_TYPE_INTEGER)) {
                    "Format rincian barang backup tidak valid"
                }
                val id = c.getLong(0)
                if (previousId != id) {
                    previousId = id
                    position = 0
                }
                require(c.getLong(1) == position.toLong() && position < MAX_RECEIPT_ITEMS) {
                    "Urutan atau jumlah barang backup tidak valid"
                }
                val item = ReceiptItem(c.getString(2), c.getLong(3), c.getLong(4), if (c.isNull(5)) null else c.getLong(5))
                item.validate(position)
                fun optionalInteger(column: Int): Long? {
                    if (c.isNull(column)) return null
                    require(c.getType(column) == Cursor.FIELD_TYPE_INTEGER) { "Format alokasi backup tidak valid" }
                    return c.getLong(column)
                }
                val categoryId = optionalInteger(6)
                val allocated = optionalInteger(7)
                require(allocated == null || (allocated >= 0 && categoryId != null && item.lineTotal != null)) {
                    "Alokasi barang backup tidak valid"
                }
                dst.execSQL(
                    """INSERT INTO receipt_items
                       (transaction_id, position, name, quantity, unit_price, line_total, category_id, allocated_amount)
                       VALUES (?, ?, ?, ?, ?, ?, ?, ?)""",
                    arrayOf<Any?>(id, position++, item.name, item.quantity, item.unitPrice, item.lineTotal, categoryId, allocated)
                )
            }
        }
        if (src.version >= 5) {
            dst.query("""SELECT 1 FROM receipt_items i JOIN categories c ON c.id=i.category_id
                WHERE c.type != 'expense' LIMIT 1""").use {
                require(!it.moveToFirst()) { "Kategori barang backup bukan kategori pengeluaran" }
            }
            dst.query("""SELECT 1 FROM receipt_items i JOIN transactions t ON t.id=i.transaction_id
                GROUP BY i.transaction_id
                HAVING COUNT(i.allocated_amount) > 0 AND
                    (COUNT(i.allocated_amount) != COUNT(*) OR COUNT(i.line_total) != COUNT(*) OR
                     SUM(i.line_total) <= 0 OR
                     t.type != 'expense' OR SUM(i.allocated_amount) != t.amount)
                LIMIT 1""").use {
                require(!it.moveToFirst()) { "Jumlah alokasi backup tidak cocok dengan nominal transaksi" }
            }
        }
    }

    private fun copyDebts(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "debts")) return
        src.rawQuery(
            "SELECT id,kind,counterparty,principal,date,due_date,note,wallet_id,cash_moved,created_at FROM debts",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val kind = c.getString(1)
                val counterparty = c.getString(2) ?: ""
                val principal = c.getLong(3)
                val cashMoved = c.getInt(8) != 0
                require(kind == "payable" || kind == "receivable") { "Jenis hutang backup tidak valid" }
                require(counterparty.isNotBlank() && counterparty.length <= 100) { "Nama pihak backup tidak valid" }
                require(principal > 0) { "Nominal hutang backup tidak valid" }
                require(!cashMoved || !c.isNull(7)) { "Hutang backup memindahkan saldo tanpa dompet" }
                dst.execSQL(
                    """INSERT INTO debts
                       (id,kind,counterparty,principal,date,due_date,note,wallet_id,cash_moved,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), kind, counterparty, principal, c.getString(4),
                        nullable(c, 5), c.getString(6) ?: "",
                        if (c.isNull(7)) null else c.getLong(7),
                        if (cashMoved) 1 else 0, c.getString(9) ?: ""
                    )
                )
            }
        }
    }

    private fun copyDebtPayments(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "debt_payments")) return
        src.rawQuery(
            """SELECT id,debt_id,amount,interest,fee,date,note,voided,created_at
               FROM debt_payments ORDER BY id""",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val amount = c.getLong(2)
                val interest = c.getLong(3)
                val fee = c.getLong(4)
                val total = listOf(amount, interest, fee)
                    .fold(java.math.BigInteger.ZERO) { sum, v -> sum + v.toBigInteger() }
                require(amount >= 0 && interest >= 0 && fee >= 0 && total.signum() > 0) {
                    "Nominal pembayaran hutang backup tidak valid"
                }
                require((c.getString(6) ?: "").length <= 300) { "Catatan pembayaran backup terlalu panjang" }
                dst.execSQL(
                    """INSERT INTO debt_payments
                       (id,debt_id,amount,interest,fee,date,note,voided,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), c.getLong(1), amount, interest, fee,
                        c.getString(5), c.getString(6) ?: "",
                        if (c.getInt(7) != 0) 1 else 0, c.getString(8) ?: ""
                    )
                )
            }
        }
        dst.query(
            """SELECT 1 FROM debts d WHERE COALESCE((SELECT SUM(p.amount) FROM debt_payments p
               WHERE p.debt_id=d.id AND p.voided=0),0) > d.principal LIMIT 1"""
        ).use { require(!it.moveToFirst()) { "Pembayaran hutang backup melebihi pokok" } }
        dst.query(
            """SELECT 1 FROM transactions t LEFT JOIN debt_payments p ON p.id=t.debt_payment_id
               WHERE t.debt_payment_id IS NOT NULL AND p.id IS NULL LIMIT 1"""
        ).use { require(!it.moveToFirst()) { "Transaksi backup merujuk pembayaran yang hilang" } }
    }

    private fun copyCategories(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "categories")) return
        src.rawQuery("SELECT id,name,type FROM categories", null).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    "INSERT INTO categories (id,name,type) VALUES (?,?,?)",
                    arrayOf(c.getLong(0), c.getString(1), c.getString(2))
                )
            }
        }
    }

    private fun copyWallets(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "wallets")) return
        src.rawQuery(
            "SELECT id,name,type,initial_balance,color_index,archived,created_at FROM wallets",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO wallets
                       (id,name,type,initial_balance,color_index,archived,created_at)
                       VALUES (?,?,?,?,?,?,?)""",
                    arrayOf(
                        c.getLong(0), c.getString(1), c.getString(2), c.getLong(3),
                        c.getInt(4), c.getInt(5), c.getString(6) ?: ""
                    )
                )
            }
        }
    }

    private fun copyTransactions(
        src: SQLiteDatabase,
        dst: SupportSQLiteDatabase,
        photoPath: (String) -> String
    ) {
        if (!hasTable(src, "transactions")) return
        val columns = tableColumns(src, "transactions")
        val walletColumn = if ("wallet_id" in columns) "wallet_id" else "NULL"
        val flowColumn = if ("flow_kind" in columns) "flow_kind" else "'operating'"
        val paymentColumn = if ("debt_payment_id" in columns) "debt_payment_id" else "NULL"
        src.rawQuery(
            """SELECT id,type,amount,category_id,$walletColumn,note,date,photo,barcode,created_at,
                      $flowColumn,$paymentColumn
               FROM transactions""",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val flow = c.getString(10) ?: "operating"
                require(flow in FLOW_KINDS) { "Jenis arus transaksi backup tidak dikenal" }
                dst.execSQL(
                    """INSERT INTO transactions
                       (id,type,amount,category_id,wallet_id,note,date,photo,barcode,created_at,flow_kind,debt_payment_id)
                       VALUES (?,?,?,?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3),
                        if (c.isNull(4)) null else c.getLong(4),
                        c.getString(5) ?: "", c.getString(6),
                        c.getString(7)?.takeIf { it.isNotBlank() }?.let(photoPath),
                        nullable(c, 8), c.getString(9) ?: "", flow,
                        if (c.isNull(11)) null else c.getLong(11)
                    )
                )
            }
        }
    }

    private fun copyTransfers(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "transfers")) return
        src.rawQuery(
            "SELECT id,from_wallet_id,to_wallet_id,amount,date,note,created_at FROM transfers",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO transfers
                       (id,from_wallet_id,to_wallet_id,amount,date,note,created_at)
                       VALUES (?,?,?,?,?,?,?)""",
                    arrayOf(
                        c.getLong(0), c.getLong(1), c.getLong(2), c.getLong(3),
                        c.getString(4), c.getString(5) ?: "", c.getString(6) ?: ""
                    )
                )
            }
        }
    }

    private fun copyBudgets(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "budgets")) return
        src.rawQuery(
            "SELECT id,category_id,month,limit_amount,created_at FROM budgets",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO budgets
                       (id,category_id,month,limit_amount,created_at)
                       VALUES (?,?,?,?,?)""",
                    arrayOf(
                        c.getLong(0), c.getLong(1), c.getString(2),
                        c.getLong(3), c.getString(4) ?: ""
                    )
                )
            }
        }
    }

    private fun copyRecurring(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "recurring_templates")) return
        src.rawQuery(
            """SELECT id,type,amount,category_id,wallet_id,note,frequency,next_due,active,created_at
               FROM recurring_templates""",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO recurring_templates
                       (id,type,amount,category_id,wallet_id,note,frequency,next_due,active,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3),
                        if (c.isNull(4)) null else c.getLong(4),
                        c.getString(5) ?: "", c.getString(6), c.getString(7),
                        c.getInt(8), c.getString(9) ?: ""
                    )
                )
            }
        }
    }

    private fun copySubscriptions(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "subscriptions")) return
        src.rawQuery(
            """SELECT id,name,amount,cycle,next_due,category_id,wallet_id,active,created_at
               FROM subscriptions""",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO subscriptions
                       (id,name,amount,cycle,next_due,category_id,wallet_id,active,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getString(3),
                        c.getString(4), c.getLong(5),
                        if (c.isNull(6)) null else c.getLong(6),
                        c.getInt(7), c.getString(8) ?: ""
                    )
                )
            }
        }
    }

    private fun copyGoals(
        src: SQLiteDatabase,
        dst: SupportSQLiteDatabase,
        photoPath: (String) -> String
    ) {
        if (!hasTable(src, "goals")) return
        src.rawQuery(
            "SELECT id,title,target_amount,period,deadline,status,photo,barcode,created_at FROM goals",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO goals
                       (id,title,target_amount,period,deadline,status,photo,barcode,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getString(3),
                        c.getString(4), c.getString(5) ?: "active",
                        c.getString(6)?.takeIf { it.isNotBlank() }?.let(photoPath),
                        nullable(c, 7), c.getString(8) ?: ""
                    )
                )
            }
        }
    }

    private fun copyDeposits(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        if (!hasTable(src, "goal_deposits")) return
        src.rawQuery(
            "SELECT id,goal_id,amount,date,note,created_at FROM goal_deposits",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO goal_deposits
                       (id,goal_id,amount,date,note,created_at)
                       VALUES (?,?,?,?,?,?)""",
                    arrayOf(
                        c.getLong(0), c.getLong(1), c.getLong(2),
                        c.getString(3), c.getString(4) ?: "", c.getString(5) ?: ""
                    )
                )
            }
        }
    }

    private fun hasTable(db: SQLiteDatabase, table: String): Boolean =
        db.rawQuery(
            "SELECT 1 FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(table)
        ).use { it.moveToFirst() }

    private fun tableColumns(db: SQLiteDatabase, table: String): Set<String> {
        val columns = mutableSetOf<String>()
        db.rawQuery("PRAGMA table_info($table)", null).use { c ->
            while (c.moveToNext()) columns.add(c.getString(1))
        }
        return columns
    }

    private fun nullable(c: Cursor, i: Int): String? =
        if (c.isNull(i)) null else c.getString(i)
}
