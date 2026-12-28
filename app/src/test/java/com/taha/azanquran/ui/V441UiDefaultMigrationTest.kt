package com.taha.azanquran.ui

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.ui.screens.redesign.UiModePreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V441UiDefaultMigrationTest {

  private lateinit var app: Application

  @Before
  fun setUp() {
    app = ApplicationProvider.getApplicationContext()
    app.getSharedPreferences("taha_ui_mode_prefs", Context.MODE_PRIVATE).edit().clear().commit()
  }

  @Test
  fun emptyPrefs_enablesNewUiAndWritesMarker() {
    assertTrue(UiModePreferences.isEnabled(app))
    val prefs = app.getSharedPreferences("taha_ui_mode_prefs", Context.MODE_PRIVATE)
    assertTrue(prefs.getBoolean("use_new_ui_redesign_v1", false))
    assertTrue(prefs.getBoolean("ui_default_440_applied", false))
  }

  @Test
  fun legacyFalseWithoutMarker_migratesOnceToTrueAndWritesMarker() {
    val prefs = app.getSharedPreferences("taha_ui_mode_prefs", Context.MODE_PRIVATE)
    prefs.edit().putBoolean("use_new_ui_redesign_v1", false).commit()

    assertTrue(UiModePreferences.isEnabled(app))
    assertTrue(prefs.getBoolean("use_new_ui_redesign_v1", false))
    assertTrue(prefs.getBoolean("ui_default_440_applied", false))
  }

  @Test
  fun afterMigration_userDisablingNewUiIsRespected() {
    assertTrue(UiModePreferences.isEnabled(app))
    UiModePreferences.setUseNewUi(app, false)
    assertFalse(UiModePreferences.isEnabled(app))
  }
}
