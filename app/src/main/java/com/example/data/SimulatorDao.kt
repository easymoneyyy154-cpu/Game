package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface SimulatorDao {
    // Inventory queries
    @Query("SELECT * FROM inventory ORDER BY timestamp DESC")
    fun getAllInventory(): Flow<List<InventoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: InventoryItem): Long

    @Delete
    suspend fun deleteItem(item: InventoryItem)

    @Query("DELETE FROM inventory WHERE id = :id")
    suspend fun deleteItemById(id: Int)

    @Query("DELETE FROM inventory WHERE id IN (:ids)")
    suspend fun deleteItemsByIds(ids: List<Int>)

    @Query("DELETE FROM inventory")
    suspend fun clearInventory()

    // Economic and stats queries
    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    fun getUserStatsFlow(): Flow<UserStats?>

    @Query("SELECT * FROM user_stats WHERE id = 1 LIMIT 1")
    suspend fun getUserStatsDirect(): UserStats?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateStats(stats: UserStats)

    @Update
    suspend fun updateStats(stats: UserStats)
}
