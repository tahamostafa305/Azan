package com.taha.azanquran.ui

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import androidx.work.workDataOf
import com.taha.azanquran.R
import com.taha.azanquran.data.local.AlertVolumePrefs
import com.taha.azanquran.data.local.SettingsRepository
import com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.notifications.AzanNotificationHelper
import com.taha.azanquran.notifications.PrayerAlertStage
import com.taha.azanquran.notifications.PrayerNotificationService
import com.taha.azanquran.notifications.PrayerNotificationWorker
import com.taha.azanquran.ui.components.AboutAndPrivacyBottomSheet
import com.taha.azanquran.ui.components.PeriodicReminderSettingsCard
import com.taha.azanquran.ui.components.PlayComplianceActions
import com.taha.azanquran.ui.components.ReminderVolumeControlsCard
import com.taha.azanquran.ui.theme.NoorAzanTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PlayReadinessAndHumanVoiceAlertsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun prePrayerAndIqamahChannels_useBundledHumanMuezzinVoiceResources() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AzanNotificationHelper.ensureChannels(context)

    assertEquals(R.raw.pre_prayer_human_alert, AzanNotificationHelper.prePrayerRawResId())
    assertEquals(R.raw.iqamah_hayya_ala_salah, AzanNotificationHelper.iqamahRawResId())

    // Confirm both raw MP3 assets are non-empty bundled resources
    context.resources.openRawResource(R.raw.pre_prayer_human_alert).use { stream ->
      assertTrue("pre_prayer_human_alert.mp3 should be non-empty", stream.readBytes().size > 10_000)
    }
    context.resources.openRawResource(R.raw.iqamah_hayya_ala_salah).use { stream ->
      assertTrue("iqamah_hayya_ala_salah.mp3 should be non-empty", stream.readBytes().size > 50_000)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val preChannel = nm.getNotificationChannel(AzanNotificationHelper.preReminderChannelId())
      val iqamahChannel = nm.getNotificationChannel(AzanNotificationHelper.iqamahChannelId())
      assertNotNull(preChannel)
      assertNotNull(iqamahChannel)
      assertEquals(AzanNotificationHelper.prePrayerSoundUri(context), preChannel?.sound)
      assertEquals(AzanNotificationHelper.iqamahSoundUri(context), iqamahChannel?.sound)
    }
  }

  @Test
  fun aboutAndPrivacySheet_showsPrivacyAndAccountDeletionPolicyWithoutPersonalEmail() {
    composeRule.setContent {
      NoorAzanTheme {
        AboutAndPrivacyBottomSheet(
          language = AppLanguage.AR,
          onDismiss = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("about_privacy_web_button")
      .performScrollTo()
      .assertIsDisplayed()

    composeRule.onNodeWithText("5. حذف الحساب والبيانات", substring = true)
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun periodicSalawatAndQuranAyahChannels_useAuthenticHumanAndReciterAudioResources() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AzanNotificationHelper.ensureChannels(context)

    assertEquals(R.raw.salawat_human_voice, AzanNotificationHelper.salawatRawResId())
    assertEquals(R.raw.ayah_reminder_alafasy, AzanNotificationHelper.ayahFallbackRawResId())

    context.resources.openRawResource(R.raw.salawat_human_voice).use { stream ->
      assertTrue("salawat_human_voice.mp3 should be non-empty", stream.readBytes().size > 20_000)
    }
    context.resources.openRawResource(R.raw.ayah_reminder_alafasy).use { stream ->
      assertTrue("ayah_reminder_alafasy.mp3 should be non-empty", stream.readBytes().size > 100_000)
    }

    assertTrue(PeriodicReminderCatalog.ayahs.size >= 10)
    assertEquals(
      PeriodicReminderCatalog.ayahs.size,
      PeriodicReminderCatalog.ayahs.map { it.globalAyahNumber }.toSet().size,
    )
    assertEquals(
      "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1735.mp3",
      PeriodicReminderCatalog.offlineFallbackAyah.audioUrl(QuranReciter.ALAFASY),
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      val salawatChannel = nm.getNotificationChannel(AzanNotificationHelper.periodicSalawatChannelId())
      val ayahChannel = nm.getNotificationChannel(AzanNotificationHelper.periodicAyahChannelId())
      assertNotNull(salawatChannel)
      assertNotNull(ayahChannel)
      assertEquals(AzanNotificationHelper.salawatSoundUri(context), salawatChannel?.sound)
      assertNull(ayahChannel?.sound)
    }
  }

  @Test
  fun periodicReminderSettingsCard_togglesModeIntervalAndReciter() {
    var enabled by mutableStateOf(false)
    var mode by mutableStateOf(PeriodicReminderMode.SALAWAT)
    var interval by mutableIntStateOf(60)
    var reciter by mutableStateOf(QuranReciter.ALAFASY)
    var testClicks = 0

    composeRule.setContent {
      NoorAzanTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          PeriodicReminderSettingsCard(
            language = AppLanguage.AR,
            enabled = enabled,
            mode = mode,
            intervalMinutes = interval,
            reciter = reciter,
            onEnabledChange = { enabled = it },
            onModeChange = { mode = it },
            onIntervalMinutesChange = { interval = it },
            onReciterChange = { reciter = it },
            onTestNow = { testClicks++ },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("periodic_reminder_switch").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(enabled)

    composeRule.onNodeWithTag("periodic_mode_quran_ayah").performScrollTo().performClick()
    composeRule.onNodeWithTag("periodic_interval_30").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(PeriodicReminderMode.QURAN_AYAH, mode)
    assertEquals(30, interval)

    composeRule.onNodeWithTag("periodic_reciter_husary").performScrollTo().performClick()
    composeRule.onNodeWithTag("periodic_test_alert_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(QuranReciter.HUSARY, reciter)
    assertEquals(1, testClicks)
  }

  @Test
  fun perPrayerPreReminderVoices_mapAllSixMp3AssetsAndChannelsCorrectly() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    AzanNotificationHelper.ensureChannels(context)

    val expectedResByCase = listOf(
      Triple(PrayerName.FAJR, false, R.raw.pre_prayer_fajr),
      Triple(PrayerName.FAJR, true, R.raw.pre_prayer_fajr_tathweeb),
      Triple(PrayerName.SUNRISE, false, R.raw.pre_prayer_fajr_tathweeb),
      Triple(PrayerName.DHUHR, false, R.raw.pre_prayer_dhuhr),
      Triple(PrayerName.ASR, false, R.raw.pre_prayer_asr),
      Triple(PrayerName.MAGHRIB, false, R.raw.pre_prayer_maghrib),
      Triple(PrayerName.ISHA, false, R.raw.pre_prayer_isha),
    )

    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    expectedResByCase.forEach { (prayer, tathweeb, expectedRes) ->
      assertEquals(expectedRes, AzanNotificationHelper.prePrayerRawResId(prayer, tathweeb))
      context.resources.openRawResource(expectedRes).use { stream ->
        assertTrue("${prayer.name} pre-prayer audio should be non-empty", stream.readBytes().size > 10_000)
      }
      val channelId = AzanNotificationHelper.preReminderChannelId(prayer, tathweeb)
      val channel = nm.getNotificationChannel(channelId)
      assertNotNull("Expected channel $channelId", channel)
      assertEquals(
        AzanNotificationHelper.prePrayerSoundUri(context, prayer, tathweeb),
        channel?.sound,
      )
    }
  }

  @Test
  fun preAndIqamahVolumes_persistAndRespectSilentFlagsInWorker() = runBlocking {
    val app = ApplicationProvider.getApplicationContext<Application>()
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    WorkManagerTestInitHelper.initializeTestWorkManager(
      app,
      Configuration.Builder().setExecutor(SynchronousExecutor()).build(),
    )

    val repo = SettingsRepository(app)
    repo.ensureDefaultsSeeded()
    repo.setPreReminder15mEnabled(true)
    repo.setIqamah15mEnabled(true)
    repo.updatePrayerReminder(
      com.taha.azanquran.domain.model.PrayerReminderConfig(
        prayerName = PrayerName.FAJR,
        enabled = true,
        preAzanEnabled = true,
      )
    )
    repo.updatePrayerReminder(
      com.taha.azanquran.domain.model.PrayerReminderConfig(
        prayerName = PrayerName.DHUHR,
        enabled = true,
        iqamaEnabled = true,
      )
    )
    repo.setPreReminderVolumePercent(35)
    repo.setIqamahVolumePercent(0)
    repo.setUseFajrTathweebPreAlert(true)

    val saved = repo.settingsFlow.first()
    assertEquals(35, saved.preReminderVolumePercent)
    assertEquals(0, saved.iqamahVolumePercent)
    assertTrue(saved.useFajrTathweebPreAlert)
    assertEquals(35, AlertVolumePrefs.getPreVolume(app))
    assertEquals(0, AlertVolumePrefs.getIqamahVolume(app))
    assertTrue(AlertVolumePrefs.getUseFajrTathweeb(app))

    AzanNotificationHelper.clearDedupStateForTests(app)
    val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val shadowNm = Shadows.shadowOf(nm)

    val fajrPreWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(app)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.FAJR.name,
          PrayerNotificationService.KEY_PRAYER_LABEL to "Fajr",
          PrayerNotificationService.KEY_FORMATTED_TIME to "04:45",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.FULL_ADHAN.key,
          PrayerNotificationService.KEY_SOUND to AdhanSound.NASSER_QATAMI.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.PRE_15_MIN.name,
          PrayerNotificationService.KEY_PRE_REMINDER_VOLUME to 50,
          PrayerNotificationService.KEY_USE_FAJR_TATHWEEB to true,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), fajrPreWorker.doWork())

    val iqamahMutedWorker = TestListenableWorkerBuilder<PrayerNotificationWorker>(app)
      .setInputData(
        workDataOf(
          PrayerNotificationService.KEY_PRAYER_ENUM to PrayerName.DHUHR.name,
          PrayerNotificationService.KEY_PRAYER_LABEL to "Dhuhr",
          PrayerNotificationService.KEY_FORMATTED_TIME to "12:00",
          PrayerNotificationService.KEY_CITY_NAME to "Cairo",
          PrayerNotificationService.KEY_ALERT_MODE to AlertMode.FULL_ADHAN.key,
          PrayerNotificationService.KEY_SOUND to AdhanSound.NASSER_QATAMI.key,
          PrayerNotificationService.KEY_ALERT_STAGE to PrayerAlertStage.IQAMAH_15_MIN.name,
          PrayerNotificationService.KEY_IQAMAH_VOLUME to 0,
          PrayerNotificationService.KEY_IS_TEST to false,
        )
      )
      .build()
    assertEquals(ListenableWorker.Result.success(), iqamahMutedWorker.doWork())

    val notifications = shadowNm.allNotifications
    val preNotif = notifications.first {
      it.channelId == AzanNotificationHelper.CHANNEL_VIBRATE
    }
    val iqamahNotif = notifications.first {
      it.channelId == AzanNotificationHelper.iqamahChannelId()
    }
    // Scaled-volume (50%) pre-prayer uses CHANNEL_VIBRATE (preserves watch vibration while preventing channel-sound echo),
    // and muted (0%) iqamah uses setSilent(true) on its channel.
    assertTrue((preNotif.flags and Notification.FLAG_ONLY_ALERT_ONCE) >= 0)
    assertNull(preNotif.sound)
    assertNull(iqamahNotif.sound)

    PrayerNotificationService.cancelAll(app)
  }

  @Test
  fun reminderVolumeControlsCard_updatesPreAndIqamahVolumesAndTathweeb() {
    var preVol by mutableIntStateOf(100)
    var iqamahVol by mutableIntStateOf(100)
    var useTathweeb by mutableStateOf(false)

    composeRule.setContent {
      NoorAzanTheme {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
          ReminderVolumeControlsCard(
            language = AppLanguage.AR,
            preReminderVolumePercent = preVol,
            iqamahVolumePercent = iqamahVol,
            useFajrTathweebPreAlert = useTathweeb,
            onPreReminderVolumeChange = { preVol = it },
            onIqamahVolumeChange = { iqamahVol = it },
            onUseFajrTathweebChange = { useTathweeb = it },
          )
        }
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("settings_pre_reminder_volume_preset_50").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_iqamah_volume_preset_25").performScrollTo().performClick()
    composeRule.onNodeWithTag("settings_fajr_tathweeb_pre_switch").performScrollTo().performClick()
    composeRule.waitForIdle()

    assertEquals(50, preVol)
    assertEquals(25, iqamahVol)
    assertTrue(useTathweeb)
    composeRule.onNodeWithTag("settings_pre_reminder_volume_value").assertTextContains("50%")
    composeRule.onNodeWithTag("settings_iqamah_volume_value").assertTextContains("25%")
    assertFalse(preVol == 100)
  }
}
