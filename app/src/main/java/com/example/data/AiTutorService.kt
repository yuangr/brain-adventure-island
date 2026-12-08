package com.example.data

import com.example.model.MistakeItem
import com.example.model.Question
import com.example.model.Subject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class AiTutorService {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private fun readGeminiApiKey(): String? {
        return try {
            val clazz = Class.forName("com.example.BuildConfig")
            val field = clazz.getField("GEMINI_API_KEY")
            (field.get(null) as? String)?.takeIf { it.isNotBlank() && !it.startsWith("MY_") }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 生成与错题考点匹配的同类型变式题：
     * 若配置了有效 GEMINI_API_KEY 则优先调用 Gemini 生成并解析，否则使用本地智能变式题引擎。
     */
    suspend fun generateVariantQuestion(mistake: MistakeItem): Question = withContext(Dispatchers.IO) {
        val apiKey = readGeminiApiKey()
        if (apiKey != null) {
            try {
                val remote = callGeminiVariant(apiKey, mistake)
                if (remote != null) return@withContext remote
            } catch (_: Exception) {}
        }
        generateLocalVariant(mistake)
    }

    private fun callGeminiVariant(apiKey: String, mistake: MistakeItem): Question? {
        val prompt = """
            你是小学教材辅导老师。请根据以下学生错题生成1道同考点但数字或场景不同的4选1单选题，严格输出纯JSON（不要markdown代码块）：
            原题：${mistake.questionText}
            学科：${mistake.subject.displayName}
            JSON字段要求：
            {"title":"短标题","questionText":"新题干","options":["A","B","C","D"],"correctOptionIndex":0,"hint1":"知识点提示","hint2":"排除某两个错误选项的提示","eliminatedOptionIndices":[1,2],"hint3":"详细解析"}
        """.trimIndent()

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", prompt) })
                    })
                })
            })
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=$apiKey"
        val req = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string() ?: return null
            val root = JSONObject(raw)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text") ?: return null
            val clean = text.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val qJson = JSONObject(clean)
            val optsArr = qJson.optJSONArray("options") ?: return null
            if (optsArr.length() != 4) return null
            val opts = (0 until 4).map { optsArr.getString(it) }
            val correctIdx = qJson.optInt("correctOptionIndex", 0).coerceIn(0, 3)
            val elimArr = qJson.optJSONArray("eliminatedOptionIndices")
            val elim = mutableListOf<Int>()
            if (elimArr != null) {
                for (i in 0 until elimArr.length()) {
                    val v = elimArr.getInt(i)
                    if (v in 0..3 && v != correctIdx) elim.add(v)
                }
            }
            if (elim.isEmpty()) {
                elim.addAll((0..3).filter { it != correctIdx }.take(2))
            }
            return Question(
                id = "AI_VAR_${mistake.questionId}_${System.currentTimeMillis()}",
                grade = 1,
                subject = mistake.subject,
                levelNumber = 1,
                title = qJson.optString("title", "AI 智能变式题"),
                textbookSource = "AI 智能变式巩固 · ${mistake.subject.displayName}",
                questionText = qJson.optString("questionText"),
                options = opts,
                correctOptionIndex = correctIdx,
                hint1Knowledge = qJson.optString("hint1", mistake.explanation),
                hint2Clue = qJson.optString("hint2", "仔细核对题意，先排除明显不合理的选项。"),
                eliminatedOptionIndices = elim,
                hint3DetailedSolution = qJson.optString("hint3", mistake.explanation)
            )
        }
    }

    /**
     * 本地离线智能变式题生成器（100% 稳定可用）
     */
    fun generateLocalVariant(mistake: MistakeItem, seed: Long = System.currentTimeMillis()): Question {
        val rng = Random(seed)
        if (mistake.subject == Subject.MATH) {
            return generateMathVariant(mistake, rng)
        }

        // 语文 / 英语：优先从同科题库中挑一道不同题号的强化题，并附带针对性提示
        val candidates = QuestionRepository.getAllQuestions()
            .filter { it.subject == mistake.subject && it.id != mistake.questionId && !it.isMultipleChoice }
        if (candidates.isNotEmpty()) {
            val picked = candidates[rng.nextInt(candidates.size)]
            return picked.copy(
                id = "VAR_${picked.id}_${seed % 10000}",
                title = "AI 变式巩固 · ${picked.title}",
                textbookSource = "智能变式练习 · ${picked.textbookSource}",
                hint1Knowledge = "【错因针对提醒】上次错选了“${mistake.studentWrongAnswer}”，这次先看清关键词再作答！${picked.hint1Knowledge}"
            )
        }

        // 保底构造（保留原选项打乱顺序）
        val pairs = mistake.options.mapIndexed { idx, s -> s to (idx == mistake.correctOptionIndex) }.shuffled(rng)
        val newCorrectIdx = pairs.indexOfFirst { it.second }.coerceAtLeast(0)
        val elim = pairs.indices.filter { it != newCorrectIdx }.take(2)
        return Question(
            id = "VAR_${mistake.questionId}_${seed % 10000}",
            subject = mistake.subject,
            title = "AI 巩固复习",
            textbookSource = "变式巩固 · ${mistake.textbookSource}",
            questionText = "【换位强化】${mistake.questionText}",
            options = pairs.map { it.first },
            correctOptionIndex = newCorrectIdx,
            hint1Knowledge = "上次错选了“${mistake.studentWrongAnswer}”，请回忆核心考点！",
            hint2Clue = "仔细对比各选项差异，排除明显干扰项。",
            eliminatedOptionIndices = elim,
            hint3DetailedSolution = mistake.explanation
        )
    }

    private fun generateMathVariant(mistake: MistakeItem, rng: Random): Question {
        val text = mistake.questionText
        val id = "VAR_MAT_${mistake.questionId}_${rng.nextInt(1000, 9999)}"
        return when {
            text.contains("3x") || text.contains("方程") -> {
                val a = rng.nextInt(2, 6)
                val x = rng.nextInt(4, 15)
                val b = rng.nextInt(5, 25)
                val rhs = a * x + b
                val opts = buildUniqueIntOptions(x, rng)
                val correctIdx = opts.indexOf(x.toString())
                Question(
                    id = id,
                    subject = Subject.MATH,
                    title = "AI 变式 · 简易方程",
                    textbookSource = "AI 智能数学变式",
                    questionText = "解方程：${a}x + $b = $rhs，那么 x 的值是多少？",
                    options = opts,
                    correctOptionIndex = correctIdx,
                    hint1Knowledge = "先把方程两边同时减去 $b，得到 ${a}x = ${rhs - b}。",
                    hint2Clue = "用 ${rhs - b} ÷ $a 即可求出 x。",
                    eliminatedOptionIndices = (0..3).filter { it != correctIdx }.take(2),
                    hint3DetailedSolution = "${a}x = $rhs - $b = ${rhs - b}，所以 x = ${rhs - b} ÷ $a = $x。"
                )
            }
            text.contains("×") || text.contains("乘法") -> {
                val a = rng.nextInt(4, 10)
                val b = rng.nextInt(4, 10)
                val ans = a * b
                val opts = buildUniqueIntOptions(ans, rng)
                val correctIdx = opts.indexOf(ans.toString())
                Question(
                    id = id,
                    subject = Subject.MATH,
                    title = "AI 变式 · 乘法运算",
                    textbookSource = "AI 智能数学变式",
                    questionText = "计算算式：$a × $b = ？",
                    options = opts,
                    correctOptionIndex = correctIdx,
                    hint1Knowledge = "背诵 $a 的乘法口诀，或理解为 $a 个 $b 相加。",
                    hint2Clue = "先算 $a × ${b - 1} = ${a * (b - 1)}，再加上一个 $a。",
                    eliminatedOptionIndices = (0..3).filter { it != correctIdx }.take(2),
                    hint3DetailedSolution = "$a × $b = $ans。"
                )
            }
            else -> {
                val a = rng.nextInt(12, 45)
                val b = rng.nextInt(6, 25)
                val ans = a + b
                val opts = buildUniqueIntOptions(ans, rng)
                val correctIdx = opts.indexOf(ans.toString())
                Question(
                    id = id,
                    subject = Subject.MATH,
                    title = "AI 变式 · 心算强化",
                    textbookSource = "AI 智能数学变式",
                    questionText = "请快速计算：$a + $b = ？",
                    options = opts,
                    correctOptionIndex = correctIdx,
                    hint1Knowledge = "个位与个位相加，十位与十位相加，注意满十进 1。",
                    hint2Clue = "尾数 ${a % 10} + ${b % 10} 的个位数字是 ${(a + b) % 10}。",
                    eliminatedOptionIndices = (0..3).filter { it != correctIdx }.take(2),
                    hint3DetailedSolution = "$a + $b = $ans。"
                )
            }
        }
    }

    private fun buildUniqueIntOptions(answer: Int, rng: Random): List<String> {
        val set = linkedSetOf(answer)
        val offsets = listOf(-3, -2, -1, 1, 2, 3, 5, 10, -5)
        while (set.size < 4) {
            val cand = (answer + offsets[rng.nextInt(offsets.size)]).coerceAtLeast(1)
            set.add(cand)
        }
        return set.map { it.toString() }.shuffled(rng)
    }

    fun getTargetedDiagnosis(mistake: MistakeItem): String {
        val repeatWarning = if (mistake.wrongCount >= 2) {
            "这道题已经累计答错 ${mistake.wrongCount} 次，属于重点易错考点！\n"
        } else ""
        val wrongReason = if (mistake.studentWrongAnswer.contains("超时")) {
            "上次是因为思考时间超过 45 秒未作答，建议先看题干关键词再快速排除明显干扰项。"
        } else {
            "上次误选了「${mistake.studentWrongAnswer}」，容易与「${mistake.correctAnswer}」混淆。"
        }
        return "${repeatWarning}🔍 诊断建议：$wrongReason\n✅ 记忆口诀：${mistake.explanation.ifEmpty { "紧扣课本原文定义与公式多加练习即可掌握。" }}"
    }
}
