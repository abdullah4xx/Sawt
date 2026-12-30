package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsRepository
import com.example.playback.SmoothVolumeBoostEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertTrue("Expected non-blank app_name", appName.isNotBlank())
  }

  @Test
  fun `first install onboarding flag defaults false and stays true once marked`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val initialRepo = SettingsRepository(context)
    assertFalse(initialRepo.isFirstInstallOnboardingDone())

    initialRepo.markFirstInstallOnboardingDone()

    val reloadedRepo = SettingsRepository(context)
    assertTrue(reloadedRepo.isFirstInstallOnboardingDone())
  }

  @Test
  fun `smooth boost profiles scale cleanly up to 400 ultra with anti-clipping limiter`() {
    val base = SmoothVolumeBoostEngine.profileForBoost(100f)
    val mid = SmoothVolumeBoostEngine.profileForBoost(200f)
    val ultra = SmoothVolumeBoostEngine.profileForBoost(400f)

    assertEquals(0f, base.inputGainDb, 0.001f)
    assertEquals(0, base.fallbackMillibels)
    assertTrue(mid.inputGainDb > base.inputGainDb)
    assertTrue(ultra.inputGainDb > mid.inputGainDb)
    assertTrue("Limiter ceiling must remain below 0 dBFS", ultra.limiterThresholdDb <= -1.0f)
    assertTrue("Sub-bass trim prevents speaker distortion", ultra.subBassTrimDb < 0f)
    assertTrue("High shelf smooths harsh sibilance", ultra.highShelfSmoothDb < 0f)
    assertTrue("Fallback gain capped safely against clipping", ultra.fallbackMillibels <= 1350)
  }

  @Test
  fun `startup permissions cover audio, storage, notifications, and bluetooth per api level`() {
    val api29 = StartupPermissions.allPermissions(29)
    assertTrue(android.Manifest.permission.READ_EXTERNAL_STORAGE in api29)

    val api31 = StartupPermissions.allPermissions(31)
    assertTrue(android.Manifest.permission.READ_EXTERNAL_STORAGE in api31)
    assertTrue(android.Manifest.permission.BLUETOOTH_CONNECT in api31)
    assertTrue(android.Manifest.permission.BLUETOOTH_SCAN in api31)

    val api34 = StartupPermissions.allPermissions(34)
    assertTrue(android.Manifest.permission.READ_MEDIA_AUDIO in api34)
    assertTrue(android.Manifest.permission.POST_NOTIFICATIONS in api34)
    assertTrue(android.Manifest.permission.BLUETOOTH_CONNECT in api34)
    assertTrue(android.Manifest.permission.BLUETOOTH_SCAN in api34)
  }

  @Test
  fun `wallpaper readability veil adapts safely across light and dark modes`() {
    assertEquals(null, com.example.data.CustomWallpaperStore.resolveModel(""))

    val lightVeil = com.example.data.CustomWallpaperStore.effectiveVeilAlpha(dim = 0.25f, darkProgress = 0f)
    val darkVeil = com.example.data.CustomWallpaperStore.effectiveVeilAlpha(dim = 0.25f, darkProgress = 1f)
    assertTrue("Light mode requires strong veil so dark ink stays legible", lightVeil >= 0.68f)
    assertTrue("Dark mode veil stays translucent enough to reveal dark photo detail", darkVeil in 0.30f..0.75f)
  }

  @Test
  fun `shuffle all randomizes starting track and toggleShuffle reshuffles without order lock`() {
    val songs =
      (1..12).map { idx ->
        com.example.data.Song(
          id = idx.toLong(),
          title = "Track $idx",
          artist = "Artist",
          artistId = 1L,
          album = "Album",
          albumId = 1L,
          genre = "",
          durationMs = 180_000L,
          trackNumber = idx,
          discNumber = 1,
          year = 2025,
          dateAddedSec = idx.toLong(),
          sizeBytes = 1024L,
          mimeType = "audio/mpeg",
          path = "",
          contentUri = android.net.Uri.EMPTY,
          albumArtUri = null,
        )
      }
    val plan =
      com.example.playback.PlaybackController.ShuffleEngine.buildInitialQueue(
        songs = songs,
        startIndex = 0,
        shuffleRequested = true,
        keepShuffle = true,
        currentlyShuffled = false,
        lastPlayedSongId = 1L,
        random = java.util.Random(42L),
      )
    assertTrue(plan.shuffleActive)
    assertEquals(0, plan.startIndex)
    assertEquals(songs.size, plan.queue.size)
    assertTrue("Shuffle should not stay in exact sorted order", plan.queue.map { it.id } != songs.map { it.id })
    assertTrue("Shuffle All must avoid always repeating track 1 first", plan.queue.first().id != 1L)

    val toggledOff =
      com.example.playback.PlaybackController.ShuffleEngine.toggleShuffleQueue(
        currentQueue = plan.queue,
        originalQueue = plan.originalQueue,
        currentIndex = 0,
        enableShuffle = false,
        random = java.util.Random(42L),
      )
    assertFalse(toggledOff.shuffleActive)
    assertEquals(songs.map { it.id }, toggledOff.queue.map { it.id })
    assertEquals(plan.queue.first().id, toggledOff.queue[toggledOff.startIndex].id)
  }

  @Test
  fun `wallpaper master toggle and all-themes toggle gate styles cleanly`() {
    val path = "/data/user/0/com.abdullah4xx.sawt/files/wallpapers/custom_wallpaper_1.jpg"

    assertEquals(
      "",
      com.example.ui.theme.resolveEffectiveWallpaperPath(
        wallpaperPath = path,
        visualStyle = com.example.ui.theme.AppVisualStyle.BLUR_THEME,
        enabled = false,
        allThemes = true,
      ),
    )

    assertEquals(
      "",
      com.example.ui.theme.resolveEffectiveWallpaperPath(
        wallpaperPath = path,
        visualStyle = com.example.ui.theme.AppVisualStyle.INKLET,
        enabled = true,
        allThemes = false,
      ),
    )

    assertEquals(
      path,
      com.example.ui.theme.resolveEffectiveWallpaperPath(
        wallpaperPath = path,
        visualStyle = com.example.ui.theme.AppVisualStyle.LIQUID_GLASS,
        enabled = true,
        allThemes = false,
      ),
    )

    assertEquals(
      path,
      com.example.ui.theme.resolveEffectiveWallpaperPath(
        wallpaperPath = path,
        visualStyle = com.example.ui.theme.AppVisualStyle.INKLET,
        enabled = true,
        allThemes = true,
      ),
    )
  }
}
