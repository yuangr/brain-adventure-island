package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.Grade
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectLight
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongLight
import com.example.ui.theme.WrongRed
import com.example.util.SoundPlayer

enum class MatchingMode(val title: String, val emoji: String) {
    POETRY("古诗上下句配对", "📜"),
    VOCAB("中英词汇配对", "🔤")
}

data class MatchPair(
    val id: String,
    val left: String,
    val right: String
)

object MatchingDataBank {
    private val poetryPairs = mapOf(
        0 to listOf(
            MatchPair("p0_1", "大", "小"),
            MatchPair("p0_2", "上", "下"),
            MatchPair("p0_3", "白天", "黑夜"),
            MatchPair("p0_4", "太阳", "月亮")
        ),
        1 to listOf(
            MatchPair("p1_1", "曲项向天歌", "白毛浮绿水"),
            MatchPair("p1_2", "江南可采莲", "莲叶何田田"),
            MatchPair("p1_3", "松下问童子", "言师采药去"),
            MatchPair("p1_4", "床前明月光", "疑是地上霜")
        ),
        2 to listOf(
            MatchPair("p2_1", "欲穷千里目", "更上一层楼"),
            MatchPair("p2_2", "飞流直下三千尺", "疑是银河落九天"),
            MatchPair("p2_3", "不知细叶谁裁出", "二月春风似剪刀"),
            MatchPair("p2_4", "两个黄鹂鸣翠柳", "一行白鹭上青天")
        ),
        3 to listOf(
            MatchPair("p3_1", "天门中断楚江开", "碧水东流至此回"),
            MatchPair("p3_2", "停车坐爱枫林晚", "霜叶红于二月花"),
            MatchPair("p3_3", "爆竹声中一岁除", "春风送暖入屠苏"),
            MatchPair("p3_4", "独在异乡为异客", "每逢佳节倍思亲")
        ),
        4 to listOf(
            MatchPair("p4_1", "横看成岭侧成峰", "远近高低各不同"),
            MatchPair("p4_2", "但使龙城飞将在", "不教胡马度阴山"),
            MatchPair("p4_3", "梅子金黄杏子肥", "麦花雪白菜花稀"),
            MatchPair("p4_4", "洛阳亲友如相问", "一片冰心在玉壶")
        ),
        5 to listOf(
            MatchPair("p5_1", "王师北定中原日", "家祭无忘告乃翁"),
            MatchPair("p5_2", "姑苏城外寒山寺", "夜半钟声到客船"),
            MatchPair("p5_3", "白日放歌须纵酒", "青春作伴好还乡"),
            MatchPair("p5_4", "青箬笠，绿蓑衣", "斜风细雨不须归")
        ),
        6 to listOf(
            MatchPair("p6_1", "明月别枝惊鹊", "清风半夜鸣蝉"),
            MatchPair("p6_2", "千磨万击还坚劲", "任尔东西南北风"),
            MatchPair("p6_3", "粉骨碎身浑不怕", "要留清白在人间"),
            MatchPair("p6_4", "五岭逶迤腾细浪", "乌蒙磅礴走泥丸")
        )
    )

    private val vocabPairs = mapOf(
        0 to listOf(
            MatchPair("v0_1", "cat", "小猫"),
            MatchPair("v0_2", "dog", "小狗"),
            MatchPair("v0_3", "red", "红色"),
            MatchPair("v0_4", "apple", "苹果")
        ),
        1 to listOf(
            MatchPair("v1_1", "apple", "苹果"),
            MatchPair("v1_2", "cat", "小猫"),
            MatchPair("v1_3", "schoolbag", "书包"),
            MatchPair("v1_4", "red", "红色")
        ),
        2 to listOf(
            MatchPair("v2_1", "panda", "大熊猫"),
            MatchPair("v2_2", "Sunday", "星期日"),
            MatchPair("v2_3", "window", "窗户"),
            MatchPair("v2_4", "family", "家庭")
        ),
        3 to listOf(
            MatchPair("v3_1", "China", "中国"),
            MatchPair("v3_2", "watermelon", "西瓜"),
            MatchPair("v3_3", "under", "在……下面"),
            MatchPair("v3_4", "fifteen", "十五")
        ),
        4 to listOf(
            MatchPair("v4_1", "library", "图书馆"),
            MatchPair("v4_2", "breakfast", "早餐"),
            MatchPair("v4_3", "cloudy", "多云的"),
            MatchPair("v4_4", "tomatoes", "西红柿（复数）")
        ),
        5 to listOf(
            MatchPair("v5_1", "hard-working", "勤奋的"),
            MatchPair("v5_2", "October", "十月"),
            MatchPair("v5_3", "autumn", "秋天"),
            MatchPair("v5_4", "mine", "我的（名词性）")
        ),
        6 to listOf(
            MatchPair("v6_1", "post office", "邮局"),
            MatchPair("v6_2", "on foot", "步行"),
            MatchPair("v6_3", "scientist", "科学家"),
            MatchPair("v6_4", "yesterday", "昨天")
        )
    )

