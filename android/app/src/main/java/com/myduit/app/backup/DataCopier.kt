package com.myduit.app.backup

import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Salin isi tabel dari satu SQLite (backup / DB web lama) ke Room.
 * Dipakai bersama oleh BackupManager dan LegacyImporter.
 */
internal object DataCopier {

    fun copyAll(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        copyCategories(src, dst)
        copyTransactions(src, dst)
        copyGoals(src, dst)
        copyDeposits(src, dst)
    }

    private fun copyCategories(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        src.rawQuery("SELECT id,name,type FROM categories", null).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    "INSERT INTO categories (id,name,type) VALUES (?,?,?)",
                    arrayOf(c.getLong(0), c.getString(1), c.getString(2))
                )
            }
        }
    }

    private fun copyTransactions(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        src.rawQuery(
            "SELECT id,type,amount,category_id,note,date,photo,barcode,created_at FROM transactions",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO transactions
                       (id,type,amount,category_id,note,date,photo,barcode,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?)""",
                    arrayOf(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getLong(3),
                        c.getString(4) ?: "", c.getString(5), nullable(c, 6), nullable(c, 7),
                        c.getString(8) ?: ""
                    )
                )
            }
        }
    }

    private fun copyGoals(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
        src.rawQuery(
            "SELECT id,title,target_amount,period,deadline,status,photo,barcode,created_at FROM goals",
            null
        ).use { c ->
            while (c.moveToNext()) {
                dst.execSQL(
                    """INSERT INTO goals
                       (id,title,target_amount,period,deadline,status,photo,barcode,created_at)
                       VALUES (?,?,?,?,?,?,?,?,?)""",
                    arrayOf(
                        c.getLong(0), c.getString(1), c.getLong(2), c.getString(3),
                        c.getString(4), c.getString(5) ?: "active",
                        nullable(c, 6), nullable(c, 7), c.getString(8) ?: ""
                    )
                )
            }
        }
    }

    private fun copyDeposits(src: SQLiteDatabase, dst: SupportSQLiteDatabase) {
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

    private fun nullable(c: android.database.Cursor, i: Int): Any? =
        if (c.isNull(i)) null else c.getString(i)
}
