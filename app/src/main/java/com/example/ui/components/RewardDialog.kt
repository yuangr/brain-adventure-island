package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import kotlinx.coroutines.launch

@Composable
fun RewardDialog(
    stars: Int,
    coinsEarned: Int,
    expEarned: Int,
    onOpenChest: () -> Int, // returns bonus coins
    onNextLevel: () -> Unit,
    onRetryLevel: () -> Unit,
    onBackToMap: () -> Unit,
    hasNextLevel: Boolean = true
) {
    var chestOpened by remember { mutableStateOf(false) }
    var bonusCoins by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val chestScale = remember { Animatable(1f) }

    LaunchedEffect(chestOpened) {
        if (!chestOpened) {
            chestScale.animateTo(
                targetValue = 1.15f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        }
    }

    Dialog(onDismissRequest = {}) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.White,
                shadowElevation = 12.dp,
                border = androidx.compose.foundation.BorderStroke(3.dp, JoyYellow),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp)
                    .testTag("reward_dialog")
            ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Festive Header
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.horizontalGradient(listOf(PrimarySun, JoyYellow))
                        )
                        .padding(horizontal = 24.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (stars > 0) "🎉 闯关大成功！" else "继续加油！",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Stars Display
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..3).forEach { index ->
                        val earned = index <= stars
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = if (earned) "获得星星" else "未得星星",
                            tint = if (earned) JoyYellow else Color(0xFFE0E0E0),
                            modifier = Modifier
                                .size(if (index == 2) 48.dp else 40.dp)
                                .padding(horizontal = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Base Rewards: Coins & Exp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFFF9E6))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🪙 获得金币", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "+$coinsEarned",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(36.dp).background(Color(0xFFFFE082)))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🐾 萌宠经验", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = "+$expEarned",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = SecondarySky
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Mystery Treasure Chest (Tap to open)
                if (stars > 0) {
                    Text(
                        text = if (!chestOpened) "🎁 点击下方神秘宝箱，开出惊喜奖励！" else "✨ 宝箱已开启，恭喜！",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (!chestOpened) PrimarySun else CorrectGreen
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .scale(chestScale.value)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(Color(0xFFFFF176), Color(0xFFFFB300)))
                            )
                            .border(2.dp, Color.White, CircleShape)
                            .clickable(enabled = !chestOpened) {
                                scope.launch {
                                    chestOpened = true
                                    chestScale.snapTo(1f)
                                    chestScale.animateTo(1.3f, tween(150))
                                    chestScale.animateTo(1f, tween(150))
                                    bonusCoins = onOpenChest()
                                }
                            }
                            .testTag("treasure_chest_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chestOpened) "💎" else "🎁",
                            fontSize = 38.sp
                        )
                    }

                    if (chestOpened && bonusCoins > 0) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "额外开出 +$bonusCoins 金币！",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Buttons
                if (stars > 0 && hasNextLevel) {
                    Button(
                        onClick = onNextLevel,
                        colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("next_stage_button")
                    ) {
                        Text(text = "冲关下一关 🚀", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onRetryLevel,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("retry_stage_button")
                    ) {
                        Text(text = "再玩一次 🔄", fontSize = 14.sp)
                    }

                    Button(
                        onClick = onBackToMap,
                        colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("back_to_map_button")
                    ) {
                        Text(text = "返回地图 🗺️", fontSize = 14.sp)
                    }
                }
            }
            }
            if (stars >= 2) {
                ConfettiOverlay(modifier = Modifier.matchParentSize())
            }
        }
    }
}
