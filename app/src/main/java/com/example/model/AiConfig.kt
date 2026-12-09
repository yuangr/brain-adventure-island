package com.example.model

enum class AiProtocol(
    val id: String,
    val displayName: String,
    val shortLabel: String
) {
    OPENAI_COMPATIBLE("openai_compatible", "OpenAI 标准兼容协议", "OpenAI 兼容"),
    GEMINI("gemini", "Google Gemini 原生协议", "Gemini 原生"),
    ANTHROPIC("anthropic", "Anthropic Claude 原生协议", "Claude 原生");

    companion object {
        fun fromId(id: String?): AiProtocol = entries.find { it.id == id } ?: OPENAI_COMPATIBLE
    }
}

enum class AiProviderPreset(
    val id: String,
    val displayName: String,
    val protocol: AiProtocol,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val defaultVisionModel: String?
) {
    DEEPSEEK(
        "deepseek",
        "DeepSeek",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.deepseek.com/v1",
        "deepseek-chat",
        null
    ),
    OPENAI(
        "openai",
        "OpenAI",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.openai.com/v1",
        "gpt-4o-mini",
        "gpt-4o-mini"
    ),
    QWEN(
        "qwen",
        "通义千问",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://dashscope.aliyuncs.com/compatible-mode/v1",
        "qwen-plus",
        "qwen-vl-plus"
    ),
    DOUBAO(
        "doubao",
        "豆包火山",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://ark.cn-beijing.volces.com/api/v3",
        "doubao-1-5-pro-32k-250115",
        "doubao-1-5-vision-pro-32k-250115"
    ),
    ZHIPU(
        "zhipu",
        "智谱 GLM",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://open.bigmodel.cn/api/paas/v4",
        "glm-4-flash",
        "glm-4v-flash"
    ),
    MOONSHOT(
        "moonshot",
        "Kimi",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.moonshot.cn/v1",
        "moonshot-v1-8k",
        "moonshot-v1-8k-vision-preview"
    ),
    SILICONFLOW(
        "siliconflow",
        "硅基流动",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.siliconflow.cn/v1",
        "Qwen/Qwen2.5-7B-Instruct",
        "Qwen/Qwen2.5-VL-72B-Instruct"
    ),
    GEMINI(
        "gemini",
        "Google Gemini",
        AiProtocol.GEMINI,
        "https://generativelanguage.googleapis.com",
        "gemini-2.5-flash",
        "gemini-2.5-flash"
    ),
    ANTHROPIC(
        "anthropic",
        "Anthropic Claude",
        AiProtocol.ANTHROPIC,
        "https://api.anthropic.com",
        "claude-3-5-haiku-latest",
        "claude-3-5-sonnet-latest"
    ),
    CUSTOM(
        "custom",
        "自定义/中转站",
        AiProtocol.OPENAI_COMPATIBLE,
        "",
        "",
        null
    );

    val supportsVisionPreset: Boolean
        get() = defaultVisionModel != null || this == CUSTOM

    companion object {
        fun fromId(id: String?): AiProviderPreset = entries.find { it.id == id } ?: DEEPSEEK
    }
}

enum class AiVisionMode(val id: String, val label: String) {
    FOLLOW_PRIMARY("follow_primary", "跟随主模型"),
    SAME_PROVIDER_MODEL("same_provider_model", "同厂商视觉"),
    DEDICATED_PROVIDER("dedicated_provider", "独立视觉接口");

    companion object {
        fun fromId(id: String?): AiVisionMode = entries.find { it.id == id } ?: FOLLOW_PRIMARY
    }
}

object AiVisionCapability {
    private val visionKeywords = listOf(
        "vl", "vision", "4v", "gpt-4o", "gpt-4.1", "gpt-4.5", "gpt-5",
        "o1", "o3", "o4", "gemini", "claude-3", "claude-4",
        "qvq", "pixtral", "llava", "minicpm-v", "internvl", "step-1v", "omni"
    )

    fun isLikelyVisionModel(
        modelId: String,
        protocol: AiProtocol,
        presetId: String = ""
    ): Boolean {
        val m = modelId.trim().lowercase()
        if (m.isBlank()) return false
        if (m.startsWith("deepseek-") && !m.contains("vl") && !m.contains("vision")) return false
        if (presetId == AiProviderPreset.DEEPSEEK.id && !m.contains("vl") && !m.contains("vision")) return false
        if (protocol == AiProtocol.GEMINI && !m.contains("embedding") && !m.contains("aqa")) return true
        if (protocol == AiProtocol.ANTHROPIC &&
            (m.contains("claude-3") || m.contains("claude-4") || m.contains("sonnet") || m.contains("opus") || m.contains("haiku"))
        ) {
            return true
        }
        return visionKeywords.any { m.contains(it) }
    }
}

data class AiConfig(
    val presetId: String = AiProviderPreset.DEEPSEEK.id,
    val protocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
    val baseUrl: String = AiProviderPreset.DEEPSEEK.defaultBaseUrl,
    val apiKey: String = "",
    val model: String = AiProviderPreset.DEEPSEEK.defaultModel,
    val cachedModels: List<String> = emptyList(),
    val visionMode: AiVisionMode = AiVisionMode.FOLLOW_PRIMARY,
    val visionPresetId: String = AiProviderPreset.ZHIPU.id,
    val visionProtocol: AiProtocol = AiProviderPreset.ZHIPU.protocol,
    val visionBaseUrl: String = AiProviderPreset.ZHIPU.defaultBaseUrl,
    val visionApiKey: String = "",
    val visionModel: String = AiProviderPreset.ZHIPU.defaultVisionModel ?: "glm-4v-flash",
    val visionCachedModels: List<String> = emptyList()
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && baseUrl.isNotBlank()

    fun resolveVisionEndpoint(): AiConfig = when (visionMode) {
        AiVisionMode.FOLLOW_PRIMARY -> this
        AiVisionMode.SAME_PROVIDER_MODEL -> copy(
            model = visionModel.trim().ifBlank { model }
        )
        AiVisionMode.DEDICATED_PROVIDER -> AiConfig(
            presetId = visionPresetId,
            protocol = visionProtocol,
            baseUrl = visionBaseUrl,
            apiKey = visionApiKey,
            model = visionModel,
            cachedModels = visionCachedModels
        )
    }

    val isVisionConfigured: Boolean
        get() = resolveVisionEndpoint().isConfigured

    val isEffectiveVisionSupported: Boolean
        get() {
            val ep = resolveVisionEndpoint()
            return ep.isConfigured && AiVisionCapability.isLikelyVisionModel(ep.model, ep.protocol, ep.presetId)
        }
}
