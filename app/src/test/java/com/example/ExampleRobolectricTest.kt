package com.example

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiTutorService
import com.example.data.DynamicQuestionEngine
import com.example.data.ProgressManager
import com.example.data.QuestionRepository
import com.example.data.UpdateCheckerService
import com.example.data.WebDavConfig
import com.example.data.WebDavSyncService
import com.example.data.db.DailyCacheEntity
import com.example.data.db.toDomainModel
import com.example.data.db.toEntity
import com.example.model.AiConfig
import com.example.model.AiProtocol
import com.example.model.AiProviderPreset
import com.example.model.AiVisionCapability
import com.example.model.AiVisionMode
import com.example.model.AudioSettings
import com.example.model.BgmTrack
import com.example.model.Grade
import com.example.model.MascotSpecies
import com.example.model.MistakeItem
import com.example.model.PowerUpType
import com.example.model.Subject
import com.example.ui.components.ApiKeyGuidePanel
import com.example.ui.components.BeginnerComboPreset
import com.example.ui.components.BitmapCropMath
import com.example.ui.components.NormalizedCropRect
import com.example.ui.components.ParentGateGenerator
import com.example.ui.components.ProviderApiGuideRegistry
import com.example.ui.screens.MatchingDataBank
import com.example.ui.screens.MatchingMode
import com.example.ui.screens.MathBlitzGenerator
import com.example.ui.screens.PoetryBlankBank
import com.example.ui.screens.WordScrambleBank
import com.example.ui.screens.evaluateSpeechSimilarity
import com.example.util.CryptoHelper
import com.example.util.SoundPlayer
import com.example.viewmodel.MainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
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

    @Test
    fun `test zero star stage result does not unlock next level or increment stage_clear`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("quest_learning_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val manager = ProgressManager(context)
        val initialCoins = manager.coins.value
        val beforeClearCount = prefs.getInt("badge_stage_clear", 0)

        manager.saveStageResult(grade = 1, subject = Subject.CHINESE, levelNumber = 1, starsEarned = 0, coinsEarned = 0, expEarned = 10)

        assertEquals(0, manager.getStageStars(1, Subject.CHINESE, 1))
        org.junit.Assert.assertFalse(manager.isStageUnlocked(1, Subject.CHINESE, 2))
        assertEquals(initialCoins, manager.coins.value)
        assertEquals(beforeClearCount, prefs.getInt("badge_stage_clear", 0))
    }

    @Test
    fun `test daily challenge second completion on same day gives zero rewards and preserves streak`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("quest_learning_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val manager = ProgressManager(context)
        val firstResult = manager.completeDailyChallenge(score = 83, correctCount = 5)
        assertEquals(150, firstResult.earnedCoins)
        assertEquals(8, firstResult.earnedDiamonds)
        assertEquals(1, firstResult.streak)

        val coinsAfterFirst = manager.coins.value
        val diamondsAfterFirst = manager.diamonds.value

        // Replay / review on the same day should NOT re-award or reset streak
        val replayResult = manager.completeDailyChallenge(score = 100, correctCount = 6)
        assertEquals(0, replayResult.earnedCoins)
        assertEquals(0, replayResult.earnedDiamonds)
        assertEquals(0, replayResult.earnedExp)
        assertEquals(1, replayResult.streak)
        org.junit.Assert.assertFalse(replayResult.isNewRareItemUnlocked)
        assertEquals(coinsAfterFirst, manager.coins.value)
        assertEquals(diamondsAfterFirst, manager.diamonds.value)
        assertEquals(100, manager.dailyChallengeTask.value.score)
    }

    @Test
    fun `test daily check-in currentCycleDay advances for next unclaimed day and resets on broken streak`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("quest_learning_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val cal = java.util.Calendar.getInstance()
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterday = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(cal.time)

        // Yesterday claimed day 1 -> today unclaimed should show cycleDay = 2
        prefs.edit()
            .putString("last_checkin_date", yesterday)
            .putInt("checkin_streak", 1)
            .putInt("total_checkin_days", 1)
            .apply()
        val managerNextDay = ProgressManager(context)
        assertEquals(2, managerNextDay.checkInState.value.currentCycleDay)
        org.junit.Assert.assertFalse(managerNextDay.checkInState.value.hasCheckedInToday)

        // Yesterday claimed day 7 -> today unclaimed should wrap to cycleDay = 1
        prefs.edit()
            .putString("last_checkin_date", yesterday)
            .putInt("checkin_streak", 7)
            .apply()
        val managerWrap = ProgressManager(context)
        assertEquals(1, managerWrap.checkInState.value.currentCycleDay)

        // Broken streak (2 days ago) -> resets to streak 0, cycleDay 1
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val twoDaysAgo = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(cal.time)
        prefs.edit()
            .putString("last_checkin_date", twoDaysAgo)
            .putInt("checkin_streak", 5)
            .apply()
        val managerBroken = ProgressManager(context)
        assertEquals(0, managerBroken.checkInState.value.currentStreak)
        assertEquals(1, managerBroken.checkInState.value.currentCycleDay)
    }

    @Test
    fun `test multiple choice mistake persistence round-trip`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("quest_learning_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()

        val manager = ProgressManager(context)
        val mistake = com.example.model.MistakeItem(
            questionId = "MULTI_MISTAKE_1",
            questionText = "【多选题】测试多选错题",
            textbookSource = "测试教材",
            studentWrongAnswer = "选项C",
            correctAnswer = "选项A、选项B",
            explanation = "解析",
            timestamp = System.currentTimeMillis(),
            subject = Subject.CHINESE,
            options = listOf("选项A", "选项B", "选项C", "选项D"),
            correctOptionIndex = 0,
            isMultipleChoice = true,
            correctOptionIndices = listOf(0, 1)
        )
        manager.recordMistake(mistake)

        // Reload from SharedPreferences via a new ProgressManager instance
        val reloaded = ProgressManager(context)
        val item = reloaded.mistakes.value.find { it.questionId == "MULTI_MISTAKE_1" }
        assertTrue(item != null)
        assertEquals(true, item?.isMultipleChoice)
        assertEquals(listOf(0, 1), item?.correctOptionIndices)
    }

    @Test
    fun `test all 90 stages have at least 2 valid questions and disjoint eliminatedOptionIndices`() {
        val all = QuestionRepository.getAllQuestions()
        assertEquals(all.size, all.map { it.id }.distinct().size)

        for (grade in 1..6) {
            for (subject in Subject.entries) {
                for (level in 1..5) {
                    val stageQuestions = QuestionRepository.getQuestions(grade, subject, level)
                        .filter { it.grade == grade && it.subject == subject && it.levelNumber == level }
                    assertTrue(
                        "Stage G${grade}_${subject.name}_L$level should have >= 2 questions",
                        stageQuestions.size >= 2
                    )
                    for (q in stageQuestions) {
                        assertEquals("Options count for ${q.id}", 4, q.options.size)
                        val correctSet = if (q.isMultipleChoice) {
                            q.correctOptionIndices.toSet()
                        } else {
                            setOf(q.correctOptionIndex)
                        }
                        assertTrue("Valid correct indices for ${q.id}", correctSet.isNotEmpty() && correctSet.all { it in 0..3 })
                        assertTrue(
                            "Eliminated indices overlap correct answer for ${q.id}",
                            q.eliminatedOptionIndices.none { it in correctSet }
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `test Room Question entity toDomainModel preserves single and multiple choice without shuffling`() {
        val originalMulti = QuestionRepository.findQuestionById("G1_CHI_L1_5_MULTI")!!
        val entity = originalMulti.toEntity()
        val restored = entity.toDomainModel()

        assertEquals(originalMulti.id, restored.id)
        assertEquals(originalMulti.options, restored.options)
        assertEquals(originalMulti.isMultipleChoice, restored.isMultipleChoice)
        assertEquals(originalMulti.correctOptionIndices, restored.correctOptionIndices)
        assertEquals(originalMulti.eliminatedOptionIndices, restored.eliminatedOptionIndices)
    }

    @Test
    fun `test 5 BgmTrack options and polyphonic synthesis and TTS settings persistence`() {
        assertEquals(5, BgmTrack.entries.size)
        BgmTrack.entries.forEach { track ->
            assertEquals(track, BgmTrack.fromId(track.id))
        }
        assertEquals(BgmTrack.SUNNY_ISLAND, BgmTrack.fromId("unknown_track_id"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundPlayer = SoundPlayer(context)
        try {
            val waveforms = BgmTrack.entries.map { track ->
                val pcm = soundPlayer.synthesizeBgmTrack(track, sampleRate = 8000)
                assertTrue("Synthesized PCM for ${track.id} should be non-empty", pcm.isNotEmpty())
                assertTrue("Synthesized PCM for ${track.id} should contain audio signal", pcm.any { it != 0.toShort() })
                pcm
            }
            // Different tracks should produce distinct waveforms
            assertFalse(waveforms[0].contentEquals(waveforms[1]))
            assertFalse(waveforms[3].contentEquals(waveforms[4]))
        } finally {
            soundPlayer.release()
        }

        val prefsName = "test_prefs_audio_${System.nanoTime()}"
        val manager = ProgressManager(context, prefsName = prefsName)
        manager.updateAudioSettings(
            AudioSettings(
                bgmEnabled = true,
                bgmVolume = 0.7f,
                bgmTrackId = BgmTrack.CLASSICAL_STUDY.id,
                ttsEnabled = false
            )
        )
        val reloaded = ProgressManager(context, prefsName = prefsName)
        assertEquals(BgmTrack.CLASSICAL_STUDY.id, reloaded.audioSettings.value.bgmTrackId)
        assertEquals(false, reloaded.audioSettings.value.ttsEnabled)
    }

    @Test
    fun `test diamond powerUps and blind box economy`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_prefs_economy_${System.nanoTime()}"
        val manager = ProgressManager(context, prefsName = prefsName)

        val initialDiamonds = manager.diamonds.value
        val initialShieldCount = manager.powerUpCounts.value[PowerUpType.SHIELD] ?: 0
        manager.addDiamonds(20)
        assertEquals(initialDiamonds + 20, manager.diamonds.value)

        val shieldBought = manager.buyPowerUp(PowerUpType.SHIELD)
        assertTrue(shieldBought)
        assertEquals(initialDiamonds + 20 - PowerUpType.SHIELD.diamondPrice, manager.diamonds.value)
        assertEquals(initialShieldCount + 1, manager.powerUpCounts.value[PowerUpType.SHIELD])

        repeat(initialShieldCount + 1) {
            assertTrue(manager.consumePowerUp(PowerUpType.SHIELD))
        }
        assertEquals(0, manager.powerUpCounts.value[PowerUpType.SHIELD])
        assertFalse(manager.consumePowerUp(PowerUpType.SHIELD))

        val beforeBlindBox = manager.diamonds.value
        val rewardText = manager.openDiamondBlindBox()
        assertNotNull(rewardText)
        assertEquals(beforeBlindBox - 8, manager.diamonds.value)
    }

    @Test
    fun `test mascot mood feeding petting and species perks`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefsName = "test_prefs_mascot_${System.nanoTime()}"
        val manager = ProgressManager(context, prefsName = prefsName)

        assertEquals(Subject.CHINESE, MascotSpecies.RABBIT.perkSubject)
        assertEquals(Subject.MATH, MascotSpecies.FAWN.perkSubject)
        assertEquals(Subject.ENGLISH, MascotSpecies.KITTY.perkSubject)
        MascotSpecies.entries.forEach { species ->
            assertTrue(species.perkDescription.isNotBlank())
        }

        val moodAfterPet = manager.petMascot()
        assertTrue(moodAfterPet in 0..100)
        assertEquals(moodAfterPet, manager.mascot.value.moodScore)

        manager.addCoins(100)
        val coinsBeforeFeed = manager.coins.value
        val expBeforeFeed = manager.mascot.value.exp
        assertTrue(manager.feedMascot())
        assertTrue(manager.coins.value < coinsBeforeFeed)
        assertTrue(manager.mascot.value.exp > expBeforeFeed || manager.mascot.value.level > 1)
    }

    @Test
    fun `test Room MistakeDao CRUD and Ebbinghaus spaced repetition`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.db.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val mistakeDao = db.mistakeDao()
            val now = System.currentTimeMillis()
            val sample = MistakeItem(
                questionId = "ROOM_MISTAKE_TEST",
                questionText = "3 + 5 = ?",
                textbookSource = "人教版一年级数学",
                studentWrongAnswer = "9",
                correctAnswer = "8",
                explanation = "3 加 5 等于 8",
                timestamp = now,
                subject = Subject.MATH,
                options = listOf("7", "8", "9", "10"),
                correctOptionIndex = 1,
                nextReviewAt = now - 1000L
            )
            mistakeDao.upsertMistake(sample.toEntity())
            val all = mistakeDao.getAllMistakes().first()
            assertEquals(1, all.size)
            assertEquals("ROOM_MISTAKE_TEST", all.first().questionId)

            val due = mistakeDao.getDueMistakes(now).first()
            assertEquals(1, due.size)

            mistakeDao.deleteMistakeById("ROOM_MISTAKE_TEST")
            assertEquals(0, mistakeDao.getMistakeCount())
        } finally {
            db.close()
        }

        val prefsName = "test_prefs_ebbinghaus_${System.nanoTime()}"
        val manager = ProgressManager(context, prefsName = prefsName)
        val baseMistake = MistakeItem(
            questionId = "EBB_1",
            questionText = "春眠不觉晓的下一句？",
            textbookSource = "部编版语文",
            studentWrongAnswer = "花落知多少",
            correctAnswer = "处处闻啼鸟",
            explanation = "唐·孟浩然《春晓》",
            timestamp = System.currentTimeMillis(),
            subject = Subject.CHINESE,
            options = listOf("处处闻啼鸟", "夜来风雨声", "花落知多少", "松下问童子"),
            correctOptionIndex = 0
        )
        manager.recordMistake(baseMistake)
        manager.recordMistake(baseMistake)
        val recorded = manager.mistakes.value.find { it.questionId == "EBB_1" }!!
        assertEquals(2, recorded.wrongCount)

        manager.resolveMistake("EBB_1")
        val resolved = manager.mistakes.value.find { it.questionId == "EBB_1" }!!
        assertTrue(resolved.isResolved)
        assertEquals(1, resolved.reviewStage)
        assertTrue(resolved.nextReviewAt > resolved.timestamp)
    }

    @Test
    fun `test MathBlitzGenerator and MatchingDataBank for grades 1 to 6`() {
        for (grade in 1..6) {
            repeat(5) {
                val prob = MathBlitzGenerator.nextProblem(grade)
                assertTrue(prob.expression.isNotBlank())
                assertTrue(prob.answer.isNotBlank())
                assertNotNull(prob.answer.toDoubleOrNull())
            }
            val poetryPairs = MatchingDataBank.getPairs(grade, MatchingMode.POETRY)
            val vocabPairs = MatchingDataBank.getPairs(grade, MatchingMode.VOCAB)
            assertEquals(4, poetryPairs.size)
            assertEquals(4, vocabPairs.size)
            assertTrue(poetryPairs.all { it.left.isNotBlank() && it.right.isNotBlank() })
            assertTrue(vocabPairs.all { it.left.isNotBlank() && it.right.isNotBlank() })
        }
    }

    @Test
    fun `test AiTutorService local variant generation and targeted diagnosis`() {
        val service = AiTutorService()
        val mathMistake = MistakeItem(
            questionId = "AI_MATH",
            questionText = "7 × 8 = ?",
            textbookSource = "乘法口诀",
            studentWrongAnswer = "54",
            correctAnswer = "56",
            explanation = "七八五十六",
            timestamp = System.currentTimeMillis(),
            subject = Subject.MATH,
            wrongCount = 2
        )
        val mathVariant = service.generateLocalVariant(mathMistake, seed = 42L)
        assertEquals(4, mathVariant.options.size)
        assertTrue(mathVariant.correctOptionIndex in 0..3)
        assertTrue(mathVariant.hint3DetailedSolution.isNotBlank())

        val chineseVariant = service.generateLocalVariant(mathMistake.copy(subject = Subject.CHINESE), seed = 42L)
        assertEquals(4, chineseVariant.options.size)
        assertTrue(chineseVariant.correctOptionIndex in 0..3)

        val englishVariant = service.generateLocalVariant(mathMistake.copy(subject = Subject.ENGLISH), seed = 42L)
        assertEquals(4, englishVariant.options.size)
        assertTrue(englishVariant.correctOptionIndex in 0..3)

        val diagnosis = service.getTargetedDiagnosis(mathMistake)
        assertTrue(diagnosis.contains("2"))
        assertTrue(diagnosis.contains("54"))
    }

    @Test
    fun `test multi profile prefsName isolation and weekly report`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val childA = ProgressManager(context, prefsName = "test_child_a_${System.nanoTime()}")
        val childB = ProgressManager(context, prefsName = "test_child_b_${System.nanoTime()}")

        val initialBCoins = childB.coins.value
        childA.addCoins(500)
        childA.selectGrade(Grade.GRADE_5)

        assertEquals(initialBCoins, childB.coins.value)
        assertEquals(Grade.GRADE_1, childB.currentGrade.value)
        assertEquals(Grade.GRADE_5, childA.currentGrade.value)

        val report = childA.generateWeeklyReportText()
        assertTrue(report.isNotBlank())
        assertTrue(report.contains("智趣闯关岛"))
    }

    @Test
    fun `test AiProviderPreset defaults and AiTutorService buildModelsUrl across protocols`() {
        assertTrue(AiProviderPreset.entries.size >= 10)
        assertEquals(AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.DEEPSEEK.protocol)
        assertEquals(AiProtocol.GEMINI, AiProviderPreset.GEMINI.protocol)
        assertEquals(AiProtocol.ANTHROPIC, AiProviderPreset.ANTHROPIC.protocol)

        val service = AiTutorService()
        assertEquals(
            "https://api.deepseek.com/v1/models",
            service.buildModelsUrl(AiProtocol.OPENAI_COMPATIBLE, "https://api.deepseek.com/v1/", "sk-test")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models?key=gkey",
            service.buildModelsUrl(AiProtocol.GEMINI, "https://generativelanguage.googleapis.com/", "gkey")
        )
        assertEquals(
            "https://api.anthropic.com/v1/models",
            service.buildModelsUrl(AiProtocol.ANTHROPIC, "https://api.anthropic.com", "ckey")
        )
    }

    @Test
    fun `test AiTutorService model list and variant JSON parsers including think block stripping`() {
        val service = AiTutorService()

        val openAiJson = """{"object":"list","data":[{"id":"gpt-4o-mini"},{"id":"deepseek-chat"},{"id":"gpt-4o"}]}"""
        assertEquals(listOf("deepseek-chat", "gpt-4o", "gpt-4o-mini"), service.parseOpenAiModelsJson(openAiJson))

        val geminiJson = """{"models":[{"name":"models/gemini-2.5-flash","supportedGenerationMethods":["generateContent"]},{"name":"models/embedding-001","supportedGenerationMethods":["embedContent"]}]}"""
        assertEquals(listOf("gemini-2.5-flash"), service.parseGeminiModelsJson(geminiJson))

        val anthropicJson = """{"data":[{"id":"claude-3-5-haiku-latest"},{"id":"claude-3-7-sonnet-latest"}]}"""
        assertEquals(listOf("claude-3-5-haiku-latest", "claude-3-7-sonnet-latest"), service.parseAnthropicModelsJson(anthropicJson))

        val rawModelOutput = """
            <think>让我思考一下这道小学题的变式设计...</think>
            ```json
            {"title":"AI 乘法巩固","questionText":"计算 6 × 7 = ?","options":["36","42","48","49"],"correctOptionIndex":1,"hint1":"背诵六七口诀","hint2":"排除36和49","eliminatedOptionIndices":[0,3],"hint3":"六七四十二"}
            ```
        """.trimIndent()
        val dummyMistake = MistakeItem(
            questionId = "M1",
            questionText = "6 × 8 = ?",
            textbookSource = "人教版数学",
            studentWrongAnswer = "42",
            correctAnswer = "48",
            explanation = "六八四十八",
            timestamp = 1L,
            subject = Subject.MATH
        )
        val parsed = service.parseVariantQuestionJson(rawModelOutput, dummyMistake)
        assertNotNull(parsed)
        assertEquals("计算 6 × 7 = ?", parsed?.questionText)
        assertEquals(1, parsed?.correctOptionIndex)
        assertEquals(listOf(0, 3), parsed?.eliminatedOptionIndices)
    }

    @Test
    fun `test MainViewModel aiConfig persistence and backup export import round-trip`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)

        vm.updateAiConfig(
            AiConfig(
                presetId = AiProviderPreset.QWEN.id,
                protocol = AiProtocol.OPENAI_COMPATIBLE,
                baseUrl = "https://dashscope.aliyuncs.com/compatible-mode/v1",
                apiKey = "sk-secret-do-not-leak",
                model = "qwen-plus",
                cachedModels = listOf("qwen-plus", "qwen-turbo")
            )
        )
        assertEquals("qwen-plus", vm.aiConfig.value.model)
        assertEquals("sk-secret-do-not-leak", vm.aiTutorService.getConfig().apiKey)

        val newChild = vm.createProfile("小测试宝宝", "🐼", 3)
        vm.progressManager.value.addCoins(777)

        val backupJson = vm.exportAllBackupJson()
        assertFalse(backupJson.contains("sk-secret-do-not-leak"))
        assertTrue(backupJson.contains("小测试宝宝"))

        // Wipe active child prefs to simulate fresh install before restore
        val childPrefsName = "quest_learning_prefs_${newChild.id}"
        app.getSharedPreferences(childPrefsName, Context.MODE_PRIVATE).edit().clear().commit()
        app.getSharedPreferences("quest_profiles_meta", Context.MODE_PRIVATE).edit()
            .remove("profiles_json")
            .remove("active_profile_id")
            .commit()

        val vmRestored = MainViewModel(app)
        val importRes = vmRestored.importAllBackupJson(backupJson)
        assertTrue(importRes.isSuccess)
        assertTrue((importRes.getOrNull() ?: 0) >= 2)
        assertEquals("小测试宝宝", vmRestored.activeProfile.value.name)
        assertEquals(Grade.GRADE_3, vmRestored.progressManager.value.currentGrade.value)
        assertTrue(vmRestored.progressManager.value.coins.value >= 777)
    }

    @Test
    fun `test ParentGateGenerator produces dynamic valid arithmetic challenges`() {
        val rng = kotlin.random.Random(12345L)
        val challenges = (1..30).map { ParentGateGenerator.nextChallenge(rng) }
        assertTrue(challenges.map { it.expression }.distinct().size >= 10)
        challenges.forEach { c ->
            assertTrue(c.expression.isNotBlank())
            assertTrue(c.answer > 0)
            val tokens = c.expression.split(" ")
            val computed = when (tokens.size) {
                3 -> tokens[0].toInt() * tokens[2].toInt()
                5 -> {
                    val prod = tokens[0].toInt() * tokens[2].toInt()
                    val third = tokens[4].toInt()
                    if (tokens[3] == "+") prod + third else prod - third
                }
                else -> error("Unexpected expression format: ${c.expression}")
            }
            assertEquals(computed, c.answer)
        }
    }

    @Test
    fun `test CryptoHelper encrypts and decrypts credentials and keeps legacy plaintext compatibility`() {
        val secret = "sk-test-key-987654321"
        val encrypted = CryptoHelper.encrypt(secret)
        assertTrue(encrypted != secret)
        assertTrue(encrypted.startsWith("enc_v1:") || encrypted.startsWith("local_v1:"))
        assertEquals(secret, CryptoHelper.decrypt(encrypted))
        assertEquals("legacy_plain_key", CryptoHelper.decrypt("legacy_plain_key"))
        assertEquals("", CryptoHelper.encrypt(""))
    }

    @Test
    fun `test Room v4 MistakeDao profile isolation and DailyCacheDao persistence`() = kotlinx.coroutines.runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = androidx.room.Room.inMemoryDatabaseBuilder(context, com.example.data.db.AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val mistakeDao = db.mistakeDao()
            val now = System.currentTimeMillis()
            val m = MistakeItem(
                questionId = "SHARED_Q1",
                questionText = "2 + 3 = ?",
                textbookSource = "一年级数学",
                studentWrongAnswer = "6",
                correctAnswer = "5",
                explanation = "2+3=5",
                timestamp = now,
                subject = Subject.MATH,
                nextReviewAt = now - 1000L
            )
            mistakeDao.upsertMistake(m.toEntity(profileId = "child_a"))
            mistakeDao.upsertMistake(m.copy(studentWrongAnswer = "4").toEntity(profileId = "child_b"))

            assertEquals(1, mistakeDao.getMistakeCountByProfile("child_a"))
            assertEquals(1, mistakeDao.getMistakeCountByProfile("child_b"))
            val aMistakes = mistakeDao.getMistakesByProfile("child_a").first()
            val bMistakes = mistakeDao.getMistakesByProfile("child_b").first()
            assertEquals("6", aMistakes.first().studentWrongAnswer)
            assertEquals("4", bMistakes.first().studentWrongAnswer)

            mistakeDao.deleteMistakeByProfile("child_a", "SHARED_Q1")
            assertEquals(0, mistakeDao.getMistakeCountByProfile("child_a"))
            assertEquals(1, mistakeDao.getMistakeCountByProfile("child_b"))

            val cacheDao = db.dailyCacheDao()
            val cacheEntity = DailyCacheEntity("default_2026-12-09_1", "[{\"id\":\"Q1\"}]", "AI-1年级", now)
            cacheDao.upsert(cacheEntity)
            val loaded = cacheDao.getByKey("default_2026-12-09_1")
            assertNotNull(loaded)
            assertEquals("AI-1年级", loaded?.sourceLabel)
        } finally {
            db.close()
        }
    }

    @Test
    fun `test WebDavSyncService URL builder and UpdateCheckerService version comparator`() {
        val dav = WebDavSyncService()
        assertEquals(
            "https://nas.example.com:5006/dav/brain_adventure_island_backup.json",
            dav.buildRemoteFileUrl("https://nas.example.com:5006/dav/", "brain_adventure_island_backup.json")
        )
        assertEquals(
            "https://dav.jianguoyun.com/dav/custom.json",
            dav.buildRemoteFileUrl("https://dav.jianguoyun.com/dav/custom.json", "ignored.json")
        )

        val updater = UpdateCheckerService()
        assertTrue(updater.isNewerVersion("v1.2.0", "1.1.15"))
        assertTrue(updater.isNewerVersion("v1.1.16", "1.1.15"))
        assertFalse(updater.isNewerVersion("v1.1.15", "1.1.15"))
        assertFalse(updater.isNewerVersion("v1.0.9", "1.1.15"))
    }

    @Test
    fun `test AiTutorService Vision OCR and Daily Question List JSON parsers`() {
        val service = AiTutorService()
        val ocrJson = """
            <think>分析图片内容</think>
            ```json
            {"subject":"数学","questionText":"一个长方形长8厘米、宽5厘米，周长是多少？","correctAnswer":"26厘米","studentWrongAnswer":"13厘米","explanation":"(8+5)×2=26厘米"}
            ```
        """.trimIndent()
        val ocr = service.parseRecognizedMistakeJson(ocrJson)
        assertNotNull(ocr)
        assertEquals(Subject.MATH, ocr?.subject)
        assertEquals("26厘米", ocr?.correctAnswer)

        val dailyJson = """
            [
              {"subject":"CHINESE","title":"古诗赏析","questionText":"《静夜思》的作者是谁？","options":["李白","杜甫","白居易","王维"],"correctOptionIndex":0,"hint1":"诗仙","hint2":"唐代浪漫主义诗人","hint3":"唐代李白所作"},
              {"subject":"MATH","title":"乘法练习","questionText":"9 × 8 = ?","options":["64","72","81","63"],"correctOptionIndex":1,"hint1":"九的口诀","hint2":"比80少8","hint3":"八九七十二"}
            ]
        """.trimIndent()
        val dailyQs = service.parseQuestionListJson(dailyJson, grade = 2)
        assertEquals(2, dailyQs.size)
        assertEquals(Subject.CHINESE, dailyQs[0].subject)
        assertEquals(1, dailyQs[1].correctOptionIndex)

        val serialized = service.serializeQuestionsToJson(dailyQs)
        val deserialized = service.deserializeQuestionsFromJson(serialized)
        assertEquals(2, deserialized.size)
        assertEquals(dailyQs[0].questionText, deserialized[0].questionText)
    }

    @Test
    fun `test DynamicQuestionEngine and InteractiveTrainingBanks across Grades 1 to 6`() {
        val rng = kotlin.random.Random(999L)
        for (g in 1..6) {
            val mathQs = DynamicQuestionEngine.generateUnlimitedPracticeSet(g, Subject.MATH, count = 5, rng = rng)
            assertEquals(5, mathQs.size)
            mathQs.forEach { q ->
                assertEquals(4, q.options.size)
                assertEquals(4, q.options.distinct().size)
                assertTrue(q.correctOptionIndex in 0..3)
                assertTrue(q.eliminatedOptionIndices.none { it == q.correctOptionIndex })
                assertTrue(q.hint1Knowledge.isNotBlank() && q.hint3DetailedSolution.isNotBlank())
            }
            assertTrue(WordScrambleBank.getItems(g).size >= 3)
            assertTrue(PoetryBlankBank.getItems(g).size >= 3)
        }
        assertEquals(100, evaluateSpeechSimilarity("apple", "Apple!"))
        assertTrue(evaluateSpeechSimilarity("library", "libary") >= 75)
        assertTrue(evaluateSpeechSimilarity("apple", "banana") < 50)
    }

    @Test
    fun `test MainViewModel encrypts stored credentials and tracks daily studied minutes and WebDAV config`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)

        vm.updateAiConfig(AiConfig(apiKey = "sk-plain-check-123"))
        val metaPrefs = app.getSharedPreferences("quest_profiles_meta", Context.MODE_PRIVATE)
        val rawStoredAiKey = metaPrefs.getString("ai_api_key", "") ?: ""
        assertFalse(rawStoredAiKey.contains("sk-plain-check-123"))
        assertEquals("sk-plain-check-123", vm.aiConfig.value.apiKey)

        vm.updateWebDavConfig(WebDavConfig("https://nas.example.com/dav", "parent", "dav_secret_99"))
        val rawStoredDavPass = metaPrefs.getString("webdav_pass", "") ?: ""
        assertFalse(rawStoredDavPass.contains("dav_secret_99"))
        assertEquals("dav_secret_99", vm.webDavConfig.value.password)

        val beforeMins = vm.todayStudiedMinutes.value
        vm.addStudiedMinutes(5)
        assertEquals(beforeMins + 5, vm.todayStudiedMinutes.value)
    }

    @Test
    fun `test AiVisionCapability, dual endpoint resolution, vision secret encryption, and pure-text guards`() = runTest {
        // Capability classification across common models
        assertFalse(AiVisionCapability.isLikelyVisionModel("deepseek-chat", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.DEEPSEEK.id))
        assertFalse(AiVisionCapability.isLikelyVisionModel("deepseek-reasoner", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.DEEPSEEK.id))
        assertFalse(AiVisionCapability.isLikelyVisionModel("qwen-plus", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.QWEN.id))
        assertFalse(AiVisionCapability.isLikelyVisionModel("glm-4-flash", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.ZHIPU.id))
        assertTrue(AiVisionCapability.isLikelyVisionModel("qwen-vl-plus", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.QWEN.id))
        assertTrue(AiVisionCapability.isLikelyVisionModel("glm-4v-flash", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.ZHIPU.id))
        assertTrue(AiVisionCapability.isLikelyVisionModel("gpt-4o-mini", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.OPENAI.id))
        assertTrue(AiVisionCapability.isLikelyVisionModel("Qwen/Qwen2.5-VL-72B-Instruct", AiProtocol.OPENAI_COMPATIBLE, AiProviderPreset.SILICONFLOW.id))
        assertTrue(AiVisionCapability.isLikelyVisionModel("gemini-2.5-flash", AiProtocol.GEMINI, AiProviderPreset.GEMINI.id))
        assertTrue(AiVisionCapability.isLikelyVisionModel("claude-3-5-sonnet-latest", AiProtocol.ANTHROPIC, AiProviderPreset.ANTHROPIC.id))

        // Follow primary DeepSeek is text-only; dedicated Zhipu 4V enables vision
        val deepSeekOnly = AiConfig(
            presetId = AiProviderPreset.DEEPSEEK.id,
            baseUrl = AiProviderPreset.DEEPSEEK.defaultBaseUrl,
            apiKey = "sk-ds-123",
            model = "deepseek-chat",
            visionMode = AiVisionMode.FOLLOW_PRIMARY
        )
        assertFalse(deepSeekOnly.isEffectiveVisionSupported)
        assertEquals("deepseek-chat", deepSeekOnly.resolveVisionEndpoint().model)

        val sameProviderCfg = AiConfig(
            presetId = AiProviderPreset.QWEN.id,
            baseUrl = AiProviderPreset.QWEN.defaultBaseUrl,
            apiKey = "sk-qwen-123",
            model = "qwen-plus",
            visionMode = AiVisionMode.SAME_PROVIDER_MODEL,
            visionModel = "qwen-vl-plus"
        )
        assertTrue(sameProviderCfg.isEffectiveVisionSupported)
        assertEquals("qwen-vl-plus", sameProviderCfg.resolveVisionEndpoint().model)
        assertEquals("sk-qwen-123", sameProviderCfg.resolveVisionEndpoint().apiKey)

        val dualCfg = deepSeekOnly.copy(
            visionMode = AiVisionMode.DEDICATED_PROVIDER,
            visionPresetId = AiProviderPreset.ZHIPU.id,
            visionProtocol = AiProviderPreset.ZHIPU.protocol,
            visionBaseUrl = AiProviderPreset.ZHIPU.defaultBaseUrl,
            visionApiKey = "zhipu-vis-secret-999",
            visionModel = "glm-4v-flash"
        )
        assertTrue(dualCfg.isEffectiveVisionSupported)
        val resolvedEp = dualCfg.resolveVisionEndpoint()
        assertEquals("glm-4v-flash", resolvedEp.model)
        assertEquals("zhipu-vis-secret-999", resolvedEp.apiKey)

        // Persist and reload via MainViewModel verifying encrypted vision key
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm1 = MainViewModel(app)
        vm1.updateAiConfig(dualCfg)
        val metaPrefs = app.getSharedPreferences("quest_profiles_meta", Context.MODE_PRIVATE)
        val rawStoredVisionKey = metaPrefs.getString("ai_vision_api_key", "") ?: ""
        assertFalse(rawStoredVisionKey.contains("zhipu-vis-secret-999"))

        val vm2 = MainViewModel(app)
        assertEquals(AiVisionMode.DEDICATED_PROVIDER, vm2.aiConfig.value.visionMode)
        assertEquals("glm-4v-flash", vm2.aiConfig.value.visionModel)
        assertEquals("zhipu-vis-secret-999", vm2.aiConfig.value.visionApiKey)

        // Pre-flight DeepSeek image guard & pure-text validation
        val service = AiTutorService()
        service.updateConfig(deepSeekOnly)
        val bmp = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        val visionErr = service.recognizeMistakeFromBitmap(bmp)
        assertTrue(visionErr.isFailure)
        assertTrue(visionErr.exceptionOrNull()?.message.orEmpty().contains("DeepSeek"))

        val blankTextErr = service.solveMistakeFromText("   ")
        assertTrue(blankTextErr.isFailure)
        service.updateConfig(AiConfig(apiKey = ""))
        val noKeyErr = service.solveMistakeFromText("35 + 47 = ?")
        assertTrue(noKeyErr.isFailure)
    }

    @Test
    fun `test BitmapCropMath clamping, cropping, rotation, and ProviderApiGuideRegistry coverage`() {
        val clamped = BitmapCropMath.clampRect(NormalizedCropRect(-0.5f, -0.2f, 1.5f, 1.4f))
        assertEquals(0f, clamped.left, 0.001f)
        assertEquals(0f, clamped.top, 0.001f)
        assertEquals(1f, clamped.right, 0.001f)
        assertEquals(1f, clamped.bottom, 0.001f)

        val tinyClamped = BitmapCropMath.clampRect(NormalizedCropRect(0.5f, 0.5f, 0.51f, 0.51f), minSize = 0.12f)
        assertTrue(tinyClamped.right - tinyClamped.left >= 0.119f)
        assertTrue(tinyClamped.bottom - tinyClamped.top >= 0.119f)

        val src = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888)
        val cropped = BitmapCropMath.cropBitmap(src, NormalizedCropRect(0.25f, 0.2f, 0.75f, 0.8f))
        assertEquals(100, cropped.width)
        assertEquals(60, cropped.height)

        val rotated = BitmapCropMath.rotateBitmap90(src)
        assertEquals(100, rotated.width)
        assertEquals(200, rotated.height)

        // All 9 concrete provider presets have guides with valid console URLs & >=3 steps
        val concretePresets = AiProviderPreset.entries.filter { it != AiProviderPreset.CUSTOM }
        assertEquals(concretePresets.size, ProviderApiGuideRegistry.providerGuides.size)
        ProviderApiGuideRegistry.providerGuides.forEach { guide ->
            assertTrue(guide.consoleUrl.startsWith("https://"))
            assertTrue(guide.steps.size >= 3)
        }
        assertEquals(3, ProviderApiGuideRegistry.beginnerCombos.size)
    }

    @Test
    fun `test Kindergarten grade, 75 simple questions, multi-subject DynamicQuestionEngine, and auto expansion`() = runTest {
        assertEquals(0, Grade.KINDERGARTEN.gradeNumber)
        assertEquals(Grade.KINDERGARTEN, Grade.fromNumber(0))

        // Verify all 15 Kindergarten stages (3 subjects x 5 levels) have 5 valid questions each
        for (subject in Subject.entries) {
            val stages = QuestionRepository.getStagesForGradeAndSubject(0, subject)
            assertEquals(5, stages.size)
            for (level in 1..5) {
                val qs = QuestionRepository.getQuestions(0, subject, level)
                    .filter { it.grade == 0 && it.subject == subject && it.levelNumber == level }
                assertEquals("Kindergarten ${subject.name} L$level should have 5 questions", 5, qs.size)
                qs.forEach { q ->
                    assertEquals(4, q.options.size)
                    assertEquals(4, q.options.distinct().size)
                    assertTrue(q.correctOptionIndex in 0..3)
                    assertTrue(q.eliminatedOptionIndices.none { it == q.correctOptionIndex })
                }
            }
        }

        // Verify DynamicQuestionEngine works across grades 0..6 for ALL 3 subjects
        val rng = kotlin.random.Random(1234L)
        for (g in 0..6) {
            for (subj in Subject.entries) {
                val generated = DynamicQuestionEngine.generateUnlimitedPracticeSet(g, subj, count = 4, rng = rng)
                assertEquals(4, generated.size)
                generated.forEach { q ->
                    assertEquals(g, q.grade)
                    assertEquals(subj, q.subject)
                    assertEquals(4, q.options.size)
                    assertEquals(4, q.options.distinct().size)
                    assertTrue(q.correctOptionIndex in 0..3)
                    assertTrue(q.eliminatedOptionIndices.none { it == q.correctOptionIndex })
                }
            }
        }

        // Stage supplement pads short stages up to minCount
        val twoQs = QuestionRepository.getQuestions(0, Subject.MATH, 1).take(2)
        val padded = DynamicQuestionEngine.generateStageSupplement(0, Subject.MATH, 1, twoQs, minCount = 5, rng = rng)
        assertEquals(5, padded.size)
        assertEquals(5, padded.map { it.questionText.trim() }.distinct().size)

        // Mini-games support grade 0
        assertTrue(MathBlitzGenerator.nextProblem(0, rng).expression.isNotBlank())
        assertTrue(MatchingDataBank.getPairs(0, MatchingMode.POETRY).size >= 4)
        assertTrue(MatchingDataBank.getPairs(0, MatchingMode.VOCAB).size >= 4)
        assertTrue(WordScrambleBank.getItems(0).size >= 3)
        assertTrue(PoetryBlankBank.getItems(0).size >= 3)

        // MainViewModel supports Kindergarten profile, offline expansion, and custom JSON import
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(app)
        val kidProfile = vm.createProfile("小宝", "🐼", 0)
        assertEquals(0, kidProfile.gradeNumber)
        assertEquals(Grade.KINDERGARTEN, vm.progressManager.value.currentGrade.value)

        val beforeTotal = vm.questionDbRepository.getCount()
        val expRes = vm.expandQuestionBankLocally(0, Subject.CHINESE, countPerLevel = 2)
        assertTrue(expRes.isSuccess)
        assertTrue((expRes.getOrNull() ?: 0) > 0)
        assertTrue(vm.questionDbRepository.getCount() > beforeTotal)
        assertTrue(vm.expandedQuestionCount.value > 0)

        val sampleJson = """
            [{"subject":"ENGLISH","title":"幼儿园复习","questionText":"英文单词 duck 是什么？","options":["小鸭","小猫","小狗","小鱼"],"correctOptionIndex":0,"hint1":"嘎嘎叫","hint2":"在水里游","hint3":"duck 是小鸭"}]
        """.trimIndent()
        val impRes = vm.importCustomQuestionsJson(sampleJson, 0, Subject.ENGLISH)
        assertTrue(impRes.isSuccess)
        assertEquals(1, impRes.getOrNull())
    }
}

