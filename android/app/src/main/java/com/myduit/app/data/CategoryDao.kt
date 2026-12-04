package com.myduit.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories WHERE id=:id")
    suspend fun get(id: Long): Category?

    @Query("SELECT * FROM categories ORDER BY type, name")
    fun observeAll(): Flow<List<Category>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(c: Category): Long

    @Delete
    suspend fun delete(c: Category)

    @Query("SELECT COUNT(*) FROM transactions WHERE category_id=:id")
    suspend fun usageCount(id: Long): Int

    @Query("SELECT COUNT(*) FROM categories WHERE name=:name AND type=:type")
    suspend fun dupCount(name: String, type: String): Int

    @Query("SELECT * FROM categories ORDER BY type, name")
    suspend fun getAll(): List<Category>
}
