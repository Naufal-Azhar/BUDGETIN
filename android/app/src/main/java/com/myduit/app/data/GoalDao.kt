package com.myduit.app.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class GoalWithProgress(
    val id: Long,
    val title: String,
    @ColumnInfo(name = "target_amount") val targetAmount: Long,
    val period: String,
    val deadline: String,
    val status: String,
    val photo: String?,
    val barcode: String?,
    @ColumnInfo(name = "created_at") val createdAt: String,
    val deposited: Long,
)

@Dao
interface GoalDao {
    @Query(
        """SELECT g.*,
            (SELECT COALESCE(SUM(amount),0) FROM goal_deposits WHERE goal_id=g.id) AS deposited
           FROM goals g ORDER BY
             CASE status WHEN 'active' THEN 0 ELSE 1 END,
             deadline ASC"""
    )
    fun observeAll(): Flow<List<GoalWithProgress>>

    @Query("SELECT * FROM goals WHERE id=:id")
    suspend fun get(id: Long): Goal?

    @Insert
    suspend fun insert(g: Goal): Long

    @Update
    suspend fun update(g: Goal)

    @Delete
    suspend fun delete(g: Goal)

    @Query("UPDATE goals SET status='done' WHERE id=:id")
    suspend fun markDone(id: Long)

    @Query("SELECT * FROM goal_deposits WHERE goal_id=:id ORDER BY date DESC, id DESC")
    fun observeDeposits(id: Long): Flow<List<GoalDeposit>>

    @Insert
    suspend fun insertDeposit(d: GoalDeposit): Long

    @Query("SELECT * FROM goal_deposits WHERE id=:id")
    suspend fun getDeposit(id: Long): GoalDeposit?

    @Delete
    suspend fun deleteDeposit(d: GoalDeposit)

    @Query("SELECT COALESCE(SUM(amount),0) FROM goal_deposits WHERE goal_id=:id")
    suspend fun deposited(id: Long): Long
}
