package com.example.data

import android.graphics.Bitmap
import android.util.Base64
import com.example.model.AiConfig
import com.example.model.AiProtocol
import com.example.model.AiProviderPreset
import com.example.model.AiVisionCapability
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
import java.io.ByteArrayOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlin.random.Random

data class RecognizedMistake(
    val subject: Subject,
    val questionText: String,
    val correctAnswer: String,
    val studentWrongAnswer: String,
    val explanation: String
)

class AiTutorService {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var activeConfig: AiConfig = AiConfig()

    fun updateConfig(config: AiConfig) {
        activeConfig = config
    }

    fun getConfig(): AiConfig = activeConfig

    private fun readGeminiApiKey(): String? {
        return try {
            val clazz = Class.forName("com.example.BuildConfig")
            val field = clazz.getField("GEMINI_API_KEY")
            (field.get(null) as? String)?.takeIf { it.isNotBlank() && !it.startsWith("MY_") }
        } catch (_: Exception) {
            null
        }
    }

    fun normalizeBaseUrl(raw: String): String = raw.trim().trimEnd('/')

    fun buildModelsUrl(protocol: AiProtocol, baseUrl: String, apiKey: String): String {
        val base = normalizeBaseUrl(baseUrl)
        return when (protocol) {
            AiProtocol.OPENAI_COMPATIBLE -> if (base.endsWith("/models")) base else "$base/models"
            AiProtocol.GEMINI -> {
                val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
                if (base.contains("/v1beta") || base.endsWith("/v1")) {
                    "$base/models?key=$encodedKey"
                } else {
                    "$base/v1beta/models?key=$encodedKey"
                }
            }
            AiProtocol.ANTHROPIC -> if (base.endsWith("/v1")) "$base/models" else "$base/v1/models"
        }
    }

    fun parseOpenAiModelsJson(raw: String): List<String> {
        return try {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("data") ?: root.optJSONArray("models") ?: return emptyList()
            val list = linkedSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").ifBlank { obj.optString("name") }.trim()
                if (id.isNotBlank()) list.add(id)
            }
            list.sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseGeminiModelsJson(raw: String): List<String> {
        return try {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("models") ?: return emptyList()
            val list = linkedSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods")
                val supportsGenerate = if (methods != null && methods.length() > 0) {
                    (0 until methods.length()).any { methods.optString(it) == "generateContent" }
                } else {
                    true
                }
                if (!supportsGenerate) continue
                val name = obj.optString("name").removePrefix("models/").trim()
                if (name.isNotBlank()) list.add(name)
            }
            list.sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun parseAnthropicModelsJson(raw: String): List<String> {
        return try {
            val root = JSONObject(raw)
            val arr = root.optJSONArray("data") ?: return emptyList()
            val list = linkedSetOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                if (id.isNotBlank()) list.add(id)
            }
            list.sorted()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun fetchAvailableModels(
        protocol: AiProtocol,
        baseUrl: String,
        apiKey: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        val normalizedBase = normalizeBaseUrl(baseUrl)
        val trimmedKey = apiKey.trim()
        if (normalizedBase.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("请先填写 Base URL"))
        }
        if (trimmedKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("请先填写 API Key"))
        }
        try {
            val url = buildModelsUrl(protocol, normalizedBase, trimmedKey)
            val reqBuilder = Request.Builder().url(url).get()
            when (protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> {
                    reqBuilder.addHeader("Authorization", "Bearer $trimmedKey")
                }
                AiProtocol.GEMINI -> {
                    // API Key is attached as query parameter
                }
                AiProtocol.ANTHROPIC -> {
                    reqBuilder.addHeader("x-api-key", trimmedKey)
                    reqBuilder.addHeader("anthropic-version", "2023-06-01")
                }
            }
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val reason = when (resp.code) {
                        401, 403 -> "鉴权失败 (${resp.code})，请检查 API Key 权限或余额"
                        404 -> "接口地址无效 (404)，请检查 Base URL 是否包含版本路径如 /v1"
                        else -> "请求失败 (${resp.code}): ${rawBody.take(120)}"
                    }
                    return@withContext Result.failure(IllegalStateException(reason))
                }
                val models = when (protocol) {
                    AiProtocol.OPENAI_COMPATIBLE -> parseOpenAiModelsJson(rawBody)
                    AiProtocol.GEMINI -> parseGeminiModelsJson(rawBody)
                    AiProtocol.ANTHROPIC -> parseAnthropicModelsJson(rawBody)
                }
                if (models.isEmpty()) {
                    Result.failure(IllegalStateException("未读取到可用模型（部分厂商不支持列出模型，可手动输入模型名）"))
                } else {
                    Result.success(models)
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("网络或接口解析异常：${e.message ?: "请检查网络与地址"}"))
        }
    }

