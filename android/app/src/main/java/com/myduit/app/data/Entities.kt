package com.myduit.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String // "income" | "expense"
)

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,            // "income" | "expense"
    val amount: Long,            // rupiah, > 0
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val note: String = "",
    val date: String,            // YYYY-MM-DD
    val photo: String? = null,   // path relatif /uploads/xxx.jpg
    val barcode: String? = null,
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
