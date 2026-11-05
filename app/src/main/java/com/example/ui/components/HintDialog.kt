package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Question
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky

@Composable
fun HintDialog(
    question: Question,
    unlockedHintCount: Int, // 1, 2, or 3
    onUnlockNextHint: () -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(unlockedHintCount.coerceIn(1, 3)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
                .testTag("hint_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // Top Header with Lightbulb & Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(JoyYellow, PrimarySun))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "提示锦囊",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "智慧锦囊 · 启发提示",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                        Text(
                            text = "步步启发 · 掌握部编版核心考点",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_hint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Progress Step Indicator (3 steps)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    HintStepBadge(
                        step = 1,
                        title = "1.知识点拨",
                        isUnlocked = unlockedHintCount >= 1,
                        isSelected = selectedTab == 1,
                        onClick = { if (unlockedHintCount >= 1) selectedTab = 1 }
                    )
                    HintStepBadge(
                        step = 2,
                        title = "2.关键线索",
                        isUnlocked = unlockedHintCount >= 2,
                        isSelected = selectedTab == 2,
                        onClick = { if (unlockedHintCount >= 2) selectedTab = 2 }
                    )
                    HintStepBadge(
                        step = 3,
                        title = "3.详细解析",
                        isUnlocked = unlockedHintCount >= 3,
                        isSelected = selectedTab == 3,
                        onClick = { if (unlockedHintCount >= 3) selectedTab = 3 }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Hint Content Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFFFF9EE)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimarySun.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        when (selectedTab) {
                            1 -> {
                                HintContentBlock(
                                    tag = "💡 第一层提示：课本知识点回顾",
                                    source = question.textbookSource,
                                    body = question.hint1Knowledge
                                )
                            }
                            2 -> {
                                if (unlockedHintCount >= 2) {
                                    HintContentBlock(
                                        tag = "🔍 第二层提示：解题思路与排除线索",
                                        source = "答题技巧：排除干扰项",
                                        body = question.hint2Clue
                                    )
                                } else {
                                    LockedHintPlaceholder(step = 2, stepName = "关键解题线索")
                                }
                            }
                            3 -> {
                                if (unlockedHintCount >= 3) {
                                    HintContentBlock(
                                        tag = "📖 第三层提示：详细解析与引导",
                                        source = "名师点睛",
                                        body = question.hint3DetailedSolution
                                    )
                                } else {
                                    LockedHintPlaceholder(step = 3, stepName = "详细解析与引导")
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Action Button: Unlock next level or Continue
                if (unlockedHintCount < 3) {
                    Button(
                        onClick = {
                            onUnlockNextHint()
                            selectedTab = unlockedHintCount + 1
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("unlock_next_hint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        val nextStepName = if (unlockedHintCount == 1) "解锁第2层：关键线索" else "解锁第3层：详细解析"
                        Text(
                            text = "$nextStepName（剩余${3 - unlockedHintCount}次）",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("got_it_hint_button")
                    ) {
                        Text(
                            text = "我已经理解啦，继续答题！",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HintStepBadge(
    step: Int,
    title: String,
    isUnlocked: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = when {
        isSelected -> PrimarySun
        isUnlocked -> PrimarySun.copy(alpha = 0.15f)
        else -> Color(0xFFEEEEEE)
    }
    val textColor = when {
        isSelected -> Color.White
        isUnlocked -> PrimarySun
        else -> Color.Gray
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) PrimarySun else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = isUnlocked, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!isUnlocked) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "未解锁",
                    tint = Color.Gray,
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = textColor
            )
        }
    }
}

@Composable
private fun HintContentBlock(
    tag: String,
    source: String,
    body: String
) {
    AnimatedVisibility(visible = true, enter = fadeIn() + slideInVertically()) {
        Column {
            Text(
                text = tag,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = PrimarySun
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "来源：$source",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = body,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp
            )
        }
    }
}

@Composable
private fun LockedHintPlaceholder(step: Int, stepName: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = Color(0xFFBDBDBD),
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "第${step}层提示【$stepName】尚未解锁",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = Color.Gray
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "点击下方按钮即可揭晓更深入的解题辅导哦！",
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}
