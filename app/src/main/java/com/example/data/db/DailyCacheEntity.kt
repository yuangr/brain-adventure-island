package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_question_cache")
data class DailyCacheEntity(
    @PrimaryKey
    val cacheKey: String,
    val questionsJson: String,
    val sourceLabel: String,
    val createdAt: Long
)
