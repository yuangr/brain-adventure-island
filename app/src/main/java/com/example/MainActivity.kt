package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.ProgressManager
import com.example.data.QuestionRepository
import com.example.data.db.AppDatabase
import com.example.data.db.QuestionDbRepository
import com.example.data.db.toDomainModel
import com.example.model.StageInfo
import com.example.ui.components.AchievementUnlockDialog
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.screens.BadgeScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MistakesScreen
import com.example.ui.screens.PetScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.util.SoundPlayer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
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
fun MainApp() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val progressManager = remember { ProgressManager(context) }
    val soundPlayer = remember { SoundPlayer(context) }
    val appDatabase = remember { AppDatabase.getDatabase(context) }
    val questionDbRepository = remember { QuestionDbRepository(appDatabase.questionDao()) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            AppDatabase.populateDatabase(appDatabase.questionDao())
        }
    }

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

    val latestAudioSettings by rememberUpdatedState(audioSettings)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> soundPlayer.stopBgm()
                Lifecycle.Event.ON_START -> {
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
        }
    }

    var showCheckInDialog by remember { mutableStateOf(!progressManager.hasCheckedInToday()) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var activeQuizStage by remember { mutableStateOf<StageInfo?>(null) }
    var isDailyChallengeActive by remember { mutableStateOf(false) }

    // Synchronize SoundPlayer with persisted AudioSettings and start BGM if enabled
    androidx.compose.runtime.LaunchedEffect(audioSettings) {
        soundPlayer.updateSettings(audioSettings)
        if (audioSettings.bgmEnabled) {
            soundPlayer.startBgm()
        } else {
            soundPlayer.stopBgm()
        }
    }

    // Audio & Game Settings Dialog
    if (showSettingsDialog) {
        com.example.ui.components.SettingsDialog(
            currentSettings = audioSettings,
            soundPlayer = soundPlayer,
            onSaveSettings = { newSettings ->
                progressManager.updateAudioSettings(newSettings)
            },
            onDismiss = { showSettingsDialog = false }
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
        val questions = remember(dbEntities, fallbackQuestions) {
            if (dbEntities.isNotEmpty()) dbEntities.map { it.toDomainModel() } else fallbackQuestions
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
                }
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
                isDailyChallengeActive = false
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

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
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
                        onStartDailyChallenge = { isDailyChallengeActive = true }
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
                        onBuyItem = { progressManager.buyShopItem(it) }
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
                        onResolveMistake = {
                            progressManager.resolveMistake(it)
                            progressManager.updateBadgeProgress("review_mistake", 1)
                        },
                        onPracticeSuccessReward = {
                            progressManager.addCoins(20)
                            progressManager.addMascotExp(15)
                        }
                    )
                }
            }
        }
    }
}
