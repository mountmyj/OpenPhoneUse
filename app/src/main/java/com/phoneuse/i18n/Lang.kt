package com.phoneuse.i18n

import android.os.LocaleList
import java.util.Locale

/** The language the app shows. [SYSTEM] follows the phone; the others are chosen in Settings. */
enum class AppLanguage { SYSTEM, ENGLISH, KOREAN, CHINESE }

/**
 * The app's language: English by default, Korean when the device (or Settings) says Korean, Chinese when
 * Settings says Chinese. User-facing text is written in place as [tr]("English", "한국어"), so both languages
 * stay next to each other; [Zh] holds the Chinese text for the pages translated so far, and anything not there
 * falls back to English. Unit tests run in Korean (`user.language=ko` in app/build.gradle.kts).
 */
object Lang {
    @Volatile
    var korean: Boolean = isKorean(Locale.getDefault())

    @Volatile
    var chinese: Boolean = isChinese(Locale.getDefault())

    @Volatile
    private var override: AppLanguage = AppLanguage.SYSTEM

    /** Applies the choice made in Settings; [AppLanguage.SYSTEM] goes back to the phone's language. */
    fun setOverride(language: AppLanguage) {
        override = language
        when (language) {
            AppLanguage.SYSTEM -> {
                val locale = Locale.getDefault()
                set(isKorean(locale), isChinese(locale))
            }
            AppLanguage.ENGLISH -> set(false, false)
            AppLanguage.KOREAN -> set(true, false)
            AppLanguage.CHINESE -> set(false, true)
        }
    }

    /** Follows [locales]' first language unless Settings pins one; called at startup and on configuration changes. */
    fun update(locales: LocaleList) {
        if (override != AppLanguage.SYSTEM) return
        val locale = locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.getDefault()
        set(isKorean(locale), isChinese(locale))
    }

    private fun set(korean: Boolean, chinese: Boolean) {
        this.korean = korean
        this.chinese = chinese
    }

    fun isKorean(locale: Locale): Boolean = locale.language == "ko"

    fun isChinese(locale: Locale): Boolean = locale.language == "zh"

    /** The language's English name, for instructions to the model. */
    val name: String get() = when {
        chinese -> "Chinese"
        korean -> "Korean"
        else -> "English"
    }

    /** The language tag the model is told to answer in when the user's own words do not settle it. */
    val tag: String get() = when {
        chinese -> "zh"
        korean -> "ko"
        else -> "en"
    }
}

/** [en], or [ko] when the app runs in Korean, or the Chinese text from [Zh] when it runs in Chinese. */
fun tr(en: String, ko: String): String = when {
    Lang.chinese -> Zh[en]
    Lang.korean -> ko
    else -> en
}

/** [en], [ko] or [zh] for text that carries a value the dictionary cannot match, e.g. a count. */
fun tr(en: String, ko: String, zh: String): String = when {
    Lang.chinese -> zh
    Lang.korean -> ko
    else -> en
}
