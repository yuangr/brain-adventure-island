package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.CheckInClaimResult
import com.example.model.CheckInRewards
import com.example.model.CheckInState
import com.example.model.DailyReward
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import kotlinx.coroutines.launch

@Composable
fun DailyCheckInDialog(
    checkInState: CheckInState,
    onClaimCheckIn: () -> CheckInClaimResult?,
    onDismiss: () -> Unit
) {
    var claimedResult by remember { mutableStateOf<CheckInClaimResult?>(null) }
    var hasJustClaimed by remember { mutableStateOf(false) }

    val pulseScale = remember { Animatable(1f) }
    LaunchedEffect(checkInState.hasCheckedInToday) {
        if (!checkInState.hasCheckedInToday) {
            pulseScale.animateTo(
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 12.dp,
            border = androidx.compose.foundation.BorderStroke(3.dp, JoyYellow),
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .testTag("daily_checkin_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(JoyYellow, PrimarySun))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "📅", fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "每日登录签到",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimarySun
                            )
                            Text(
                                text = "连续7天解锁限定萌宠装扮！",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("close_checkin_dialog_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            tint = Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Streak Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFF8E1))
                        .border(1.dp, JoyYellow, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🔥", fontSize = 16.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "连续签到：${checkInState.currentStreak} 天",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                        }
                        Text(
                            text = "累计已签 ${checkInState.totalCheckInDays} 天",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 7-day Rewards Grid
                val rewards = CheckInRewards.sevenDayRewards
                val todayDay = checkInState.currentCycleDay

                // First row: Days 1 to 4
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    (0..3).forEach { index ->
                        val item = rewards[index]
                        CheckInItemCard(
                            reward = item,
                            isClaimed = (item.dayNumber < todayDay) || (item.dayNumber == todayDay && checkInState.hasCheckedInToday),
                            isCurrentTarget = (item.dayNumber == todayDay && !checkInState.hasCheckedInToday),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Second row: Days 5, 6 and Day 7 (Big highlight card)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CheckInItemCard(
                        reward = rewards[4],
                        isClaimed = (rewards[4].dayNumber < todayDay) || (rewards[4].dayNumber == todayDay && checkInState.hasCheckedInToday),
                        isCurrentTarget = (rewards[4].dayNumber == todayDay && !checkInState.hasCheckedInToday),
                        modifier = Modifier.weight(1f)
                    )
                    CheckInItemCard(
                        reward = rewards[5],
                        isClaimed = (rewards[5].dayNumber < todayDay) || (rewards[5].dayNumber == todayDay && checkInState.hasCheckedInToday),
                        isCurrentTarget = (rewards[5].dayNumber == todayDay && !checkInState.hasCheckedInToday),
                        modifier = Modifier.weight(1f)
                    )
                    // Day 7 Big Highlight
                    val day7 = rewards[6]
                    val isDay7Claimed = (day7.dayNumber < todayDay) || (day7.dayNumber == todayDay && checkInState.hasCheckedInToday)
                    val isDay7Target = (day7.dayNumber == todayDay && !checkInState.hasCheckedInToday)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isDay7Target) Color(0xFFFFF3E0) else if (isDay7Claimed) Color(0xFFE8F5E9) else Color(0xFFFFFDE7)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            if (isDay7Target) 2.dp else 1.5.dp,
                            if (isDay7Target) PrimarySun else JoyYellow
                        ),
                        modifier = Modifier
                            .weight(2f)
                            .height(96.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "第7天 · 终极大奖",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDay7Target) PrimarySun else Color(0xFFF57F17)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "👑", fontSize = 14.sp)
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "【七日之星状元冠】",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFE65100)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isDay7Claimed) CorrectGreen else if (isDay7Target) PrimarySun else Color.Gray)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isDay7Claimed) "✓ 已拥有" else if (isDay7Target) "今日可领" else "限定装扮",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Success Celebration Banner
                AnimatedVisibility(
                    visible = hasJustClaimed && claimedResult != null,
                    enter = fadeIn() + scaleIn()
                ) {
                    claimedResult?.let { res ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFE8F5E9))
                                .border(1.5.dp, CorrectGreen, RoundedCornerShape(14.dp))
                                .padding(12.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "🎉 签到成功！获得：${res.reward.description}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CorrectGreen
                                )
                                if (res.reward.exclusiveItemName != null) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "✨ 已自动为萌宠装扮：${res.reward.exclusiveItemName}！",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimarySun
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Action Button
                if (!checkInState.hasCheckedInToday) {
                    Button(
                        onClick = {
                            val res = onClaimCheckIn()
                            if (res != null) {
                                claimedResult = res
                                hasJustClaimed = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .scale(pulseScale.value)
                            .testTag("claim_checkin_button")
                    ) {
                        Text(
                            text = "🎁 立即签到领取第 ${checkInState.currentCycleDay} 天好礼！",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("checkin_done_button")
                    ) {
                        Text(
                            text = "✨ 今日已签到 · 明天继续来领好礼！",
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
private fun CheckInItemCard(
    reward: DailyReward,
    isClaimed: Boolean,
    isCurrentTarget: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = when {
        isClaimed -> Color(0xFFE8F5E9)
        isCurrentTarget -> Color(0xFFFFF3E0)
        else -> Color(0xFFFAFAFA)
    }
    val borderCol = when {
        isClaimed -> CorrectGreen.copy(alpha = 0.5f)
        isCurrentTarget -> PrimarySun
        else -> Color(0xFFE0E0E0)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = androidx.compose.foundation.BorderStroke(if (isCurrentTarget) 2.dp else 1.dp, borderCol),
        modifier = modifier.height(96.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "第${reward.dayNumber}天",
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = if (isCurrentTarget) PrimarySun else MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = reward.iconEmoji,
                fontSize = 22.sp
            )

            Text(
                text = reward.description,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        when {
                            isClaimed -> CorrectGreen
                            isCurrentTarget -> PrimarySun
                            else -> Color(0xFFBDBDBD)
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 1.dp)
            ) {
                Text(
                    text = when {
                        isClaimed -> "✓ 已领"
                        isCurrentTarget -> "可领"
                        else -> "未到"
                    },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}
