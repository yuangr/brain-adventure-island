package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.model.Subject
import kotlinx.coroutines.flow.Flow

/**
 * QuestionDao 数据访问接口
 * 提供对 Room 数据库中题目的全面查询、插入、修改与删除操作
 */
@Dao
interface QuestionDao {

    /**
     * 查询所有题目（响应式 Flow）
     */
    @Query("SELECT * FROM questions ORDER BY grade ASC, levelNumber ASC, id ASC")
    fun getAllQuestions(): Flow<List<Question>>

    /**
     * 根据主键 ID 查询单道题目
     */
    @Query("SELECT * FROM questions WHERE id = :id")
    suspend fun getQuestionById(id: String): Question?

    /**
     * 根据科目类型（语文、数学、英语）筛选题目
     */
    @Query("SELECT * FROM questions WHERE subject = :subject ORDER BY grade ASC, levelNumber ASC")
    fun getQuestionsBySubject(subject: Subject): Flow<List<Question>>

    /**
     * 根据难度级别（简单、中等、困难）筛选题目
     */
    @Query("SELECT * FROM questions WHERE difficulty = :difficulty ORDER BY grade ASC")
    fun getQuestionsByDifficulty(difficulty: DifficultyLevel): Flow<List<Question>>

    /**
     * 根据科目和难度组合查询
     */
    @Query("SELECT * FROM questions WHERE subject = :subject AND difficulty = :difficulty ORDER BY grade ASC")
    fun getQuestionsBySubjectAndDifficulty(subject: Subject, difficulty: DifficultyLevel): Flow<List<Question>>

    /**
     * 根据年级和科目查询题目
     */
    @Query("SELECT * FROM questions WHERE grade = :grade AND subject = :subject ORDER BY levelNumber ASC")
    fun getQuestionsByGradeAndSubject(grade: Int, subject: Subject): Flow<List<Question>>

    /**
     * 根据年级、科目和关卡号查询具体关卡的题目
     */
    @Query("SELECT * FROM questions WHERE grade = :grade AND subject = :subject AND levelNumber = :levelNumber")
    fun getQuestionsForLevel(grade: Int, subject: Subject, levelNumber: Int): Flow<List<Question>>

    /**
     * 随机抽取指定数量的跨学科题目（用于每日挑战或综合模拟）
     */
    @Query("SELECT * FROM questions ORDER BY RANDOM() LIMIT :limit")
    fun getRandomQuestions(limit: Int): Flow<List<Question>>

    /**
     * 统计当前数据库题目总数
     */
    @Query("SELECT COUNT(*) FROM questions")
    suspend fun getQuestionCount(): Int

    /**
     * 插入单道题目
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestion(question: Question)

    /**
     * 批量插入题目
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<Question>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertQuestionsIfAbsent(questions: List<Question>)

    @Query("SELECT COUNT(*) FROM questions WHERE id LIKE 'AI_EXP_%' OR id LIKE 'LOCAL_EXP_%' OR id LIKE 'CUSTOM_IMP_%'")
    suspend fun getExpandedQuestionCount(): Int

    @Query("SELECT COUNT(*) FROM questions WHERE grade = :grade AND subject = :subject AND levelNumber = :levelNumber")
    suspend fun getLevelQuestionCount(grade: Int, subject: Subject, levelNumber: Int): Int

    @Query("SELECT content FROM questions WHERE grade = :grade AND subject = :subject LIMIT 40")
    suspend fun getSampleContents(grade: Int, subject: Subject): List<String>

    /**
     * 更新题目信息
     */
    @Update
    suspend fun updateQuestion(question: Question)

    /**
     * 删除单道题目
     */
    @Delete
    suspend fun deleteQuestion(question: Question)

    /**
     * 根据 ID 删除题目
     */
    @Query("DELETE FROM questions WHERE id = :id")
    suspend fun deleteQuestionById(id: String)

    /**
     * 清空题目表
     */
    @Query("DELETE FROM questions")
    suspend fun clearAllQuestions()
}
