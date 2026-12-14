package com.phoneuse.app

/**
 * Model ids offered for an OpenAI-compatible server that does not list its models (some compatible modes,
 * e.g. DashScope's, answer /models with 401 or 404). They are only suggestions: the model menu still takes any
 * id typed by hand.
 */
object CompatibleModels {
    fun presets(baseUrl: String): List<String> {
        val host = baseUrl.substringAfter("://", "").substringBefore('/').lowercase()
        return when {
            "dashscope" in host -> listOf("qwen-plus", "qwen-max", "qwen-turbo", "qwen3-max", "qwen3-coder-plus")
            "deepseek" in host -> listOf("deepseek-chat", "deepseek-reasoner")
            "moonshot" in host -> listOf("kimi-k2-0905-preview", "moonshot-v1-128k")
            "siliconflow" in host -> listOf("Qwen/Qwen3-32B", "deepseek-ai/DeepSeek-V3")
            else -> emptyList()
        }
    }
}
