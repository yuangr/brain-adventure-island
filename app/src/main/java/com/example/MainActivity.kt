package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DynamicQuestionEngine
import com.example.data.QuestionRepository
import com.example.data.db.toDomainModel
import com.example.model.AiProviderPreset
import com.example.model.AiVisionMode
import com.example.model.Question
import com.example.model.StageInfo
import com.example.ui.components.AchievementUnlockDialog
import com.example.ui.components.AiConfigDialog
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.DailyLimitLockDialog
import com.example.ui.components.EyeCareReminderDialog
import com.example.ui.components.ParentCenterDialog
import com.example.ui.screens.BadgeScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InteractiveTrainingScreen
import com.example.ui.screens.MatchingGameScreen
import com.example.ui.screens.MathBlitzScreen
import com.example.ui.screens.MistakesScreen
import com.example.ui.screens.PetScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.util.SoundPlayer
import com.example.util.TtsHelper
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class MainTab(val title: String, val iconEmoji: String) {
    HOME("闯关地图", "🗺️"),
    STATS("统计看板", "📊"),
    PET("萌宠乐园", "🐾"),
    BADGES("荣誉勋章", "🏆"),
    MISTAKES("错题本", "📖")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp(mainViewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val progressManager by mainViewModel.progressManager.collectAsState()
    val profiles by mainViewModel.profiles.collectAsState()
    val activeProfile by mainViewModel.activeProfile.collectAsState()
    val parentSettings by mainViewModel.parentSettings.collectAsState()
    val aiConfig by mainViewModel.aiConfig.collectAsState()
    val webDavConfig by mainViewModel.webDavConfig.collectAsState()
    val todayStudiedMinutes by mainViewModel.todayStudiedMinutes.collectAsState()
    val totalQuestionCount by mainViewModel.totalQuestionCount.collectAsState()
    val expandedQuestionCount by mainViewModel.expandedQuestionCount.collectAsState()
    val scope = rememberCoroutineScope()
    val soundPlayer = remember { SoundPlayer(context) }
    val ttsHelper = remember { TtsHelper(context) }
    val questionDbRepository = mainViewModel.questionDbRepository

    val currentGrade by progressManager.currentGrade.collectAsState()
    val currentSubject by progressManager.currentSubject.collectAsState()
    val mascot by progressManager.mascot.collectAsState()
    val coins by progressManager.coins.collectAsState()
    val diamonds by progressManager.diamonds.collectAsState()
    val badges by progressManager.badges.collectAsState()
    val mistakes by progressManager.mistakes.collectAsState()
    val shopItems by progressManager.shopItems.collectAsState()
    val checkInState by progressManager.checkInState.collectAsState()
    val audioSettings by progressManager.audioSettings.collectAsState()
    val maxStreak by progressManager.maxStreak.collectAsState()
    val consecutiveStreak by progressManager.consecutiveCorrectStreak.collectAsState()
    val newlyUnlockedBadge by progressManager.newlyUnlockedBadge.collectAsState()
    val dailyChallengeTask by progressManager.dailyChallengeTask.collectAsState()
    val progressVersion by progressManager.progressVersion.collectAsState()
    val powerUpCounts by progressManager.powerUpCounts.collectAsState()
    val mathBlitzBestScore by progressManager.mathBlitzBestScore.collectAsState()

    val latestAudioSettings by rememberUpdatedState(audioSettings)
    var isForeground by remember { mutableStateOf(true) }
    var studiedMinutes by remember { mutableIntStateOf(0) }
    var showEyeCareDialog by remember { mutableStateOf(false) }
    var dailyLimitBypassedUntil by remember { mutableIntStateOf(0) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    isForeground = false
                    soundPlayer.stopBgm()
                }
                Lifecycle.Event.ON_START -> {
                    isForeground = true
                    if (latestAudioSettings.bgmEnabled) {
                        soundPlayer.startBgm()
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundPlayer.release()
            ttsHelper.release()
        }
    }

    LaunchedEffect(parentSettings.eyeCareMinutes, parentSettings.dailyLimitMinutes) {
        var elapsedSecs = 0
        while (true) {
            delay(60_000L)
            if (isForeground) {
                mainViewModel.addStudiedMinutes(1)
                if (parentSettings.eyeCareMinutes > 0) {
                    elapsedSecs += 60
                    val mins = elapsedSecs / 60
                    if (mins >= parentSettings.eyeCareMinutes) {
                        studiedMinutes = mins
                        showEyeCareDialog = true
                        elapsedSecs = 0
                    }
                }
            }
        }
    }

    var showCheckInDialog by remember(progressManager) { mutableStateOf(!progressManager.hasCheckedInToday()) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showParentCenterDialog by remember { mutableStateOf(false) }
    var showAiConfigDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var activeQuizStage by remember { mutableStateOf<StageInfo?>(null) }
    var isDailyChallengeActive by remember { mutableStateOf(false) }
    var isMathBlitzActive by remember { mutableStateOf(false) }
    var isMatchingGameActive by remember { mutableStateOf(false) }
    var isUnlimitedPracticeActive by remember { mutableStateOf(false) }
    var unlimitedQuestions by remember { mutableStateOf<List<Question>>(emptyList()) }
    var unlimitedRoundKey by remember { mutableIntStateOf(0) }
    var isInteractiveTrainingActive by remember { mutableStateOf(false) }
    var isRefreshingAiDaily by remember { mutableStateOf(false) }

    // Synchronize SoundPlayer & TtsHelper with persisted AudioSettings
    LaunchedEffect(audioSettings) {
        soundPlayer.updateSettings(audioSettings)
        ttsHelper.isEnabled = audioSettings.ttsEnabled
        if (audioSettings.bgmEnabled) {
            soundPlayer.startBgm()
        } else {
            soundPlayer.stopBgm()
        }
    }

    if (showEyeCareDialog) {
        EyeCareReminderDialog(
            minutesStudied = studiedMinutes,
            onContinue = { showEyeCareDialog = false }
        )
    }

    val activeDailyLimit = maxOf(parentSettings.dailyLimitMinutes, dailyLimitBypassedUntil)
    if (parentSettings.dailyLimitMinutes > 0 && todayStudiedMinutes >= activeDailyLimit && !showParentCenterDialog) {
        DailyLimitLockDialog(
            studiedMinutes = todayStudiedMinutes,
            limitMinutes = parentSettings.dailyLimitMinutes,
            onUnlockExtra15Minutes = {
                dailyLimitBypassedUntil = todayStudiedMinutes + 15
            }
        )
    }

    if (showAiConfigDialog) {
        AiConfigDialog(
            currentConfig = aiConfig,
            aiTutorService = mainViewModel.aiTutorService,
            onSaveConfig = { updated -> mainViewModel.updateAiConfig(updated) },
            onDismiss = { showAiConfigDialog = false }
        )
    }

    if (showParentCenterDialog) {
        val presetName = AiProviderPreset.fromId(aiConfig.presetId).displayName
        val vPresetName = AiProviderPreset.fromId(aiConfig.visionPresetId).displayName
        val primaryModelName = aiConfig.model.ifBlank { "默认模型" }
        val aiSummary = when {
            aiConfig.isConfigured && aiConfig.visionMode == AiVisionMode.DEDICATED_PROVIDER && aiConfig.isVisionConfigured ->
                "文本：$presetName($primaryModelName) ｜ 识图：$vPresetName(${aiConfig.visionModel.ifBlank { "默认" }})"
            aiConfig.isConfigured && aiConfig.visionMode == AiVisionMode.SAME_PROVIDER_MODEL ->
                "$presetName · 文本:$primaryModelName ｜ 识图:${aiConfig.visionModel.ifBlank { primaryModelName }}"
            aiConfig.isConfigured && !aiConfig.isEffectiveVisionSupported ->
                "已配置：$presetName · $primaryModelName（纯文本，未配识图）"
            aiConfig.isConfigured ->
                "已配置：$presetName · $primaryModelName（文本+识图）"
            aiConfig.isVisionConfigured ->
                "已配置识图：$vPresetName · ${aiConfig.visionModel.ifBlank { "默认" }}"
            else ->
                "未配置 API Key · 当前使用本地离线变式题库"
        }
        ParentCenterDialog(
            profiles = profiles,
            activeProfile = activeProfile,
            parentSettings = parentSettings,
            weeklyReportText = progressManager.generateWeeklyReportText(),
            onSwitchProfile = { profileId -> mainViewModel.switchProfile(profileId) },
            onCreateProfile = { name, emoji, gradeNum -> mainViewModel.createProfile(name, emoji, gradeNum) },
            onUpdateParentSettings = { updated -> mainViewModel.updateParentSettings(updated) },
            onDismiss = { showParentCenterDialog = false },
            aiConfigSummary = aiSummary,
            onOpenAiConfig = { showAiConfigDialog = true },
            onExportBackup = { mainViewModel.exportAllBackupJson() },
            onImportBackup = { raw -> mainViewModel.importAllBackupJson(raw) },
            todayStudiedMinutes = todayStudiedMinutes,
            webDavConfig = webDavConfig,
            onSaveWebDavConfig = { cfg -> mainViewModel.updateWebDavConfig(cfg) },
            onTestWebDav = { cfg -> mainViewModel.webDavSyncService.testConnection(cfg) },
            onUploadWebDav = { mainViewModel.syncUploadToWebDav() },
            onDownloadWebDav = { mainViewModel.syncRestoreFromWebDav() },
            currentVersionName = BuildConfig.VERSION_NAME,
            onCheckUpdate = { mainViewModel.updateCheckerService.checkLatestRelease(BuildConfig.VERSION_NAME) },
            totalQuestionCount = totalQuestionCount,
            expandedQuestionCount = expandedQuestionCount,
            defaultExpandGrade = currentGrade.gradeNumber,
            defaultExpandSubject = currentSubject,
            onAiExpandBank = { g, s -> mainViewModel.expandQuestionBankWithAi(g, s) },
            onLocalExpandBank = { g, s -> mainViewModel.expandQuestionBankLocally(g, s) },
            onImportCustomQuestions = { json, g, s -> mainViewModel.importCustomQuestionsJson(json, g, s) }
        )
    }

    // Audio & Game Settings Dialog
    if (showSettingsDialog) {
        com.example.ui.components.SettingsDialog(
            currentSettings = audioSettings,
            soundPlayer = soundPlayer,
            onSaveSettings = { newSettings ->
                progressManager.updateAudioSettings(newSettings)
            },
            onDismiss = { showSettingsDialog = false },
            onOpenParentCenter = {
                showSettingsDialog = false
                showParentCenterDialog = true
            }
        )
    }

    // Daily Check-in Dialog
    if (showCheckInDialog) {
        DailyCheckInDialog(
            checkInState = checkInState,
            onClaimCheckIn = {
                val res = progressManager.claimDailyCheckIn()
                if (res != null) {
                    soundPlayer.playChestOpen()
                }
                res
            },
            onDismiss = { showCheckInDialog = false }
        )
    }

    // Achievement Awarding Dialog
    if (newlyUnlockedBadge != null) {
        AchievementUnlockDialog(
            badge = newlyUnlockedBadge!!,
            soundPlayer = soundPlayer,
            onDismiss = {
                progressManager.dismissNewlyUnlockedBadge()
            }
        )
    }

    // If currently in a Quiz
    if (activeQuizStage != null) {
        val stage = activeQuizStage!!
        val fallbackQuestions = remember(stage.grade, stage.subject, stage.levelNumber) {
            QuestionRepository.getQuestions(stage.grade, stage.subject, stage.levelNumber)
        }
        val dbEntities by questionDbRepository
            .getQuestionsForLevel(stage.grade, stage.subject, stage.levelNumber)
            .collectAsState(initial = emptyList())
        val questions = remember(dbEntities, fallbackQuestions, stage.grade, stage.subject, stage.levelNumber) {
            val base = if (dbEntities.isNotEmpty()) dbEntities.map { it.toDomainModel() } else fallbackQuestions
            DynamicQuestionEngine.generateStageSupplement(stage.grade, stage.subject, stage.levelNumber, base, minCount = 5)
        }

        LaunchedEffect(stage.grade, stage.subject, stage.levelNumber) {
            mainViewModel.maybeAutoExpandStageInBackground(stage.grade, stage.subject, stage.levelNumber)
        }

        key(stage.grade, stage.subject, stage.levelNumber) {
            QuizScreen(
                stageInfo = stage,
                questions = questions,
                mascot = mascot,
                soundPlayer = soundPlayer,
                consecutiveStreak = consecutiveStreak,
                onAnswerEvaluated = { isCorrect ->
                    progressManager.recordAnswerResult(isCorrect)
                },
                onSaveResult = { stars, earnedCoins, earnedExp ->
                    progressManager.saveStageResult(stage.grade, stage.subject, stage.levelNumber, stars, earnedCoins, earnedExp)
                },
                onRecordMistake = { mistake ->
                    progressManager.recordMistake(mistake)
                },
                onUseHintProgress = {
                    progressManager.updateBadgeProgress("use_hint", 1)
                },
                onOpenBonusChest = {
                    val bonus = Random.nextInt(30, 81)
                    progressManager.addCoins(bonus)
                    bonus
                },
                onExitQuiz = {
                    ttsHelper.stop()
                    activeQuizStage = null
                },
                onNextStage = {
                    val nextLevelNum = stage.levelNumber + 1
                    val nextStage = QuestionRepository.getStagesForGradeAndSubject(stage.grade, stage.subject)
                        .find { it.levelNumber == nextLevelNum }
                        ?.copy(
                            isUnlocked = progressManager.isStageUnlocked(stage.grade, stage.subject, nextLevelNum),
                            stars = progressManager.getStageStars(stage.grade, stage.subject, nextLevelNum)
                        )
                    activeQuizStage = nextStage
                },
                ttsHelper = ttsHelper,
                powerUpCounts = powerUpCounts,
                onUsePowerUp = { type -> progressManager.consumePowerUp(type) }
            )
        }
        return
    }

    // If currently in Daily Challenge
    if (isDailyChallengeActive) {
        DailyChallengeScreen(
            dailyTask = dailyChallengeTask,
            mascot = mascot,
            soundPlayer = soundPlayer,
            onCompleteChallenge = { score, correctCount ->
                progressManager.completeDailyChallenge(score, correctCount)
            },
            onNavigateToPet = {
                isDailyChallengeActive = false
                activeTab = MainTab.PET
            },
            onExit = {
                ttsHelper.stop()
                isDailyChallengeActive = false
            },
            ttsHelper = ttsHelper
        )
        return
    }

    // If currently in 60s Math Blitz
    if (isMathBlitzActive) {
        MathBlitzScreen(
            grade = currentGrade,
            bestScore = mathBlitzBestScore,
            soundPlayer = soundPlayer,
            onFinish = { score, correctCount ->
                progressManager.recordMathBlitzResult(score, correctCount)
            },
            onExit = {
                isMathBlitzActive = false
            }
        )
        return
    }

    // If currently in Poetry & Vocab Matching Game
    if (isMatchingGameActive) {
        MatchingGameScreen(
            grade = currentGrade,
            soundPlayer = soundPlayer,
            onComplete = { correctPairs ->
                progressManager.recordMatchingGameResult(correctPairs)
            },
            onExit = {
                isMatchingGameActive = false
            }
        )
        return
    }

    // If currently in Unlimited Dynamic Practice Mode
    if (isUnlimitedPracticeActive) {
        val dynStage = StageInfo(
            grade = currentGrade.gradeNumber,
            subject = currentSubject,
            levelNumber = 1,
            title = "♾️ 无限动态刷题 · 第${unlimitedRoundKey + 1}组",
            description = "${currentGrade.displayName}${currentSubject.displayName}实时出题训练",
            isUnlocked = true,
            stars = 0
        )
        key(unlimitedRoundKey, currentGrade, currentSubject) {
            QuizScreen(
                stageInfo = dynStage,
                questions = unlimitedQuestions,
                mascot = mascot,
                soundPlayer = soundPlayer,
                consecutiveStreak = consecutiveStreak,
                onAnswerEvaluated = { isCorrect ->
                    progressManager.recordAnswerResult(isCorrect)
                },
                onSaveResult = { _, earnedCoins, earnedExp ->
                    progressManager.addCoins(earnedCoins)
                    progressManager.addMascotExp(earnedExp)
                },
                onRecordMistake = { mistake ->
                    progressManager.recordMistake(mistake)
                },
                onUseHintProgress = {
                    progressManager.updateBadgeProgress("use_hint", 1)
                },
                onOpenBonusChest = {
                    val bonus = Random.nextInt(25, 65)
                    progressManager.addCoins(bonus)
                    bonus
                },
                onExitQuiz = {
                    ttsHelper.stop()
                    isUnlimitedPracticeActive = false
                },
                onNextStage = {
                    unlimitedRoundKey += 1
                    unlimitedQuestions = DynamicQuestionEngine.generateUnlimitedPracticeSet(
                        currentGrade.gradeNumber,
                        currentSubject,
                        count = 5
                    )
                },
                ttsHelper = ttsHelper,
                powerUpCounts = powerUpCounts,
                onUsePowerUp = { type -> progressManager.consumePowerUp(type) }
            )
        }
        return
    }

    // If currently in Interactive English Spelling/Speech & Chinese Poetry/Dictation
    if (isInteractiveTrainingActive) {
        InteractiveTrainingScreen(
            grade = currentGrade,
            soundPlayer = soundPlayer,
            ttsHelper = ttsHelper,
            onCompleteReward = { c, e ->
                progressManager.addCoins(c)
                progressManager.addMascotExp(e)
            },
            onExit = {
                ttsHelper.stop()
                isInteractiveTrainingActive = false
            }
        )
        return
    }

    // Secondary tab BackHandler
    if (activeTab != MainTab.HOME) {
        BackHandler {
            activeTab = MainTab.HOME
        }
    }

    val isTabletLayout = LocalConfiguration.current.screenWidthDp >= 600

    val renderTabContent: @Composable () -> Unit = {
        when (activeTab) {
            MainTab.HOME -> {
                val stages = remember(currentGrade, currentSubject, progressVersion) {
                    QuestionRepository.getStagesForGradeAndSubject(currentGrade.gradeNumber, currentSubject).map {
                        it.copy(
                            isUnlocked = progressManager.isStageUnlocked(it.grade, it.subject, it.levelNumber),
                            stars = progressManager.getStageStars(it.grade, it.subject, it.levelNumber)
                        )
                    }
                }

                HomeScreen(
                    currentGrade = currentGrade,
                    currentSubject = currentSubject,
                    stages = stages,
                    mascot = mascot,
                    coins = coins,
                    diamonds = diamonds,
                    onSelectGrade = { progressManager.selectGrade(it) },
                    onSelectSubject = { progressManager.selectSubject(it) },
                    onStartStage = { activeQuizStage = it },
                    onNavigateToPet = { activeTab = MainTab.PET },
                    onNavigateToStats = { activeTab = MainTab.STATS },
                    hasCheckedInToday = checkInState.hasCheckedInToday,
                    onOpenCheckIn = { showCheckInDialog = true },
                    onOpenSettings = { showSettingsDialog = true },
                    badges = badges,
                    maxStreak = maxStreak,
                    onViewAllBadges = { activeTab = MainTab.BADGES },
                    dailyTask = dailyChallengeTask,
                    onStartDailyChallenge = { isDailyChallengeActive = true },
                    onStartMathBlitz = { isMathBlitzActive = true },
                    onStartMatchingGame = { isMatchingGameActive = true },
                    mathBlitzBestScore = mathBlitzBestScore,
                    dueMistakesCount = progressManager.getDueMistakesCount(),
                    onNavigateToMistakes = { activeTab = MainTab.MISTAKES },
                    activeProfile = activeProfile,
                    onOpenParentCenter = { showParentCenterDialog = true },
                    onStartUnlimitedPractice = {
                        unlimitedQuestions = DynamicQuestionEngine.generateUnlimitedPracticeSet(
                            currentGrade.gradeNumber,
                            currentSubject,
                            count = 5
                        )
                        unlimitedRoundKey += 1
                        isUnlimitedPracticeActive = true
                    },
                    onStartInteractiveTraining = {
                        isInteractiveTrainingActive = true
                    },
                    onRefreshAiDailyChallenge = if (aiConfig.isConfigured) {
                        {
                            if (!isRefreshingAiDaily) {
                                isRefreshingAiDaily = true
                                scope.launch {
                                    val res = mainViewModel.loadOrGenerateAiDailyChallenge(forceRefresh = true)
                                    isRefreshingAiDaily = false
                                    val tip = res.getOrElse { it.message ?: "生成失败，已保留本地题库" }
                                    Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    } else null,
                    isRefreshingAiDaily = isRefreshingAiDaily
                )
            }
            MainTab.STATS -> {
                StatsScreen(
                    progressManager = progressManager,
                    mascot = mascot
                )
            }
            MainTab.PET -> {
                PetScreen(
                    mascot = mascot,
                    coins = coins,
                    shopItems = shopItems,
                    onSwitchSpecies = { progressManager.switchMascot(it) },
                    onEquipItem = { progressManager.equipItem(it) },
                    onBuyItem = { progressManager.buyShopItem(it) },
                    diamonds = diamonds,
                    powerUpCounts = powerUpCounts,
                    onFeedMascot = { progressManager.feedMascot() },
                    onPetMascot = { progressManager.petMascot() },
                    onBuyPowerUp = { progressManager.buyPowerUp(it) },
                    onOpenBlindBox = { progressManager.openDiamondBlindBox() }
                )
            }
            MainTab.BADGES -> {
                BadgeScreen(
                    badges = badges,
                    maxStreak = maxStreak
                )
            }
            MainTab.MISTAKES -> {
                MistakesScreen(
                    mistakes = mistakes,
                    soundPlayer = soundPlayer,
                    aiTutorService = mainViewModel.aiTutorService,
                    ttsHelper = ttsHelper,
                    onResolveMistake = {
                        progressManager.resolveMistake(it)
                        progressManager.updateBadgeProgress("review_mistake", 1)
                    },
                    onPracticeSuccessReward = {
                        progressManager.addCoins(20)
                        progressManager.addMascotExp(15)
                    },
                    onRecordNewMistake = { newItem ->
                        progressManager.recordMistake(newItem)
                    }
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (!isTabletLayout) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 6.dp,
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    MainTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        NavigationBarItem(
                            selected = isSelected,
                            onClick = { activeTab = tab },
                            icon = {
                                Text(
                                    text = tab.iconEmoji,
                                    fontSize = if (isSelected) 22.sp else 18.sp
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 11.sp,
                                    color = if (isSelected) PrimarySun else Color.Gray
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = PrimarySun.copy(alpha = 0.15f)
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isTabletLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                NavigationRail(
                    containerColor = Color.White,
                    header = {
                        Column(
                            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                            horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                        ) {
                            Text("🏝️", fontSize = 24.sp)
                            Text(
                                text = "冒险岛",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimarySun,
                                textAlign = TextAlign.Center
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxHeight()
                        .testTag("tablet_nav_rail")
                ) {
                    Spacer(modifier = Modifier.height(6.dp))
                    MainTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = { activeTab = tab },
                            icon = {
                                Text(
                                    text = tab.iconEmoji,
                                    fontSize = if (isSelected) 22.sp else 19.sp
                                )
                            },
                            label = {
                                Text(
                                    text = tab.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) PrimarySun else Color.Gray
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = PrimarySun.copy(alpha = 0.16f)
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                ) {
                    renderTabContent()
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                renderTabContent()
            }
        }
    }
}
