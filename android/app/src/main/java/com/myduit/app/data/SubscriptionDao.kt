package com.myduit.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY active DESC, next_due ASC")
    fun observeAll(): Flow<List<Subscription>>

    @Query("SELECT * FROM subscriptions WHERE id=:id")
    suspend fun get(id: Long): Subscription?

    @Insert
    suspend fun insert(subscription: Subscription): Long

    @Update
    suspend fun update(subscription: Subscription)

    @Delete
    suspend fun delete(subscription: Subscription)

    @Query("UPDATE subscriptions SET active=:active WHERE id=:id")
    suspend fun setActive(id: Long, active: Boolean)

    @Query("UPDATE subscriptions SET next_due=:nextDue, active=:active WHERE id=:id")
    suspend fun updateNextDue(id: Long, nextDue: String, active: Boolean)

    @Query("SELECT COUNT(*) FROM subscriptions")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM subscriptions WHERE category_id=:categoryId")
    suspend fun categoryCount(categoryId: Long): Int
}
