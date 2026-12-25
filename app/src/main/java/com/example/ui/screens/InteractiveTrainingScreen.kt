package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Grade
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.CorrectLight
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongLight
import com.example.ui.theme.WrongRed
import com.example.util.SoundPlayer
import com.example.util.TtsHelper
import java.util.Locale

data class WordScrambleItem(
    val word: String,
    val meaning: String,
    val phonetic: String
)

data class PoetryBlankItem(
    val promptLine: String,
    val missingToken: String,
    val distractors: List<String>,
    val poemTitle: String
)

object WordScrambleBank {
    private val byGrade = mapOf(
        0 to listOf(
            WordScrambleItem("cat", "小猫", "/kæt/"),
            WordScrambleItem("dog", "小狗", "/dɒɡ/"),
            WordScrambleItem("pig", "小猪", "/pɪɡ/"),
            WordScrambleItem("sun", "太阳", "/sʌn/")
        ),
        1 to listOf(
            WordScrambleItem("apple", "苹果", "/ˈæpl/"),
            WordScrambleItem("book", "书本", "/bʊk/"),
            WordScrambleItem("cat", "小猫", "/kæt/"),
            WordScrambleItem("sun", "太阳", "/sʌn/")
        ),
        2 to listOf(
            WordScrambleItem("happy", "开心的", "/ˈhæpi/"),
            WordScrambleItem("tiger", "老虎", "/ˈtaɪɡər/"),
            WordScrambleItem("water", "水", "/ˈwɔːtər/"),
            WordScrambleItem("green", "绿色的", "/ɡriːn/")
        ),
        3 to listOf(
            WordScrambleItem("school", "学校", "/skuːl/"),
            WordScrambleItem("banana", "香蕉", "/bəˈnɑːnə/"),
            WordScrambleItem("family", "家庭", "/ˈfæməli/"),
            WordScrambleItem("friend", "朋友", "/frend/")
        ),
        4 to listOf(
            WordScrambleItem("library", "图书馆", "/ˈlaɪbreri/"),
            WordScrambleItem("weather", "天气", "/ˈweðər/"),
            WordScrambleItem("chicken", "鸡肉", "/ˈtʃɪkɪn/"),
            WordScrambleItem("morning", "早晨", "/ˈmɔːrnɪŋ/")
        ),
        5 to listOf(
            WordScrambleItem("science", "科学", "/ˈsaɪəns/"),
            WordScrambleItem("autumn", "秋天", "/ˈɔːtəm/"),
            WordScrambleItem("clever", "聪明的", "/ˈklevər/"),
            WordScrambleItem("bridge", "桥梁", "/brɪdʒ/")
        ),
        6 to listOf(
            WordScrambleItem("hospital", "医院", "/ˈhɒspɪtl/"),
            WordScrambleItem("journey", "旅行", "/ˈdʒɜːrni/"),
            WordScrambleItem("museum", "博物馆", "/mjuˈziːəm/"),
            WordScrambleItem("country", "国家/乡村", "/ˈkʌntri/")
        )
    )

    fun getItems(grade: Int): List<WordScrambleItem> = byGrade[grade.coerceIn(0, 6)] ?: byGrade[0]!!
}

