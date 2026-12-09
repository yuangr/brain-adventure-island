package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.DailyChallengeRewardResult
import com.example.model.DailyChallengeTask
import com.example.model.Mascot
import com.example.model.Question
import com.example.model.Subject
import com.example.ui.components.MascotWidget
import com.example.ui.components.ScratchpadOverlay
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.util.SoundPlayer
import com.example.util.TtsHelper

@Composable
fun DailyChallengeScreen(
    dailyTask: DailyChallengeTask,
    mascot: Mascot,
    soundPlayer: SoundPlayer,
    onCompleteChallenge: (score: Int, correctCount: Int) -> DailyChallengeRewardResult,
    onNavigateToPet: () -> Unit,
    onExit: () -> Unit,
    ttsHelper: TtsHelper? = null
) {
    val questions = dailyTask.questions
    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedSingleAnswers = remember { mutableStateMapOf<Int, Int>() }
    val selectedMultipleAnswers = remember { mutableStateMapOf<Int, Set<Int>>() }
    var isAnswerSubmitted by remember { mutableStateOf(false) }
    var hintLevel by remember { mutableIntStateOf(0) } // 0..3

    // Tracking answers for each question: null = unanswered, true = correct, false = wrong
    val answerResults = remember {
        mutableStateListOf<Boolean?>().apply {
            repeat(questions.size) { add(null) }
        }
    }

    var completionResult by remember { mutableStateOf<DailyChallengeRewardResult?>(null) }
    var showCompletionDialog by remember { mutableStateOf(false) }
    var showScratchpad by remember { mutableStateOf(false) }

    val currentQuestion: Question? = questions.getOrNull(currentIndex)

    // Pulsing animation for the reward badge
    val pulseAnim = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        pulseAnim.animateTo(
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(
                animation = tween(900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            )
        )
    }

    // Victory dialog
    if (showCompletionDialog && completionResult != null) {
        val res = completionResult!!
        DailyChallengeVictoryDialog(
            result = res,
            onGoToPet = onNavigateToPet,
            onDismiss = {
                showCompletionDialog = false
                onExit()
            }
        )
    }

    val isWideScreen = LocalConfiguration.current.screenWidthDp >= 600
    val mainChallengeColumn: @Composable (Modifier) -> Unit = { containerMod ->
    Column(
        modifier = containerMod
            .background(Color(0xFFF9FBE7))
            .testTag("daily_challenge_screen")
    ) {
        // Top Header
        Card(
            shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onExit,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("daily_challenge_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = PrimarySun
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "⚡ 每日跨学科挑战",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimarySun
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFFFFF3E0))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "${dailyTask.streak}天连胜 🔥",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE65100)
                                    )
                                }
                            }
                            Text(
                                text = "今日任务：语文(2) + 数学(2) + 英语(2) 跨学科综合试炼",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFF3E0))
                                .border(1.dp, PrimarySun.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable { showScratchpad = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("btn_toggle_scratchpad")
                        ) {
                            Text("✏️ 草稿", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimarySun)
                        }
                        // Date Pill
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF5F5F5))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = dailyTask.date,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Rare Reward Teaser Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFF8E1), Color(0xFFFFECB3))
                            )
                        )
                        .border(1.dp, Color(0xFFFFCA28), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = dailyTask.rewardItem.iconEmoji,
                            fontSize = 20.sp,
                            modifier = Modifier.scale(pulseAnim.value)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "通关专属稀有大奖：【${dailyTask.rewardItem.name}】",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB78103)
                            )
                            Text(
                                text = "外加 🪙150 金币 · 💎8 钻石 · 🐾100 萌宠经验",
                                fontSize = 10.sp,
                                color = Color(0xFF8D6E63)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFFA000))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "稀有装扮",
                            fontSize = 9.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 6-step cross-subject progress indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    questions.forEachIndexed { idx, q ->
                        val isCurrent = idx == currentIndex
                        val isDone = answerResults.getOrNull(idx) != null
                        val isCorrect = answerResults.getOrNull(idx) == true
                        val subjectColor = Color(q.subject.colorHex)

                        val stepBg = when {
                            isDone && isCorrect -> Color(0xFF4CAF50)
                            isDone && !isCorrect -> Color(0xFFE53935)
                            isCurrent -> subjectColor
                            else -> Color(0xFFEEEEEE)
                        }

                        Card(
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = stepBg),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .clickable {
                                    if (isDone) {
                                        // Allow jumping to review answered questions with saved selection
                                        currentIndex = idx
                                        isAnswerSubmitted = true
                                        hintLevel = 0
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone && isCorrect) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else if (isDone && !isCorrect) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${q.subject.displayName.take(1)}${idx % 2 + 1}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) Color.White else Color.Gray
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Question Content Area
        if (currentQuestion != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Mascot speech encouragement
                val mascotCheer = when (currentQuestion.subject) {
                    Subject.CHINESE -> "第${currentIndex + 1}题是语文题！细心读题，联系部编版课文就能找出正确答案！"
                    Subject.MATH -> "第${currentIndex + 1}题是数学题！理清数量关系，在心里验算一下哦！"
                    Subject.ENGLISH -> "第${currentIndex + 1}题是英语题！大声朗读出来，注意词汇和日常交际用法！"
                }
                MascotWidget(
                    mascot = mascot,
                    speechText = mascotCheer
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Question Card
                val subjectColor = Color(currentQuestion.subject.colorHex)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Subject Chip & Question Type Badge
                            val isMultiple = currentQuestion.isMultipleChoice
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(subjectColor.copy(alpha = 0.12f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = currentQuestion.subject.iconEmoji, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${currentQuestion.subject.displayName} · 核心素养",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = subjectColor
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isMultiple) Color(0xFFEDE7F6) else Color(0xFFE3F2FD))
                                        .padding(horizontal = 6.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = if (isMultiple) "多选题" else "单选题",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isMultiple) Color(0xFF5E35B1) else Color(0xFF0288D1)
                                    )
                                }
                            }

                            // Progressive Hint Button & TTS Read Button
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (ttsHelper != null) {
                                    IconButton(
                                        onClick = {
                                            ttsHelper.speak(
                                                currentQuestion.questionText,
                                                isEnglish = currentQuestion.subject == Subject.ENGLISH
                                            )
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "朗读",
                                            tint = SecondarySky,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (hintLevel < 3) {
                                            hintLevel++
                                            soundPlayer.playHint()
                                        }
                                    },
                                    modifier = Modifier.testTag("daily_challenge_hint_button")
                                ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = "提示",
                                    tint = if (hintLevel > 0) Color(0xFFFFB300) else Color.Gray,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (hintLevel == 0) "💡 锦囊提示" else "💡 提示 (${hintLevel}/3)",
                                    fontSize = 12.sp,
                                    color = if (hintLevel > 0) Color(0xFFE65100) else Color.Gray
                                )
                            }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = currentQuestion.textbookSource,
                            fontSize = 11.sp,
                            color = Color.Gray
                        )

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentQuestion.questionText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 24.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // Hint Expander
                        AnimatedVisibility(visible = hintLevel > 0) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFFFFDE7))
                                    .border(1.dp, Color(0xFFFFF59D), RoundedCornerShape(12.dp))
                                    .padding(10.dp)
                            ) {
                                if (hintLevel >= 1) {
                                    Text(
                                        text = currentQuestion.hint1Knowledge,
                                        fontSize = 12.sp,
                                        color = Color(0xFF5D4037)
                                    )
                                }
                                if (hintLevel >= 2) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = currentQuestion.hint2Clue,
                                        fontSize = 12.sp,
                                        color = Color(0xFFE65100)
                                    )
                                }
                                if (hintLevel >= 3) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = currentQuestion.hint3DetailedSolution,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2E7D32)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Answer Options (A..F, supporting single and multiple choice)
                        val isMultiple = currentQuestion.isMultipleChoice
                        val currentSingleSel = selectedSingleAnswers[currentIndex]
                        val currentMultiSel = selectedMultipleAnswers[currentIndex] ?: emptySet()
                        val hasSelection = if (isMultiple) currentMultiSel.isNotEmpty() else currentSingleSel != null

                        val optionLabels = listOf("A", "B", "C", "D", "E", "F")
                        currentQuestion.options.forEachIndexed { optIndex, optionText ->
                            val isSelected = if (isMultiple) {
                                currentMultiSel.contains(optIndex)
                            } else {
                                currentSingleSel == optIndex
                            }
                            val isCorrectAnswer = if (isMultiple) {
                                currentQuestion.correctOptionIndices.contains(optIndex)
                            } else {
                                optIndex == currentQuestion.correctOptionIndex
                            }
                            val isMissed = isAnswerSubmitted && isMultiple && isCorrectAnswer && !isSelected
                            val isEliminated = hintLevel >= 2 && currentQuestion.eliminatedOptionIndices.contains(optIndex)

                            val optionBorderColor = when {
                                isAnswerSubmitted && isCorrectAnswer && (isSelected || !isMultiple) -> Color(0xFF4CAF50)
                                isAnswerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFE53935)
                                isMissed -> Color(0xFFFF9800)
                                isSelected -> if (isMultiple) Color(0xFF7E57C2) else subjectColor
                                isEliminated -> Color(0xFFE0E0E0)
                                else -> Color(0xFFE0E0E0)
                            }

                            val optionContainerColor = when {
                                isAnswerSubmitted && isCorrectAnswer && (isSelected || !isMultiple) -> Color(0xFFE8F5E9)
                                isAnswerSubmitted && isSelected && !isCorrectAnswer -> Color(0xFFFFEBEE)
                                isMissed -> Color(0xFFFFFDE7)
                                isSelected -> if (isMultiple) Color(0xFFEDE7F6) else subjectColor.copy(alpha = 0.1f)
                                isEliminated -> Color(0xFFF5F5F5)
                                else -> Color.White
                            }

                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = optionContainerColor),
                                border = BorderStroke(if (isSelected || isAnswerSubmitted || isMissed) 2.dp else 1.dp, optionBorderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 5.dp)
                                    .clickable(enabled = !isAnswerSubmitted && !isEliminated) {
                                        if (isMultiple) {
                                            val updated = if (currentMultiSel.contains(optIndex)) {
                                                currentMultiSel - optIndex
                                            } else {
                                                currentMultiSel + optIndex
                                            }
                                            selectedMultipleAnswers[currentIndex] = updated
                                        } else {
                                            selectedSingleAnswers[currentIndex] = optIndex
                                        }
                                    }
                                    .testTag("daily_challenge_option_$optIndex")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(if (isMultiple) RoundedCornerShape(8.dp) else CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> if (isMultiple) Color(0xFF7E57C2) else subjectColor
                                                    isMissed -> Color(0xFFFF9800)
                                                    else -> Color(0xFFF5F5F5)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isMultiple && (isSelected || isMissed)) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Text(
                                                text = optionLabels.getOrElse(optIndex) { "${optIndex + 1}" },
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) Color.White else Color.Gray
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = optionText,
                                            fontSize = 15.sp,
                                            color = if (isEliminated) Color.Gray else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (isMissed) {
                                            Text(
                                                text = "【未勾选的正确项】",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFE65100)
                                            )
                                        }
                                    }

                                    if (isEliminated && !isAnswerSubmitted) {
                                        Text(
                                            text = "【已排除】",
                                            fontSize = 10.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Submit / Next Question Action
                        if (!isAnswerSubmitted) {
                            Button(
                                onClick = {
                                    val chosenSet = if (isMultiple) currentMultiSel else currentSingleSel?.let { setOf(it) } ?: emptySet()
                                    if (chosenSet.isNotEmpty()) {
                                        isAnswerSubmitted = true
                                        val isCorrect = currentQuestion.isAnswerCorrect(chosenSet)
                                        answerResults[currentIndex] = isCorrect
                                        if (isCorrect) {
                                            soundPlayer.playCorrect()
                                        } else {
                                            soundPlayer.playWrong()
                                        }
                                    }
                                },
                                enabled = hasSelection,
                                colors = ButtonDefaults.buttonColors(containerColor = subjectColor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("daily_challenge_submit_button")
                            ) {
                                Text(
                                    text = if (isMultiple && hasSelection) "确认答案 (已选${currentMultiSel.size}项)" else if (isMultiple) "请选择所有正确选项" else "确认答案",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            // Question Answered Feedback & Next
                            val isCorrect = answerResults.getOrNull(currentIndex) == true
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (isCorrect) "🎉 太棒了，回答正确！" else "💡 别灰心，牢记错题要点！",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCorrect) Color(0xFF2E7D32) else Color(0xFFC62828)
                                )

                                val isLast = currentIndex == questions.size - 1
                                Button(
                                    onClick = {
                                        if (!isLast) {
                                            currentIndex++
                                            isAnswerSubmitted = answerResults.getOrNull(currentIndex) != null
                                            hintLevel = 0
                                        } else {
                                            // Finish Challenge!
                                            val correctCount = answerResults.count { it == true }
                                            val finalScore = if (questions.isNotEmpty()) ((correctCount.toFloat() / questions.size) * 100).toInt() else 0
                                            val res = onCompleteChallenge(finalScore, correctCount)
                                            completionResult = res
                                            showCompletionDialog = true
                                            soundPlayer.playVictory()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLast) PrimarySun else SecondarySky
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("daily_challenge_next_button")
                                ) {
                                    Text(
                                        text = if (isLast) "结算大奖 🏆" else "下一题 ❯",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        if (isWideScreen && showScratchpad) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF9FBE7))
                    .testTag("daily_tablet_scratchpad_split")
            ) {
                mainChallengeColumn(Modifier.weight(1.2f).fillMaxHeight())
                ScratchpadOverlay(
                    onClose = { showScratchpad = false },
                    isSidePane = true,
                    modifier = Modifier
                        .weight(0.8f)
                        .fillMaxHeight()
                        .padding(12.dp)
                )
            }
        } else {
            mainChallengeColumn(Modifier.fillMaxSize())
            if (showScratchpad) {
                ScratchpadOverlay(onClose = { showScratchpad = false })
            }
        }
    }
}

@Composable
fun DailyChallengeVictoryDialog(
    result: DailyChallengeRewardResult,
    onGoToPet: () -> Unit,
    onDismiss: () -> Unit
) {
    val isReviewMode = result.earnedCoins == 0 && result.earnedDiamonds == 0 && result.earnedExp == 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("daily_challenge_victory_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Celebration Icon
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color(0xFFFFD54F), Color(0xFFFF8F00))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = if (isReviewMode) "📖" else "👑", fontSize = 38.sp)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isReviewMode) "📖 今日挑战温故完成！" else "🎉 每日跨学科挑战通关！",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimarySun
                )

                Text(
                    text = "语数英融会贯通 · 本次得分 ${result.score} 分（答对 ${result.correctCount}/${result.totalCount} 题）",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (isReviewMode) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                        border = BorderStroke(1.5.dp, Color(0xFF81C784)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "今日挑战已完成 · 本次温故练习不重复发放奖励",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "当前连续挑战保持 ${result.streak} 天 🔥，明天记得继续来解锁更多稀有装扮！",
                                fontSize = 11.sp,
                                color = Color(0xFF558B2F),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    // Rare Dress-Up Showcase Card
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF8E1)),
                        border = BorderStroke(2.dp, Color(0xFFFFB300)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFFF6F00))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "✨ 荣获稀有限定装扮",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = result.rareItem.iconEmoji, fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = result.rareItem.name,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB78103)
                            )
                            Text(
                                text = result.rareItem.description,
                                fontSize = 11.sp,
                                color = Color(0xFF8D6E63),
                                textAlign = TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (result.isNewRareItemUnlocked) "【已放入萌宠背包，并自动佩戴！】" else "【已拥有该限定装扮，持续保持连胜！】",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF2E7D32)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bonus currencies
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F8E9))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🪙 金币 +${result.earnedCoins}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "💎 钻石 +${result.earnedDiamonds}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0288D1)
                        )
                        Text(
                            text = "🐾 经验 +${result.earnedExp}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2E7D32)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons
                Button(
                    onClick = onGoToPet,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("victory_go_to_pet_button")
                ) {
                    Text(
                        text = "立即去萌宠小屋装扮 🐾",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("victory_close_button")
                ) {
                    Text(
                        text = "返回闯关地图 🗺️",
                        fontSize = 13.sp,
                        color = Color.Gray
                    )
                }
            }
        }
    }
}
