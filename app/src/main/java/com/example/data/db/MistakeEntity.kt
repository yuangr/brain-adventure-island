package com.example.data.db

import androidx.room.Entity
import com.example.model.MistakeItem
import com.example.model.Subject

@Entity(tableName = "mistakes", primaryKeys = ["profileId", "questionId"])
data class MistakeEntity(
    val profileId: String = "default",
    val questionId: String,
    val questionText: String,
    val textbookSource: String,
    val studentWrongAnswer: String,
    val correctAnswer: String,
    val explanation: String,
    val timestamp: Long,
    val isResolved: Boolean = false,
    val subject: Subject = Subject.CHINESE,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val isMultipleChoice: Boolean = false,
    val correctOptionIndices: List<Int> = listOf(0),
    val wrongCount: Int = 1,
    val reviewStage: Int = 0,
    val nextReviewAt: Long = timestamp
)

fun MistakeItem.toEntity(profileId: String = "default"): MistakeEntity = MistakeEntity(
    profileId = profileId,
    questionId = questionId,
    questionText = questionText,
    textbookSource = textbookSource,
    studentWrongAnswer = studentWrongAnswer,
    correctAnswer = correctAnswer,
    explanation = explanation,
    timestamp = timestamp,
    isResolved = isResolved,
    subject = subject,
    options = options,
    correctOptionIndex = correctOptionIndex,
    isMultipleChoice = isMultipleChoice,
    correctOptionIndices = correctOptionIndices,
    wrongCount = wrongCount,
    reviewStage = reviewStage,
    nextReviewAt = nextReviewAt
)

fun MistakeEntity.toDomainModel(): MistakeItem = MistakeItem(
    questionId = questionId,
    questionText = questionText,
    textbookSource = textbookSource,
    studentWrongAnswer = studentWrongAnswer,
    correctAnswer = correctAnswer,
    explanation = explanation,
    timestamp = timestamp,
    isResolved = isResolved,
    subject = subject,
    options = options,
    correctOptionIndex = correctOptionIndex,
    isMultipleChoice = isMultipleChoice,
    correctOptionIndices = correctOptionIndices,
    wrongCount = wrongCount,
    reviewStage = reviewStage,
    nextReviewAt = nextReviewAt
)
