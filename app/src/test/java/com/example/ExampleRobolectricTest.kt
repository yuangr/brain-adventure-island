package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ProgressManager
import com.example.data.QuestionRepository
import com.example.model.Grade
import com.example.model.Subject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.flow.first
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("智趣闯关岛", appName)
    }

    @Test
    fun `test QuestionRepository contains questions and progressive hints`() {
        val questions = QuestionRepository.getQuestions(1, Subject.CHINESE, 1)
        assertTrue(questions.isNotEmpty())
        val q1 = questions.first()
        assertTrue(q1.hint1Knowledge.isNotEmpty())
        assertTrue(q1.hint2Clue.isNotEmpty())
        assertTrue(q1.hint3DetailedSolution.isNotEmpty())
    }

    @Test
    fun `test ProgressManager saveStageResult and coins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        val initialCoins = manager.coins.value
        manager.addCoins(50)
        assertEquals(initialCoins + 50, manager.coins.value)
    }

    @Test
    fun `test getLearningStats calculates pass rate and subject stats`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        manager.saveStageResult(1, Subject.CHINESE, 1, 3, 100, 50)
        val stats = manager.getLearningStats(Grade.GRADE_1)
        assertTrue(stats.clearedStagesCount >= 1)
        assertTrue(stats.totalStarsEarned >= 3)
        assertTrue(stats.overallPassRatePercentage > 0f)
        val chineseStats = stats.subjectStats.find { it.subject == Subject.CHINESE }
        assertTrue(chineseStats != null && chineseStats.clearedStages >= 1)
    }

    @Test
    fun `test daily check-in claims reward and tracks streak`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        val initialCoins = manager.coins.value
        val initialCheckIn = manager.hasCheckedInToday()
        if (!initialCheckIn) {
            val result = manager.claimDailyCheckIn()
            assertTrue(result != null)
            assertTrue(manager.hasCheckedInToday())
            assertEquals(1, manager.checkInState.value.currentStreak)
            assertTrue(manager.coins.value >= initialCoins)
            // Second claim on same day should return null
            val secondResult = manager.claimDailyCheckIn()
            assertTrue(secondResult == null)
        }
    }

    @Test
    fun `test mistake notebook records item with options and resolves on re-practice`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        val mistake = com.example.model.MistakeItem(
            questionId = "TEST_Q1",
            questionText = "7 + 8 = ?",
            textbookSource = "人教版数学一年级",
            studentWrongAnswer = "14",
            correctAnswer = "15",
            explanation = "8 + 7 = 15",
            timestamp = System.currentTimeMillis(),
            isResolved = false,
            subject = Subject.MATH,
            options = listOf("13", "14", "15", "16"),
            correctOptionIndex = 2
        )
        manager.recordMistake(mistake)
        val recorded = manager.mistakes.value.find { it.questionId == "TEST_Q1" }
        assertTrue(recorded != null)
        assertEquals("15", recorded?.correctAnswer)
        assertEquals(4, recorded?.options?.size)
        assertEquals(false, recorded?.isResolved)

        // Resolve mistake through secondary practice
        manager.resolveMistake("TEST_Q1")
        val resolved = manager.mistakes.value.find { it.questionId == "TEST_Q1" }
        assertEquals(true, resolved?.isResolved)
    }

    @Test
    fun `test AudioSettings persistence and volume sliders update`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        val initialSettings = manager.audioSettings.value
        assertTrue(initialSettings.sfxEnabled)

        val newSettings = com.example.model.AudioSettings(
            sfxEnabled = false,
            sfxVolume = 0.45f,
            bgmEnabled = true,
            bgmVolume = 0.75f,
            vibrationEnabled = false
        )
        manager.updateAudioSettings(newSettings)
        val updated = manager.audioSettings.value
        assertEquals(false, updated.sfxEnabled)
        assertEquals(0.45f, updated.sfxVolume, 0.01f)
        assertEquals(true, updated.bgmEnabled)
        assertEquals(0.75f, updated.bgmVolume, 0.01f)
        assertEquals(false, updated.vibrationEnabled)

        // Verify SoundPlayer accepts and updates internal fields
        val soundPlayer = com.example.util.SoundPlayer(context)
        soundPlayer.updateSettings(updated)
        assertEquals(false, soundPlayer.sfxEnabled)
        assertEquals(0.45f, soundPlayer.sfxVolume, 0.01f)
        assertEquals(true, soundPlayer.bgmEnabled)
        assertEquals(0.75f, soundPlayer.bgmVolume, 0.01f)
        assertEquals(false, soundPlayer.vibrationEnabled)
        soundPlayer.release()
    }

    @Test
    fun `test consecutive correct answers unlocks streak 5 and streak 10 achievements`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        
        // Initially 0 streak
        assertEquals(0, manager.consecutiveCorrectStreak.value)

        // Answer 10 questions correctly in a row
        repeat(10) {
            manager.recordAnswerResult(isCorrect = true)
        }

        assertEquals(10, manager.consecutiveCorrectStreak.value)
        assertTrue(manager.maxStreak.value >= 10)

        val streak5 = manager.badges.value.find { it.id == "streak_5" }
        val streak10 = manager.badges.value.find { it.id == "streak_10" }
        assertTrue(streak5 != null && streak5.isUnlocked)
        assertTrue(streak10 != null && streak10.isUnlocked)
        assertEquals(com.example.model.BadgeTier.DIAMOND, streak10?.tier)
        assertTrue(!streak10?.unlockedDate.isNullOrEmpty())

        // Check newly unlocked badge is available for award celebration
        assertTrue(manager.newlyUnlockedBadge.value != null)
        manager.dismissNewlyUnlockedBadge()

        // Answer wrong once resets streak to 0, but maxStreak remains 10
        manager.recordAnswerResult(isCorrect = false)
        assertEquals(0, manager.consecutiveCorrectStreak.value)
        assertTrue(manager.maxStreak.value >= 10)
    }

    @Test
    fun `test completing all math stages unlocks math master electronic badge`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)
        manager.selectGrade(Grade.GRADE_1)

        // Complete all 5 math levels for Grade 1
        for (lvl in 1..5) {
            manager.saveStageResult(1, Subject.MATH, lvl, 3, 100, 50)
        }

        val mathBadge = manager.badges.value.find { it.id == "math_master" }
        assertTrue(mathBadge != null)
        assertTrue(mathBadge!!.isUnlocked)
        assertEquals(5, mathBadge.current)
        assertEquals(5, mathBadge.target)
        assertEquals(com.example.model.BadgeTier.GOLD, mathBadge.tier)
        assertEquals("数学小神童", mathBadge.title)
        assertTrue(!mathBadge.unlockedDate.isNullOrEmpty())
    }

    @Test
    fun `test QuestionRepository generates daily challenge with Chinese Math English mixed questions`() {
        val testDate = "2026-11-04"
        val questions = QuestionRepository.getDailyChallengeQuestions(1, testDate)

        assertEquals(6, questions.size)
        val chineseCount = questions.count { it.subject == Subject.CHINESE }
        val mathCount = questions.count { it.subject == Subject.MATH }
        val englishCount = questions.count { it.subject == Subject.ENGLISH }

        assertEquals(2, chineseCount)
        assertEquals(2, mathCount)
        assertEquals(2, englishCount)

        // Deterministic generation on same date and grade
        val questionsRepeat = QuestionRepository.getDailyChallengeQuestions(1, testDate)
        assertEquals(questions.map { it.id }, questionsRepeat.map { it.id })
    }

    @Test
    fun `test ProgressManager daily challenge completion awards rare item and updates state`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = ProgressManager(context)

        val taskBefore = manager.dailyChallengeTask.value
        assertEquals(6, taskBefore.questions.size)
        assertTrue(!taskBefore.isCompleted)

        val initialCoins = manager.coins.value
        val initialDiamonds = manager.diamonds.value

        // Complete the daily challenge
        val result = manager.completeDailyChallenge(score = 100, correctCount = 6)

        assertEquals(100, result.score)
        assertEquals(6, result.correctCount)
        assertEquals(6, result.totalCount)
        assertEquals(150, result.earnedCoins)
        assertEquals(8, result.earnedDiamonds)
        assertEquals(100, result.earnedExp)
        assertTrue(result.rareItem.isRare)
        assertTrue(result.streak >= 1)

        // Check updated task state
        val taskAfter = manager.dailyChallengeTask.value
        assertTrue(taskAfter.isCompleted)
        assertEquals(100, taskAfter.score)
        assertEquals(6, taskAfter.correctCount)

        // Check coins & diamonds (includes 150 coins + 8 diamonds from challenge, plus 100 coins + 2 diamonds from '全科新星' badge reward)
        assertEquals(initialCoins + 150 + 100, manager.coins.value)
        assertEquals(initialDiamonds + 8 + 2, manager.diamonds.value)

        // Check rare item is marked owned in shop items
        val shopItems = manager.shopItems.value
        val ownedRareItem = shopItems.find { it.id == result.rareItem.id }
        assertTrue(ownedRareItem != null)
        assertTrue(ownedRareItem!!.isOwned)
        assertTrue(ownedRareItem.isRare)

        // Check daily challenge achievement unlocked
        val challengeBadge = manager.badges.value.find { it.id == "daily_challenge_1" }
        assertTrue(challengeBadge != null)
        assertTrue(challengeBadge!!.isUnlocked)
        assertEquals("全科新星", challengeBadge.title)
    }

    @Test
    fun `test Room Question entity and DAO query operations`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        // Create an in-memory Room database for fast local JVM testing
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.db.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val dao = db.questionDao()
        val repository = com.example.data.db.QuestionDbRepository(dao)

        val q1 = com.example.data.db.Question(
            id = "ROOM_Q1",
            content = "汉字“木”加一笔可以变成什么字？",
            correctAnswer = "本",
            distractors = listOf("日", "月", "口"),
            difficulty = com.example.data.db.DifficultyLevel.EASY,
            subject = Subject.CHINESE,
            grade = 1,
            levelNumber = 1,
            title = "汉字加一笔",
            textbookSource = "部编版语文一年级",
            explanation = "木字加一横在底部是“本”，加一撇是“禾”，加一横在顶部是“未”或“末”。"
        )

        val q2 = com.example.data.db.Question(
            id = "ROOM_Q2",
            content = "计算算式：9 × 8 = ？",
            correctAnswer = "72",
            distractors = listOf("64", "81", "76"),
            difficulty = com.example.data.db.DifficultyLevel.MEDIUM,
            subject = Subject.MATH,
            grade = 2,
            levelNumber = 1,
            title = "乘法口诀",
            textbookSource = "人教版数学二年级",
            explanation = "九八七十二。"
        )

        val q3 = com.example.data.db.Question(
            id = "ROOM_Q3",
            content = "英文单词“apple”的汉语翻译是？",
            correctAnswer = "苹果",
            distractors = listOf("香蕉", "橙子", "葡萄"),
            difficulty = com.example.data.db.DifficultyLevel.EASY,
            subject = Subject.ENGLISH,
            grade = 1,
            levelNumber = 1,
            title = "水果单词",
            textbookSource = "人教PEP版英语",
            explanation = "apple意为苹果。"
        )

        // Test insert and count
        dao.insertQuestions(listOf(q1, q2, q3))
        assertEquals(3, dao.getQuestionCount())
        assertEquals(3, repository.getCount())

        // Test query by id
        val fetchedQ1 = dao.getQuestionById("ROOM_Q1")
        assertTrue(fetchedQ1 != null)
        assertEquals("汉字“木”加一笔可以变成什么字？", fetchedQ1?.content)
        assertEquals("本", fetchedQ1?.correctAnswer)
        assertEquals(listOf("日", "月", "口"), fetchedQ1?.distractors)
        assertEquals(com.example.data.db.DifficultyLevel.EASY, fetchedQ1?.difficulty)
        assertEquals(Subject.CHINESE, fetchedQ1?.subject)
        assertEquals(4, fetchedQ1?.allOptions?.size)

        // Test query by Subject
        val chineseList = dao.getQuestionsBySubject(Subject.CHINESE).first()
        assertEquals(1, chineseList.size)
        assertEquals("ROOM_Q1", chineseList[0].id)

        val mathList = dao.getQuestionsBySubject(Subject.MATH).first()
        assertEquals(1, mathList.size)
        assertEquals("ROOM_Q2", mathList[0].id)

        // Test query by Difficulty
        val easyList = dao.getQuestionsByDifficulty(com.example.data.db.DifficultyLevel.EASY).first()
        assertEquals(2, easyList.size)

        val mediumList = dao.getQuestionsByDifficulty(com.example.data.db.DifficultyLevel.MEDIUM).first()
        assertEquals(1, mediumList.size)
        assertEquals("ROOM_Q2", mediumList[0].id)

        // Test query by Subject and Difficulty
        val mathMedium = dao.getQuestionsBySubjectAndDifficulty(
            Subject.MATH, com.example.data.db.DifficultyLevel.MEDIUM
        ).first()
        assertEquals(1, mathMedium.size)
        assertEquals("ROOM_Q2", mathMedium[0].id)

        // Test delete
        dao.deleteQuestionById("ROOM_Q3")
        assertEquals(2, dao.getQuestionCount())

        db.close()
    }

    @Test
    fun `test question single and multiple choice evaluation`() {
        val singleChoice = com.example.model.Question(
            id = "test_single",
            questionText = "1 + 1 = ?",
            options = listOf("1", "2", "3", "4"),
            correctOptionIndex = 1,
            isMultipleChoice = false
        )
        assertTrue(singleChoice.isAnswerCorrect(setOf(1)))
        org.junit.Assert.assertFalse(singleChoice.isAnswerCorrect(setOf(0)))
        org.junit.Assert.assertFalse(singleChoice.isAnswerCorrect(setOf(1, 2)))

        val multiChoice = com.example.model.Question(
            id = "test_multi",
            questionText = "以下哪些是三原色？",
            options = listOf("红", "绿", "蓝", "黑"),
            correctOptionIndices = listOf(0, 1, 2),
            isMultipleChoice = true
        )
        assertTrue(multiChoice.isAnswerCorrect(setOf(0, 1, 2)))
        org.junit.Assert.assertFalse(multiChoice.isAnswerCorrect(setOf(0, 1))) // incomplete
        org.junit.Assert.assertFalse(multiChoice.isAnswerCorrect(setOf(0, 1, 2, 3))) // extra wrong option
    }
}

