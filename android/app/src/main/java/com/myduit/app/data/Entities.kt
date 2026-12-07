package com.myduit.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String // "income" | "expense"
)

@Entity(tableName = "wallets")
data class Wallet(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String, // cash | bank | ewallet | savings
    @ColumnInfo(name = "initial_balance") val initialBalance: Long = 0,
    @ColumnInfo(name = "color_index") val colorIndex: Int = 0,
    val archived: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "transactions", indices = [Index("debt_payment_id")])
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,            // "income" | "expense"
    val amount: Long,            // rupiah, > 0
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "wallet_id") val walletId: Long? = null,
    val note: String = "",
    val date: String,            // YYYY-MM-DD
    val photo: String? = null,   // path relatif /uploads/xxx.jpg
    val barcode: String? = null,
    @ColumnInfo(name = "flow_kind", defaultValue = "'operating'") val flowKind: String = "operating",
    @ColumnInfo(name = "debt_payment_id") val debtPaymentId: Long? = null,
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "transfers")
data class Transfer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "from_wallet_id") val fromWalletId: Long,
    @ColumnInfo(name = "to_wallet_id") val toWalletId: Long,
    val amount: Long,
    val date: String,            // YYYY-MM-DD
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "budgets", indices = [Index(value = ["category_id", "month"], unique = true)])
data class Budget(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val month: String,           // YYYY-MM
    @ColumnInfo(name = "limit_amount") val limitAmount: Long,
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "recurring_templates")
data class RecurringTemplate(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,            // income | expense
    val amount: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "wallet_id") val walletId: Long? = null,
    val note: String = "",
    val frequency: String,       // daily | weekly | monthly
    @ColumnInfo(name = "next_due") val nextDue: String,
    val active: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "subscriptions")
data class Subscription(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Long,
    val cycle: String,           // weekly | monthly | yearly
    @ColumnInfo(name = "next_due") val nextDue: String,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    @ColumnInfo(name = "wallet_id") val walletId: Long? = null,
    val active: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "goals")
data class Goal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "target_amount") val targetAmount: Long,
    val period: String,          // monthly | yearly
    val deadline: String,        // YYYY-MM-DD
    val status: String = "active",
    val photo: String? = null,
    val barcode: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)

@Entity(tableName = "goal_deposits")
data class GoalDeposit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "goal_id") val goalId: Long,
    val amount: Long,
    val date: String,
    val note: String = "",
    @ColumnInfo(name = "created_at") val createdAt: String = ""
)
