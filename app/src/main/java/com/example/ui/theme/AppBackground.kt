package com.example.ui.theme

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A photo from the device behind the whole app.
 *
 * The chosen image is kept as a persisted document URI, so it survives a restart, and it is drawn
 * as the app's backdrop rather than on top of the screens: the blur and liquid-glass surfaces
 * refract the photo the same way they refract their own backdrops.
 *
 * How much the photo is toned down is a per-theme decision. Ink, Material and Nothing let the user
 * tune it; the lock (liquid glass) and blur themes keep one fixed level so the photo never fights
 * their surfaces.
 */
object AppBackground {
    private const val PREFS = "app_background"
    private const val KEY_URI = "uri"
    private const val KEY_SCRIM = "scrim"

    /** Where the photo is, or null when the theme's own backdrop is in use. */
    var uri by mutableStateOf<String?>(null)
        private set

    /** Tuning for the themes that allow it: 0 is the photo as it is, 1 is almost hidden. */
    var scrim by mutableStateOf(0.45f)
        private set

    /** The lock and blur themes stay on one fixed level; the others get the slider. */
    fun tuneable(style: AppVisualStyle): Boolean =
        style != AppVisualStyle.LIQUID_GLASS && style != AppVisualStyle.BLUR_THEME

    /** How far the photo is toned down in this theme. */
    fun scrimFor(style: AppVisualStyle): Float =
        when (style) {
            AppVisualStyle.LIQUID_GLASS -> 0.34f
            AppVisualStyle.BLUR_THEME -> 0.28f
            else -> scrim.coerceIn(0f, 0.9f)
        }

    fun load(c: Context) {
        val prefs = c.getSharedPreferences(PREFS, 0)
        uri = prefs.getString(KEY_URI, null)
        scrim = prefs.getFloat(KEY_SCRIM, 0.45f)
    }

    fun choose(c: Context, picked: Uri) {
        runCatching {
            c.contentResolver.takePersistableUriPermission(picked, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        c.getSharedPreferences(PREFS, 0).edit().putString(KEY_URI, picked.toString()).apply()
        load(c)
    }

    fun remove(c: Context) {
        c.getSharedPreferences(PREFS, 0).edit().remove(KEY_URI).apply()
        load(c)
    }

    fun setScrim(c: Context, value: Float) {
        val clamped = value.coerceIn(0f, 0.9f)
        c.getSharedPreferences(PREFS, 0).edit().putFloat(KEY_SCRIM, clamped).apply()
        scrim = clamped
    }

    /** Reads the photo, downsampled so a camera-sized image does not sit in memory at full size. */
    internal fun decode(c: Context, value: String): Bitmap? = runCatching {
        val parsed = Uri.parse(value)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        c.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / (sample * 2) >= 2048) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        c.contentResolver.openInputStream(parsed)?.use { BitmapFactory.decodeStream(it, null, options) }
    }.getOrNull()
}

/** The photo itself, with this theme's tone-down on top of it. */
@Composable
fun AppBackgroundLayer(style: AppVisualStyle, modifier: Modifier = Modifier) {
    val value = AppBackground.uri ?: return
    val context = LocalContext.current
    var bitmap by remember(value) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(value) {
        bitmap = withContext(Dispatchers.IO) { AppBackground.decode(context, value) }
    }
    val image = bitmap ?: return
    Box(modifier = modifier.fillMaxSize()) {
        Image(
            bitmap = image.asImageBitmap(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background.copy(alpha = AppBackground.scrimFor(style))),
        )
    }
}

/**
 * The Appearance row that picks the photo. In the lock and blur themes it offers the picker and
 * nothing else; elsewhere the tone-down slider comes with it.
 */
@Composable
fun AppBackgroundCard(style: AppVisualStyle, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val hasPhoto = AppBackground.uri != null
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { picked ->
            if (picked != null) AppBackground.choose(context, picked)
        }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .adaptiveSurface(
                    containerColor = MaterialTheme.colorScheme.surface,
                    ink = MaterialTheme.colorScheme.outline,
                    cornerRadius = AuxioRadius.lg,
                    seed = 3301,
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.set_background),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text =
                stringResource(
                    if (AppBackground.tuneable(style)) R.string.set_background_desc
                    else R.string.set_background_desc_locked,
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { picker.launch(arrayOf("image/*")) }) {
                Text(stringResource(if (hasPhoto) R.string.set_background_change else R.string.set_background_choose))
            }
            if (hasPhoto) {
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = { AppBackground.remove(context) }) {
                    Text(stringResource(R.string.set_background_remove))
                }
            }
        }
        if (hasPhoto && AppBackground.tuneable(style)) {
            Text(
                text = stringResource(R.string.set_background_dim),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = AppBackground.scrim,
                onValueChange = { AppBackground.setScrim(context, it) },
                valueRange = 0f..0.9f,
                modifier = Modifier.fillMaxWidth().height(32.dp),
            )
        }
        Spacer(modifier = Modifier.height(0.dp))
    }
}