    /**
     * 生成与错题考点匹配的同类型变式题：
     * 优先使用应用内配置的 AI 协议（OpenAI 兼容 / Gemini 原生 / Anthropic 原生），
     * 次优使用编译期 GEMINI_API_KEY，否则平滑回退至本地智能变式题引擎。
     */
    suspend fun generateVariantQuestion(mistake: MistakeItem): Question = withContext(Dispatchers.IO) {
        val cfg = activeConfig
        if (cfg.isConfigured) {
            try {
                val remote = when (cfg.protocol) {
                    AiProtocol.OPENAI_COMPATIBLE -> callOpenAiCompatibleVariant(cfg, mistake)
                    AiProtocol.GEMINI -> callGeminiVariant(cfg.baseUrl, cfg.apiKey, cfg.model, mistake)
                    AiProtocol.ANTHROPIC -> callAnthropicVariant(cfg, mistake)
                }
                if (remote != null) return@withContext remote
            } catch (_: Exception) {}
        }
        val buildKey = readGeminiApiKey()
        if (buildKey != null) {
            try {
                val remote = callGeminiVariant(
                    baseUrl = AiProviderPreset.GEMINI.defaultBaseUrl,
                    apiKey = buildKey,
                    model = AiProviderPreset.GEMINI.defaultModel,
                    mistake = mistake
                )
                if (remote != null) return@withContext remote
            } catch (_: Exception) {}
        }
        generateLocalVariant(mistake)
    }

    private fun buildVariantPrompt(mistake: MistakeItem): String = """
        你是小学教材辅导老师。请根据以下学生错题生成1道同考点但数字或场景不同的4选1单选题，严格输出纯JSON（不要markdown代码块）：
        原题：${mistake.questionText}
        学科：${mistake.subject.displayName}
        JSON字段要求：
        {"title":"短标题","questionText":"新题干","options":["A","B","C","D"],"correctOptionIndex":0,"hint1":"知识点提示","hint2":"排除某两个错误选项的提示","eliminatedOptionIndices":[1,2],"hint3":"详细解析"}
    """.trimIndent()

