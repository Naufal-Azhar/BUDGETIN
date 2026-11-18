package com.myduit.app.backup

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Copies tables from a backup / legacy SQLite into the Room database.
 * Missing tables and columns from older backups are handled gracefully.
 */
internal object DataCopier {

    fun copyAll(src: SQLiteDatabase, dst: SupportSQLiteDatabase, photoPath: (String) -> String) {
        copyCategories(src, dst)
        copyWallets(src, dst)
        copyTransactions(src, dst, photoPath)
        copyTransfers(src, dst)
        copyBudgets(src, dst)
        copyRecurring(src, dst)
        copySubscriptions(src, dst)
        copyGoals(src, dst, photoPath)
        copyDeposits(src, dst)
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
        src.rawQuery(
            """SELECT id,type,amount,category_id,$walletColumn,note,date,photo,barcode,created_at
               FROM transactions""",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO transactions
                       (id,type,amount,category_id,wallet_id,note,date,photo,barcode,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?,?)""",
                    arrayOf<Any?>(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3),
                        if (c.isNull(4)) null else c.getLong(4),
                        c.getString(5) ?: "", c.getString(6),
                        c.getString(7)?.takeIf { it.isNotBlank() }?.let(photoPath),
                        nullable(c, 8), c.getString(9) ?: ""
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

    private fun nullable(c: android.database.Cursor, i: Int): Any? =
        if (c.isNull(i)) null else c.getString(i)
}
