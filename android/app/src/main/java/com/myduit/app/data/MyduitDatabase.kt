package com.myduit.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [Category::class, Transaction::class, Goal::class, GoalDeposit::class],
    version = 1,
    exportSchema = false
)
abstract class MyduitDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun goalDao(): GoalDao

    companion object {
        @Volatile private var INSTANCE: MyduitDatabase? = null

        fun get(ctx: Context): MyduitDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(ctx).also { INSTANCE = it }
            }

        /** Close + drop cached instance so next get() rebuilds from the on-disk file.
         *  Used by backup restore / legacy import after replacing money.db on disk. */
        fun reset(ctx: Context) {
            synchronized(this) {
                INSTANCE?.let {
                    it.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").close()
                    it.close()
                }
                INSTANCE = null
            }
        }

        private fun build(ctx: Context): MyduitDatabase {
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
            return Room.databaseBuilder(
                ctx.applicationContext,
                MyduitDatabase::class.java,
                "money.db"
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch { seedDefaults(db) }
                    }
                })
                .build()
        }

        // Used by both first-run seed and legacy import.
        suspend fun seedDefaults(dao: CategoryDao) {
            if (dao.count() > 0) return
            dao.insertAll(defaultCategories())
        }

        private val DEFAULTS = listOf(
            "Gaji" to "income", "Bonus" to "income", "Freelance" to "income",
            "Investasi" to "income", "Hadiah" to "income", "Lain-lain" to "income",
            "Makan & Minum" to "expense", "Transportasi" to "expense", "Tagihan" to "expense",
            "Belanja" to "expense", "Hiburan" to "expense", "Kesehatan" to "expense",
            "Pendidikan" to "expense", "Lain-lain" to "expense"
        )

        fun defaultCategories(): List<Category> =
            DEFAULTS.map { Category(name = it.first, type = it.second) }

        // Direct SQL seed for the onCreate callback (DAO not ready yet).
        private fun seedDefaults(db: SupportSQLiteDatabase) {
            DEFAULTS.forEach { (n, t) ->
                db.execSQL("INSERT INTO categories (name,type) VALUES (?,?)", arrayOf(n, t))
            }
        }
    }
}
