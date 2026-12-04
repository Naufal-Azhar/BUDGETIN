package com.myduit.app.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

data class BudgetWithSpent(
    val id: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val month: String,
    @ColumnInfo(name = "limit_amount") val limitAmount: Long,
    @ColumnInfo(name = "created_at") val createdAt: String,
    val spent: Long
)

@Dao
interface BudgetDao {
    @Query(
        """SELECT b.id, b.category_id, b.month, b.limit_amount, b.created_at,
            COALESCE((SELECT SUM(t.amount) FROM category_postings t
                      WHERE t.category_id=b.category_id AND t.type='expense'
                        AND substr(t.date,1,7)=b.month),0) AS spent
           FROM budgets b
           WHERE b.month=:month
           ORDER BY b.category_id ASC"""
    )
    fun observeForMonth(month: String): Flow<List<BudgetWithSpent>>

    @Query("SELECT * FROM budgets WHERE category_id=:categoryId AND month=:month LIMIT 1")
    suspend fun find(categoryId: Long, month: String): Budget?

    @Upsert
    suspend fun upsert(budget: Budget)

    @Delete
    suspend fun delete(budget: Budget)

    @Query("DELETE FROM budgets WHERE category_id=:categoryId AND month=:month")
    suspend fun deleteFor(categoryId: Long, month: String)

    @Query("SELECT COUNT(*) FROM budgets")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM budgets WHERE category_id=:categoryId")
    suspend fun usageCount(categoryId: Long): Int
}
