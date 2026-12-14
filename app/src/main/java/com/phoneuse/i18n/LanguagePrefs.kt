package com.phoneuse.i18n

import android.content.Context

/**
 * The language chosen in Settings, kept in SharedPreferences because the first frame needs it synchronously
 * (DataStore is read asynchronously and would show one frame in the old language after a restart).
 */
object LanguagePrefs {
    private const val FILE = "language"
    private const val KEY = "app_language"

    fun get(context: Context): AppLanguage {
        val name = runCatching {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).getString(KEY, null)
        }.getOrNull() ?: return AppLanguage.SYSTEM
        return runCatching { AppLanguage.valueOf(name) }.getOrDefault(AppLanguage.SYSTEM)
    }

    fun set(context: Context, language: AppLanguage) {
        runCatching {
            context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putString(KEY, language.name).apply()
        }
    }
}
