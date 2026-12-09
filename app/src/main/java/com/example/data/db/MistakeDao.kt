package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MistakeDao {

    @Query("SELECT * FROM mistakes ORDER BY timestamp DESC")
    fun getAllMistakes(): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes WHERE profileId = :profileId ORDER BY timestamp DESC")
    fun getMistakesByProfile(profileId: String): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes WHERE isResolved = 0 OR (reviewStage BETWEEN 1 AND 3 AND nextReviewAt <= :nowMs) ORDER BY nextReviewAt ASC")
    fun getDueMistakes(nowMs: Long): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes WHERE profileId = :profileId AND (isResolved = 0 OR (reviewStage BETWEEN 1 AND 3 AND nextReviewAt <= :nowMs)) ORDER BY nextReviewAt ASC")
    fun getDueMistakesByProfile(profileId: String, nowMs: Long): Flow<List<MistakeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMistake(mistake: MistakeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(mistakes: List<MistakeEntity>)

    @Query("DELETE FROM mistakes WHERE questionId = :questionId")
    suspend fun deleteMistakeById(questionId: String)

    @Query("DELETE FROM mistakes WHERE profileId = :profileId AND questionId = :questionId")
    suspend fun deleteMistakeByProfile(profileId: String, questionId: String)

    @Query("SELECT COUNT(*) FROM mistakes")
    suspend fun getMistakeCount(): Int

    @Query("SELECT COUNT(*) FROM mistakes WHERE profileId = :profileId")
    suspend fun getMistakeCountByProfile(profileId: String): Int
}
