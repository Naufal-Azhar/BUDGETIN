package com.myduit.app.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class TrxTotals(
    @ColumnInfo(name = "income") val income: Long,
    @ColumnInfo(name = "expense") val expense: Long,
    val count: Int
)

@Dao
interface TransactionDao {
    @Query(
        """SELECT t.* FROM transactions t
           WHERE (:month IS NULL OR substr(date,6,2)=:month)
             AND (:year IS NULL OR substr(date,1,4)=:year)
             AND (:type IS NULL OR type=:type)
              AND (:categoryId IS NULL OR EXISTS (SELECT 1 FROM category_postings p
                   WHERE p.transaction_id=t.id AND p.category_id=:categoryId))
             AND (:q IS NULL OR note LIKE '%' || :q || '%')
           ORDER BY date DESC, id DESC"""
    )
    fun observeFiltered(
        month: String?, year: String?, type: String?, categoryId: Long?, q: String?
    ): Flow<List<Transaction>>


    @Insert
    suspend fun insert(t: Transaction): Long

    @Update
    suspend fun update(t: Transaction): Int

    @Delete
    suspend fun delete(t: Transaction)

    @Query("SELECT * FROM transactions WHERE id=:id LIMIT 1")
    suspend fun get(id: Long): Transaction?

    @Query(
        """SELECT EXISTS(SELECT 1 FROM transactions WHERE id != :id AND type = :type
           AND amount = :amount AND date = :date AND wallet_id IS :walletId)"""
    )
    suspend fun hasSimilarTransaction(id: Long, type: String, amount: Long, walletId: Long?, date: String): Boolean

    @Query("SELECT COUNT(*) FROM transactions WHERE photo=:path")
    suspend fun photoUsage(path: String): Int

    @Query(
        """SELECT
            COALESCE(SUM(CASE WHEN type='income' THEN amount ELSE 0 END),0) AS income,
            COALESCE(SUM(CASE WHEN type='expense' THEN amount ELSE 0 END),0) AS expense,
            COUNT(*) AS count
           FROM transactions
           WHERE flow_kind='operating'
             AND (:month IS NULL OR substr(date,6,2)=:month)
             AND (:year IS NULL OR substr(date,1,4)=:year)"""
    )
    fun totals(month: String?, year: String?): Flow<TrxTotals>

    @Query(
        """SELECT category_id, type,
            COALESCE(SUM(amount),0) AS total
            FROM category_postings
           WHERE substr(date,1,4)=:year AND (:month IS NULL OR substr(date,6,2)=:month)
           GROUP BY category_id, type"""
    )
    fun categoryBreakdown(year: String, month: String?): Flow<List<CategoryTotal>>

    @Query(
        """SELECT substr(date,1,7) AS month,
            COALESCE(SUM(CASE WHEN type='income' THEN amount ELSE 0 END),0) AS income,
            COALESCE(SUM(CASE WHEN type='expense' THEN amount ELSE 0 END),0) AS expense
           FROM transactions
           WHERE flow_kind='operating'
           GROUP BY month
           ORDER BY month ASC"""
    )
    fun observeMonthlyTotals(): Flow<List<MonthlyTotal>>

    @Query(
        """SELECT date, COALESCE(SUM(amount),0) AS expense
           FROM transactions
           WHERE type='expense' AND flow_kind='operating' AND substr(date,1,7)=:month
           GROUP BY date
           ORDER BY date ASC"""
    )
    fun observeDailyExpense(month: String): Flow<List<DailyTotal>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, id DESC")
    suspend fun getAll(): List<Transaction>

    @Query("DELETE FROM transactions WHERE debt_payment_id=:paymentId")
    suspend fun deleteByDebtPayment(paymentId: Long): Int
}

data class DailyTotal(
    val date: String,
    val expense: Long
)

data class MonthlyTotal(
    val month: String,
    val income: Long,
    val expense: Long
)

data class CategoryTotal(
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val type: String,
    val total: Long
)
