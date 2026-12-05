package com.mermela.nearby.core.language

import android.content.Context
import android.content.res.Configuration
import java.util.Locale
import androidx.core.content.edit

object LanguagePreferences {
    private const val PREF_NAME = "language_prefs"
    private const val KEY_APP_LANGUAGE = "app_language"

    private val SUPPORTED_LANGUAGES = setOf("en", "tr", "de", "it", "fr", "ru", "pt", "es")

    fun setAppLanguage(context: Context, languageCode: String) {
        saveLanguagePreference(context, languageCode)
        updateLocale(context, languageCode)
    }

    fun getAppLanguage(context: Context): String {
        val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return preferences.getString(KEY_APP_LANGUAGE, getDefaultLanguage()) ?: getDefaultLanguage()
    }

    fun getAppLanguageDisplayName(context: Context): String {
        val code = getAppLanguage(context)
        val locale = Locale(code)
        return locale.getDisplayLanguage(locale).replaceFirstChar { it.titlecase(locale) }
    }

    private fun getDefaultLanguage(): String {
        val deviceLang = Locale.getDefault().language
        return if (deviceLang in SUPPORTED_LANGUAGES) deviceLang else "en"
    }

    private fun saveLanguagePreference(context: Context, languageCode: String) {
        val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        preferences.edit(commit = true) { putString(KEY_APP_LANGUAGE, languageCode) }
    }

    private fun updateLocale(context: Context, languageCode: String): Context {
        val locale = Locale(languageCode)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration)
        config.setLocale(locale)
        return context.createConfigurationContext(config)
    }

    fun applyLocale(context: Context): Context {
        val languageCode = getAppLanguage(context)
        return updateLocale(context, languageCode)
    }
}
