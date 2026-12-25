package com.example.data.db

import com.example.model.Subject
import kotlinx.coroutines.flow.Flow

/**
 * 题库持久化存储仓库（遵循 Repository 架构模式）
 * 隔离 UI/ViewModel 与 DAO 底层数据库实现
 */
class QuestionDbRepository(private val questionDao: QuestionDao) {

    /**
     * 获取全部题目数据流
     */
    val allQuestions: Flow<List<Question>> = questionDao.getAllQuestions()

    /**
     * 根据主键查询单题
     */
    suspend fun getQuestionById(id: String): Question? = questionDao.getQuestionById(id)

    /**
     * 按科目筛选
     */
    fun getQuestionsBySubject(subject: Subject): Flow<List<Question>> =
        questionDao.getQuestionsBySubject(subject)

    /**
     * 按难度筛选
     */
    fun getQuestionsByDifficulty(difficulty: DifficultyLevel): Flow<List<Question>> =
        questionDao.getQuestionsByDifficulty(difficulty)

    /**
     * 按科目与难度组合筛选
     */
    fun getQuestionsBySubjectAndDifficulty(subject: Subject, difficulty: DifficultyLevel): Flow<List<Question>> =
        questionDao.getQuestionsBySubjectAndDifficulty(subject, difficulty)

    /**
     * 按年级与科目筛选
     */
    fun getQuestionsByGradeAndSubject(grade: Int, subject: Subject): Flow<List<Question>> =
        questionDao.getQuestionsByGradeAndSubject(grade, subject)

    /**
     * 按关卡精准查询
     */
    fun getQuestionsForLevel(grade: Int, subject: Subject, levelNumber: Int): Flow<List<Question>> =
        questionDao.getQuestionsForLevel(grade, subject, levelNumber)

    /**
     * 随机抽取指定题数
     */
    fun getRandomQuestions(limit: Int): Flow<List<Question>> =
        questionDao.getRandomQuestions(limit)

    /**
     * 插入单题
     */
    suspend fun insert(question: Question) = questionDao.insertQuestion(question)

    /**
     * 批量插入
     */
    suspend fun insertAll(questions: List<Question>) = questionDao.insertQuestions(questions)

    suspend fun insertAllIfAbsent(questions: List<Question>) = questionDao.insertQuestionsIfAbsent(questions)

    suspend fun getExpandedCount(): Int = questionDao.getExpandedQuestionCount()

    suspend fun getLevelCount(grade: Int, subject: Subject, levelNumber: Int): Int =
        questionDao.getLevelQuestionCount(grade, subject, levelNumber)

    suspend fun getSampleContents(grade: Int, subject: Subject): List<String> =
        questionDao.getSampleContents(grade, subject)

    /**
     * 更新题目
     */
    suspend fun update(question: Question) = questionDao.updateQuestion(question)

    /**
     * 删除单题
     */
    suspend fun delete(question: Question) = questionDao.deleteQuestion(question)

    /**
     * 根据 ID 删除
     */
    suspend fun deleteById(id: String) = questionDao.deleteQuestionById(id)

    /**
     * 清空题目表
     */
    suspend fun clearAll() = questionDao.clearAllQuestions()

    /**
     * 获取题目总数
     */
    suspend fun getCount(): Int = questionDao.getQuestionCount()
}
