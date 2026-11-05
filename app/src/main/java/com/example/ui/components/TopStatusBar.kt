package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Grade
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.PrimarySun

@Composable
fun TopStatusBar(
    coins: Int,
    diamonds: Int,
    currentGrade: Grade,
    hasCheckedInToday: Boolean = false,
    onGradeClick: () -> Unit,
    onCheckInClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Grade Selector Chip
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimarySun.copy(alpha = 0.15f))
                    .border(1.dp, PrimarySun.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable(onClick = onGradeClick)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("grade_selector_chip"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🎒", fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${currentGrade.displayName} ▾",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Daily Check-in Button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (!hasCheckedInToday) Color(0xFFFFF3E0) else Color(0xFFF5F5F5))
                .border(
                    1.dp,
                    if (!hasCheckedInToday) PrimarySun else Color(0xFFE0E0E0),
                    RoundedCornerShape(12.dp)
                )
                .clickable(onClick = onCheckInClick)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("daily_checkin_top_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "📅", fontSize = 12.sp)
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (!hasCheckedInToday) "签到" else "已签",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (!hasCheckedInToday) PrimarySun else Color.Gray
                    )
                    if (!hasCheckedInToday) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF3D00))
                        )
                    }
                }
            }
        }

        // Coins & Diamonds Counters
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Gold Coins
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFFFF8E1))
                    .border(1.dp, GoldCoin.copy(alpha = 0.6f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "🪙", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$coins",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE65100)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Diamonds
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color(0xFFE1F5FE))
                    .border(1.dp, DiamondBlue.copy(alpha = 0.6f), CircleShape)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "💎", fontSize = 14.sp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "$diamonds",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0277BD)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Settings Button
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF5F5F5))
                    .clickable(onClick = onSettingsClick)
                    .testTag("top_settings_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "⚙️", fontSize = 15.sp)
            }
        }
    }
}
