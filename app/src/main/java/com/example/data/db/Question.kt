package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Subject

/**
 * 题目难度级别
 */
enum class DifficultyLevel(val displayName: String, val levelNumber: Int) {
    EASY("简单", 1),
    MEDIUM("中等", 2),
    HARD("困难", 3)
}

/**
 * Room 数据库 Question 题目实体类
 * 包含：题目内容(content)、正确答案(correctAnswer)、干扰选项(distractors)、难度级别(difficulty)以及科目类型(subject)
 */
@Entity(tableName = "questions")
data class Question(
    @PrimaryKey
    val id: String,
    val content: String, // 题目内容
    val correctAnswer: String, // 正确答案
    val distractors: List<String>, // 干扰选项
    val difficulty: DifficultyLevel = DifficultyLevel.EASY, // 难度级别
    val subject: Subject = Subject.CHINESE, // 科目类型
    val grade: Int = 1,
    val levelNumber: Int = 1,
    val title: String = "",
    val textbookSource: String = "",
    val hintKnowledge: String = "",
    val hintClue: String = "",
    val detailedSolution: String = "",
    val explanation: String = "",
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val isMultipleChoice: Boolean = false,
    val correctOptionIndices: List<Int> = emptyList(),
    val eliminatedOptionIndices: List<Int> = emptyList()
) {
    /**
     * 获取全部待选选项（包含正确答案与所有干扰选项）
     */
    val allOptions: List<String>
        get() = if (options.isNotEmpty()) options else (listOf(correctAnswer) + distractors)
}

/**
 * 别名定义，兼容使用 QuestionEntity 的调用习惯
 */
typealias QuestionEntity = Question

/**
 * 领域模型转换为数据库实体对象
 */
fun com.example.model.Question.toEntity(): Question {
    val correct = if (isMultipleChoice) {
        correctOptionIndices.joinToString("、") { options.getOrElse(it) { "" } }
    } else {
        options.getOrElse(correctOptionIndex) { "" }
    }
    val dists = if (isMultipleChoice) {
        options.filterIndexed { index, _ -> !correctOptionIndices.contains(index) }
    } else {
        options.filterIndexed { index, _ -> index != correctOptionIndex }
    }
    val diff = when {
        grade <= 2 -> DifficultyLevel.EASY
        grade <= 4 -> DifficultyLevel.MEDIUM
        else -> DifficultyLevel.HARD
    }
    return Question(
        id = id,
        content = questionText,
        correctAnswer = correct,
        distractors = dists,
        difficulty = diff,
        subject = subject,
        grade = grade,
        levelNumber = levelNumber,
        title = title,
        textbookSource = textbookSource,
        hintKnowledge = hint1Knowledge,
        hintClue = hint2Clue,
        detailedSolution = hint3DetailedSolution,
        options = options,
        correctOptionIndex = correctOptionIndex,
        isMultipleChoice = isMultipleChoice,
        correctOptionIndices = correctOptionIndices,
        eliminatedOptionIndices = eliminatedOptionIndices
    )
}

/**
 * 数据库实体转换为领域模型
 */
fun Question.toDomainModel(): com.example.model.Question {
    val resolvedOptions = if (options.isNotEmpty()) options else (listOf(correctAnswer) + distractors)
    val resolvedCorrectIdx = if (options.isNotEmpty()) {
        correctOptionIndex.coerceIn(0, (resolvedOptions.size - 1).coerceAtLeast(0))
    } else {
        resolvedOptions.indexOf(correctAnswer).coerceAtLeast(0)
    }
    val resolvedCorrectIndices = if (isMultipleChoice && correctOptionIndices.isNotEmpty()) {
        correctOptionIndices
    } else {
        listOf(resolvedCorrectIdx)
    }
    return com.example.model.Question(
        id = id,
        grade = grade,
        subject = subject,
        levelNumber = levelNumber,
        title = title.ifEmpty { "趣味闯关题" },
        textbookSource = textbookSource,
        questionText = content,
        options = resolvedOptions,
        correctOptionIndex = resolvedCorrectIdx,
        isMultipleChoice = isMultipleChoice,
        correctOptionIndices = resolvedCorrectIndices,
        hint1Knowledge = hintKnowledge,
        hint2Clue = hintClue,
        eliminatedOptionIndices = eliminatedOptionIndices,
        hint3DetailedSolution = detailedSolution.ifEmpty { explanation }
    )
}
