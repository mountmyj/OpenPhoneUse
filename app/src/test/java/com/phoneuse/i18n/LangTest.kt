package com.phoneuse.i18n

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class LangTest {
    @After
    fun reset() {
        Lang.setOverride(AppLanguage.SYSTEM)
    }

    @Test
    fun chineseUsesTheDictionaryAndFallsBack() {
        Lang.setOverride(AppLanguage.CHINESE)
        assertEquals("设置", tr("Settings", "설정"))
        assertEquals("Untranslated", tr("Untranslated", "번역되지 않음"))
    }

    @Test
    fun threeArgumentTextIsUsedForValues() {
        Lang.setOverride(AppLanguage.CHINESE)
        assertEquals("3 步", tr("3 steps", "3단계", "3 步"))
        Lang.setOverride(AppLanguage.KOREAN)
        assertEquals("3단계", tr("3 steps", "3단계", "3 步"))
    }

    @Test
    fun koreanStillUsesTheKoreanText() {
        Lang.setOverride(AppLanguage.KOREAN)
        assertEquals("설정", tr("Settings", "설정"))
    }
}
