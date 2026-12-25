package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.ui.theme.JoyYellow
import com.example.ui.theme.PrimarySun
import com.example.ui.theme.SecondarySky
import com.example.ui.theme.WrongRed
import com.example.util.SoundPlayer
import kotlinx.coroutines.delay
import kotlin.random.Random

data class MathBlitzProblem(
    val expression: String,
    val answer: String,
    val hint: String
)

object MathBlitzGenerator {
    fun nextProblem(grade: Int, rng: Random = Random): MathBlitzProblem {
        return when (grade.coerceIn(0, 6)) {
            0 -> {
                val a = rng.nextInt(1, 5)
                val b = rng.nextInt(1, 5)
                if (rng.nextBoolean()) {
                    MathBlitzProblem("$a + $b = ?", (a + b).toString(), "伸出小手指合起来数一数")
                } else {
                    val big = a + b
                    MathBlitzProblem("$big - $b = ?", a.toString(), "从 $big 往回数 $b 下")
                }
            }
            1 -> {
                val a = rng.nextInt(3, 13)
                val b = rng.nextInt(2, 10)
                if (rng.nextBoolean()) {
                    MathBlitzProblem("$a + $b = ?", (a + b).toString(), "凑十法加法")
                } else {
                    val big = a + b
                    MathBlitzProblem("$big - $b = ?", a.toString(), "想加法算减法")
                }
            }
            2 -> {
                if (rng.nextBoolean()) {
                    val a = rng.nextInt(2, 10)
                    val b = rng.nextInt(2, 10)
                    MathBlitzProblem("$a × $b = ?", (a * b).toString(), "表内乘法口诀")
                } else {
                    val b = rng.nextInt(2, 10)
                    val q = rng.nextInt(2, 10)
                    val a = b * q
                    MathBlitzProblem("$a ÷ $b = ?", q.toString(), "用乘法口诀求商")
                }
            }
            3 -> {
                val a = rng.nextInt(12, 49)
                val b = rng.nextInt(2, 9)
                if (rng.nextBoolean()) {
                    MathBlitzProblem("$a × $b = ?", (a * b).toString(), "拆成整十数和个位数分别相乘")
                } else {
                    val c = rng.nextInt(15, 50)
                    MathBlitzProblem("$a + $c = ?", (a + c).toString(), "两位数口算加法")
                }
            }
            4 -> {
                val type = rng.nextInt(3)
                when (type) {
                    0 -> {
                        val k = rng.nextInt(2, 10)
                        MathBlitzProblem("25 × ${k * 4} = ?", (25 * k * 4).toString(), "记住 25 × 4 = 100")
                    }
                    1 -> {
                        val a = rng.nextInt(120, 350)
                        val b = rng.nextInt(30, 110)
                        MathBlitzProblem("$a - $b = ?", (a - b).toString(), "三位数减法")
                    }
                    else -> {
                        val a = rng.nextInt(15, 40)
                        MathBlitzProblem("$a × 10 = ?", (a * 10).toString(), "末尾添一个0")
                    }
                }
            }
            5 -> {
                if (rng.nextBoolean()) {
                    val a = rng.nextInt(2, 8)
                    val x = rng.nextInt(3, 16)
                    val rhs = a * x
                    MathBlitzProblem("${a}x = $rhs，x = ?", x.toString(), "方程两边同除以 $a")
                } else {
                    val a = rng.nextInt(1, 9) * 5
                    MathBlitzProblem("0.2 × $a = ?", (a * 2 / 10.0).let {
                        if (it == it.toInt().toDouble()) it.toInt().toString() else it.toString()
                    }, "先算 2 × $a 再点小数点")
                }
            }
            else -> {
                if (rng.nextBoolean()) {
                    val pct = listOf(10, 20, 25, 50).random(rng)
                    val base = listOf(40, 60, 80, 100, 120, 200).random(rng)
                    MathBlitzProblem("$base 的 $pct% = ?", (base * pct / 100).toString(), "百分数转分数或小数乘")
                } else {
                    val denom = listOf(2, 3, 4, 5).random(rng)
                    val k = rng.nextInt(2, 9)
                    val total = denom * k
                    MathBlitzProblem("$total × (1/$denom) = ?", k.toString(), "相当于 $total ÷ $denom")
                }
            }
        }
    }
}

