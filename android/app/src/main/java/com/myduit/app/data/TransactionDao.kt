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
        """SELECT * FROM transactions
           WHERE (:month IS NULL OR substr(date,6,2)=:month)
             AND (:year IS NULL OR substr(date,1,4)=:year)
             AND (:type IS NULL OR type=:type)
             AND (:categoryId IS NULL OR category_id=:categoryId)
             AND (:q IS NULL OR note LIKE '%' || :q || '%')
           ORDER BY date DESC, id DESC"""
    )
    fun observeFiltered(
        month: String?, year: String?, type: String?, categoryId: Long?, q: String?
    ): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id=:id")
    suspend fun get(id: Long): Transaction?

    @Insert
    suspend fun insert(t: Transaction): Long

    @Update
    suspend fun update(t: Transaction)

    @Delete
    suspend fun delete(t: Transaction)

    @Query(
        """SELECT
            COALESCE(SUM(CASE WHEN type='income' THEN amount ELSE 0 END),0) AS income,
            COALESCE(SUM(CASE WHEN type='expense' THEN amount ELSE 0 END),0) AS expense,
            COUNT(*) AS count
           FROM transactions
           WHERE (:month IS NULL OR substr(date,6,2)=:month)
             AND (:year IS NULL OR substr(date,1,4)=:year)"""
    )
    fun totals(month: String?, year: String?): Flow<TrxTotals>

    @Query(
        """SELECT category_id, type,
            COALESCE(SUM(amount),0) AS total
           FROM transactions
           WHERE substr(date,1,4)=:year AND (:month IS NULL OR substr(date,6,2)=:month)
           GROUP BY category_id, type"""
    )
    fun categoryBreakdown(year: String, month: String?): Flow<List<CategoryTotal>>
}

data class CategoryTotal(
    @ColumnInfo(name = "category_id") val categoryId: Long,
    val type: String,
    val total: Long
)
