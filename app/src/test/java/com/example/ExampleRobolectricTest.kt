package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SettingsRepository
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
}