    fun getPairs(grade: Int, mode: MatchingMode): List<MatchPair> {
        val map = if (mode == MatchingMode.POETRY) poetryPairs else vocabPairs
        return map[grade.coerceIn(0, 6)] ?: map[0]!!
    }
}

@Composable
fun MatchingGameScreen(
    grade: Grade,
    soundPlayer: SoundPlayer,
    onComplete: (correctPairs: Int) -> Unit,
    onExit: () -> Unit
) {
    var mode by remember { mutableStateOf(MatchingMode.POETRY) }
    var roundKey by remember { mutableIntStateOf(0) }

    val pairs = remember(grade, mode, roundKey) {
        MatchingDataBank.getPairs(grade.gradeNumber, mode)
    }
    val shuffledRight = remember(pairs) { pairs.shuffled() }

    var selectedLeftId by remember { mutableStateOf<String?>(null) }
    val matchedIds = remember(pairs) { mutableStateListOf<String>() }
    var wrongRightId by remember { mutableStateOf<String?>(null) }
    var mistakesMade by remember(pairs) { mutableIntStateOf(0) }
    var isCompleted by remember(pairs) { mutableStateOf(false) }

    BackHandler { onExit() }

    if (isCompleted) {
        Dialog(onDismissRequest = {}) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "🔗", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "连线大挑战通关！", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = PrimarySun)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "全部 ${pairs.size} 组配对成功 · 失误 $mistakesMade 次", fontSize = 13.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "奖励 +${(pairs.size * 10)} 金币 & +${(pairs.size * 6)} 萌宠经验",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CorrectGreen
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                mode = if (mode == MatchingMode.POETRY) MatchingMode.VOCAB else MatchingMode.POETRY
                                roundKey += 1
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("切换另一模式")
                        }
                        Button(
                            onClick = onExit,
                            colors = ButtonDefaults.buttonColors(containerColor = SecondarySky),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("返回地图")
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = PrimarySun)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "🔗 诗词与单词连线挑战", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${grade.displayName} · 先点左侧再点右侧配对", fontSize = 11.sp, color = Color.Gray)
                    }
                    Text(
                        text = "${matchedIds.size}/${pairs.size}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CorrectGreen
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFFFDF7))
                .padding(16.dp)
                .testTag("matching_game_screen")
        ) {
            // Mode Switch Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MatchingMode.entries.forEach { m ->
                    val selected = mode == m
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) PrimarySun else Color.White
                        ),
                        border = BorderStroke(1.dp, if (selected) PrimarySun else Color(0xFFE0E0E0)),
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                mode = m
                                roundKey += 1
                            }
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${m.emoji} ${m.title}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Two-column Matching Board
            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pairs.forEach { pair ->
                        val isMatched = matchedIds.contains(pair.id)
                        val isSelected = selectedLeftId == pair.id
                        val bg = when {
                            isMatched -> CorrectLight
                            isSelected -> PrimarySun.copy(alpha = 0.16f)
                            else -> Color.White
                        }
                        val border = when {
                            isMatched -> CorrectGreen
                            isSelected -> PrimarySun
                            else -> Color(0xFFE0E0E0)
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = bg),
                            border = BorderStroke(if (isSelected || isMatched) 2.dp else 1.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable(enabled = !isMatched) {
                                    selectedLeftId = pair.id
                                    wrongRightId = null
                                }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isMatched) "✓ ${pair.left}" else pair.left,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMatched) CorrectGreen else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }

                // Right Column
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    shuffledRight.forEach { pair ->
                        val isMatched = matchedIds.contains(pair.id)
                        val isWrongFlash = wrongRightId == pair.id
                        val bg = when {
                            isMatched -> CorrectLight
                            isWrongFlash -> WrongLight
                            else -> Color.White
                        }
                        val border = when {
                            isMatched -> CorrectGreen
                            isWrongFlash -> WrongRed
                            else -> Color(0xFFE0E0E0)
                        }
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = bg),
                            border = BorderStroke(if (isMatched || isWrongFlash) 2.dp else 1.dp, border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clickable(enabled = !isMatched && selectedLeftId != null) {
                                    val leftId = selectedLeftId ?: return@clickable
                                    if (leftId == pair.id) {
                                        matchedIds.add(pair.id)
                                        selectedLeftId = null
                                        wrongRightId = null
                                        soundPlayer.playCorrect()
                                        if (matchedIds.size == pairs.size) {
                                            isCompleted = true
                                            soundPlayer.playVictory()
                                            onComplete(pairs.size)
                                        }
                                    } else {
                                        wrongRightId = pair.id
                                        mistakesMade += 1
                                        soundPlayer.playWrong()
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isMatched) "✓ ${pair.right}" else pair.right,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isMatched) CorrectGreen else if (isWrongFlash) WrongRed else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