object PoetryBlankBank {
    private val byGrade = mapOf(
        0 to listOf(
            PoetryBlankItem("鹅，鹅，鹅，曲项向（ ）歌。", "天", listOf("地", "水", "草"), "咏鹅"),
            PoetryBlankItem("小兔子，（ ）朵长。", "耳", listOf("尾", "脚", "手"), "小白兔儿歌"),
            PoetryBlankItem("红灯停，绿灯（ ）。", "行", listOf("坐", "睡", "跳"), "交通安全歌")
        ),
        1 to listOf(
            PoetryBlankItem("床前明月光，疑是（ ）上霜。", "地", listOf("天", "山", "水"), "静夜思"),
            PoetryBlankItem("白毛浮（ ）水，红掌拨清波。", "绿", listOf("青", "蓝", "黄"), "咏鹅"),
            PoetryBlankItem("松下问童子，言师（ ）药去。", "采", listOf("买", "找", "种"), "寻隐者不遇")
        ),
        2 to listOf(
            PoetryBlankItem("欲穷千里目，更（ ）一层楼。", "上", listOf("下", "登", "高"), "登鹳雀楼"),
            PoetryBlankItem("两个黄鹂（ ）翠柳，一行白鹭上青天。", "鸣", listOf("唱", "飞", "落"), "绝句"),
            PoetryBlankItem("二月春风似（ ）刀。", "剪", listOf("小", "快", "金"), "咏柳")
        ),
        3 to listOf(
            PoetryBlankItem("独在（ ）乡为异客，每逢佳节倍思亲。", "异", listOf("他", "外", "远"), "九月九日忆山东兄弟"),
            PoetryBlankItem("两岸青山（ ）对出，孤帆一片日边来。", "相", listOf("双", "面", "迎"), "望天门山"),
            PoetryBlankItem("牧童（ ）黄牛，歌声振林樾。", "骑", listOf("牵", "赶", "看"), "所见")
        ),
        4 to listOf(
            PoetryBlankItem("但使龙城飞（ ）在，不教胡马度阴山。", "将", listOf("军", "骑", "兵"), "出塞"),
            PoetryBlankItem("不识庐山真（ ）目，只缘身在此山中。", "面", listOf("样", "容", "形"), "题西林壁"),
            PoetryBlankItem("劝君更尽一（ ）酒，西出阳关无故人。", "杯", listOf("壶", "碗", "盏"), "送元二使安西")
        ),
        5 to listOf(
            PoetryBlankItem("春风又绿江南岸，明月何时（ ）我还。", "照", listOf("送", "伴", "迎"), "泊船瓜洲"),
            PoetryBlankItem("王师北定中（ ）日，家祭无忘告乃翁。", "原", listOf("国", "州", "华"), "示儿"),
            PoetryBlankItem("山外青山楼外楼，西湖（ ）舞几时休。", "歌", listOf("乐", "曲", "轻"), "题临安邸")
        ),
        6 to listOf(
            PoetryBlankItem("黑云翻墨未遮山，白雨跳（ ）乱入船。", "珠", listOf("水", "点", "雪"), "六月二十七日望湖楼醉书"),
            PoetryBlankItem("粉骨碎身浑不怕，要留（ ）白在人间。", "清", listOf("纯", "洁", "雪"), "石灰吟"),
            PoetryBlankItem("随风潜入夜，（ ）物细无声。", "润", listOf("滋", "照", "雨"), "春夜喜雨")
        )
    )

    fun getItems(grade: Int): List<PoetryBlankItem> = byGrade[grade.coerceIn(0, 6)] ?: byGrade[0]!!
}

fun evaluateSpeechSimilarity(target: String, spoken: String): Int {
    val t = target.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
    val s = spoken.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }
    if (t.isEmpty() || s.isEmpty()) return 0
    if (s == t || s.contains(t)) return 100
    val dp = Array(t.length + 1) { IntArray(s.length + 1) }
    for (i in 0..t.length) dp[i][0] = i
    for (j in 0..s.length) dp[0][j] = j
    for (i in 1..t.length) {
        for (j in 1..s.length) {
            val cost = if (t[i - 1] == s[j - 1]) 0 else 1
            dp[i][j] = minOf(dp[i - 1][j] + 1, dp[i][j - 1] + 1, dp[i - 1][j - 1] + cost)
        }
    }
    val dist = dp[t.length][s.length]
    val maxLen = maxOf(t.length, s.length)
    return (((maxLen - dist).toFloat() / maxLen) * 100).toInt().coerceIn(0, 100)
}

private enum class InteractiveTab(val label: String) {
    ENGLISH_SPELLING("🔤 英语拼词与口语"),
    CHINESE_DICTATION("✍️ 语文听写与填诗")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveTrainingScreen(
    grade: Grade,
    soundPlayer: SoundPlayer,
    ttsHelper: TtsHelper?,
    onCompleteReward: (coins: Int, exp: Int) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(InteractiveTab.ENGLISH_SPELLING) }

