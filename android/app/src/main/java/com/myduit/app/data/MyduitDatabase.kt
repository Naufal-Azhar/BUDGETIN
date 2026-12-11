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
        GoalDeposit::class,
        ReceiptRecord::class,
        ReceiptItemRecord::class,
        ReceiptCorrection::class,
        Debt::class,
        DebtPayment::class
    ],
    version = 6,
    views = [CategoryPosting::class],
    exportSchema = true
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
    abstract fun receiptDao(): ReceiptDao
    abstract fun debtDao(): DebtDao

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

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE `receipts` (
                        `transaction_id` INTEGER NOT NULL PRIMARY KEY,
                        `merchant` TEXT,
                        FOREIGN KEY(`transaction_id`) REFERENCES `transactions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"""
                )
                db.execSQL(
                    """CREATE TABLE `receipt_items` (
                        `transaction_id` INTEGER NOT NULL,
                        `position` INTEGER NOT NULL,
                        `name` TEXT NOT NULL,
                        `quantity` INTEGER NOT NULL,
                        `unit_price` INTEGER NOT NULL,
                        `line_total` INTEGER,
                        PRIMARY KEY(`transaction_id`, `position`),
                        FOREIGN KEY(`transaction_id`) REFERENCES `receipts`(`transaction_id`) ON UPDATE NO ACTION ON DELETE CASCADE)"""
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """CREATE TABLE `receipt_corrections` (
                       `product_key` TEXT NOT NULL PRIMARY KEY, `corrected_name` TEXT, `category_id` INTEGER,
                       FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"""
                )
                db.execSQL("CREATE INDEX `index_receipt_corrections_category_id` ON `receipt_corrections` (`category_id`)")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `receipt_items` ADD COLUMN `category_id` INTEGER REFERENCES `categories`(`id`) ON DELETE RESTRICT")
                db.execSQL("ALTER TABLE `receipt_items` ADD COLUMN `allocated_amount` INTEGER")
                db.execSQL("CREATE INDEX `index_receipt_items_category_id` ON `receipt_items` (`category_id`)")
                db.execSQL("CREATE VIEW `category_postings` AS ${CATEGORY_POSTINGS_SQL.trim()}")
            }
        }

        /** v5 -> v6: debt bookkeeping. Principal cash moves are excluded from operating reports. */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP VIEW IF EXISTS `category_postings`")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `flow_kind` TEXT NOT NULL DEFAULT 'operating'")
                db.execSQL("ALTER TABLE `transactions` ADD COLUMN `debt_payment_id` INTEGER")
                db.execSQL("CREATE INDEX `index_transactions_debt_payment_id` ON `transactions` (`debt_payment_id`)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `debts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `counterparty` TEXT NOT NULL,
                        `principal` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        `due_date` TEXT,
                        `note` TEXT NOT NULL,
                        `wallet_id` INTEGER,
                        `cash_moved` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL,
                        FOREIGN KEY(`wallet_id`) REFERENCES `wallets`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)"""
                )
                db.execSQL("CREATE INDEX `index_debts_wallet_id` ON `debts` (`wallet_id`)")
                db.execSQL(
                    """CREATE TABLE IF NOT EXISTS `debt_payments` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `debt_id` INTEGER NOT NULL,
                        `amount` INTEGER NOT NULL,
                        `interest` INTEGER NOT NULL,
                        `fee` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        `note` TEXT NOT NULL,
                        `voided` INTEGER NOT NULL,
                        `created_at` TEXT NOT NULL,
                        FOREIGN KEY(`debt_id`) REFERENCES `debts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)"""
                )
                db.execSQL("CREATE INDEX `index_debt_payments_debt_id` ON `debt_payments` (`debt_id`)")
                db.execSQL("CREATE VIEW `category_postings` AS ${CATEGORY_POSTINGS_SQL.trim()}")
            }
        }

        fun get(ctx: Context): MyduitDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(ctx).also { INSTANCE = it }
            }

        internal fun build(ctx: Context, name: String = "money.db"): MyduitDatabase {
            return Room.databaseBuilder(
                ctx.applicationContext,
                MyduitDatabase::class.java,
                name
            )
                .openHelperFactory(EncryptedDatabase)
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                .addCallback(object : Callback() {
                    // onOpen also runs after a schema migration, unlike onCreate.
                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        seedIfEmpty(db)
                    }
                })
                .build()
        }

        /** Dipakai setelah reset eksplisit oleh pengguna untuk membuat ulang kategori/dompet awal. */
        internal fun seedIfEmptyFor(db: MyduitDatabase) {
            seedIfEmpty(db.openHelper.writableDatabase)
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
