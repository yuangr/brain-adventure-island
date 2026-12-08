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
    val defaultModel: String
) {
    DEEPSEEK(
        "deepseek",
        "DeepSeek",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.deepseek.com/v1",
        "deepseek-chat"
    ),
    OPENAI(
        "openai",
        "OpenAI",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.openai.com/v1",
        "gpt-4o-mini"
    ),
    QWEN(
        "qwen",
        "通义千问",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://dashscope.aliyuncs.com/compatible-mode/v1",
        "qwen-plus"
    ),
    DOUBAO(
        "doubao",
        "豆包火山",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://ark.cn-beijing.volces.com/api/v3",
        "doubao-1-5-pro-32k-250115"
    ),
    ZHIPU(
        "zhipu",
        "智谱 GLM",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://open.bigmodel.cn/api/paas/v4",
        "glm-4-flash"
    ),
    MOONSHOT(
        "moonshot",
        "Kimi",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.moonshot.cn/v1",
        "moonshot-v1-8k"
    ),
    SILICONFLOW(
        "siliconflow",
        "硅基流动",
        AiProtocol.OPENAI_COMPATIBLE,
        "https://api.siliconflow.cn/v1",
        "Qwen/Qwen2.5-7B-Instruct"
    ),
    GEMINI(
        "gemini",
        "Google Gemini",
        AiProtocol.GEMINI,
        "https://generativelanguage.googleapis.com",
        "gemini-2.5-flash"
    ),
    ANTHROPIC(
        "anthropic",
        "Anthropic Claude",
        AiProtocol.ANTHROPIC,
        "https://api.anthropic.com",
        "claude-3-5-haiku-latest"
    ),
    CUSTOM(
        "custom",
        "自定义/中转站",
        AiProtocol.OPENAI_COMPATIBLE,
        "",
        ""
    );

    companion object {
        fun fromId(id: String?): AiProviderPreset = entries.find { it.id == id } ?: DEEPSEEK
    }
}

data class AiConfig(
    val presetId: String = AiProviderPreset.DEEPSEEK.id,
    val protocol: AiProtocol = AiProtocol.OPENAI_COMPATIBLE,
    val baseUrl: String = AiProviderPreset.DEEPSEEK.defaultBaseUrl,
    val apiKey: String = "",
    val model: String = AiProviderPreset.DEEPSEEK.defaultModel,
    val cachedModels: List<String> = emptyList()
) {
    val isConfigured: Boolean
        get() = apiKey.isNotBlank() && baseUrl.isNotBlank()
}
