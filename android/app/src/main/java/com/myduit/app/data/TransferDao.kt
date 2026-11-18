package com.myduit.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferDao {
    @Query("SELECT * FROM transfers ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<Transfer>>

    @Query("SELECT * FROM transfers WHERE substr(date,1,7)=:month ORDER BY date DESC, id DESC")
    fun observeForMonth(month: String): Flow<List<Transfer>>

    @Insert
    suspend fun insert(transfer: Transfer): Long

    @Delete
    suspend fun delete(transfer: Transfer)

    @Query("SELECT COUNT(*) FROM transfers")
    suspend fun count(): Int
}
