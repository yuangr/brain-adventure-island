package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DailyCacheDao {

    @Query("SELECT * FROM daily_question_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): DailyCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyCacheEntity)

    @Query("DELETE FROM daily_question_cache WHERE createdAt < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long)
}
