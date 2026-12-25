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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.example.model.AchievementBadge
import com.example.model.ChildProfile
import com.example.model.DailyChallengeTask
import com.example.model.Grade
import com.example.model.Mascot
import com.example.model.StageInfo
import com.example.model.Subject
import com.example.ui.components.MascotWidget
import com.example.ui.components.MedalDetailDialog
import com.example.ui.components.TopStatusBar
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky

@Composable
fun HomeScreen(
    currentGrade: Grade,
    currentSubject: Subject,
    stages: List<StageInfo>,
    mascot: Mascot,
    coins: Int,
    diamonds: Int,
    onSelectGrade: (Grade) -> Unit,
    onSelectSubject: (Subject) -> Unit,
    onStartStage: (StageInfo) -> Unit,
    onNavigateToPet: () -> Unit,
    onNavigateToStats: () -> Unit,
    hasCheckedInToday: Boolean = false,
    onOpenCheckIn: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    badges: List<AchievementBadge> = emptyList(),
    maxStreak: Int = 0,
    onViewAllBadges: () -> Unit = {},
    dailyTask: DailyChallengeTask? = null,
    onStartDailyChallenge: () -> Unit = {},
    onStartMathBlitz: () -> Unit = {},
    onStartMatchingGame: () -> Unit = {},
    mathBlitzBestScore: Int = 0,
    dueMistakesCount: Int = 0,
    onNavigateToMistakes: () -> Unit = {},
    activeProfile: ChildProfile? = null,
    onOpenParentCenter: () -> Unit = {},
    onStartUnlimitedPractice: () -> Unit = {},
    onStartInteractiveTraining: () -> Unit = {},
    onRefreshAiDailyChallenge: (() -> Unit)? = null,
    isRefreshingAiDaily: Boolean = false
) {
    var showGradeDialog by remember { mutableStateOf(false) }
    var selectedInspectBadge by remember { mutableStateOf<AchievementBadge?>(null) }
    val isWideHome = LocalConfiguration.current.screenWidthDp >= 600

    if (selectedInspectBadge != null) {
        MedalDetailDialog(
            badge = selectedInspectBadge!!,
            onDismiss = { selectedInspectBadge = null }
        )
    }

    if (showGradeDialog) {
        GradeSelectionDialog(
            currentGrade = currentGrade,
            onSelect = {
                onSelectGrade(it)
                showGradeDialog = false
            },
            onDismiss = { showGradeDialog = false }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen")
    ) {
        item {
            // Top Status Bar (Grade, Coins, Diamonds, CheckIn, Settings)
            TopStatusBar(
                coins = coins,
                diamonds = diamonds,
                currentGrade = currentGrade,
                hasCheckedInToday = hasCheckedInToday,
                onGradeClick = { showGradeDialog = true },
                onCheckInClick = onOpenCheckIn,
                onSettingsClick = onOpenSettings
            )

            // Mascot Companion Hero Card
            MascotWidget(
                mascot = mascot,
                speechText = if (!hasCheckedInToday) "主人主人！今天还没签到呢，快去领每日好礼，连续签到7天送终极限定状元冠！" else "我的专长是【${mascot.species.perkDescription}】，快带我一起闯关吧！",
                onMascotClick = onNavigateToPet
            )

            if (activeProfile != null || dueMistakesCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (activeProfile != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF3E5F5))
                                .clickable { onOpenParentCenter() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "${activeProfile.avatarEmoji} ${activeProfile.name} · 家长中心",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6A1B9A)
                            )
                        }
                    }
                    if (dueMistakesCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFFFEBEE))
                                .clickable { onNavigateToMistakes() }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "⏰ $dueMistakesCount 题到期复习 ❯",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFC62828)
                            )
                        }
                    }
                }
            }

            if (!hasCheckedInToday) {
                Spacer(modifier = Modifier.height(4.dp))
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, PrimarySun.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onOpenCheckIn() }
                        .testTag("home_checkin_reminder_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🎁", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "今日登录奖励待领取！连续7天送状元金冠",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFE65100)
                            )
                        }
                        Text(
                            text = "立即领 ❯",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimarySun
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Daily Cross-Subject Challenge Card
            if (dailyTask != null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (dailyTask.isCompleted) Color(0xFFF1F8E9) else Color(0xFFFFF8E1)
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.5.dp,
                        if (dailyTask.isCompleted) Color(0xFF81C784) else Color(0xFFFFB300)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onStartDailyChallenge() }
                        .testTag("home_daily_challenge_card")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (dailyTask.isCompleted) Color(0xFFC8E6C9) else Color(0xFFFFE082)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = if (dailyTask.isCompleted) "🏆" else "⚡", fontSize = 20.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "每日跨学科挑战",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (dailyTask.isCompleted) Color(0xFF2E7D32) else Color(0xFFE65100)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    if (dailyTask.isCompleted) Color(0xFFE8F5E9) else Color(0xFFFFE0B2)
                                                )
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (dailyTask.isCompleted) "已通关" else "语数英6题",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (dailyTask.isCompleted) Color(0xFF2E7D32) else Color(0xFFE65100)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (dailyTask.isCompleted) "今日得分：${dailyTask.score}分 · 连续挑战 ${dailyTask.streak} 天 🔥"
                                        else "语文(2) + 数学(2) + 英语(2) · 赢取稀有装扮！",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            // Start Challenge button
                            Button(
                                onClick = onStartDailyChallenge,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (dailyTask.isCompleted) Color(0xFF4CAF50) else PrimarySun
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("start_daily_challenge_button")
                            ) {
                                Text(
                                    text = if (dailyTask.isCompleted) "温故" else "挑战 🚀",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Rare reward teaser pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.85f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = dailyTask.rewardItem.iconEmoji, fontSize = 16.sp)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "今日专属稀有大奖：【${dailyTask.rewardItem.name}】",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFB78103)
                                )
                            }
                            Text(
                                text = if (dailyTask.rewardItem.isOwned) "已拥有 ✨" else "未解锁 🔒",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (dailyTask.rewardItem.isOwned) Color(0xFF2E7D32) else Color(0xFFE65100)
                            )
                        }

                        if (onRefreshAiDailyChallenge != null && !dailyTask.isCompleted) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SecondarySky.copy(alpha = 0.14f))
                                        .clickable(enabled = !isRefreshingAiDaily) { onRefreshAiDailyChallenge() }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (isRefreshingAiDaily) "🤖 正在用 AI 生成今日新题..." else "🤖 AI 动态换今日新题",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SecondarySky
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Fun Training Camp Row 1: Math Blitz & Matching Game
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SecondarySky.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStartMathBlitz() }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "⚡ 口算闪电战", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0277BD))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (mathBlitzBestScore > 0) "最高 $mathBlitzBestScore 分 · 60秒挑战" else "60秒大键盘速算挑战",
                            fontSize = 10.sp,
                            color = Color(0xFF01579B)
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCE93D8)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStartMatchingGame() }
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "🔗 诗词单词连线", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6A1B9A))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "古诗名句 & 英语词汇配对",
                            fontSize = 10.sp,
                            color = Color(0xFF4A148C)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Fun Training Camp Row 2: Unlimited Dynamic Drill & Interactive Spelling/Speech/Poetry
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF81C784)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStartUnlimitedPractice() }
                        .testTag("card_unlimited_practice")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "♾️ 无限动态刷题", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${currentGrade.displayName}${currentSubject.displayName}不重样训练",
                            fontSize = 10.sp,
                            color = Color(0xFF1B5E20)
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB74D)),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onStartInteractiveTraining() }
                        .testTag("card_interactive_training")
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(text = "🎙️ 听写拼词训练", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE65100))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "英语拼词跟读 & 古诗听写",
                            fontSize = 10.sp,
                            color = Color(0xFFBF360C)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subject Selector Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Subject.entries.forEach { subj ->
                    val isSelected = subj == currentSubject
                    val tabColor = Color(subj.colorHex)

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) tabColor else Color.White
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) tabColor else Color(0xFFE0E0E0)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectSubject(subj) }
                            .testTag("subject_tab_${subj.name.lowercase()}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(text = subj.iconEmoji, fontSize = 22.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subj.displayName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "部编版",
                                fontSize = 10.sp,
                                color = if (isSelected) Color.White.copy(alpha = 0.8f) else Color.Gray
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Stats Banner
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1F8E9)),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFAED581)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable { onNavigateToStats() }
                    .testTag("home_stats_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "📊", fontSize = 18.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "查看答题进度与通过率统计看板",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF33691E)
                            )
                            Text(
                                text = "各科数据对比图表 · 关卡星级分布",
                                fontSize = 10.sp,
                                color = Color(0xFF558B2F)
                            )
                        }
                    }
                    Text(
                        text = "立即查看 ❯",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF33691E)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            // Personal Profile Electronic Medals Showcase Shelf
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.5.dp, PrimarySun.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_medals_showcase")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🏅", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "个人荣誉勋章展台",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimarySun
                            )
                        }

                        val unlockedCount = badges.count { it.isUnlocked }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(PrimarySun.copy(alpha = 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = "已点亮 $unlockedCount/${badges.size} 枚",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimarySun
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "勋章馆 ❯",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Gray,
                                modifier = Modifier
                                    .clickable { onViewAllBadges() }
                                    .testTag("view_all_badges_button")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Streak Highlight pill
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFF8E1))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🔥", fontSize = 14.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "答题最高连胜：$maxStreak 题",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFE65100)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (maxStreak >= 10) "（已达成【十全十美】钻石勋章 ✨）" else "（满10题解锁【十全十美】）",
                            fontSize = 10.sp,
                            color = Color(0xFF8D6E63)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Horizontal shelf of medals
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(badges) { badge ->
                            val isUnlocked = badge.isUnlocked
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(76.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isUnlocked) Color(0xFFFFFDF5) else Color(0xFFFAFAFA))
                                    .border(
                                        1.dp,
                                        if (isUnlocked) badge.tier.primaryColor.copy(alpha = 0.5f) else Color(0xFFE0E0E0),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { selectedInspectBadge = badge }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                                    .testTag("home_medal_${badge.id}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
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
                                        .border(2.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isUnlocked) badge.iconEmoji else "🔒",
                                        fontSize = 22.sp
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = badge.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isUnlocked) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isUnlocked) Color(0xFF2E2014) else Color.Gray,
                                    maxLines = 1
                                )

                                Text(
                                    text = if (isUnlocked) "已点亮" else "${badge.current}/${badge.target}",
                                    fontSize = 9.sp,
                                    color = if (isUnlocked) Color(0xFF2E7D32) else Color.Gray
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Section Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🗺️ ${currentGrade.displayName} · ${currentSubject.displayName}闯关地图",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimarySun
                )
                Text(
                    text = "逐级解锁 · 赢取三星",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
        }

        // Stage Cards Path (2-column adaptive layout on tablets/landscape)
        if (isWideHome) {
            items(stages.chunked(2)) { rowStages ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowStages.forEach { stage ->
                        StagePathCard(
                            stage = stage,
                            onStartStage = onStartStage,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowStages.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            itemsIndexed(stages) { _, stage ->
                StagePathCard(
                    stage = stage,
                    onStartStage = onStartStage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}

@Composable
private fun StagePathCard(
    stage: StageInfo,
    onStartStage: (StageInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    val isUnlocked = stage.isUnlocked
    val stars = stage.stars
    Column(modifier = modifier) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isUnlocked) Color.White else Color(0xFFF7F7F7)
            ),
            border = androidx.compose.foundation.BorderStroke(
                if (isUnlocked) 1.5.dp else 1.dp,
                if (isUnlocked) PrimarySun.copy(alpha = 0.4f) else Color(0xFFE0E0E0)
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isUnlocked) 3.dp else 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isUnlocked) { onStartStage(stage) }
                .testTag("stage_card_${stage.levelNumber}")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) {
                                Brush.linearGradient(listOf(JoyYellow, PrimarySun))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFE0E0E0), Color(0xFFBDBDBD)))
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isUnlocked) {
                        Text(
                            text = "${stage.levelNumber}",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "未解锁",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stage.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isUnlocked) MaterialTheme.colorScheme.onSurface else Color.Gray
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stage.description,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        (1..3).forEach { starIdx ->
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (starIdx <= stars) JoyYellow else Color(0xFFE0E0E0),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (stars > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "$stars 星通过",
                                fontSize = 11.sp,
                                color = PrimarySun,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isUnlocked) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PrimarySun.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "开始闯关",
                            tint = PrimarySun,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradeSelectionDialog(
    currentGrade: Grade,
    onSelect: (Grade) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "🎒 请选择当前就读阶段",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimarySun
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "系统将匹配对应阶段（幼儿园启蒙 ~ 六年级冲刺）的考点题库与难度",
                    fontSize = 12.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(14.dp))

                Grade.entries.forEach { grade ->
                    val isSelected = grade == currentGrade
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) PrimarySun.copy(alpha = 0.15f) else Color(0xFFF9F9F9)
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) PrimarySun else Color(0xFFEEEEEE)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onSelect(grade) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = grade.displayName,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) PrimarySun else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = grade.slogan,
                                fontSize = 12.sp,
                                color = Color.Gray,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Text(text = "✓", fontSize = 16.sp, color = PrimarySun, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("关闭", color = Color.Gray)
                    }
                }
            }
        }
    }
}
