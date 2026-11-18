package com.myduit.app.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class WalletWithBalance(
    val id: Long,
    val name: String,
    val type: String,
    @ColumnInfo(name = "initial_balance") val initialBalance: Long,
    @ColumnInfo(name = "color_index") val colorIndex: Int,
    val archived: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: String,
    val balance: Long
)

@Dao
interface WalletDao {
    @Query(
        """SELECT w.id, w.name, w.type, w.initial_balance, w.color_index, w.archived, w.created_at,
            w.initial_balance
            + COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.wallet_id=w.id AND t.type='income'),0)
            - COALESCE((SELECT SUM(t.amount) FROM transactions t WHERE t.wallet_id=w.id AND t.type='expense'),0)
            + COALESCE((SELECT SUM(tr.amount) FROM transfers tr WHERE tr.to_wallet_id=w.id),0)
            - COALESCE((SELECT SUM(tr.amount) FROM transfers tr WHERE tr.from_wallet_id=w.id),0)
            AS balance
           FROM wallets w
           ORDER BY w.archived ASC, w.name ASC"""
    )
    fun observeAll(): Flow<List<WalletWithBalance>>

    @Query("SELECT * FROM wallets ORDER BY archived ASC, name ASC")
    fun observeOptions(): Flow<List<Wallet>>

    @Query("SELECT * FROM wallets WHERE id=:id LIMIT 1")
    suspend fun get(id: Long): Wallet?

    @Insert
    suspend fun insert(wallet: Wallet): Long

    @Update
    suspend fun update(wallet: Wallet)

    @Delete
    suspend fun delete(wallet: Wallet)

    @Query("UPDATE wallets SET archived=:archived WHERE id=:id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("SELECT COUNT(*) FROM transactions WHERE wallet_id=:id")
    suspend fun transactionCount(id: Long): Int

    @Query("SELECT COUNT(*) FROM transfers WHERE from_wallet_id=:id OR to_wallet_id=:id")
    suspend fun transferCount(id: Long): Int

    @Query("SELECT COUNT(*) FROM recurring_templates WHERE wallet_id=:id")
    suspend fun recurringCount(id: Long): Int

    @Query("SELECT COUNT(*) FROM subscriptions WHERE wallet_id=:id")
    suspend fun subscriptionCount(id: Long): Int

    @Query("SELECT COUNT(*) FROM wallets")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM wallets WHERE archived=0")
    suspend fun activeCount(): Int

    @Query("SELECT * FROM wallets ORDER BY name")
    suspend fun getAll(): List<Wallet>
}
