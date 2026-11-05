package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.AchievementBadge
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.PrimarySun

@Composable
fun MedalDetailDialog(
    badge: AchievementBadge,
    onDismiss: () -> Unit
) {
    val isUnlocked = badge.isUnlocked

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color.White,
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
                .testTag("medal_detail_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = if (isUnlocked) {
                                listOf(Color(0xFFFFFDE7), Color.White)
                            } else {
                                listOf(Color(0xFFF5F5F5), Color.White)
                            }
                        )
                    )
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header category & tier pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(PrimarySun.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${badge.category.iconEmoji} ${badge.category.displayName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isUnlocked) badge.tier.primaryColor.copy(alpha = 0.2f) else Color(0xFFE0E0E0))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "${badge.tier.badgeIconTag} ${badge.tier.displayName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) badge.tier.secondaryColor else Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Medal presentation disk
                Box(
                    modifier = Modifier
                        .size(92.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White,
                                        badge.tier.primaryColor,
                                        badge.tier.secondaryColor
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(Color(0xFFEEEEEE), Color(0xFFBDBDBD))
                                )
                            }
                        )
                        .border(
                            3.dp,
                            if (isUnlocked) Color.White else Color(0xFFE0E0E0),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isUnlocked) badge.iconEmoji else "🔒",
                        fontSize = 44.sp
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = badge.title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isUnlocked) Color(0xFF2E2014) else Color.Gray
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = badge.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (badge.flavorQuote.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“${badge.flavorQuote}”",
                        fontSize = 12.sp,
                        color = if (isUnlocked) PrimarySun else Color.Gray,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Certificate / Status Card
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isUnlocked) Color(0xFFE8F5E9) else Color(0xFFF5F5F5)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isUnlocked) "荣誉状态：已点亮 ✨" else "荣誉状态：未达成 🔒",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isUnlocked) Color(0xFF2E7D32) else Color(0xFF616161)
                            )
                            if (isUnlocked && !badge.unlockedDate.isNullOrEmpty()) {
                                Text(
                                    text = "颁发日期: ${badge.unlockedDate}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF2E7D32)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Progress Indicator
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LinearProgressIndicator(
                                progress = { (badge.current.toFloat() / badge.target.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (isUnlocked) Color(0xFF43A047) else PrimarySun,
                                trackColor = Color(0xFFE0E0E0)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${badge.current.coerceAtMost(badge.target)} / ${badge.target}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Rewards info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "勋章奖励：", fontSize = 12.sp, color = Color.Gray)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🪙", fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(text = "+${badge.rewardCoins}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                    }
                    if (badge.rewardDiamonds > 0) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "💎", fontSize = 13.sp)
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(text = "+${badge.rewardDiamonds}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DiamondBlue)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("close_medal_detail_dialog")
                ) {
                    Text(text = "好的", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
