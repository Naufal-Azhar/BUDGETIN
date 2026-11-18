package com.myduit.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_templates ORDER BY active DESC, next_due ASC")
    fun observeAll(): Flow<List<RecurringTemplate>>

    @Query("SELECT * FROM recurring_templates WHERE active=1 AND next_due<=:today ORDER BY next_due ASC")
    suspend fun due(today: String): List<RecurringTemplate>

    @Insert
    suspend fun insert(template: RecurringTemplate): Long

    @Update
    suspend fun update(template: RecurringTemplate)

    @Delete
    suspend fun delete(template: RecurringTemplate)

    @Query("UPDATE recurring_templates SET active=:active WHERE id=:id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("UPDATE recurring_templates SET next_due=:nextDue, active=:active WHERE id=:id")
    suspend fun updateNextDue(id: Long, nextDue: String, active: Boolean)

    @Query("SELECT COUNT(*) FROM recurring_templates")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM recurring_templates WHERE category_id=:categoryId")
    suspend fun categoryCount(categoryId: Long): Int
}
