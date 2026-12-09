package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AchievementBadge
import com.example.model.AchievementCategory
import com.example.model.BadgeTier
import com.example.ui.components.MedalDetailDialog
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun

@Composable
fun BadgeScreen(
    badges: List<AchievementBadge>,
    maxStreak: Int = 0
) {
    var selectedCategory by remember { mutableStateOf(AchievementCategory.ALL) }
    var inspectingBadge by remember { mutableStateOf<AchievementBadge?>(null) }

    if (inspectingBadge != null) {
        MedalDetailDialog(
            badge = inspectingBadge!!,
            onDismiss = { inspectingBadge = null }
        )
    }

    val filteredBadges = remember(badges, selectedCategory) {
        if (selectedCategory == AchievementCategory.ALL) {
            badges
        } else {
            badges.filter { it.category == selectedCategory }
        }
    }

    val unlockedCount = badges.count { it.isUnlocked }
    val completionPercent = if (badges.isNotEmpty()) (unlockedCount * 100) / badges.size else 0
    val isWide = LocalConfiguration.current.screenWidthDp >= 600

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .testTag("badge_screen")
    ) {
        item {
            Spacer(modifier = Modifier.height(14.dp))

            // Header Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "🏆 荣誉勋章殿堂",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimarySun
                    )
                    Text(
                        text = "完成连击答题与部编版学科通关，赢取专属电子勋章！",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hall of Fame Summary Card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimarySun.copy(alpha = 0.3f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "勋章收集进度",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = "$unlockedCount",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimarySun
                                )
                                Text(
                                    text = " / ${badges.size} 枚",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.Gray,
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }

                        // Max Streak Badge
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFFFF3E0))
                                .border(1.dp, PrimarySun.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🔥", fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Column {
                                    Text(
                                        text = "最高连对纪录",
                                        fontSize = 10.sp,
                                        color = Color(0xFFE65100)
                                    )
                                    Text(
                                        text = "$maxStreak 题",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE65100)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    LinearProgressIndicator(
                        progress = { if (badges.isNotEmpty()) unlockedCount.toFloat() / badges.size.toFloat() else 0f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = PrimarySun,
                        trackColor = Color(0xFFEEEEEE)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tier Breakdown Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BadgeTier.entries.forEach { tier ->
                            val count = badges.count { it.tier == tier && it.isUnlocked }
                            val totalTier = badges.count { it.tier == tier }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = tier.badgeIconTag, fontSize = 12.sp)
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "$count/$totalTier",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF5D4037)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Category Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(AchievementCategory.entries) { cat ->
                    val isSelected = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) PrimarySun else Color.White)
                            .border(
                                1.dp,
                                if (isSelected) PrimarySun else Color(0xFFE0E0E0),
                                RoundedCornerShape(14.dp)
                            )
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("badge_filter_${cat.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${cat.iconEmoji} ${cat.displayName}",
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        if (isWide) {
            items(filteredBadges.chunked(2)) { rowBadges ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("badge_tablet_row"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowBadges.forEach { badge ->
                        BadgeItemCard(
                            badge = badge,
                            onClick = { inspectingBadge = badge },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowBadges.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filteredBadges) { badge ->
                BadgeItemCard(
                    badge = badge,
                    onClick = { inspectingBadge = badge },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun BadgeItemCard(
    badge: AchievementBadge,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isUnlocked = badge.isUnlocked
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isUnlocked) Color(0xFFFFFDF5) else Color(0xFFFAFAFA)
        ),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isUnlocked) badge.tier.primaryColor.copy(alpha = 0.6f) else Color(0xFFE0E0E0)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isUnlocked) 2.dp else 0.dp),
        modifier = modifier
            .padding(vertical = 6.dp)
            .clickable { onClick() }
            .testTag("badge_card_${badge.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Metallic Medal Disk
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(
                        if (isUnlocked) {
                            Brush.linearGradient(
                                listOf(Color.White, badge.tier.primaryColor, badge.tier.secondaryColor)
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(Color(0xFFEEEEEE), Color(0xFFBDBDBD))
                            )
                        }
                    )
                    .border(
                        2.dp,
                        if (isUnlocked) Color.White else Color(0xFFE0E0E0),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isUnlocked) badge.iconEmoji else "🔒",
                    fontSize = 28.sp
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = badge.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) Color(0xFF2E2014) else Color.Gray
                    )

                    // Tier pill
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isUnlocked) badge.tier.primaryColor.copy(alpha = 0.2f) else Color(0xFFEEEEEE))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${badge.tier.badgeIconTag} ${badge.tier.displayName}",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isUnlocked) badge.tier.secondaryColor else Color.Gray
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = badge.description,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (badge.flavorQuote.isNotEmpty()) {
                    Text(
                        text = "“${badge.flavorQuote}”",
                        fontSize = 11.sp,
                        color = if (isUnlocked) PrimarySun else Color.Gray,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Progress Bar & Target
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LinearProgressIndicator(
                        progress = { (badge.current.toFloat() / badge.target.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (isUnlocked) Color(0xFF43A047) else PrimarySun,
                        trackColor = Color(0xFFEEEEEE)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isUnlocked) "已达成 ✨" else "${badge.current.coerceAtMost(badge.target)}/${badge.target}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) Color(0xFF2E7D32) else Color.Gray
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Rewards row
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "🪙 +${badge.rewardCoins}", fontSize = 11.sp, color = Color(0xFFE65100), fontWeight = FontWeight.Bold)
                    if (badge.rewardDiamonds > 0) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "💎 +${badge.rewardDiamonds}", fontSize = 11.sp, color = DiamondBlue, fontWeight = FontWeight.Bold)
                    }
                    if (isUnlocked && !badge.unlockedDate.isNullOrEmpty()) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(text = "达成于 ${badge.unlockedDate}", fontSize = 10.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}
