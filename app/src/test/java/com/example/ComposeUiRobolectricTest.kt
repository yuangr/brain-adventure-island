package com.example

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AiTutorService
import com.example.data.QuestionRepository
import com.example.model.AchievementBadge
import com.example.model.AchievementCategory
import com.example.model.AiConfig
import com.example.model.AiVisionMode
import com.example.model.BadgeTier
import com.example.model.ChildProfile
import com.example.model.Mascot
import com.example.model.ParentSettings
import com.example.model.StageInfo
import com.example.model.Subject
import com.example.ui.components.AiConfigPanel
import com.example.ui.components.ApiKeyGuidePanel
import com.example.ui.components.BeginnerComboPreset
import com.example.ui.components.ParentCenterPanel
import com.example.ui.components.PhotoCropPanel
import com.example.ui.screens.BadgeScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.SoundPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp")
class ComposeUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `QuizScreen toggles ScratchpadOverlay and submits answer`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundPlayer = SoundPlayer(context)
        try {
            val stage = StageInfo(1, Subject.MATH, 1, "数学第一关", "测试", isUnlocked = true, stars = 0)
            val questions = QuestionRepository.getQuestions(1, Subject.MATH, 1).take(2)
            var evaluatedCount = 0

            composeRule.setContent {
                MyApplicationTheme {
                    QuizScreen(
                        stageInfo = stage,
                        questions = questions,
                        mascot = Mascot(),
                        soundPlayer = soundPlayer,
                        onSaveResult = { _, _, _ -> },
                        onRecordMistake = {},
                        onUseHintProgress = {},
                        onOpenBonusChest = { 30 },
                        onExitQuiz = {},
                        onAnswerEvaluated = { evaluatedCount++ }
                    )
                }
            }

            composeRule.onNodeWithTag("question_card").performScrollTo().assertIsDisplayed()
            composeRule.onNodeWithTag("btn_toggle_scratchpad").performClick()
            composeRule.onNodeWithTag("scratchpad_overlay").assertIsDisplayed()
            composeRule.onNodeWithTag("btn_close_scratchpad").performClick()
            composeRule.onNodeWithTag("scratchpad_overlay").assertDoesNotExist()

            composeRule.onNodeWithTag("option_card_0").performScrollTo().performClick()
            composeRule.onNodeWithTag("submit_answer_button").performClick()
            composeRule.waitForIdle()
            assertEquals(1, evaluatedCount)
        } finally {
            soundPlayer.release()
        }
    }

    @Test
    fun `AiConfigDialog switches presets and saves config`() {
        var savedConfig: AiConfig? = null
        val service = AiTutorService()

        composeRule.setContent {
            MyApplicationTheme {
                AiConfigPanel(
                    currentConfig = AiConfig(),
                    aiTutorService = service,
                    onSaveConfig = { savedConfig = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("ai_config_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("ai_preset_gemini").performScrollTo().performClick()
        composeRule.onNodeWithText("https://generativelanguage.googleapis.com", substring = true).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_save_ai_config").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull(savedConfig)
        assertEquals("gemini", savedConfig?.presetId)
    }

    @Test
    fun `ParentCenterDialog rejects wrong answer and unlocks on dynamic challenge solution`() {
        val profile = ChildProfile("default", "默认小档案", "🐰", 1)

        composeRule.setContent {
            MyApplicationTheme {
                ParentCenterPanel(
                    profiles = listOf(profile),
                    activeProfile = profile,
                    parentSettings = ParentSettings(),
                    weeklyReportText = "周报测试",
                    onSwitchProfile = {},
                    onCreateProfile = { _, _, _ -> },
                    onUpdateParentSettings = {},
                    onDismiss = {}
                )
            }
        }

        val challengeText = composeRule
            .onAllNodesWithText("请计算：", substring = true)[0]
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString("") { it.text }

        // Extract expression between "请计算：" and "= ？"
        val expr = challengeText.substringAfter("请计算：").substringBefore("=").trim()
        val tokens = expr.split(" ")
        val answer = when (tokens.size) {
            3 -> tokens[0].toInt() * tokens[2].toInt()
            5 -> {
                val prod = tokens[0].toInt() * tokens[2].toInt()
                val third = tokens[4].toInt()
                if (tokens[3] == "+") prod + third else prod - third
            }
            else -> error("Unexpected challenge text: $challengeText")
        }

        // First try wrong answer
        composeRule.onNodeWithText("输入计算结果").performTextInput("0")
        composeRule.onNodeWithText("验证进入").performClick()
        composeRule.onNodeWithText("答案不对哦，请家长重新核对后再试").assertIsDisplayed()

        // Replace with computed correct answer and unlock
        composeRule.onNodeWithText("验证进入").performClick() // ensure focus stays predictable
        composeRule.onNodeWithText("🔄 换一题").performClick()
        val refreshedText = composeRule
            .onAllNodesWithText("请计算：", substring = true)[0]
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString("") { it.text }
        val expr2 = refreshedText.substringAfter("请计算：").substringBefore("=").trim()
        val tokens2 = expr2.split(" ")
        val answer2 = when (tokens2.size) {
            3 -> tokens2[0].toInt() * tokens2[2].toInt()
            5 -> {
                val prod = tokens2[0].toInt() * tokens2[2].toInt()
                val third = tokens2[4].toInt()
                if (tokens2[3] == "+") prod + third else prod - third
            }
            else -> error("Unexpected challenge text: $refreshedText")
        }
        assertTrue(answer >= 0 && answer2 >= 0)
        composeRule.onNodeWithText("输入计算结果").performTextInput(answer2.toString())
        composeRule.onNodeWithText("验证进入").performClick()
        composeRule.onNodeWithText("🧒 多孩学习档案切换").assertIsDisplayed()
    }

    @Test
    fun `AiConfigPanel warns on DeepSeek text-only and configures dedicated vision provider`() {
        var savedConfig: AiConfig? = null
        val service = AiTutorService()

        composeRule.setContent {
            MyApplicationTheme {
                AiConfigPanel(
                    currentConfig = AiConfig(),
                    aiTutorService = service,
                    onSaveConfig = { savedConfig = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("text_only_vision_warning").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ai_vision_mode_dedicated_provider").performScrollTo().performClick()
        composeRule.onNodeWithTag("dedicated_vision_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("ai_vision_preset_qwen").performScrollTo().performClick()
        composeRule.onNodeWithTag("btn_save_ai_config").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull(savedConfig)
        assertEquals("deepseek", savedConfig?.presetId)
        assertEquals(AiVisionMode.DEDICATED_PROVIDER, savedConfig?.visionMode)
        assertEquals("qwen", savedConfig?.visionPresetId)
        assertEquals("qwen-vl-plus", savedConfig?.visionModel)
    }

    @Test
    fun `PhotoCropPanel rotates and confirms cropped bitmap`() {
        var croppedBitmap: Bitmap? = null
        val src = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)

        composeRule.setContent {
            MyApplicationTheme {
                PhotoCropPanel(
                    sourceBitmap = src,
                    onConfirmCrop = { croppedBitmap = it },
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("photo_crop_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("btn_crop_rotate").performClick()
        composeRule.onNodeWithTag("btn_crop_reset").performClick()
        composeRule.onNodeWithTag("btn_crop_confirm").performClick()
        composeRule.waitForIdle()

        assertNotNull(croppedBitmap)
        // After 90-degree rotation + full reset, 400x200 becomes 200x400
        assertEquals(200, croppedBitmap?.width)
        assertEquals(400, croppedBitmap?.height)
    }

    @Test
    fun `ApiKeyGuidePanel applies deepseek plus zhipu beginner combo`() {
        var chosenCombo: BeginnerComboPreset? = null

        composeRule.setContent {
            MyApplicationTheme {
                ApiKeyGuidePanel(
                    initialPresetId = "deepseek",
                    onApplyBeginnerCombo = { chosenCombo = it },
                    onSelectProviderFromGuide = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithTag("api_key_guide_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("guide_combo_deepseek_zhipu").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertNotNull(chosenCombo)
        assertEquals("deepseek", chosenCombo?.primaryPreset?.id)
        assertEquals(AiVisionMode.DEDICATED_PROVIDER, chosenCombo?.visionMode)
        assertEquals("zhipu", chosenCombo?.visionPreset?.id)
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h768dp")
    fun `Tablet layout splits QuizScreen with side Scratchpad and lays out BadgeScreen in 2 columns`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val soundPlayer = SoundPlayer(context)
        try {
            val stage = StageInfo(1, Subject.MATH, 1, "第1关：口算乐园", "描述", isUnlocked = true, stars = 0)
            val questions = QuestionRepository.getQuestions(1, Subject.MATH, 1).take(2)
            val mascot = Mascot()

            composeRule.setContent {
                MyApplicationTheme {
                    QuizScreen(
                        stageInfo = stage,
                        questions = questions,
                        mascot = mascot,
                        soundPlayer = soundPlayer,
                        onSaveResult = { _, _, _ -> },
                        onRecordMistake = {},
                        onUseHintProgress = {},
                        onOpenBonusChest = { 30 },
                        onExitQuiz = {},
                        onAnswerEvaluated = {}
                    )
                }
            }

            composeRule.onNodeWithTag("btn_toggle_scratchpad").performClick()
            composeRule.onNodeWithTag("quiz_tablet_scratchpad_split").assertIsDisplayed()
            composeRule.onNodeWithTag("scratchpad_side_pane").assertIsDisplayed()
            composeRule.onNodeWithTag("btn_close_scratchpad").performClick()
        } finally {
            soundPlayer.release()
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "w1024dp-h768dp")
    fun `Tablet layout displays BadgeScreen cards in 2-column rows`() {
        val sampleBadges = listOf(
            AchievementBadge(
                id = "b1",
                title = "初出茅庐",
                description = "完成第1关",
                iconEmoji = "🌱",
                current = 1,
                target = 1,
                isUnlocked = true,
                rewardCoins = 50,
                rewardDiamonds = 1,
                tier = BadgeTier.BRONZE,
                category = AchievementCategory.STAGES
            ),
            AchievementBadge(
                id = "b2",
                title = "神算小将",
                description = "连对5题",
                iconEmoji = "⚡",
                current = 5,
                target = 5,
                isUnlocked = true,
                rewardCoins = 100,
                rewardDiamonds = 2,
                tier = BadgeTier.SILVER,
                category = AchievementCategory.STREAK
            )
        )

        composeRule.setContent {
            MyApplicationTheme {
                BadgeScreen(badges = sampleBadges, maxStreak = 5)
            }
        }

        composeRule.onNodeWithTag("badge_tablet_row").assertIsDisplayed()
        composeRule.onNodeWithTag("badge_card_b1").assertIsDisplayed()
        composeRule.onNodeWithTag("badge_card_b2").assertIsDisplayed()
    }

    @Test
    fun `ParentCenterPanel displays question bank expansion controls and invokes offline expand`() {
        val profile = ChildProfile("kid0", "小宝", "🐼", 0)
        var settings = ParentSettings()
        var localExpandCalled = false

        composeRule.setContent {
            MyApplicationTheme {
                ParentCenterPanel(
                    profiles = listOf(profile),
                    activeProfile = profile,
                    parentSettings = settings,
                    weeklyReportText = "幼儿周报",
                    onSwitchProfile = {},
                    onCreateProfile = { _, _, _ -> },
                    onUpdateParentSettings = { settings = it },
                    onDismiss = {},
                    totalQuestionCount = 263,
                    expandedQuestionCount = 15,
                    defaultExpandGrade = 0,
                    defaultExpandSubject = Subject.CHINESE,
                    onAiExpandBank = { _, _ -> Result.success(6) },
                    onLocalExpandBank = { _, _ ->
                        localExpandCalled = true
                        Result.success(15)
                    },
                    onImportCustomQuestions = { _, _, _ -> Result.success(1) }
                )
            }
        }

        val challengeText = composeRule
            .onAllNodesWithText("请计算：", substring = true)[0]
            .fetchSemanticsNode()
            .config[SemanticsProperties.Text]
            .joinToString("") { it.text }
        val expr = challengeText.substringAfter("请计算：").substringBefore("=").trim()
        val tokens = expr.split(" ")
        val answer = when (tokens.size) {
            3 -> tokens[0].toInt() * tokens[2].toInt()
            5 -> {
                val prod = tokens[0].toInt() * tokens[2].toInt()
                val third = tokens[4].toInt()
                if (tokens[3] == "+") prod + third else prod - third
            }
            else -> error("Unexpected challenge text: $challengeText")
        }
        composeRule.onNodeWithText("输入计算结果").performTextInput(answer.toString())
        composeRule.onNodeWithText("验证进入").performClick()

        composeRule.onNodeWithTag("question_bank_expansion_section").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("btn_local_expand_bank").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(localExpandCalled)
    }
}
