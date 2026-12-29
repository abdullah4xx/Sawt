package com.example.ui.theme

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(val tag: String) {
    SYSTEM(""),
    ARABIC("ar"),
    ENGLISH("en"),
    ;

    companion object {
        fun fromTag(tag: String?): AppLanguage =
            when (tag?.trim()?.lowercase(Locale.ROOT)) {
                "ar" -> ARABIC
                "en" -> ENGLISH
                else -> SYSTEM
            }
    }
}

object AppLanguageManager {
    private const val PREFS_NAME = "sawt_language_prefs"
    private const val KEY_LANGUAGE = "app_language_tag"

    fun getSavedLanguage(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedTag = prefs.getString(KEY_LANGUAGE, null)
        if (savedTag != null) {
            return AppLanguage.fromTag(savedTag)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = context.getSystemService(LocaleManager::class.java)
                val appLocales = localeManager?.applicationLocales
                if (appLocales != null && !appLocales.isEmpty) {
                    return AppLanguage.fromTag(appLocales[0]?.language)
                }
            }
        }
        return AppLanguage.SYSTEM
    }

    fun saveLanguage(context: Context, language: AppLanguage) {
        context
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.tag)
            .commit()
    }

    fun resolveLocale(language: AppLanguage, fallback: Locale = Locale.getDefault()): Locale =
        when (language) {
            AppLanguage.ARABIC -> Locale.forLanguageTag("ar")
            AppLanguage.ENGLISH -> Locale.forLanguageTag("en")
            AppLanguage.SYSTEM -> fallback
        }

    fun wrapBaseContext(base: Context, language: AppLanguage): Context {
        if (language == AppLanguage.SYSTEM) return base
        val locale = resolveLocale(language)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(LocaleList(locale))
        }
        return base.createConfigurationContext(config)
    }

    fun applyLanguage(
        context: Context,
        language: AppLanguage,
    ) {
        val current = getSavedLanguage(context)
        saveLanguage(context, language)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java)
            val locales =
                if (language == AppLanguage.SYSTEM) LocaleList.getEmptyLocaleList()
                else LocaleList.forLanguageTags(language.tag)
            localeManager?.applicationLocales = locales
        } else if (current != language) {
            context.findHostActivity()?.recreate()
        }
    }

    private fun Context.findHostActivity(): Activity? {
        var cur = this
        while (cur is ContextWrapper) {
            if (cur is Activity) return cur
            cur = cur.baseContext
        }
        return null
    }
}