@Composable
fun MathBlitzScreen(
    grade: Grade,
    bestScore: Int,
    soundPlayer: SoundPlayer,
    onFinish: (score: Int, correctCount: Int) -> Unit,
    onExit: () -> Unit
) {
    var timeLeft by remember { mutableIntStateOf(60) }
    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var inputText by remember { mutableStateOf("") }
    var feedbackMsg by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    var problem by remember { mutableStateOf(MathBlitzGenerator.nextProblem(grade.gradeNumber)) }
    var isFinished by remember { mutableStateOf(false) }

    LaunchedEffect(isFinished) {
        if (!isFinished) {
            while (timeLeft > 0) {
                delay(1000L)
                timeLeft -= 1
            }
            isFinished = true
            soundPlayer.playVictory()
            onFinish(score, correctCount)
        }
    }

    BackHandler { onExit() }

    if (isFinished) {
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
                    Text(text = "⚡", fontSize = 42.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "60秒口算闪电战结算", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = PrimarySun)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = "本次得分：$score 分", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE65100))
                    Text(text = "答对题数：$correctCount 题 · 历史最高：${maxOf(bestScore, score)} 分", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "奖励 +${(correctCount * 8).coerceIn(10, 120)} 金币 & +${(correctCount * 5).coerceIn(10, 80)} 萌宠经验",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = CorrectGreen
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                timeLeft = 60
                                score = 0
                                correctCount = 0
                                combo = 0
                                inputText = ""
                                feedbackMsg = null
                                problem = MathBlitzGenerator.nextProblem(grade.gradeNumber)
                                isFinished = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("再来一局")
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "退出", tint = PrimarySun)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "⚡ 60秒口算闪电战", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text(text = "${grade.displayName} · 历史最高 $bestScore 分", fontSize = 11.sp, color = Color.Gray)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (timeLeft <= 10) Color(0xFFFFEBEE) else Color(0xFFFFF8E1))
                            .border(1.dp, if (timeLeft <= 10) WrongRed else JoyYellow, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "⏱️ ${timeLeft}s",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (timeLeft <= 10) WrongRed else Color(0xFFE65100)
                        )
                    }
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
                .testTag("math_blitz_screen"),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Score & Combo Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "得分：$score", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = PrimarySun)
                Text(
                    text = if (combo >= 2) "🔥 $combo 连击加成！" else "答对：$correctCount 题",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (combo >= 2) Color(0xFFE65100) else Color.Gray
                )
            }

            // Problem Display Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(2.dp, SecondarySky.copy(alpha = 0.4f)),
                elevation = CardDefaults.cardElevation(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(text = "💡 ${problem.hint}", fontSize = 12.sp, color = SecondarySky, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = problem.expression,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF5F8FF))
                            .border(1.5.dp, SecondarySky, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = inputText.ifEmpty { "请点击下方数字输入答案" },
                            fontSize = if (inputText.isEmpty()) 14.sp else 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (inputText.isEmpty()) Color.Gray else PrimarySun
                        )
                    }

                    feedbackMsg?.let { (msg, ok) ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = msg,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (ok) CorrectGreen else WrongRed
                        )
                    }
                }
            }

            // Kid-Friendly Large Numpad
            val submitAnswer = {
                if (inputText.isNotEmpty() && !isFinished) {
                    val isRight = inputText.trim() == problem.answer
                    if (isRight) {
                        combo += 1
                        correctCount += 1
                        score += 10 + (combo - 1).coerceAtMost(5) * 2
                        feedbackMsg = "✓ 正确！+${10 + (combo - 1).coerceAtMost(5) * 2}分" to true
                        soundPlayer.playCorrect()
                    } else {
                        combo = 0
                        feedbackMsg = "✗ 正确答案是 ${problem.answer}" to false
                        soundPlayer.playWrong()
                    }
                    inputText = ""
                    problem = MathBlitzGenerator.nextProblem(grade.gradeNumber)
                }
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf(".", "0", "⌫")
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { key ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (key == "⌫") Color(0xFFFFEBEE) else Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clickable {
                                        when (key) {
                                            "⌫" -> if (inputText.isNotEmpty()) inputText = inputText.dropLast(1)
                                            "." -> if (!inputText.contains(".") && inputText.length < 6) inputText += "."
                                            else -> if (inputText.length < 6) inputText += key
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (key == "⌫") WrongRed else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = submitAnswer,
                    enabled = inputText.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimarySun),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(text = "确认提交 ⚡", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
