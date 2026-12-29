package com.example.ui.theme

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import com.example.R

/**
 * Switches the home-screen launcher icon to match the active visual theme (and Inklet light/dark).
 * Call only when the app leaves the foreground (onStop) so the user is never kicked out.
 */
object AppIconSwitcher {
    private const val INK_LIGHT_ALIAS = "com.example.MainActivityLight"
    private const val INK_DARK_ALIAS = "com.example.MainActivityDark"
    private const val M3_ALIAS = "com.example.MainActivityM3"
    private const val LIQUID_ALIAS = "com.example.MainActivityLiquid"
    private const val BLUR_ALIAS = "com.example.MainActivityBlur"
    private const val NOTHING_ALIAS = "com.example.MainActivityNothing"

    private val allAliases =
        listOf(
            INK_LIGHT_ALIAS,
            INK_DARK_ALIAS,
            M3_ALIAS,
            LIQUID_ALIAS,
            BLUR_ALIAS,
            NOTHING_ALIAS,
        )

    @DrawableRes
    fun themeBrandIconRes(
        visualStyle: AppVisualStyle,
        isDark: Boolean,
    ): Int =
        when (visualStyle) {
            AppVisualStyle.INKLET ->
                if (isDark) R.drawable.auxio_ink_icon_dark
                else R.drawable.auxio_ink_icon_art_1798451257212
            AppVisualStyle.MATERIAL3 -> R.drawable.auxio_icon_m3_1798527562977
            AppVisualStyle.LIQUID_GLASS -> R.drawable.auxio_icon_liquid_1798527564076
            AppVisualStyle.BLUR_THEME -> R.drawable.auxio_icon_blur_1798527564348
            AppVisualStyle.NOTHING_OS -> R.drawable.auxio_icon_nothing_1798527564655
        }

    fun applyAppIcon(
        context: Context,
        visualStyle: AppVisualStyle,
        useDarkIcon: Boolean,
    ) {
        val pm = context.packageManager
        val targetAlias =
            when (visualStyle) {
                AppVisualStyle.INKLET -> if (useDarkIcon) INK_DARK_ALIAS else INK_LIGHT_ALIAS
                AppVisualStyle.MATERIAL3 -> M3_ALIAS
                AppVisualStyle.LIQUID_GLASS -> LIQUID_ALIAS
                AppVisualStyle.BLUR_THEME -> BLUR_ALIAS
                AppVisualStyle.NOTHING_OS -> NOTHING_ALIAS
            }

        val targetComponent = ComponentName(context, targetAlias)
        val targetState = pm.getComponentEnabledSetting(targetComponent)
        val targetDefaultEnabled = targetAlias == INK_LIGHT_ALIAS
        val isTargetEnabled =
            targetState == PackageManager.COMPONENT_ENABLED_STATE_ENABLED ||
                (targetDefaultEnabled && targetState == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT)

        // Always enable the new alias BEFORE disabling old aliases so the launcher never loses the entry.
        if (!isTargetEnabled) {
            pm.setComponentEnabledSetting(
                targetComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }

        for (alias in allAliases) {
            if (alias == targetAlias) continue
            val comp = ComponentName(context, alias)
            val state = pm.getComponentEnabledSetting(comp)
            val isDefaultOn = alias == INK_LIGHT_ALIAS && state == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
            if (state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || isDefaultOn) {
                pm.setComponentEnabledSetting(
                    comp,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
