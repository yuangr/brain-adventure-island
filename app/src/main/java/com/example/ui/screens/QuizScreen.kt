package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Mascot
import com.example.model.MascotSpecies
import com.example.model.MistakeItem
import com.example.model.PowerUpType
import com.example.model.Question
import com.example.model.StageInfo
import com.example.model.Subject
import com.example.ui.components.HintDialog
import com.example.ui.components.MascotWidget
import com.example.ui.components.RewardDialog
import com.example.ui.components.ScratchpadOverlay
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectLight
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongLight
import com.example.ui.theme.WrongRed
import com.example.util.SoundPlayer
import com.example.util.TtsHelper
import kotlinx.coroutines.delay

/**
 * 核心答题闯关界面
 * 包含：
 * 1. 题目展示区（教材出处、题型标签单选/多选、题目内容、萌宠陪伴与锦囊提示）
 * 2. 单选/多选选项卡（自适应单选圆框/多选复选框，即时交互反馈）
 * 3. 底部栏目（当前关卡进度步进点与条、剩余时间倒计时栏目、提交/下一题操作按钮）
 */
@Composable
fun QuizScreen(
    stageInfo: StageInfo,
    questions: List<Question>,
    mascot: Mascot,
    soundPlayer: SoundPlayer,
    onSaveResult: (stars: Int, coins: Int, exp: Int) -> Unit,
    onRecordMistake: (MistakeItem) -> Unit,
    onUseHintProgress: () -> Unit,
    onOpenBonusChest: () -> Int,
    onExitQuiz: () -> Unit,
    consecutiveStreak: Int = 0,
    onAnswerEvaluated: (Boolean) -> Unit = {},
    onNextStage: (() -> Unit)? = null,
    ttsHelper: TtsHelper? = null,
    powerUpCounts: Map<PowerUpType, Int> = emptyMap(),
    onUsePowerUp: (PowerUpType) -> Boolean = { false }
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    val currentQuestion = questions.getOrNull(currentIndex)

    // 单选题选中的单个索引
    var selectedSingleIndex by remember { mutableStateOf<Int?>(null) }
    // 多选题选中的多个索引集合
    var selectedMultipleIndices by remember { mutableStateOf<Set<Int>>(emptySet()) }

    var isAnswerSubmitted by remember { mutableStateOf(false) }
    var correctCount by remember { mutableIntStateOf(0) }
    var isTimeExpired by remember { mutableStateOf(false) }

    // 每题独立的45秒倒计时
    val questionTimeLimitSeconds = 45
    var retryVersion by remember { mutableIntStateOf(0) }
    var remainingSeconds by remember(currentIndex, retryVersion) { mutableIntStateOf(questionTimeLimitSeconds) }

    // 记录各题答题正确状态（用于底部关卡进度点指示：true=对, false=错, null=未答）
    val questionResults = remember { mutableStateMapOf<Int, Boolean>() }

    // 提示状态
    val questionHintLevels = remember { mutableStateMapOf<String, Int>() }
    var showHintDialog by remember { mutableStateOf(false) }

    // 弹窗状态
    var showExitConfirmDialog by remember { mutableStateOf(false) }
    var showRewardDialog by remember { mutableStateOf(false) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var settledCoins by remember { mutableIntStateOf(0) }
    var settledExp by remember { mutableIntStateOf(0) }

    // 道具与守护兽技能状态
    var shieldArmed by remember(currentIndex, retryVersion) { mutableStateOf(false) }
    var doubleRewardArmed by remember(retryVersion) { mutableStateOf(false) }
    var shieldNotice by remember(currentIndex, retryVersion) { mutableStateOf<String?>(null) }

    // 妙妙喵英语专长：自动免费解锁第1层提示
    LaunchedEffect(currentQuestion?.id, mascot.species) {
        if (currentQuestion != null &&
            mascot.species == MascotSpecies.KITTY &&
            stageInfo.subject == Subject.ENGLISH &&
            (questionHintLevels[currentQuestion.id] ?: 0) == 0
        ) {
            questionHintLevels[currentQuestion.id] = 1
        }
    }

    val currentHintCount = currentQuestion?.let { questionHintLevels[it.id] ?: 0 } ?: 0
    var showScratchpad by remember { mutableStateOf(false) }

    // 倒计时紧急告警呼吸动画
    val pulseAnim = remember { Animatable(1f) }
    LaunchedEffect(remainingSeconds <= 10 && !isAnswerSubmitted) {
        if (remainingSeconds <= 10 && !isAnswerSubmitted) {
            pulseAnim.animateTo(
                targetValue = 1.12f,
                animationSpec = infiniteRepeatable(
                    animation = tween(450, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            pulseAnim.snapTo(1f)
        }
    }

    // 题目倒计时逻辑（打开弹窗或提交答案后暂停）
    LaunchedEffect(currentIndex, retryVersion, isAnswerSubmitted, showHintDialog, showExitConfirmDialog, showRewardDialog, currentQuestion) {
        if (currentQuestion != null && !isAnswerSubmitted && !showHintDialog && !showExitConfirmDialog && !showRewardDialog) {
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds -= 1
            }
            if (remainingSeconds == 0 && !isAnswerSubmitted) {
                // 超时未作答，自动判错并展示解析
                isTimeExpired = true
                isAnswerSubmitted = true
                soundPlayer.playWrong()
                onAnswerEvaluated(false)
                questionResults[currentIndex] = false

                onRecordMistake(
                    MistakeItem(
                        questionId = currentQuestion.id,
                        questionText = currentQuestion.questionText,
                        textbookSource = currentQuestion.textbookSource,
                        studentWrongAnswer = "（答题超时）",
                        correctAnswer = if (currentQuestion.isMultipleChoice) {
                            currentQuestion.correctOptionIndices.joinToString("、") {
                                currentQuestion.options.getOrElse(it) { "" }
                            }
                        } else {
                            currentQuestion.options.getOrElse(currentQuestion.correctOptionIndex) { "" }
                        },
                        explanation = currentQuestion.hint3DetailedSolution,
                        timestamp = System.currentTimeMillis(),
                        subject = currentQuestion.subject,
                        options = currentQuestion.options,
                        correctOptionIndex = currentQuestion.correctOptionIndex,
                        isMultipleChoice = currentQuestion.isMultipleChoice,
                        correctOptionIndices = currentQuestion.correctOptionIndices
                    )
                )
            }
        }
    }

    BackHandler {
        showExitConfirmDialog = true
    }

    // 退出确认对话框
    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = { Text(text = "暂停闯关？", fontWeight = FontWeight.Bold) },
            text = { Text("现在退出将无法保存当前关卡的闯关进度哦，确定要返回地图吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirmDialog = false
                    onExitQuiz()
                }) {
                    Text("退出", color = WrongRed)
                }
            },
            dismissButton = {
                Button(
                    onClick = { showExitConfirmDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun)
                ) {
                    Text("继续答题")
                }
            }
        )
    }

    // 渐进式提示对话框
    if (showHintDialog && currentQuestion != null) {
        HintDialog(
            question = currentQuestion,
            unlockedHintCount = currentHintCount.coerceAtLeast(1),
            onUnlockNextHint = {
                val nextCount = (currentHintCount + 1).coerceAtMost(3)
                questionHintLevels[currentQuestion.id] = nextCount
                soundPlayer.playHint()
                onUseHintProgress()
            },
            onDismiss = { showHintDialog = false }
        )
    }

    // 关卡通关奖励结算弹窗
    if (showRewardDialog) {
        RewardDialog(
            stars = earnedStars,
            coinsEarned = settledCoins,
            expEarned = settledExp,
            onOpenChest = {
                soundPlayer.playChestOpen()
                onOpenBonusChest()
            },
            onNextLevel = {
                showRewardDialog = false
                if (onNextStage != null) {
                    onNextStage()
                } else {
                    onExitQuiz()
                }
            },
            onRetryLevel = {
                showRewardDialog = false
                currentIndex = 0
                selectedSingleIndex = null
                selectedMultipleIndices = emptySet()
                isAnswerSubmitted = false
                isTimeExpired = false
                correctCount = 0
                questionHintLevels.clear()
                questionResults.clear()
                retryVersion += 1
            },
            onBackToMap = {
                showRewardDialog = false
                onExitQuiz()
            },
            hasNextLevel = stageInfo.levelNumber < 5 && onNextStage != null
        )
    }

    Scaffold(
        topBar = {
            Surface(
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showExitConfirmDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("exit_quiz_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "退出闯关",
                            tint = PrimarySun
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stageInfo.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "部编版 · ${stageInfo.subject.displayName}学科闯关",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 连胜指示
                    if (consecutiveStreak > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFE0B2))
                                .border(1.dp, Color(0xFFFF9800), RoundedCornerShape(12.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("quiz_streak_indicator")
                        ) {
                            Text(
                                text = "🔥 连对 $consecutiveStreak",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }

                    // 草稿纸开关
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFF3E0))
                            .border(1.dp, PrimarySun.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { showScratchpad = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("btn_toggle_scratchpad")
                    ) {
                        Text(
                            text = "✏️ 草稿",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))

                    // 答对题数统计
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFFFF9C4))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${mascot.species.avatarEmoji} 答对: $correctCount",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF57F17)
                        )
                    }
                }
            }
        },
        bottomBar = {
            // ================= 3. 底部关卡进度与剩余时间栏目 =================
            Surface(
                color = Color.White,
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                border = BorderStroke(1.dp, Color(0xFFEEEEEE)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quiz_bottom_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // 关卡进度信息与剩余时间展示行
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 左侧：关卡进度与步进点指示
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "关卡进度",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "${currentIndex + 1} / ${questions.size}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = PrimarySun
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // 各题作答小圆点序列
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    questions.forEachIndexed { idx, _ ->
                                        val isCurrent = idx == currentIndex
                                        val status = questionResults[idx]
                                        val dotColor = when {
                                            status == true -> CorrectGreen
                                            status == false -> WrongRed
                                            isCurrent -> PrimarySun
                                            else -> Color(0xFFE0E0E0)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .size(if (isCurrent) 12.dp else 10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (status == true) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(8.dp)
                                                )
                                            } else if (status == false) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 右侧：剩余时间倒计时栏目
                        val isUrgent = remainingSeconds <= 10 && !isAnswerSubmitted
                        val timerBgColor = when {
                            isTimeExpired -> Color(0xFFFFEBEE)
                            isUrgent -> Color(0xFFFFEBEE)
                            isAnswerSubmitted -> Color(0xFFF5F5F5)
                            else -> Color(0xFFFFF8E1)
                        }
                        val timerTextColor = when {
                            isTimeExpired -> WrongRed
                            isUrgent -> WrongRed
                            isAnswerSubmitted -> Color.Gray
                            else -> Color(0xFFE65100)
                        }

                        Box(
                            modifier = Modifier
                                .scale(pulseAnim.value)
                                .clip(RoundedCornerShape(12.dp))
                                .background(timerBgColor)
                                .border(
                                    1.dp,
                                    if (isUrgent || isTimeExpired) WrongRed else Color(0xFFFFD54F),
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("quiz_timer_indicator"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (isUrgent) Icons.Default.Warning else Icons.Default.Timer,
                                    contentDescription = "剩余时间",
                                    tint = timerTextColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (isTimeExpired) "超时！" else "剩余 ${remainingSeconds}s",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = timerTextColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 进度条
                    LinearProgressIndicator(
                        progress = {
                            if (questions.isNotEmpty()) (currentIndex + 1).toFloat() / questions.size.toFloat() else 0f
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .testTag("bottom_progress_bar"),
                        color = PrimarySun,
                        trackColor = PrimarySun.copy(alpha = 0.2f)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // 交互主按钮：确认提交答案 或 下一题
                    val isMultiple = currentQuestion?.isMultipleChoice == true
                    val hasSelection = if (isMultiple) {
                        selectedMultipleIndices.isNotEmpty()
                    } else {
                        selectedSingleIndex != null
                    }

                    if (!isAnswerSubmitted) {
                        Button(
                            onClick = {
                                if (currentQuestion == null) return@Button

                                val isRight = if (isMultiple) {
                                    currentQuestion.isAnswerCorrect(selectedMultipleIndices)
                                } else {
                                    val sel = selectedSingleIndex ?: return@Button
                                    sel == currentQuestion.correctOptionIndex
                                }

                                if (!isRight && shieldArmed) {
                                    shieldArmed = false
                                    shieldNotice = "🛡️ 学霸护盾生效！已抵消本次错误并保住连胜，请再思考一次！"
                                    soundPlayer.playHint()
                                    return@Button
                                }

                                isAnswerSubmitted = true
                                shieldNotice = null
                                onAnswerEvaluated(isRight)
                                questionResults[currentIndex] = isRight

                                if (isRight) {
                                    correctCount += 1
                                    soundPlayer.playCorrect()
                                } else {
                                    soundPlayer.playWrong()
                                    // 错题收录进错题本
                                    val studentAnswerStr = if (isMultiple) {
                                        selectedMultipleIndices.sorted().joinToString("、") {
                                            currentQuestion.options.getOrElse(it) { "" }
                                        }
                                    } else {
                                        currentQuestion.options.getOrElse(selectedSingleIndex ?: 0) { "" }
                                    }

                                    val correctAnswerStr = if (isMultiple) {
                                        currentQuestion.correctOptionIndices.sorted().joinToString("、") {
                                            currentQuestion.options.getOrElse(it) { "" }
                                        }
                                    } else {
                                        currentQuestion.options.getOrElse(currentQuestion.correctOptionIndex) { "" }
                                    }

                                    onRecordMistake(
                                        MistakeItem(
                                            questionId = currentQuestion.id,
                                            questionText = currentQuestion.questionText,
                                            textbookSource = currentQuestion.textbookSource,
                                            studentWrongAnswer = studentAnswerStr,
                                            correctAnswer = correctAnswerStr,
                                            explanation = currentQuestion.hint3DetailedSolution,
                                            timestamp = System.currentTimeMillis(),
                                            subject = currentQuestion.subject,
                                            options = currentQuestion.options,
                                            correctOptionIndex = currentQuestion.correctOptionIndex,
                                            isMultipleChoice = currentQuestion.isMultipleChoice,
                                            correctOptionIndices = currentQuestion.correctOptionIndices
                                        )
                                    )
                                }
                            },
                            enabled = hasSelection && !isTimeExpired,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("submit_answer_button")
                        ) {
                            Text(
                                text = when {
                                    isTimeExpired -> "已超时（进入解析）"
                                    isMultiple && hasSelection -> "确认提交 (已选${selectedMultipleIndices.size}项)"
                                    isMultiple -> "请选择一个或多个选项"
                                    hasSelection -> "确认提交答案"
                                    else -> "请先选择一个答案"
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Button(
                            onClick = {
                                if (currentIndex < questions.size - 1) {
                                    currentIndex += 1
                                    selectedSingleIndex = null
                                    selectedMultipleIndices = emptySet()
                                    isAnswerSubmitted = false
                                    isTimeExpired = false
                                } else {
                                    // 关卡全部完成，评定通关星级
                                    val accuracy = correctCount.toFloat() / questions.size.toFloat()
                                    earnedStars = when {
                                        accuracy >= 0.99f -> 3
                                        accuracy >= 0.5f -> 2
                                        correctCount > 0 -> 1
                                        else -> 0
                                    }
                                    if (earnedStars > 0) {
                                        soundPlayer.playVictory()
                                    }
                                    val rawCoins = if (earnedStars > 0) 80 + earnedStars * 20 else 0
                                    val rawExp = if (earnedStars > 0) 40 + earnedStars * 15 else 10
                                    val coinMultiplier = (if (mascot.species == MascotSpecies.FAWN && stageInfo.subject == Subject.MATH) 1.2f else 1f) *
                                        (if (doubleRewardArmed) 2f else 1f)
                                    val expMultiplier = (if (mascot.species == MascotSpecies.RABBIT && stageInfo.subject == Subject.CHINESE) 1.2f else 1f) *
                                        (if (mascot.moodScore >= 80) 1.1f else 1f) *
                                        (if (doubleRewardArmed) 2f else 1f)
                                    settledCoins = (rawCoins * coinMultiplier).toInt()
                                    settledExp = (rawExp * expMultiplier).toInt()
                                    onSaveResult(earnedStars, settledCoins, settledExp)
                                    showRewardDialog = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("next_question_button")
                        ) {
                            Text(
                                text = if (currentIndex < questions.size - 1) "下一题 ➡️" else "查看通关奖励 🏆",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (currentQuestion == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("暂无题目数据")
            }
            return@Scaffold
        }

        val isMultiple = currentQuestion.isMultipleChoice
        val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600

        val questionPane: @Composable () -> Unit = {
            // ================= 1. 题目展示区 =================
            // 题型标签与出处栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 单选 / 多选 醒目标签
                    val badgeColor = if (isMultiple) Color(0xFF7E57C2) else Color(0xFF0288D1)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(badgeColor.copy(alpha = 0.15f))
                            .border(1.dp, badgeColor.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("question_type_badge")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (isMultiple) "☑️" else "🔘",
                                fontSize = 11.sp
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isMultiple) "多选题" else "单选题",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = badgeColor
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // 科目与教材出处
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFEEEEEE))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "📚 ${currentQuestion.textbookSource}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // 渐进式提示按钮
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(JoyYellow.copy(alpha = 0.25f))
                        .border(1.5.dp, JoyYellow, RoundedCornerShape(12.dp))
                        .clickable {
                            if (currentHintCount == 0) {
                                questionHintLevels[currentQuestion.id] = 1
                                onUseHintProgress()
                                soundPlayer.playHint()
                            }
                            showHintDialog = true
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("request_hint_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "提示与帮助",
                            tint = Color(0xFFF57F17),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (currentHintCount == 0) "💡 提示" else "💡 锦囊 ($currentHintCount/3)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF57F17)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 萌宠学科专长提示条
            if (mascot.species.perkSubject == stageInfo.subject || mascot.moodScore >= 80) {
                val perkText = buildString {
                    if (mascot.species.perkSubject == stageInfo.subject) {
                        append("🐾 ${mascot.species.mascotName}专长激活：${mascot.species.perkDescription}")
                    }
                    if (mascot.moodScore >= 80) {
                        if (isNotEmpty()) append(" · ")
                        append("😊 心情极佳(经验+10%)")
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE8F5E9))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(text = perkText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CorrectGreen)
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // 萌宠伴读互动气泡
            MascotWidget(
                mascot = mascot,
                speechText = when {
                    isAnswerSubmitted && questionResults[currentIndex] == true -> "太厉害了！回答完全正确，继续冲刺全三星通关！🎉"
                    isAnswerSubmitted -> "别气馁！查看下方的详细知识点解析，把错题牢牢记在脑海里！💡"
                    isTimeExpired -> "时间到啦！不过别灰心，先看懂解析，下道题加快速度！⏱️"
                    isMultiple -> "这是一道多选题哦！仔细阅读每一个选项，请把所有符合题意的选项都选上！✨"
                    else -> "这是一道单选题，从4个选项中找出1个最准确的答案吧！加油！🐾"
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 核心题目卡片展示区
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                border = BorderStroke(1.5.dp, PrimarySun.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("question_card")
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "【${currentQuestion.title}】",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun,
                            modifier = Modifier.weight(1f)
                        )
                        if (ttsHelper != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SecondarySky.copy(alpha = 0.14f))
                                    .clickable {
                                        ttsHelper.speak(
                                            currentQuestion.questionText,
                                            isEnglish = currentQuestion.subject == Subject.ENGLISH
                                        )
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = "朗读题目",
                                        tint = SecondarySky,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(text = "朗读", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SecondarySky)
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        if (isMultiple) {
                            Text(
                                text = "多选：选出所有符合项",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7E57C2)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = currentQuestion.questionText,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 26.sp
                    )

                    // 锦囊线索生效提示条
                    if (currentHintCount >= 2 && currentQuestion.eliminatedOptionIndices.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFFDE7))
                                .border(1.dp, JoyYellow, RoundedCornerShape(10.dp))
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "🔍 智慧锦囊生效中：已为你排除明显干扰选项！",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 钻石辅助道具快捷栏
            if (!isAnswerSubmitted && powerUpCounts.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PowerUpType.entries.forEach { pType ->
                        val count = powerUpCounts[pType] ?: 0
                        val alreadyArmed = (pType == PowerUpType.SHIELD && shieldArmed) ||
                            (pType == PowerUpType.DOUBLE_REWARD && doubleRewardArmed)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (alreadyArmed) Color(0xFFE8F5E9)
                                    else if (count > 0) Color(0xFFE1F5FE)
                                    else Color(0xFFF5F5F5)
                                )
                                .border(
                                    1.dp,
                                    if (alreadyArmed) CorrectGreen else if (count > 0) DiamondBlue.copy(alpha = 0.5f) else Color(0xFFE0E0E0),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable(enabled = count > 0 && !alreadyArmed) {
                                    if (onUsePowerUp(pType)) {
                                        when (pType) {
                                            PowerUpType.TIME_EXTEND -> remainingSeconds += 15
                                            PowerUpType.SHIELD -> shieldArmed = true
                                            PowerUpType.DOUBLE_REWARD -> doubleRewardArmed = true
                                        }
                                        soundPlayer.playHint()
                                    }
                                }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (alreadyArmed) "${pType.iconEmoji} 已激活" else "${pType.iconEmoji} ${pType.displayName.take(2)} ($count)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (alreadyArmed) CorrectGreen else if (count > 0) Color(0xFF0277BD) else Color.Gray
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (shieldNotice != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFF8E1))
                        .border(1.dp, JoyYellow, RoundedCornerShape(10.dp))
                        .padding(8.dp)
                ) {
                    Text(text = shieldNotice!!, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        val optionsPane: @Composable () -> Unit = {
            // 多选提示辅导字
            if (isMultiple) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "点击选项卡进行勾选或取消：",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                    Text(
                        text = "已选 ${selectedMultipleIndices.size} 项",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedMultipleIndices.isNotEmpty()) Color(0xFF7E57C2) else Color.Gray
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // ================= 2. 单选/多选 选项卡列表 =================
            val optionLabels = listOf("A", "B", "C", "D", "E", "F")
            currentQuestion.options.forEachIndexed { optIndex, optionText ->
                val isEliminated = currentHintCount >= 2 && currentQuestion.eliminatedOptionIndices.contains(optIndex)

                val isSelected = if (isMultiple) {
                    selectedMultipleIndices.contains(optIndex)
                } else {
                    selectedSingleIndex == optIndex
                }

                val isCorrect = if (isMultiple) {
                    currentQuestion.correctOptionIndices.contains(optIndex)
                } else {
                    optIndex == currentQuestion.correctOptionIndex
                }

                // 多选题中漏选的情况
                val isMissed = isAnswerSubmitted && isMultiple && isCorrect && !isSelected

                val cardBg = when {
                    isAnswerSubmitted && isCorrect && isSelected -> CorrectLight
                    isAnswerSubmitted && !isCorrect && isSelected -> WrongLight
                    isAnswerSubmitted && isMissed -> Color(0xFFFFFDE7)
                    isSelected -> if (isMultiple) Color(0xFFEDE7F6) else PrimarySun.copy(alpha = 0.12f)
                    isEliminated -> Color(0xFFF5F5F5)
                    else -> Color.White
                }

                val borderCol = when {
                    isAnswerSubmitted && isCorrect && isSelected -> CorrectGreen
                    isAnswerSubmitted && !isCorrect && isSelected -> WrongRed
                    isAnswerSubmitted && isMissed -> Color(0xFFFF9800)
                    isSelected -> if (isMultiple) Color(0xFF7E57C2) else PrimarySun
                    isEliminated -> Color(0xFFE0E0E0)
                    else -> Color(0xFFE0E0E0)
                }

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = cardBg),
                    border = BorderStroke(if (isSelected || isAnswerSubmitted || isMissed) 2.dp else 1.dp, borderCol),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp)
                        .clickable(enabled = !isAnswerSubmitted && !isEliminated) {
                            if (isMultiple) {
                                selectedMultipleIndices = if (selectedMultipleIndices.contains(optIndex)) {
                                    selectedMultipleIndices - optIndex
                                } else {
                                    selectedMultipleIndices + optIndex
                                }
                            } else {
                                selectedSingleIndex = optIndex
                            }
                        }
                        .testTag("option_card_$optIndex")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 选项标记图标（单选圆圈 / 多选复选方框）
                        if (isMultiple) {
                            // 多选题复选框样式
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isAnswerSubmitted && isCorrect && isSelected -> CorrectGreen
                                            isAnswerSubmitted && !isCorrect && isSelected -> WrongRed
                                            isAnswerSubmitted && isMissed -> Color(0xFFFF9800)
                                            isSelected -> Color(0xFF7E57C2)
                                            isEliminated -> Color(0xFFBDBDBD)
                                            else -> Color(0xFFF0F0F0)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected || (isAnswerSubmitted && isCorrect)) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Text(
                                        text = optionLabels.getOrElse(optIndex) { "?" },
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.DarkGray
                                    )
                                }
                            }
                        } else {
                            // 单选题圆形样式
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isAnswerSubmitted && isCorrect -> CorrectGreen
                                            isAnswerSubmitted && isSelected && !isCorrect -> WrongRed
                                            isSelected -> PrimarySun
                                            isEliminated -> Color(0xFFBDBDBD)
                                            else -> Color(0xFFF0F0F0)
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = optionLabels.getOrElse(optIndex) { "?" },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected || (isAnswerSubmitted && isCorrect)) Color.White else Color.DarkGray
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        // 选项文本
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = optionText,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isEliminated) Color.Gray else MaterialTheme.colorScheme.onSurface,
                                textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None
                            )
                            if (isEliminated) {
                                Text(
                                    text = "（线索已排除）",
                                    fontSize = 11.sp,
                                    color = Color.Gray
                                )
                            }
                            if (isMissed) {
                                Text(
                                    text = "【未勾选的正确项】",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE65100)
                                )
                            }
                        }

                        // 答题结果图标反馈
                        if (isAnswerSubmitted) {
                            if (isCorrect && isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "正确",
                                    tint = CorrectGreen,
                                    modifier = Modifier.size(24.dp)
                                )
                            } else if (!isCorrect && isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "错误",
                                    tint = WrongRed,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 提交后的解析与知识点卡片
            AnimatedVisibility(visible = isAnswerSubmitted, enter = fadeIn()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F8FF)),
                    border = BorderStroke(1.dp, SecondarySky.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "📖 题目解析与学习要点",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = SecondarySky
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            val isUserAllRight = questionResults[currentIndex] == true
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isUserAllRight) CorrectLight else WrongLight)
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isUserAllRight) "回答完全正确" else if (isTimeExpired) "答题超时" else "回答有误",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUserAllRight) CorrectGreen else WrongRed
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentQuestion.hint3DetailedSolution.ifEmpty { "根据课本核心知识点，多加练习即可熟练掌握！" },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // 留白给底部栏
            Spacer(modifier = Modifier.height(16.dp))
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (isWideScreen && showScratchpad) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("quiz_tablet_scratchpad_split"),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        questionPane()
                        optionsPane()
                    }
                    ScratchpadOverlay(
                        onClose = { showScratchpad = false },
                        isSidePane = true,
                        modifier = Modifier
                            .weight(0.85f)
                            .fillMaxHeight()
                    )
                }
            } else if (isWideScreen) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        questionPane()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                    ) {
                        optionsPane()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                ) {
                    questionPane()
                    optionsPane()
                }
                if (showScratchpad) {
                    ScratchpadOverlay(onClose = { showScratchpad = false })
                }
            }
        }
    }
}