    val wordList = remember(grade) { WordScrambleBank.getItems(grade.gradeNumber) }
    var wordIdx by remember { mutableIntStateOf(0) }
    val currentWord = wordList[wordIdx % wordList.size]
    val scrambledLetters = remember(currentWord) {
        currentWord.word.toList().mapIndexed { idx, c -> idx to c }.shuffled()
    }
    val chosenLetterIndices = remember(currentWord) { mutableStateListOf<Int>() }
    var spellingResult by remember(currentWord) { mutableStateOf<Boolean?>(null) }
    var speechFeedback by remember(currentWord) { mutableStateOf<String?>(null) }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenList = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val bestSpoken = spokenList?.firstOrNull().orEmpty()
            val bestScore = spokenList?.maxOfOrNull { evaluateSpeechSimilarity(currentWord.word, it) } ?: 0
            if (bestScore >= 75) {
                soundPlayer.playCorrect()
                onCompleteReward(10, 8)
                speechFeedback = "🎙️ 发音很棒！识别到「$bestSpoken」，匹配度 $bestScore%（+10金币）"
            } else {
                speechFeedback = "🎙️ 识别到「$bestSpoken」，匹配度 $bestScore%，点击朗读再试一次~"
            }
        }
    }

    val poetryList = remember(grade) { PoetryBlankBank.getItems(grade.gradeNumber) }
    var poetryIdx by remember { mutableIntStateOf(0) }
    var isDictationBlindMode by remember { mutableStateOf(false) }
    val currentPoem = poetryList[poetryIdx % poetryList.size]
    val poemChoices = remember(currentPoem) {
        (listOf(currentPoem.missingToken) + currentPoem.distractors).shuffled()
    }
    var selectedPoemToken by remember(currentPoem) { mutableStateOf<String?>(null) }
    var poemResult by remember(currentPoem) { mutableStateOf<Boolean?>(null) }

    BackHandler { onExit() }

    Scaffold(
        topBar = {
            Surface(color = Color.White, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onExit) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回", tint = PrimarySun)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("🎙️ 听说拼写训练营 · ${grade.displayName}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = PrimarySun)
                        Text("听音拼单词 · 口语跟读 · 古诗填字听写", fontSize = 11.sp, color = Color.Gray)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFFDFBF7))
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
                .testTag("interactive_training_screen")
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                InteractiveTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) SecondarySky else Color.White)
                            .border(1.dp, if (selected) SecondarySky else Color(0xFFE0E0E0), RoundedCornerShape(12.dp))
                            .clickable { activeTab = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else Color.DarkGray
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (activeTab == InteractiveTab.ENGLISH_SPELLING) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "第 ${(wordIdx % wordList.size) + 1} / ${wordList.size} 词 · 听音拼写",
                            fontSize = 11.sp,
                            color = SecondarySky,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = currentWord.meaning,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(text = currentWord.phonetic, fontSize = 13.sp, color = Color.Gray)

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    ttsHelper?.speak(currentWord.word, isEnglish = true)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🔊 听发音", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "en-US")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "请大声朗读单词：${currentWord.word}")
                                    }
                                    if (intent.resolveActivity(context.packageManager) != null) {
                                        speechLauncher.launch(intent)
                                    } else {
                                        speechFeedback = "当前设备未安装系统语音识别组件，可用下方字母块完成拼写~"
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("🎙️ 口语跟读", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (speechFeedback != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = speechFeedback!!, fontSize = 11.sp, color = SecondarySky, textAlign = TextAlign.Center)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        val assembled = chosenLetterIndices.map { idx -> scrambledLetters.first { it.first == idx }.second }.joinToString("")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when (spellingResult) {
                                        true -> CorrectLight
                                        false -> WrongLight
                                        null -> Color(0xFFF5F7FA)
                                    }
                                )
                                .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(14.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = assembled.ifEmpty { "请依次点击下方字母拼出单词" },
                                fontSize = if (assembled.isEmpty()) 13.sp else 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (assembled.isEmpty()) Color.Gray else MaterialTheme.colorScheme.onSurface,
                                letterSpacing = 3.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            scrambledLetters.forEach { (origIdx, ch) ->
                                val isUsed = chosenLetterIndices.contains(origIdx)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isUsed) Color(0xFFEEEEEE) else PrimarySun.copy(alpha = 0.14f))
                                        .border(1.dp, if (isUsed) Color.LightGray else PrimarySun, RoundedCornerShape(10.dp))
                                        .clickable(enabled = !isUsed && spellingResult != true) {
                                            chosenLetterIndices.add(origIdx)
                                            spellingResult = null
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = ch.toString(),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isUsed) Color.Gray else PrimarySun
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    chosenLetterIndices.clear()
                                    spellingResult = null
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("重拼", fontSize = 12.sp)
                            }
                            Button(
                                onClick = {
                                    val isOk = assembled.equals(currentWord.word, ignoreCase = true)
                                    spellingResult = isOk
                                    if (isOk) {
                                        soundPlayer.playCorrect()
                                        onCompleteReward(12, 10)
                                    } else {
                                        soundPlayer.playWrong()
                                    }
                                },
                                enabled = chosenLetterIndices.size == currentWord.word.length,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                                modifier = Modifier.weight(1.4f)
                            ) {
                                Text("检查拼写 ✓", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (spellingResult != null) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (spellingResult == true) "🎉 拼写全对！${currentWord.word}（+12金币）" else "❌ 再听一次发音试试哦，注意字母顺序~",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (spellingResult == true) CorrectGreen else WrongRed
                            )
                            if (spellingResult == true) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { wordIdx++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = CorrectGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("下一个单词 →", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📜《${currentPoem.poemTitle}》",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimarySun
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("盲听听写", fontSize = 11.sp, color = Color.Gray)
                                Spacer(modifier = Modifier.width(4.dp))
                                Switch(
                                    checked = isDictationBlindMode,
                                    onCheckedChange = {
                                        isDictationBlindMode = it
                                        if (it) {
                                            ttsHelper?.speak(
                                                currentPoem.promptLine.replace("（ ）", "什么"),
                                                isEnglish = false
                                            )
                                        }
                                    }
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                ttsHelper?.speak(
                                    currentPoem.promptLine.replace("（ ）", currentPoem.missingToken),
                                    isEnglish = false
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("🔊 朗读全句（听写模式可关闭文字显示）", fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFFFFDF5))
                                .border(1.dp, PrimarySun.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isDictationBlindMode && poemResult == null) {
                                    "🎧 请点击上方「朗读全句」听写填空"
                                } else {
                                    currentPoem.promptLine
                                },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        Text("选择括号中正确的字：", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            poemChoices.forEach { tok ->
                                val isChosen = selectedPoemToken == tok
                                val isRight = tok == currentPoem.missingToken
                                val bg = when {
                                    poemResult != null && isRight -> CorrectLight
                                    poemResult == false && isChosen -> WrongLight
                                    isChosen -> SecondarySky.copy(alpha = 0.16f)
                                    else -> Color(0xFFF5F5F5)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bg)
                                        .border(BorderStroke(1.dp, if (isChosen) SecondarySky else Color(0xFFE0E0E0)), RoundedCornerShape(12.dp))
                                        .clickable(enabled = poemResult != true) {
                                            selectedPoemToken = tok
                                            val ok = tok == currentPoem.missingToken
                                            poemResult = ok
                                            if (ok) {
                                                soundPlayer.playCorrect()
                                                onCompleteReward(12, 10)
                                            } else {
                                                soundPlayer.playWrong()
                                            }
                                        }
                                        .padding(vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = tok, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (poemResult != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (poemResult == true) "🎉 填诗正确！（+12金币）" else "❌ 再想想这首《${currentPoem.poemTitle}》哦~",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (poemResult == true) CorrectGreen else WrongRed
                            )
                            if (poemResult == true) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { poetryIdx++ },
                                    colors = ButtonDefaults.buttonColors(containerColor = CorrectGreen),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("下一题 →", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
