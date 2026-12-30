package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.AppLanguageManager
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.auxioDataStore: DataStore<Preferences> by preferencesDataStore(name = "auxio_settings")

class SettingsRepository(private val context: Context) {
    private val installPrefs by lazy {
        context.getSharedPreferences("sawt_install_state", Context.MODE_PRIVATE)
    }

    fun isFirstInstallOnboardingDone(): Boolean =
        installPrefs.getBoolean("first_install_onboarding_done", false)

    fun markFirstInstallOnboardingDone() {
        installPrefs.edit().putBoolean("first_install_onboarding_done", true).commit()
    }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val VISUAL_STYLE = stringPreferencesKey("visual_style")
        val ROUND_COVERS = booleanPreferencesKey("round_covers")
        val HIDE_COLLABORATORS = booleanPreferencesKey("hide_collaborators")
        val INTELLIGENT_SORTING = booleanPreferencesKey("intelligent_sorting")
        val EXCLUDE_NON_MUSIC = booleanPreferencesKey("exclude_non_music")
        val KEEP_SHUFFLE = booleanPreferencesKey("keep_shuffle")
        val REMEMBER_PAUSE = booleanPreferencesKey("remember_pause")
        val REWIND_BEFORE_PREV = booleanPreferencesKey("rewind_before_prev")
        val REPEAT_PAUSE = booleanPreferencesKey("repeat_pause")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val PRE_AMP_DB = floatPreferencesKey("pre_amp_db")
        val VOLUME_BOOST_ENABLED = booleanPreferencesKey("volume_boost_enabled")
        val SEP_COMMA = booleanPreferencesKey("sep_comma")
        val SEP_SLASH = booleanPreferencesKey("sep_slash")
        val SEP_AND = booleanPreferencesKey("sep_and")
        val SEP_PLUS = booleanPreferencesKey("sep_plus")
        val VISIBLE_TABS = stringPreferencesKey("visible_tabs")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val CUSTOM_WALLPAPER_DIM = floatPreferencesKey("custom_wallpaper_dim")
        val CUSTOM_WALLPAPER_ENABLED = booleanPreferencesKey("custom_wallpaper_enabled")
        val CUSTOM_WALLPAPER_ALL_THEMES = booleanPreferencesKey("custom_wallpaper_all_themes")
    }

    private fun resolveWallpaperPreference(prefs: Preferences): String =
        prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeUnless { it == "bundled://cosmic_nebula" } ?: ""

    val settings: Flow<AuxioSettings> =
        context.auxioDataStore.data.map { prefs ->
            val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
            val styleName = prefs[Keys.VISUAL_STYLE] ?: AppVisualStyle.INKLET.name
            val rawTabs = prefs[Keys.VISIBLE_TABS]
            val parsedTabs =
                rawTabs
                    ?.split(",")
                    ?.mapNotNull { key -> LibraryTab.entries.find { it.key == key } }
                    ?.distinct()
                    ?.ifEmpty { LibraryTab.entries }
                    ?: LibraryTab.entries
            AuxioSettings(
                themeMode = ThemeMode.entries.find { it.name == themeName } ?: ThemeMode.LIGHT,
                visualStyle =
                    if (styleName == "NOTHING_OS") AppVisualStyle.BLUR_THEME
                    else AppVisualStyle.entries.find { it.name == styleName } ?: AppVisualStyle.INKLET,
                roundCovers = prefs[Keys.ROUND_COVERS] ?: false,
                hideCollaborators = prefs[Keys.HIDE_COLLABORATORS] ?: false,
                intelligentSorting = prefs[Keys.INTELLIGENT_SORTING] ?: true,
                excludeNonMusic = prefs[Keys.EXCLUDE_NON_MUSIC] ?: true,
                keepShuffle = prefs[Keys.KEEP_SHUFFLE] ?: true,
                rememberPause = prefs[Keys.REMEMBER_PAUSE] ?: false,
                rewindBeforePrev = prefs[Keys.REWIND_BEFORE_PREV] ?: true,
                repeatPause = prefs[Keys.REPEAT_PAUSE] ?: false,
                reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                preAmpDb = prefs[Keys.PRE_AMP_DB] ?: 0f,
                volumeBoostEnabled = prefs[Keys.VOLUME_BOOST_ENABLED] ?: true,
                sepComma = prefs[Keys.SEP_COMMA] ?: true,
                sepSlash = prefs[Keys.SEP_SLASH] ?: true,
                sepAnd = prefs[Keys.SEP_AND] ?: false,
                sepPlus = prefs[Keys.SEP_PLUS] ?: false,
                visibleTabs = parsedTabs,
                crossfadeSec = (prefs[Keys.CROSSFADE_SEC] ?: 0).coerceIn(0, 10),
                appLanguage =
                    prefs[Keys.APP_LANGUAGE]
                        ?.let { name -> AppLanguage.entries.find { it.name == name } }
                        ?: AppLanguageManager.getSavedLanguage(context),
                onboardingCompleted =
                    (prefs[Keys.ONBOARDING_COMPLETED] ?: false) || isFirstInstallOnboardingDone(),
                customWallpaperPath = resolveWallpaperPreference(prefs),
                customWallpaperDim = (prefs[Keys.CUSTOM_WALLPAPER_DIM] ?: 0.25f).coerceIn(0f, 0.78f),
                customWallpaperEnabled = prefs[Keys.CUSTOM_WALLPAPER_ENABLED] ?: true,
                customWallpaperAllThemes = prefs[Keys.CUSTOM_WALLPAPER_ALL_THEMES] ?: true,
            )
        }

    suspend fun update(transform: (AuxioSettings) -> AuxioSettings) {
        context.auxioDataStore.edit { prefs ->
            val current =
                AuxioSettings(
                    themeMode =
                        ThemeMode.entries.find { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.LIGHT,
                    visualStyle =
                        when (val rawStyle = prefs[Keys.VISUAL_STYLE]) {
                            "NOTHING_OS" -> AppVisualStyle.BLUR_THEME
                            else -> AppVisualStyle.entries.find { it.name == rawStyle } ?: AppVisualStyle.INKLET
                        },
                    roundCovers = prefs[Keys.ROUND_COVERS] ?: false,
                    hideCollaborators = prefs[Keys.HIDE_COLLABORATORS] ?: false,
                    intelligentSorting = prefs[Keys.INTELLIGENT_SORTING] ?: true,
                    excludeNonMusic = prefs[Keys.EXCLUDE_NON_MUSIC] ?: true,
                    keepShuffle = prefs[Keys.KEEP_SHUFFLE] ?: true,
                    rememberPause = prefs[Keys.REMEMBER_PAUSE] ?: false,
                    rewindBeforePrev = prefs[Keys.REWIND_BEFORE_PREV] ?: true,
                    repeatPause = prefs[Keys.REPEAT_PAUSE] ?: false,
                    reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                    preAmpDb = prefs[Keys.PRE_AMP_DB] ?: 0f,
                    volumeBoostEnabled = prefs[Keys.VOLUME_BOOST_ENABLED] ?: true,
                    sepComma = prefs[Keys.SEP_COMMA] ?: true,
                    sepSlash = prefs[Keys.SEP_SLASH] ?: true,
                    sepAnd = prefs[Keys.SEP_AND] ?: false,
                    sepPlus = prefs[Keys.SEP_PLUS] ?: false,
                    visibleTabs =
                        prefs[Keys.VISIBLE_TABS]
                            ?.split(",")
                            ?.mapNotNull { key -> LibraryTab.entries.find { it.key == key } }
                            ?.distinct()
                            ?.ifEmpty { LibraryTab.entries }
                            ?: LibraryTab.entries,
                    crossfadeSec = (prefs[Keys.CROSSFADE_SEC] ?: 0).coerceIn(0, 10),
                    appLanguage =
                        prefs[Keys.APP_LANGUAGE]
                            ?.let { name -> AppLanguage.entries.find { it.name == name } }
                            ?: AppLanguageManager.getSavedLanguage(context),
                    onboardingCompleted =
                        (prefs[Keys.ONBOARDING_COMPLETED] ?: false) || isFirstInstallOnboardingDone(),
                    customWallpaperPath = resolveWallpaperPreference(prefs),
                    customWallpaperDim = (prefs[Keys.CUSTOM_WALLPAPER_DIM] ?: 0.25f).coerceIn(0f, 0.78f),
                    customWallpaperEnabled = prefs[Keys.CUSTOM_WALLPAPER_ENABLED] ?: true,
                    customWallpaperAllThemes = prefs[Keys.CUSTOM_WALLPAPER_ALL_THEMES] ?: true,
                )
            val next = transform(current)
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.VISUAL_STYLE] = next.visualStyle.name
            prefs[Keys.ROUND_COVERS] = next.roundCovers
            prefs[Keys.HIDE_COLLABORATORS] = next.hideCollaborators
            prefs[Keys.INTELLIGENT_SORTING] = next.intelligentSorting
            prefs[Keys.EXCLUDE_NON_MUSIC] = next.excludeNonMusic
            prefs[Keys.KEEP_SHUFFLE] = next.keepShuffle
            prefs[Keys.REMEMBER_PAUSE] = next.rememberPause
            prefs[Keys.REWIND_BEFORE_PREV] = next.rewindBeforePrev
            prefs[Keys.REPEAT_PAUSE] = next.repeatPause
            prefs[Keys.REDUCE_MOTION] = next.reduceMotion
            prefs[Keys.PRE_AMP_DB] = next.preAmpDb
            prefs[Keys.VOLUME_BOOST_ENABLED] = next.volumeBoostEnabled
            prefs[Keys.SEP_COMMA] = next.sepComma
            prefs[Keys.SEP_SLASH] = next.sepSlash
            prefs[Keys.SEP_AND] = next.sepAnd
            prefs[Keys.SEP_PLUS] = next.sepPlus
            prefs[Keys.VISIBLE_TABS] =
                next.visibleTabs.ifEmpty { LibraryTab.entries }.joinToString(",") { it.key }
            prefs[Keys.CROSSFADE_SEC] = next.crossfadeSec.coerceIn(0, 10)
            prefs[Keys.APP_LANGUAGE] = next.appLanguage.name
            prefs[Keys.ONBOARDING_COMPLETED] = next.onboardingCompleted
            prefs[Keys.CUSTOM_WALLPAPER_PATH] = next.customWallpaperPath
            prefs[Keys.CUSTOM_WALLPAPER_DIM] = next.customWallpaperDim.coerceIn(0f, 0.78f)
            prefs[Keys.CUSTOM_WALLPAPER_ENABLED] = next.customWallpaperEnabled
            prefs[Keys.CUSTOM_WALLPAPER_ALL_THEMES] = next.customWallpaperAllThemes
        }
    }
}