    private fun callOpenAiCompatibleVariant(config: AiConfig, mistake: MistakeItem): Question? {
        val base = normalizeBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val modelName = config.model.trim().ifBlank { "gpt-4o-mini" }

        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put("temperature", 0.6)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "你是专注中国小学1-6年级的智慧辅导老师，只输出有效JSON。")
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", buildVariantPrompt(mistake))
                })
            })
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string() ?: return null
            val root = JSONObject(raw)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content") ?: return null
            return parseVariantQuestionJson(content, mistake)
        }
    }

    private fun callGeminiVariant(
        baseUrl: String,
        apiKey: String,
        model: String,
        mistake: MistakeItem
    ): Question? {
        val base = normalizeBaseUrl(baseUrl).ifBlank { AiProviderPreset.GEMINI.defaultBaseUrl }
        val cleanModel = model.trim().removePrefix("models/").ifBlank { "gemini-2.5-flash" }
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        val url = if (base.contains("/v1beta") || base.endsWith("/v1")) {
            "$base/models/$cleanModel:generateContent?key=$encodedKey"
        } else {
            "$base/v1beta/models/$cleanModel:generateContent?key=$encodedKey"
        }

        val bodyJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", buildVariantPrompt(mistake)) })
                    })
                })
            })
        }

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
            return parseVariantQuestionJson(text, mistake)
        }
    }

    private fun callAnthropicVariant(config: AiConfig, mistake: MistakeItem): Question? {
        val base = normalizeBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"
        val modelName = config.model.trim().ifBlank { AiProviderPreset.ANTHROPIC.defaultModel }

        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put("max_tokens", 1024)
            put("messages", JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", buildVariantPrompt(mistake))
                })
            })
        }

        val req = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", "2023-06-01")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()

        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val raw = resp.body?.string() ?: return null
            val root = JSONObject(raw)
            val arr = root.optJSONArray("content") ?: return null
            val text = (0 until arr.length())
                .mapNotNull { arr.optJSONObject(it) }
                .firstOrNull { it.optString("type") == "text" }
                ?.optString("text") ?: return null
            return parseVariantQuestionJson(text, mistake)
        }
    }

    fun parseVariantQuestionJson(rawText: String, mistake: MistakeItem): Question? {
        return try {
            val withoutThink = rawText.replace(Regex("<think>[\\s\\S]*?</think>"), "").trim()
            val stripped = withoutThink
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
            val firstBrace = stripped.indexOf('{')
            val lastBrace = stripped.lastIndexOf('}')
            if (firstBrace < 0 || lastBrace <= firstBrace) return null
            val clean = stripped.substring(firstBrace, lastBrace + 1)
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
            val qText = qJson.optString("questionText").trim()
            if (qText.isBlank()) return null
            Question(
                id = "AI_VAR_${mistake.questionId}_${System.currentTimeMillis()}",
                grade = 1,
                subject = mistake.subject,
                levelNumber = 1,
                title = qJson.optString("title", "AI 智能变式题"),
                textbookSource = "AI 智能变式巩固 · ${mistake.subject.displayName}",
                questionText = qText,
                options = opts,
                correctOptionIndex = correctIdx,
                hint1Knowledge = qJson.optString("hint1", mistake.explanation),
                hint2Clue = qJson.optString("hint2", "仔细核对题意，先排除明显不合理的选项。"),
                eliminatedOptionIndices = elim,
                hint3DetailedSolution = qJson.optString("hint3", mistake.explanation)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun parseRecognizedMistakeJson(rawText: String): RecognizedMistake? {
        return try {
            val withoutThink = rawText.replace(Regex("<think>[\\s\\S]*?</think>"), "").trim()
            val stripped = withoutThink.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val first = stripped.indexOf('{')
            val last = stripped.lastIndexOf('}')
            if (first < 0 || last <= first) return null
            val obj = JSONObject(stripped.substring(first, last + 1))
            val subjRaw = obj.optString("subject", "数学").trim()
            val subject = when {
                subjRaw.contains("语") || subjRaw.equals("CHINESE", ignoreCase = true) -> Subject.CHINESE
                subjRaw.contains("英") || subjRaw.equals("ENGLISH", ignoreCase = true) -> Subject.ENGLISH
                else -> Subject.MATH
            }
            val qText = obj.optString("questionText").trim()
            val correct = obj.optString("correctAnswer").trim()
            if (qText.isBlank() || correct.isBlank()) return null
            RecognizedMistake(
                subject = subject,
                questionText = qText,
                correctAnswer = correct,
                studentWrongAnswer = obj.optString("studentWrongAnswer").trim(),
                explanation = obj.optString("explanation").trim()
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun recognizeMistakeFromBitmap(bitmap: Bitmap): Result<RecognizedMistake> = withContext(Dispatchers.IO) {
        val cfg = activeConfig.resolveVisionEndpoint()
        if (!cfg.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("请先在「家长中心 → AI 接口设置」配置支持视觉识图的模型（若主模型为 DeepSeek 等纯文本模型，请开启「独立视觉接口」）")
            )
        }
        if (cfg.baseUrl.contains("api.deepseek.com", ignoreCase = true) &&
            !AiVisionCapability.isLikelyVisionModel(cfg.model, cfg.protocol, cfg.presetId)
        ) {
            return@withContext Result.failure(
                IllegalStateException(
                    "DeepSeek 官方模型（${cfg.model}）仅支持纯文本，不支持拍照识图。请在「家长中心 → AI 接口设置」开启「独立视觉接口」（如智谱 glm-4v-flash / 通义 qwen-vl-plus / Gemini），或手输题干后点击「AI 纯文本解题」。"
                )
            )
        }
        try {
            val maxDim = 1024
            val scaled = if (bitmap.width > maxDim || bitmap.height > maxDim) {
                val scale = minOf(maxDim.toFloat() / bitmap.width, maxDim.toFloat() / bitmap.height)
                Bitmap.createScaledBitmap(bitmap, (bitmap.width * scale).toInt().coerceAtLeast(1), (bitmap.height * scale).toInt().coerceAtLeast(1), true)
            } else {
                bitmap
            }
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            val base64Img = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)

            val prompt = """
                你是小学作业错题识别助手。请仔细识别图片中的题目与答题情况，严格输出纯JSON（不要markdown代码块）：
                {"subject":"数学或语文或英语","questionText":"完整题目文字","correctAnswer":"正确答案","studentWrongAnswer":"若图中有手写错答则提取否则留空","explanation":"面向小学生的清晰解析"}
            """.trimIndent()

            val replyResult = when (cfg.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> callOpenAiVision(cfg, prompt, base64Img)
                AiProtocol.GEMINI -> callGeminiVision(cfg, prompt, base64Img)
                AiProtocol.ANTHROPIC -> callAnthropicVision(cfg, prompt, base64Img)
            }
            val rawReply = replyResult.getOrElse { err ->
                return@withContext Result.failure(err)
            }

            val parsed = parseRecognizedMistakeJson(rawReply)
                ?: return@withContext Result.failure(IllegalStateException("未能从 AI 回复中解析出题目，请确保拍照清晰"))
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("AI 拍照识题失败：${e.message ?: "请检查网络或切换支持多模态的模型"}"))
        }
    }

    /**
     * 纯文本 AI 解题（适配 DeepSeek、GLM-4-Flash、Qwen-Plus 等纯文本模型）
     */
    suspend fun solveMistakeFromText(
        questionText: String,
        subjectHint: Subject? = null,
        studentWrongAnswer: String = ""
    ): Result<RecognizedMistake> = withContext(Dispatchers.IO) {
        val cleanQuestion = questionText.trim()
        if (cleanQuestion.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("请先输入题目内容"))
        }
        val cfg = activeConfig
        if (!cfg.isConfigured) {
            return@withContext Result.failure(
                IllegalStateException("请先在「家长中心 → AI 接口设置」配置 API Key 与模型")
            )
        }
        try {
            val subjectLine = subjectHint?.displayName ?: "自动判断（数学或语文或英语）"
            val wrongLine = studentWrongAnswer.trim().ifBlank { "未填写" }
            val prompt = """
                你是中国小学1-6年级全科辅导老师。请根据以下题目文字完成学科判断、标准答案与面向小学生的分步解析，严格输出纯JSON（不要markdown代码块）：
                学科参考：$subjectLine
                题目内容：$cleanQuestion
                学生错答：$wrongLine
                JSON格式：
                {"subject":"数学或语文或英语","questionText":"整理规范后的完整题目文字","correctAnswer":"简洁准确的正确答案","studentWrongAnswer":"学生错答（若未提供可留空）","explanation":"面向小学生的清晰分步解题解析"}
            """.trimIndent()

            val rawReply = when (cfg.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> callOpenAiText(cfg, prompt)
                AiProtocol.GEMINI -> callGeminiText(cfg, prompt)
                AiProtocol.ANTHROPIC -> callAnthropicText(cfg, prompt)
            } ?: return@withContext Result.failure(
                IllegalStateException("AI 解题请求失败或返回为空，请检查主模型配置与网络连接")
            )

            val parsed = parseRecognizedMistakeJson(rawReply)
                ?: return@withContext Result.failure(IllegalStateException("未能从 AI 回复中解析出答案，请重试或补充题干条件"))
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("AI 纯文本解题失败：${e.message ?: "网络或接口异常"}"))
        }
    }

    private fun extractHttpErrorMessage(code: Int, rawBody: String, modelName: String): String {
        val lower = rawBody.lowercase()
        if (code == 401 || code == 403) {
            return "视觉模型鉴权失败 (HTTP $code)，请检查视觉接口 API Key 或余额"
        }
        if (listOf("image_url", "vision", "multimodal", "does not support image", "image input", "unknown variant").any { lower.contains(it) }) {
            return "当前视觉模型（$modelName）不支持图片输入 (HTTP $code)。请在「家长中心 → AI 接口设置」切换支持识图的模型或开启「独立视觉接口」"
        }
        val detail = try {
            JSONObject(rawBody).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        } ?: rawBody.take(120).ifBlank { "无详细信息" }
        return "视觉接口请求失败 (HTTP $code)：$detail"
    }

    private fun callOpenAiVision(config: AiConfig, prompt: String, base64Jpeg: String): Result<String> {
        val base = normalizeBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val modelName = config.model.trim().ifBlank { "gpt-4o-mini" }

        val contentArr = JSONArray().apply {
            put(JSONObject().put("type", "text").put("text", prompt))
            put(JSONObject().put("type", "image_url").put("image_url", JSONObject().put("url", "data:image/jpeg;base64,$base64Jpeg")))
        }
        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, modelName)))
            }
            val content = JSONObject(rawBody).optJSONArray("choices")?.optJSONObject(0)
                ?.optJSONObject("message")?.optString("content").orEmpty()
            return if (content.isBlank()) {
                Result.failure(IllegalStateException("视觉模型（$modelName）返回内容为空"))
            } else {
                Result.success(content)
            }
        }
    }

    private fun callGeminiVision(config: AiConfig, prompt: String, base64Jpeg: String): Result<String> {
        val base = normalizeBaseUrl(config.baseUrl).ifBlank { AiProviderPreset.GEMINI.defaultBaseUrl }
        val cleanModel = config.model.trim().removePrefix("models/").ifBlank { "gemini-2.5-flash" }
        val encodedKey = URLEncoder.encode(config.apiKey.trim(), "UTF-8")
        val url = if (base.contains("/v1beta") || base.endsWith("/v1")) {
            "$base/models/$cleanModel:generateContent?key=$encodedKey"
        } else {
            "$base/v1beta/models/$cleanModel:generateContent?key=$encodedKey"
        }
        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            put(JSONObject().put("inline_data", JSONObject().put("mime_type", "image/jpeg").put("data", base64Jpeg)))
        }
        val bodyJson = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
        val req = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, cleanModel)))
            }
            val text = JSONObject(rawBody).optJSONArray("candidates")?.optJSONObject(0)
                ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)?.optString("text").orEmpty()
            return if (text.isBlank()) {
                Result.failure(IllegalStateException("Gemini 视觉模型（$cleanModel）返回内容为空"))
            } else {
                Result.success(text)
            }
        }
    }

    private fun callAnthropicVision(config: AiConfig, prompt: String, base64Jpeg: String): Result<String> {
        val base = normalizeBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"
        val modelName = config.model.trim().ifBlank { AiProviderPreset.ANTHROPIC.defaultModel }
        val contentArr = JSONArray().apply {
            put(JSONObject().put("type", "image").put("source", JSONObject().apply {
                put("type", "base64")
                put("media_type", "image/jpeg")
                put("data", base64Jpeg)
            }))
            put(JSONObject().put("type", "text").put("text", prompt))
        }
        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put("max_tokens", 1024)
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentArr)))
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", "2023-06-01")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                return Result.failure(IllegalStateException(extractHttpErrorMessage(resp.code, rawBody, modelName)))
            }
            val arr = JSONObject(rawBody).optJSONArray("content")
            val text = if (arr != null) {
                (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                    .firstOrNull { it.optString("type") == "text" }?.optString("text").orEmpty()
            } else ""
            return if (text.isBlank()) {
                Result.failure(IllegalStateException("Claude 视觉模型（$modelName）返回内容为空"))
            } else {
                Result.success(text)
            }
        }
    }

    fun parseQuestionListJson(rawText: String, grade: Int): List<Question> {
        return try {
            val withoutThink = rawText.replace(Regex("<think>[\\s\\S]*?</think>"), "").trim()
            val stripped = withoutThink.removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val firstBracket = stripped.indexOf('[')
            val lastBracket = stripped.lastIndexOf(']')
            if (firstBracket < 0 || lastBracket <= firstBracket) return emptyList()
            val arr = JSONArray(stripped.substring(firstBracket, lastBracket + 1))
            val result = mutableListOf<Question>()
            val ts = System.currentTimeMillis()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val optsArr = obj.optJSONArray("options") ?: continue
                if (optsArr.length() != 4) continue
                val opts = (0 until 4).map { optsArr.getString(it) }
                val correctIdx = obj.optInt("correctOptionIndex", 0).coerceIn(0, 3)
                val subjRaw = obj.optString("subject", "MATH").uppercase()
                val subject = when {
                    subjRaw.contains("CHI") || subjRaw.contains("语") -> Subject.CHINESE
                    subjRaw.contains("ENG") || subjRaw.contains("英") -> Subject.ENGLISH
                    else -> Subject.MATH
                }
                val qText = obj.optString("questionText").trim()
                if (qText.isBlank()) continue
                val elim = (0..3).filter { it != correctIdx }.take(2)
                result.add(
                    Question(
                        id = "AI_DAILY_G${grade}_${i}_$ts",
                        grade = grade.coerceIn(0, 6),
                        subject = subject,
                        levelNumber = 1,
                        title = obj.optString("title", "AI 每日定制题"),
                        textbookSource = "🤖 AI 每日智能命题 · ${grade}年级",
                        questionText = qText,
                        options = opts,
                        correctOptionIndex = correctIdx,
                        hint1Knowledge = obj.optString("hint1", "结合课本核心知识点仔细审题。"),
                        hint2Clue = obj.optString("hint2", "先排除两个明显不合理的干扰项。"),
                        eliminatedOptionIndices = elim,
                        hint3DetailedSolution = obj.optString("hint3", "答案是：${opts[correctIdx]}。")
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeQuestionsToJson(questions: List<Question>): String {
        val arr = JSONArray()
        questions.forEach { q ->
            arr.put(JSONObject().apply {
                put("id", q.id)
                put("grade", q.grade)
                put("subject", q.subject.name)
                put("title", q.title)
                put("textbookSource", q.textbookSource)
                put("questionText", q.questionText)
                put("options", JSONArray(q.options))
                put("correctOptionIndex", q.correctOptionIndex)
                put("hint1Knowledge", q.hint1Knowledge)
                put("hint2Clue", q.hint2Clue)
                put("eliminatedOptionIndices", JSONArray(q.eliminatedOptionIndices))
                put("hint3DetailedSolution", q.hint3DetailedSolution)
            })
        }
        return arr.toString()
    }

    fun deserializeQuestionsFromJson(json: String): List<Question> {
        return try {
            val arr = JSONArray(json)
            val list = mutableListOf<Question>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val optsArr = o.optJSONArray("options") ?: continue
                val opts = (0 until optsArr.length()).map { optsArr.getString(it) }
                if (opts.size < 2) continue
                val cIdx = o.optInt("correctOptionIndex", 0).coerceIn(0, opts.lastIndex)
                val elimArr = o.optJSONArray("eliminatedOptionIndices")
                val elim = if (elimArr != null) {
                    (0 until elimArr.length()).map { elimArr.getInt(it) }.filter { it in opts.indices && it != cIdx }
                } else {
                    opts.indices.filter { it != cIdx }.take(2)
                }
                val subj = try {
                    Subject.valueOf(o.optString("subject", "MATH"))
                } catch (_: Exception) {
                    Subject.MATH
                }
                list.add(
                    Question(
                        id = o.optString("id", "CACHED_$i"),
                        grade = o.optInt("grade", 1),
                        subject = subj,
                        levelNumber = 1,
                        title = o.optString("title", "AI 每日定制题"),
                        textbookSource = o.optString("textbookSource", "🤖 AI 每日智能命题"),
                        questionText = o.optString("questionText"),
                        options = opts,
                        correctOptionIndex = cIdx,
                        hint1Knowledge = o.optString("hint1Knowledge"),
                        hint2Clue = o.optString("hint2Clue"),
                        eliminatedOptionIndices = elim,
                        hint3DetailedSolution = o.optString("hint3DetailedSolution")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun generateDailyChallengeQuestions(
        grade: Int,
        weakTopics: List<String>
    ): Result<List<Question>> = withContext(Dispatchers.IO) {
        val cfg = activeConfig
        if (!cfg.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在家长中心配置 AI 接口与 API Key"))
        }
        val gradeLabel = com.example.model.Grade.fromNumber(grade).displayName
        val difficultyNote = if (grade == 0) "题目必须非常简单具体、贴近幼儿生活（认数字、认识颜色/动物/礼貌习惯、5以内简单加减、ABC字母启蒙），不要出超出学龄前的难题。" else ""
        val weakNote = if (weakTopics.isNotEmpty()) "，重点围绕学生近期薄弱点：${weakTopics.take(3).joinToString("、")}" else ""
        val prompt = """
            请为中国${gradeLabel}学生设计6道每日综合挑战4选1单选题（语文2道、数学2道、英语2道）$weakNote。$difficultyNote
            严格输出JSON数组（不要markdown代码块），每个元素字段如下：
            [{"subject":"CHINESE或MATH或ENGLISH","title":"短标题","questionText":"题干","options":["A","B","C","D"],"correctOptionIndex":0,"hint1":"知识点","hint2":"排除提示","hint3":"完整解析"}]
        """.trimIndent()
        try {
            val rawReply = when (cfg.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> callOpenAiText(cfg, prompt)
                AiProtocol.GEMINI -> callGeminiText(cfg, prompt)
                AiProtocol.ANTHROPIC -> callAnthropicText(cfg, prompt)
            } ?: return@withContext Result.failure(IllegalStateException("AI 服务无响应或鉴权失败"))

            val parsed = parseQuestionListJson(rawReply, grade)
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("AI 返回格式异常，已保留本地每日题库"))
            } else {
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("生成每日新题失败：${e.message ?: "网络异常"}"))
        }
    }

    suspend fun generateExpansionBatch(
        grade: Int,
        subject: Subject,
        levelNumber: Int = 1,
        count: Int = 6,
        existingTexts: List<String> = emptyList()
    ): Result<List<Question>> = withContext(Dispatchers.IO) {
        val cfg = activeConfig
        if (!cfg.isConfigured) {
            return@withContext Result.failure(IllegalStateException("请先在「家长中心 → AI 接口设置」配置 API Key"))
        }
        val g = grade.coerceIn(0, 6)
        val gradeLabel = com.example.model.Grade.fromNumber(g).displayName
        val difficultyNote = if (g == 0) {
            "必须是幼儿园（3-6岁）非常简单的启蒙内容：动物叫声、颜色生活常识、5-10以内数数与加减、基础图形、ABC与最常见单词，语言温柔童趣。"
        } else {
            "难度严格匹配部编版/人教版${gradeLabel}${subject.displayName}课标。"
        }
        val avoidNote = if (existingTexts.isNotEmpty()) {
            "请勿重复以下已有题目主题：${existingTexts.take(12).joinToString("；") { it.take(24) }}。"
        } else ""
        val prompt = """
            请为中国${gradeLabel}学生新增 $count 道【${subject.displayName}】4选1单选题用于扩充题库。
            $difficultyNote
            $avoidNote
            严格输出纯JSON数组（不要markdown代码块），每题字段：
            [{"subject":"${subject.name}","title":"短标题","questionText":"题干","options":["A","B","C","D"],"correctOptionIndex":0,"hint1":"知识点提示","hint2":"排除线索","hint3":"详细解析"}]
        """.trimIndent()

        try {
            val rawReply = when (cfg.protocol) {
                AiProtocol.OPENAI_COMPATIBLE -> callOpenAiText(cfg, prompt)
                AiProtocol.GEMINI -> callGeminiText(cfg, prompt)
                AiProtocol.ANTHROPIC -> callAnthropicText(cfg, prompt)
            } ?: return@withContext Result.failure(IllegalStateException("AI 扩充请求失败或无响应，请检查网络与 API Key"))

            val existingNorm = existingTexts.map { normalizeQuestionKey(it) }.toSet()
            val ts = System.currentTimeMillis()
            val parsed = parseQuestionListJson(rawReply, g)
                .filter { normalizeQuestionKey(it.questionText) !in existingNorm }
                .distinctBy { normalizeQuestionKey(it.questionText) }
                .mapIndexed { idx, q ->
                    q.copy(
                        id = "AI_EXP_G${g}_${subject.name}_L${levelNumber}_${ts}_$idx",
                        grade = g,
                        subject = subject,
                        levelNumber = levelNumber.coerceIn(1, 5),
                        textbookSource = "🤖 AI 自动扩充 · $gradeLabel${subject.displayName}"
                    )
                }
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("AI 未返回不重复的有效题目，请重试"))
            } else {
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("AI 自动扩充失败：${e.message ?: "网络异常"}"))
        }
    }

    fun parseCustomImportJson(
        rawJson: String,
        fallbackGrade: Int,
        fallbackSubject: Subject,
        fallbackLevel: Int = 1
    ): List<Question> {
        val g = fallbackGrade.coerceIn(0, 6)
        val ts = System.currentTimeMillis()
        val parsed = parseQuestionListJson(rawJson, g)
        return parsed.mapIndexed { idx, q ->
            val resolvedLevel = q.levelNumber.coerceIn(1, 5)
            q.copy(
                id = "CUSTOM_IMP_G${g}_${fallbackSubject.name}_L${resolvedLevel}_${ts}_$idx",
                grade = g,
                subject = if (rawJson.contains("CHINESE", ignoreCase = true) || rawJson.contains("ENGLISH", ignoreCase = true) || rawJson.contains("MATH", ignoreCase = true)) q.subject else fallbackSubject,
                levelNumber = if (fallbackLevel in 1..5) fallbackLevel else resolvedLevel,
                textbookSource = "📥 自定义导入题库"
            )
        }
    }

    private fun normalizeQuestionKey(text: String): String =
        text.lowercase().replace(Regex("[\\s\\p{Punct}，。？！、；：“”‘’（）]"), "")

    private fun callOpenAiText(config: AiConfig, prompt: String): String? {
        val base = normalizeBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val modelName = config.model.trim().ifBlank { "gpt-4o-mini" }
        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put("temperature", 0.7)
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = JSONObject(resp.body?.string().orEmpty())
            return root.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
        }
    }

    private fun callGeminiText(config: AiConfig, prompt: String): String? {
        val base = normalizeBaseUrl(config.baseUrl).ifBlank { AiProviderPreset.GEMINI.defaultBaseUrl }
        val cleanModel = config.model.trim().removePrefix("models/").ifBlank { "gemini-2.5-flash" }
        val encodedKey = URLEncoder.encode(config.apiKey.trim(), "UTF-8")
        val url = if (base.contains("/v1beta") || base.endsWith("/v1")) {
            "$base/models/$cleanModel:generateContent?key=$encodedKey"
        } else {
            "$base/v1beta/models/$cleanModel:generateContent?key=$encodedKey"
        }
        val bodyJson = JSONObject().put("contents", JSONArray().put(
            JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
        ))
        val req = Request.Builder().url(url).post(bodyJson.toString().toRequestBody("application/json".toMediaType())).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = JSONObject(resp.body?.string().orEmpty())
            return root.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
                ?.optJSONArray("parts")?.optJSONObject(0)?.optString("text")
        }
    }

    private fun callAnthropicText(config: AiConfig, prompt: String): String? {
        val base = normalizeBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/v1")) "$base/messages" else "$base/v1/messages"
        val modelName = config.model.trim().ifBlank { AiProviderPreset.ANTHROPIC.defaultModel }
        val bodyJson = JSONObject().apply {
            put("model", modelName)
            put("max_tokens", 1800)
            put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
        }
        val req = Request.Builder()
            .url(url)
            .addHeader("x-api-key", config.apiKey.trim())
            .addHeader("anthropic-version", "2023-06-01")
            .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val root = JSONObject(resp.body?.string().orEmpty())
            val arr = root.optJSONArray("content") ?: return null
            return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
                .firstOrNull { it.optString("type") == "text" }?.optString("text")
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
