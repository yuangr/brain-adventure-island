package com.example.model

data class SubjectStats(
    val subject: Subject,
    val totalStages: Int,
    val clearedStages: Int,
    val totalStars: Int,
    val maxStars: Int,
    val passRatePercentage: Float
)

data class OverallLearningStats(
    val grade: Grade,
    val totalStagesCount: Int,
    val clearedStagesCount: Int,
    val totalStarsEarned: Int,
    val maxPossibleStars: Int,
    val threeStarStagesCount: Int,
    val twoStarStagesCount: Int,
    val oneStarStagesCount: Int,
    val overallPassRatePercentage: Float,
    val subjectStats: List<SubjectStats>,
    val totalMistakesRecorded: Int,
    val mistakesResolved: Int,
    val mistakeMasteryRatePercentage: Float,
    val hintUseCount: Int,
    val scholarTitle: String,
    val mascotEncouragement: String
)
