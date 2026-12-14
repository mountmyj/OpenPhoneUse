package com.phoneuse.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompatibleModelsTest {
    @Test
    fun dashscopeOffersQwenModels() {
        val models = CompatibleModels.presets("https://dashscope-intl.aliyuncs.com/compatible-mode/v1/")
        assertTrue(models.contains("qwen-plus"))
        assertTrue(models.contains("qwen-max"))
    }

    @Test
    fun deepseekOffersItsChatModels() {
        assertEquals(listOf("deepseek-chat", "deepseek-reasoner"), CompatibleModels.presets("https://api.deepseek.com/v1/"))
    }

    @Test
    fun anUnknownServerHasNoSuggestions() {
        assertTrue(CompatibleModels.presets("https://example.com/v1/").isEmpty())
    }
}
