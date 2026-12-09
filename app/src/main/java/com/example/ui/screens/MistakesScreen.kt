package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AiTutorService
import com.example.data.QuestionRepository
import com.example.model.MistakeItem
import com.example.model.Question
import com.example.model.Subject
import com.example.ui.components.HintDialog
import com.example.ui.components.PhotoCropDialog
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectLight
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongLight
import com.example.ui.theme.WrongRed
import com.example.util.SoundPlayer
import com.example.util.TtsHelper

@Composable
fun MistakesScreen(
    mistakes: List<MistakeItem>,
    soundPlayer: SoundPlayer? = null,
    aiTutorService: AiTutorService? = null,
    ttsHelper: TtsHelper? = null,
    onResolveMistake: (String) -> Unit,
    onPracticeSuccessReward: () -> Unit = {},
    onRecordNewMistake: ((MistakeItem) -> Unit)? = null
) {
    val resolvedAiTutor = remember(aiTutorService) { aiTutorService ?: AiTutorService() }

    var selectedSubjectFilter by remember { mutableStateOf<Subject?>(null) }
    var showOnlyUnresolved by remember { mutableStateOf(false) }
    var showOnlyDue by remember { mutableStateOf(false) }

    // Practice session state
    var practiceList by remember { mutableStateOf<List<MistakeItem>?>(null) }
    var singlePracticingItem by remember { mutableStateOf<MistakeItem?>(null) }
    var aiVariantTargetItem by remember { mutableStateOf<MistakeItem?>(null) }
    var showQuickAddDialog by remember { mutableStateOf(false) }

    val nowMs = System.currentTimeMillis()
    val dueCount = remember(mistakes, nowMs) {
        mistakes.count { !it.isResolved || (it.reviewStage in 1..3 && it.nextReviewAt <= nowMs) }
    }

    // Filtered list
    val filteredMistakes = remember(mistakes, selectedSubjectFilter, showOnlyUnresolved, showOnlyDue, nowMs) {
        mistakes.filter { item ->
            val matchSubject = selectedSubjectFilter == null || item.subject == selectedSubjectFilter
            val isDue = !item.isResolved || (item.reviewStage in 1..3 && item.nextReviewAt <= nowMs)
            val matchStatus = when {
                showOnlyDue -> isDue
                showOnlyUnresolved -> !item.isResolved
                else -> true
            }
            matchSubject && matchStatus
        }
    }

    val totalCount = mistakes.size
    val resolvedCount = mistakes.count { it.isResolved }
    val unresolvedCount = totalCount - resolvedCount
    val masteryRate = if (totalCount > 0) (resolvedCount.toFloat() / totalCount.toFloat()) * 100f else 100f

    // Single item re-practice modal
    if (singlePracticingItem != null) {
        val item = singlePracticingItem!!
        MistakePracticeDialog(
            mistakeItem = item,
            soundPlayer = soundPlayer,
            onSuccess = {
                onResolveMistake(item.questionId)
                onPracticeSuccessReward()
                singlePracticingItem = null
            },
            onDismiss = { singlePracticingItem = null }
        )
    }

    // AI Variant + Targeted Diagnosis modal
    if (aiVariantTargetItem != null) {
        val item = aiVariantTargetItem!!
        AiVariantPracticeDialog(
            mistakeItem = item,
            aiTutorService = resolvedAiTutor,
            soundPlayer = soundPlayer,
            ttsHelper = ttsHelper,
            onSuccess = {
                onResolveMistake(item.questionId)
                onPracticeSuccessReward()
                aiVariantTargetItem = null
            },
            onDismiss = { aiVariantTargetItem = null }
        )
    }

    // Photo / Quick-Add custom mistake modal
    if (showQuickAddDialog) {
        QuickAddMistakeDialog(
            aiTutorService = resolvedAiTutor,
            onSaveMistake = { newItem ->
                onRecordNewMistake?.invoke(newItem)
                showQuickAddDialog = false
            },
            onDismiss = { showQuickAddDialog = false }
        )
    }

    // Batch practice session dialog
    if (practiceList != null) {
        val list = practiceList!!
        BatchPracticeDialog(
            items = list,
            soundPlayer = soundPlayer,
            onResolveItem = { qId ->
                onResolveMistake(qId)
                onPracticeSuccessReward()
            },
            onDismiss = { practiceList = null }
        )
    }

    val isWideMistakes = LocalConfiguration.current.screenWidthDp >= 600

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("mistakes_screen")
    ) {
        item {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "📖 智慧错题本 · 艾宾浩斯复习",
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "自动记录错题 · 遗忘曲线记忆 · AI 智能变式精炼",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (onRecordNewMistake != null) {
                    OutlinedButton(
                        onClick = { showQuickAddDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .padding(end = 6.dp)
                            .testTag("btn_quick_add_mistake")
                    ) {
                        Text(text = "📷 录错题", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimarySun)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(JoyYellow.copy(alpha = 0.2f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "掌握率 ${(masteryRate).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE65100)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Stats KPI Banner Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEEEEEE)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "累计记录", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$totalCount 题", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color(0xFFEEEEEE)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "待攻克", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$unresolvedCount 题", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = WrongRed)
                        }
                        Box(modifier = Modifier.width(1.dp).height(30.dp).background(Color(0xFFEEEEEE)))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "已掌握", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(text = "$resolvedCount 题", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CorrectGreen)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Progress bar
                    LinearProgressIndicator(
                        progress = { if (totalCount > 0) resolvedCount.toFloat() / totalCount.toFloat() else 1f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = CorrectGreen,
                        trackColor = Color(0xFFFFEBEE)
                    )

                    // Start Batch Practice CTA Button
                    if (unresolvedCount > 0) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val pendingList = mistakes.filter { !it.isResolved }
                                if (pendingList.isNotEmpty()) {
                                    practiceList = pendingList
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("start_batch_practice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "🚀 开始错题强化练习（$unresolvedCount 题待攻克）",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Subject Filter Tabs
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    FilterChip(
                        title = "全部学科",
                        isSelected = selectedSubjectFilter == null,
                        onClick = { selectedSubjectFilter = null }
                    )
                }
                items(Subject.entries) { subj ->
                    FilterChip(
                        title = "${subj.iconEmoji} ${subj.displayName}",
                        isSelected = selectedSubjectFilter == subj,
                        onClick = { selectedSubjectFilter = subj }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Status Filter Row (All vs Pending)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "错题清单（共 ${filteredMistakes.size} 题）",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showOnlyDue) Color(0xFFFFF3E0) else Color(0xFFF0F0F0))
                            .clickable {
                                showOnlyDue = !showOnlyDue
                                if (showOnlyDue) showOnlyUnresolved = false
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("chip_due_review")
                    ) {
                        Text(
                            text = if (showOnlyDue) "✓ ⏰ 到期复习 ($dueCount)" else "⏰ 到期复习 ($dueCount)",
                            fontSize = 11.sp,
                            color = if (showOnlyDue) Color(0xFFE65100) else Color.DarkGray,
                            fontWeight = if (showOnlyDue) FontWeight.Bold else FontWeight.Normal
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (showOnlyUnresolved) WrongRed.copy(alpha = 0.15f) else Color(0xFFF0F0F0))
                            .clickable {
                                showOnlyUnresolved = !showOnlyUnresolved
                                if (showOnlyUnresolved) showOnlyDue = false
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (showOnlyUnresolved) "✓ 仅看待攻克" else "仅看待攻克",
                            fontSize = 11.sp,
                            color = if (showOnlyUnresolved) WrongRed else Color.DarkGray,
                            fontWeight = if (showOnlyUnresolved) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Empty state
            if (filteredMistakes.isEmpty()) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🌟", fontSize = 42.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (mistakes.isEmpty()) "暂无错题，状态极佳！" else "当前筛选条件下没有待复习错题！",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "闯关过程中回答错误的题目会自动记录在这里哦~",
                            fontSize = 11.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }

        // Mistake item cards (2 columns on tablets)
        if (isWideMistakes) {
            items(filteredMistakes.chunked(2)) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { item ->
                        Box(modifier = Modifier.weight(1f)) {
                            MistakeDetailCard(
                                item = item,
                                onStartPractice = { singlePracticingItem = item },
                                onStartAiVariant = { aiVariantTargetItem = item },
                                onQuickResolve = { onResolveMistake(item.questionId) }
                            )
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filteredMistakes) { item ->
                MistakeDetailCard(
                    item = item,
                    onStartPractice = { singlePracticingItem = item },
                    onStartAiVariant = { aiVariantTargetItem = item },
                    onQuickResolve = { onResolveMistake(item.questionId) }
                )
            }
        }
    }
}

@Composable
private fun FilterChip(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimarySun else Color(0xFFF2F2F2))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) Color.White else Color.DarkGray
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MistakeDetailCard(
    item: MistakeItem,
    onStartPractice: () -> Unit,
    onStartAiVariant: () -> Unit = {},
    onQuickResolve: () -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val nowMs = System.currentTimeMillis()
    val isDueReview = item.reviewStage in 1..3 && item.nextReviewAt <= nowMs

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            when {
                isDueReview -> Color(0xFFFFB74D)
                item.isResolved -> CorrectGreen.copy(alpha = 0.4f)
                else -> Color(0xFFFFCCBC)
            }
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .testTag("mistake_card_${item.questionId}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Textbook tag & status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(SecondarySky.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "📚 ${item.textbookSource}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondarySky
                        )
                    }
                    if (item.wrongCount > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(WrongLight)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "错${item.wrongCount}次",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = WrongRed
                            )
                        }
                    }
                    if (item.reviewStage > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isDueReview) Color(0xFFFFF3E0) else CorrectLight)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (isDueReview) "⏰ 到期(阶${item.reviewStage}/4)" else "记忆阶${item.reviewStage}/4",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDueReview) Color(0xFFE65100) else CorrectGreen
                            )
                        }
                    }
                }

                if (item.isResolved) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = CorrectGreen,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "二次练习已掌握 ✨",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CorrectGreen
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(WrongLight)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "⏳ 待针对练习",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = WrongRed
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Question Text
            Text(
                text = item.questionText,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Wrong answer vs Correct answer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFAFAFA))
                    .padding(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "❌ 首次答错：", fontSize = 11.sp, color = WrongRed)
                    Text(
                        text = item.studentWrongAnswer.ifEmpty { "未做答" },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = WrongRed
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = "✅ 正确答案：", fontSize = 11.sp, color = CorrectGreen)
                    Text(
                        text = item.correctAnswer,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CorrectGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expandable Explanation
            AnimatedVisibility(visible = isExpanded) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFF3F8FF))
                        .padding(10.dp)
                ) {
                    Column {
                        Text(
                            text = "💡 题目保姆级解析与知识点点拨：",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondarySky
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.explanation,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 18.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Actions Row
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = if (isExpanded) "收起解析 ▴" else "展开查看深度解析 ▾",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SecondarySky,
                    modifier = Modifier.clickable { isExpanded = !isExpanded }
                )

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // AI Variant button
                    OutlinedButton(
                        onClick = onStartAiVariant,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("btn_ai_variant_${item.questionId}")
                    ) {
                        Text(text = "🤖 AI 变式", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SecondarySky)
                    }

                    // Targeted practice button
                    Button(
                        onClick = onStartPractice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (item.isResolved) SecondarySky else PrimarySun
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = if (item.isResolved) "再次重练 🔄" else "🎯 针对练习",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (!item.isResolved) {
                        OutlinedButton(
                            onClick = onQuickResolve,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text(text = "标记已懂", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Interactive Single-Question Re-Practice Dialog
 */
@Composable
private fun MistakePracticeDialog(
    mistakeItem: MistakeItem,
    soundPlayer: SoundPlayer?,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .testTag("mistake_practice_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🎯", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "错题针对性二次练习",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                MistakePracticeContent(
                    mistakeItem = mistakeItem,
                    soundPlayer = soundPlayer,
                    onSuccess = onSuccess
                )
            }
        }
    }
}

/**
 * Reusable dialog-free practice body so BatchPracticeDialog does not nest Dialogs.
 */
@Composable
private fun MistakePracticeContent(
    mistakeItem: MistakeItem,
    soundPlayer: SoundPlayer?,
    onSuccess: () -> Unit
) {
    val repositoryQuestion = remember(mistakeItem.questionId) {
        QuestionRepository.findQuestionById(mistakeItem.questionId)
    }

    val options = if (mistakeItem.options.isNotEmpty()) mistakeItem.options else repositoryQuestion?.options ?: listOf(mistakeItem.correctAnswer, mistakeItem.studentWrongAnswer)
    val correctIndex = if (mistakeItem.options.isNotEmpty()) mistakeItem.correctOptionIndex else repositoryQuestion?.correctOptionIndex ?: options.indexOf(mistakeItem.correctAnswer).coerceAtLeast(0)
    val isMultiple = mistakeItem.isMultipleChoice || (repositoryQuestion?.isMultipleChoice == true)
    val correctIndices = remember(mistakeItem, repositoryQuestion, correctIndex) {
        when {
            mistakeItem.isMultipleChoice && mistakeItem.correctOptionIndices.isNotEmpty() -> mistakeItem.correctOptionIndices.toSet()
            repositoryQuestion?.isMultipleChoice == true && repositoryQuestion.correctOptionIndices.isNotEmpty() -> repositoryQuestion.correctOptionIndices.toSet()
            else -> setOf(correctIndex)
        }
    }

    var selectedSingleIndex by remember(mistakeItem.questionId) { mutableStateOf<Int?>(null) }
    var selectedMultipleIndices by remember(mistakeItem.questionId) { mutableStateOf<Set<Int>>(emptySet()) }
    var isSubmitted by remember(mistakeItem.questionId) { mutableStateOf(false) }
    var isAnswerCorrect by remember(mistakeItem.questionId) { mutableStateOf(false) }

    // Hint dialog support
    var showHint by remember(mistakeItem.questionId) { mutableStateOf(false) }
    var unlockedHintLevel by remember(mistakeItem.questionId) { mutableIntStateOf(1) }

    if (showHint && repositoryQuestion != null) {
        HintDialog(
            question = repositoryQuestion,
            unlockedHintCount = unlockedHintLevel,
            onUnlockNextHint = {
                unlockedHintLevel = (unlockedHintLevel + 1).coerceAtMost(3)
                soundPlayer?.playHint()
            },
            onDismiss = { showHint = false }
        )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "来源：${mistakeItem.textbookSource}",
                fontSize = 11.sp,
                color = SecondarySky,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isMultiple) Color(0xFFEDE7F6) else Color(0xFFE3F2FD))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = if (isMultiple) "多选题" else "单选题",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isMultiple) Color(0xFF5E35B1) else Color(0xFF0288D1)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Question card
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF5)),
            border = androidx.compose.foundation.BorderStroke(1.dp, PrimarySun.copy(alpha = 0.3f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = mistakeItem.questionText,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // Hint button if repository question exists
        if (repositoryQuestion != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(JoyYellow.copy(alpha = 0.25f))
                        .clickable { showHint = true }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = Color(0xFFF57F17),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "💡 知识点锦囊提示",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF57F17)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Options
        val labels = listOf("A", "B", "C", "D", "E", "F")
        options.forEachIndexed { idx, optText ->
            val isOptSelected = if (isMultiple) {
                selectedMultipleIndices.contains(idx)
            } else {
                selectedSingleIndex == idx
            }
            val isCorrectOpt = correctIndices.contains(idx)
            val isMissed = isSubmitted && isMultiple && isCorrectOpt && !isOptSelected

            val optBg = when {
                isSubmitted && isCorrectOpt && (isOptSelected || !isMultiple) -> CorrectLight
                isSubmitted && isOptSelected && !isCorrectOpt -> WrongLight
                isMissed -> Color(0xFFFFFDE7)
                isOptSelected -> if (isMultiple) Color(0xFFEDE7F6) else PrimarySun.copy(alpha = 0.15f)
                else -> Color(0xFFFAFAFA)
            }

            val optBorder = when {
                isSubmitted && isCorrectOpt && (isOptSelected || !isMultiple) -> CorrectGreen
                isSubmitted && isOptSelected && !isCorrectOpt -> WrongRed
                isMissed -> Color(0xFFFF9800)
                isOptSelected -> if (isMultiple) Color(0xFF7E57C2) else PrimarySun
                else -> Color(0xFFE0E0E0)
            }

            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = optBg),
                border = androidx.compose.foundation.BorderStroke(if (isOptSelected || isSubmitted || isMissed) 2.dp else 1.dp, optBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable(enabled = !isSubmitted) {
                        if (isMultiple) {
                            selectedMultipleIndices = if (selectedMultipleIndices.contains(idx)) {
                                selectedMultipleIndices - idx
                            } else {
                                selectedMultipleIndices + idx
                            }
                        } else {
                            selectedSingleIndex = idx
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(if (isMultiple) RoundedCornerShape(6.dp) else CircleShape)
                            .background(
                                when {
                                    isOptSelected -> if (isMultiple) Color(0xFF7E57C2) else PrimarySun
                                    isMissed -> Color(0xFFFF9800)
                                    else -> Color(0xFFE0E0E0)
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isMultiple && (isOptSelected || isMissed)) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = labels.getOrElse(idx) { "?" },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOptSelected) Color.White else Color.DarkGray
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = optText,
                            fontSize = 14.sp,
                            fontWeight = if (isOptSelected) FontWeight.Bold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface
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
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Success or Retry Feedback
        if (isSubmitted) {
            if (isAnswerCorrect) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE8F5E9))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "🎉 太棒啦！二次练习回答完全正确！该错题已被彻底攻克，奖励 +20 金币 & +15 经验！",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CorrectGreen
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFEBEE))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "💡 哎呀还是做错了，正确答案是：${mistakeItem.correctAnswer}。别气馁，仔细阅读解析再试一次！",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = WrongRed
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // Bottom Action
        val hasSelection = if (isMultiple) selectedMultipleIndices.isNotEmpty() else selectedSingleIndex != null
        if (!isSubmitted) {
            Button(
                onClick = {
                    if (!hasSelection) return@Button
                    isSubmitted = true
                    isAnswerCorrect = if (isMultiple) {
                        selectedMultipleIndices == correctIndices
                    } else {
                        selectedSingleIndex == correctIndex
                    }
                    if (isAnswerCorrect) {
                        soundPlayer?.playCorrect()
                    } else {
                        soundPlayer?.playWrong()
                    }
                },
                enabled = hasSelection,
                colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = if (isMultiple && hasSelection) "提交重做答案 (已选${selectedMultipleIndices.size}项)" else "提交重做答案",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Button(
                onClick = {
                    if (isAnswerCorrect) {
                        onSuccess()
                    } else {
                        isSubmitted = false
                        selectedSingleIndex = null
                        selectedMultipleIndices = emptySet()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAnswerCorrect) CorrectGreen else PrimarySun
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                Text(
                    text = if (isAnswerCorrect) "完成练习，标记已攻克 ✨" else "再试一次 🔄",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Sequential Batch Practice Session for multiple mistakes
 */
@Composable
private fun BatchPracticeDialog(
    items: List<MistakeItem>,
    soundPlayer: SoundPlayer?,
    onResolveItem: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var solvedCount by remember { mutableIntStateOf(0) }
    var isCompleted by remember { mutableStateOf(false) }

    val currentItem = items.getOrNull(currentIndex)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .testTag("batch_practice_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (!isCompleted && currentItem != null) {
                    // Header with progress
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "🚀 错题强化冲关 (${currentIndex + 1}/${items.size})",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    LinearProgressIndicator(
                        progress = { (currentIndex + 1).toFloat() / items.size.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = PrimarySun,
                        trackColor = Color(0xFFFFE0B2)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Embedded practice block keyed by questionId (no nested Dialog)
                    key(currentItem.questionId) {
                        MistakePracticeContent(
                            mistakeItem = currentItem,
                            soundPlayer = soundPlayer,
                            onSuccess = {
                                onResolveItem(currentItem.questionId)
                                solvedCount++
                                if (currentIndex < items.size - 1) {
                                    currentIndex++
                                } else {
                                    isCompleted = true
                                    soundPlayer?.playVictory()
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = {
                            if (currentIndex < items.size - 1) {
                                currentIndex++
                            } else {
                                isCompleted = true
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                    ) {
                        Text(
                            text = if (currentIndex < items.size - 1) "跳过此题 ➡️" else "结束本轮练习",
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                } else {
                    // Completion Celebration
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = "🎉", fontSize = 48.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "错题强化练习完成！",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PrimarySun
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "本次共成功攻克 $solvedCount / ${items.size} 道错题！",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = CorrectGreen
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "错题攻克奖励已入账，萌宠成长值飞速提升！",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Text(text = "太棒啦，返回错题本", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

/**
 * AI Variant Generation & Targeted Diagnosis Modal
 */
@Composable
private fun AiVariantPracticeDialog(
    mistakeItem: MistakeItem,
    aiTutorService: AiTutorService,
    soundPlayer: SoundPlayer?,
    ttsHelper: TtsHelper?,
    onSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var variantQuestion by remember(mistakeItem.questionId) { mutableStateOf<Question?>(null) }
    var selectedIdx by remember(mistakeItem.questionId) { mutableStateOf<Int?>(null) }
    var isSubmitted by remember(mistakeItem.questionId) { mutableStateOf(false) }
    val diagnosis = remember(mistakeItem) { aiTutorService.getTargetedDiagnosis(mistakeItem) }

    LaunchedEffect(mistakeItem.questionId) {
        variantQuestion = aiTutorService.generateVariantQuestion(mistakeItem)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .testTag("ai_variant_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🤖", fontSize = 20.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI 老师变式出题与诊断",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondarySky
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Diagnosis card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFE3F2FD))
                        .padding(10.dp)
                ) {
                    Text(
                        text = diagnosis,
                        fontSize = 12.sp,
                        color = Color(0xFF0D47A1),
                        lineHeight = 17.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val q = variantQuestion
                if (q == null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(color = SecondarySky, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "AI 老师正在生成同考点变式题...", fontSize = 12.sp, color = Color.Gray)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = q.textbookSource,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        if (ttsHelper != null) {
                            OutlinedButton(
                                onClick = {
                                    ttsHelper.speak(q.questionText, isEnglish = q.subject == Subject.ENGLISH)
                                },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text(text = "🔊 朗读", fontSize = 11.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFDF5)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = q.questionText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    q.options.forEachIndexed { idx, opt ->
                        val isChosen = selectedIdx == idx
                        val isCorrect = idx == q.correctOptionIndex
                        val bgColor = when {
                            isSubmitted && isCorrect -> CorrectLight
                            isSubmitted && isChosen && !isCorrect -> WrongLight
                            isChosen -> SecondarySky.copy(alpha = 0.14f)
                            else -> Color(0xFFF6F6F6)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(bgColor)
                                .clickable(enabled = !isSubmitted) {
                                    selectedIdx = idx
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${'A' + idx}. $opt",
                                fontSize = 14.sp,
                                fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (!isSubmitted) {
                        Button(
                            onClick = {
                                isSubmitted = true
                                if (selectedIdx == q.correctOptionIndex) {
                                    soundPlayer?.playCorrect()
                                } else {
                                    soundPlayer?.playWrong()
                                }
                            },
                            enabled = selectedIdx != null,
                            colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text(text = "提交变式练习", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        val passed = selectedIdx == q.correctOptionIndex
                        Text(
                            text = if (passed) "✅ 变式题举一反三成功！解析：${q.hint3DetailedSolution}" else "💡 再思考一下哦~ ${q.hint3DetailedSolution}",
                            fontSize = 12.sp,
                            color = if (passed) CorrectGreen else WrongRed,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { if (passed) onSuccess() else onDismiss() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (passed) CorrectGreen else PrimarySun
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        ) {
                            Text(
                                text = if (passed) "🎉 进阶记忆阶段并领奖励" else "记下解析，稍后再战",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Photo / Quick-Add Custom Mistake Dialog
 */
private fun decodeSampledBitmapFromUri(
    context: android.content.Context,
    uri: Uri,
    maxDim: Int = 2048
): Bitmap? {
    return try {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        if (rawW <= 0 || rawH <= 0) return null
        var sampleSize = 1
        while (rawW / sampleSize > maxDim || rawH / sampleSize > maxDim) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val rotationDegrees = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        if (rotationDegrees != 0f) {
            val matrix = Matrix().apply { postRotate(rotationDegrees) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else {
            decoded
        }
    } catch (_: Exception) {
        null
    }
}

private fun createCameraImageUri(context: android.content.Context): Uri? {
    return try {
        val dir = File(context.cacheDir, "camera_captures").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (_: Exception) {
        null
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickAddMistakeDialog(
    aiTutorService: AiTutorService,
    onSaveMistake: (MistakeItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedSubject by remember { mutableStateOf(Subject.MATH) }
    var questionText by remember { mutableStateOf("") }
    var wrongAnswerText by remember { mutableStateOf("") }
    var correctAnswerText by remember { mutableStateOf("") }
    var explanationText by remember { mutableStateOf("") }
    var originalPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCropPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var capturedPhoto by remember { mutableStateOf<Bitmap?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var isRecognizingPhoto by remember { mutableStateOf(false) }
    var ocrFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var isSolvingText by remember { mutableStateOf(false) }
    var textSolveFeedback by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCameraUri
        if (success && uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeSampledBitmapFromUri(context, uri) }
                if (bmp != null) {
                    originalPhoto = bmp
                    pendingCropPhoto = bmp
                    ocrFeedback = null
                } else {
                    ocrFeedback = "读取拍摄照片失败，请重试" to false
                }
            }
        }
    }

    val cameraPreviewFallbackLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            originalPhoto = bitmap
            pendingCropPhoto = bitmap
            ocrFeedback = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeSampledBitmapFromUri(context, uri) }
                if (bmp != null) {
                    originalPhoto = bmp
                    pendingCropPhoto = bmp
                    ocrFeedback = null
                } else {
                    ocrFeedback = "读取相册图片失败，请尝试其他图片" to false
                }
            }
        }
    }

    if (pendingCropPhoto != null) {
        PhotoCropDialog(
            sourceBitmap = pendingCropPhoto!!,
            onConfirmCrop = { cropped ->
                capturedPhoto = cropped
                pendingCropPhoto = null
                ocrFeedback = null
            },
            onDismiss = {
                if (capturedPhoto == null) {
                    capturedPhoto = pendingCropPhoto
                }
                pendingCropPhoto = null
            }
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp)
                .testTag("quick_add_mistake_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "📷 拍照 / 手动录错题",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "关闭", tint = Color.Gray)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Subject.entries.forEach { subj ->
                        FilterChip(
                            title = "${subj.iconEmoji} ${subj.displayName}",
                            isSelected = selectedSubject == subj,
                            onClick = { selectedSubject = subj }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val uri = createCameraImageUri(context)
                            if (uri != null) {
                                pendingCameraUri = uri
                                cameraLauncher.launch(uri)
                            } else {
                                cameraPreviewFallbackLauncher.launch(null)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = if (capturedPhoto == null) "📷 拍照录题" else "📷 重新拍照",
                            fontSize = 12.sp
                        )
                    }
                    OutlinedButton(
                        onClick = { galleryLauncher.launch("image/*") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_pick_gallery_photo")
                    ) {
                        Text("🖼️ 相册选图", fontSize = 12.sp)
                    }
                }

                if (capturedPhoto != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF5F6F8))
                    ) {
                        Image(
                            bitmap = capturedPhoto!!.asImageBitmap(),
                            contentDescription = "已剪裁错题照片预览",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = { pendingCropPhoto = originalPhoto ?: capturedPhoto },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_recrop_photo")
                    ) {
                        Text("✂️ 重新剪裁 / 旋转图片（框选单题更精准）", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    if (!aiTutorService.getConfig().isEffectiveVisionSupported) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "⚠️ 当前未配置支持视觉识图的模型（如使用 DeepSeek 纯文本），建议前往「家长中心 → AI 接口设置」开启独立视觉模型，或下方手输题目后用「AI 纯文本解题」。",
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = Color(0xFF8C5300)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            val photo = capturedPhoto ?: return@OutlinedButton
                            isRecognizingPhoto = true
                            ocrFeedback = null
                            scope.launch {
                                val res = aiTutorService.recognizeMistakeFromBitmap(photo)
                                isRecognizingPhoto = false
                                res.fold(
                                    onSuccess = { rec ->
                                        selectedSubject = rec.subject
                                        questionText = rec.questionText
                                        correctAnswerText = rec.correctAnswer
                                        if (rec.studentWrongAnswer.isNotBlank()) wrongAnswerText = rec.studentWrongAnswer
                                        if (rec.explanation.isNotBlank()) explanationText = rec.explanation
                                        ocrFeedback = "✨ AI 已自动识别并填入题目、答案与解析！" to true
                                    },
                                    onFailure = { err ->
                                        ocrFeedback = (err.message ?: "识题失败") to false
                                    }
                                )
                            }
                        },
                        enabled = !isRecognizingPhoto,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().testTag("btn_ai_ocr_mistake")
                    ) {
                        if (isRecognizingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = SecondarySky)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("AI 正在识别图片内容...", fontSize = 12.sp)
                        } else {
                            Text("🤖 AI 拍照识题（自动识别填入）", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SecondarySky)
                        }
                    }
                    if (ocrFeedback != null) {
                        val (msg, ok) = ocrFeedback!!
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = msg, fontSize = 11.sp, color = if (ok) CorrectGreen else WrongRed, lineHeight = 15.sp)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("题目内容（必填）", fontSize = 12.sp) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = {
                        isSolvingText = true
                        textSolveFeedback = null
                        scope.launch {
                            val res = aiTutorService.solveMistakeFromText(
                                questionText = questionText,
                                subjectHint = selectedSubject,
                                studentWrongAnswer = wrongAnswerText
                            )
                            isSolvingText = false
                            res.fold(
                                onSuccess = { solved ->
                                    selectedSubject = solved.subject
                                    if (solved.questionText.isNotBlank()) questionText = solved.questionText
                                    correctAnswerText = solved.correctAnswer
                                    if (solved.studentWrongAnswer.isNotBlank() && wrongAnswerText.isBlank()) {
                                        wrongAnswerText = solved.studentWrongAnswer
                                    }
                                    if (solved.explanation.isNotBlank()) explanationText = solved.explanation
                                    textSolveFeedback = "✨ AI 已生成正确答案与分步解析！" to true
                                },
                                onFailure = { err ->
                                    textSolveFeedback = (err.message ?: "AI 纯文本解题失败") to false
                                }
                            )
                        }
                    },
                    enabled = questionText.isNotBlank() && !isSolvingText,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_ai_text_solve")
                ) {
                    if (isSolvingText) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PrimarySun)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("AI 正在生成答案与解析...", fontSize = 12.sp)
                    } else {
                        Text(
                            text = "🧠 AI 纯文本解题（DeepSeek 等可用 · 自动填答案与解析）",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }
                }
                if (textSolveFeedback != null) {
                    val (tMsg, tOk) = textSolveFeedback!!
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = tMsg, fontSize = 11.sp, color = if (tOk) CorrectGreen else WrongRed, lineHeight = 15.sp)
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = correctAnswerText,
                    onValueChange = { correctAnswerText = it },
                    label = { Text("正确答案（必填）", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = wrongAnswerText,
                    onValueChange = { wrongAnswerText = it },
                    label = { Text("当时错答（选填）", fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = explanationText,
                    onValueChange = { explanationText = it },
                    label = { Text("订正笔记 / 解析（选填）", fontSize = 12.sp) },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = {
                        val trimmedQ = questionText.trim().ifEmpty { "拍照收录错题（见附图）" }
                        val trimmedCorrect = correctAnswerText.trim()
                        val trimmedWrong = wrongAnswerText.trim().ifEmpty { "未作答/粗心出错" }
                        val opts = listOf(trimmedCorrect, trimmedWrong, "再检查一下条件", "需要画图分析").distinct()
                        val now = System.currentTimeMillis()
                        val newItem = MistakeItem(
                            questionId = "custom_$now",
                            subject = selectedSubject,
                            questionText = trimmedQ,
                            studentWrongAnswer = trimmedWrong,
                            correctAnswer = trimmedCorrect,
                            explanation = explanationText.trim().ifEmpty { "手工录入的重点错题，建议配合 AI 变式反复巩固！" },
                            textbookSource = if (capturedPhoto != null) "📷 拍照录题" else "✏️ 手动录题",
                            options = opts,
                            correctOptionIndex = 0,
                            timestamp = now,
                            nextReviewAt = now
                        )
                        onSaveMistake(newItem)
                    },
                    enabled = correctAnswerText.isNotBlank() && (questionText.isNotBlank() || capturedPhoto != null),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(text = "保存到智慧错题本", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
