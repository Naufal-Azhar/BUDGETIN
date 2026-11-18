package com.myduit.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Category::class,
        Transaction::class,
        Transfer::class,
        Wallet::class,
        Budget::class,
        RecurringTemplate::class,
        Subscription::class,
        Goal::class,
        GoalDeposit::class
    ],
    version = 2,
    exportSchema = false
)
abstract class MyduitDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun goalDao(): GoalDao
    abstract fun walletDao(): WalletDao
    abstract fun budgetDao(): BudgetDao
    abstract fun transferDao(): TransferDao
    abstract fun recurringDao(): RecurringDao
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        @Volatile private var INSTANCE: MyduitDatabase? = null

        /**
         * v1 -> v2: add wallets/transfers/budgets/recurring/subscriptions and
         * transactions.wallet_id without dropping user rows. Existing v1
         * transactions are attached to the seeded "Tunai" wallet.
         */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `wallet_id` INTEGER")

                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `wallets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `initial_balance` INTEGER NOT NULL,
                        `color_index` INTEGER NOT NULL,
                        `archived` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL)"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `transfers` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `from_wallet_id` INTEGER NOT NULL,
                        `to_wallet_id` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `created_at` TEXT NOT NULL)"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `budgets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category_id` INTEGER NOT NULL,
                        `month` TEXT NOT NULL,
                        `limit_amount` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL)"""
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_category_id_month` " +
                        "ON `budgets` (`category_id`, `month`)"
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `recurring_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `category_id` INTEGER NOT NULL,
                        `wallet_id` INTEGER,
                        `note` TEXT NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `next_due` TEXT NOT NULL,
                        `active` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL)"""
                )
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `subscriptions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `cycle` TEXT NOT NULL,
                        `next_due` TEXT NOT NULL,
                        `category_id` INTEGER NOT NULL,
                        `wallet_id` INTEGER,
                        `active` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL)"""
                )

                db.execSQL(
                    """INSERT INTO `wallets`
                       (name, type, initial_balance, color_index, archived, created_at)
                       SELECT 'Tunai', 'cash', 0, 0, 0, ''
                       WHERE NOT EXISTS (SELECT 1 FROM `wallets`)"""
                )
                db.execSQL(
                    """UPDATE `transactions`
                       SET `wallet_id`=(SELECT `id` FROM `wallets` ORDER BY `id` LIMIT 1)
                       WHERE `wallet_id` IS NULL"""
                )
            }
        }

        fun get(ctx: Context): MyduitDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(ctx).also { INSTANCE = it }
            }

        private fun build(ctx: Context): MyduitDatabase {
            return Room.databaseBuilder(
                ctx.applicationContext,
                MyduitDatabase::class.java,
                "money.db"
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(object : Callback() {
                    // onOpen also runs after a schema migration, unlike onCreate.
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        seedIfEmpty(db)
                    }
                })
                .build()
        }

        private val DEFAULTS = listOf(
            "Gaji" to "income", "Bonus" to "income", "Freelance" to "income",
            "Investasi" to "income", "Hadiah" to "income", "Lain-lain" to "income",
            "Makan & Minum" to "expense", "Transportasi" to "expense", "Tagihan" to "expense",
            "Belanja" to "expense", "Hiburan" to "expense", "Kesehatan" to "expense",
            "Pendidikan" to "expense", "Lain-lain" to "expense"
        )

        private fun seedIfEmpty(db: SupportSQLiteDatabase) {
            val categories = count(db, "categories")
            val wallets = count(db, "wallets")
            when {
                categories == 0 && wallets == 0 -> seedDefaults(db)
                wallets == 0 -> seedDefaultWallet(db)
            }
        }

        private fun count(db: SupportSQLiteDatabase, table: String): Int =
            db.query("SELECT COUNT(*) FROM $table").use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }

        private fun seedDefaults(db: SupportSQLiteDatabase) {
            DEFAULTS.forEach { (n, t) ->
                db.execSQL("INSERT INTO categories (name,type) VALUES (?,?)", arrayOf<Any?>(n, t))
            }
            seedDefaultWallet(db)
        }

        private fun seedDefaultWallet(db: SupportSQLiteDatabase) {
            db.execSQL(
                """INSERT INTO wallets (name,type,initial_balance,color_index,archived,created_at)
                   VALUES (?,?,?,?,?,?)""",
                arrayOf<Any?>("Tunai", "cash", 0L, 0, 0, "")
            )
        }
    }
}
