package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.AuxioTopBar
import com.example.ui.components.UpdateExperienceCard
import com.example.ui.components.creativeItemEntrance
import com.example.ui.theme.AdaptiveButton
import com.example.ui.theme.AppVisualStyle
import com.example.ui.theme.AuxioSpace
import com.example.ui.theme.BlurFloatingTopBarScaffold
import com.example.ui.theme.LocalAppVisualStyle
import com.example.ui.theme.LocalLiquidDarkProgress
import com.example.update.Updater
import dev.ggoggam.inklet.material3.InkletVariant

@Composable
internal fun AboutSettingsPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val currentVersion =
        remember(context) {
            runCatching {
                val info = context.packageManager.getPackageInfo(context.packageName, 0)
                val code =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        info.longVersionCode
                    } else {
                        @Suppress("DEPRECATION")
                        info.versionCode.toLong()
                    }
                "v${info.versionName ?: "1.0"} ($code)"
            }.getOrDefault("v1.0")
        }
    val updateState = Updater.state
    val isDark = LocalLiquidDarkProgress.current >= 0.5f
    LaunchedEffect(Unit) { Updater.adoptDownloaded(context.applicationContext) }

    BlurFloatingTopBarScaffold(
        topBar = { haze ->
            AuxioTopBar(title = stringResource(R.string.lbl_about), showBack = true, blurHazeStateOverride = haze, onBack = onBack)
        },
    ) { topPad ->
        val visualStyle = LocalAppVisualStyle.current
        val blurBottomPad =
            if (visualStyle == AppVisualStyle.BLUR_THEME || visualStyle == AppVisualStyle.LIQUID_GLASS) 128.dp
            else AuxioSpace.lg
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = AuxioSpace.lg, end = AuxioSpace.lg, top = AuxioSpace.lg + topPad, bottom = blurBottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "about_header") {
                Column(
                    modifier = Modifier.fillMaxWidth().creativeItemEntrance(0),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter =
                            painterResource(
                                if (isDark) R.drawable.auxio_ink_icon_dark
                                else R.drawable.auxio_ink_icon_art_1798451257212,
                            ),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(88.dp).clip(CircleShape),
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Box(
                        modifier =
                            Modifier
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f))
                                .border(0.75.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.14f), CircleShape)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = currentVersion,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = stringResource(R.string.info_app_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            item(key = "about_updates") {
                UpdateExperienceCard(
                    updateState = updateState,
                    currentVersion = currentVersion,
                    notificationsBlocked = Updater.notificationsBlocked(context.applicationContext),
                    onOpenNotificationSettings = {
                        Updater.openNotificationSettings(context.applicationContext)
                    },
                    onCheck = { Updater.checkNow(context.applicationContext) },
                    onInstall = { version -> Updater.install(context.applicationContext, version) },
                    modifier = Modifier.creativeItemEntrance(1),
                )
            }

            item(key = "about_links") {
                val openUrl: (String) -> Unit = { url ->
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().creativeItemEntrance(2).testTag("about_links_card"),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AdaptiveButton(
                        onClick = { openUrl("https://abdullah4xx.github.io/Sawt/") },
                        variant = InkletVariant.Solid,
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("about_website_button"),
                        seed = 2212,
                    ) {
                        Text(
                            text = stringResource(R.string.about_link_website),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AdaptiveButton(
                        onClick = { openUrl("https://github.com/abdullah4xx/Sawt") },
                        variant = InkletVariant.Outline,
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("about_github_button"),
                        seed = 2213,
                    ) {
                        Text(
                            text = stringResource(R.string.about_link_github),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AdaptiveButton(
                        onClick = { openUrl("https://github.com/abdullah4xx/Sawt/releases/latest") },
                        variant = InkletVariant.Outline,
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).testTag("about_releases_button"),
                        seed = 2214,
                    ) {
                        Text(
                            text = stringResource(R.string.about_link_releases),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            item(key = "about_footer") {
                Text(
                    text = "Sawt • Auxio (GPL-3.0)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().creativeItemEntrance(3),
                )
            }
        }
    }
}
