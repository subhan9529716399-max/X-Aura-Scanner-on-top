package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MathHistoryDao {
    @Query("SELECT * FROM math_history ORDER BY timestampMillis DESC LIMIT 30")
    fun getRecentHistory(): Flow<List<MathHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MathHistoryEntity): Long

    @Query("DELETE FROM math_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM math_history")
    suspend fun clearAll()
}
