package com.taha.azanquran.notifications

import android.Manifest
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.dhikr.DailyInspirationItem
import com.taha.azanquran.domain.dhikr.InspirationType
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.PrayerName
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

/**
 * Verifies the permanent fix for the notification sound mismatch bug:
 * 1. Zero NotificationChannels use volatile numeric R.raw integer IDs.
 * 2. Every custom audio channel uses a stable `android.resource://<pkg>/raw/<name>` URI.
 * 3. Daily Hadith / Daily Ayah uses CHANNEL_DAILY_INSPIRATION (never pre-prayer Fajr audio!).
 * 4. Legacy numeric-ID channels are cleaned up automatically during ensureChannels().
 * 5. Duplicate alert suppression works cleanly.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationChannelsAndSoundsTest {

  private lateinit var context: Context
  private lateinit var nm: NotificationManager

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    Shadows.shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    AzanNotificationHelper.clearDedupStateForTests(context)
  }

  @Test
  fun allCustomSoundUris_useStableRawNamesAndNeverNumericIds() {
    val pkg = context.packageName
    val numericResourcePattern = Regex("^android\\.resource://[^/]+/\\d+$")

    for (sound in AdhanSound.entries) {
      val uri = AzanNotificationHelper.soundUri(context, sound).toString()
      assertEquals("android.resource://$pkg/raw/${sound.rawResName}", uri)
      assertFalse("Must never emit numeric resource URI: $uri", numericResourcePattern.matches(uri))
    }

    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_human_alert",
      AzanNotificationHelper.prePrayerSoundUri(context).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_fajr",
      AzanNotificationHelper.prePrayerSoundUri(context, PrayerName.FAJR, useFajrTathweeb = false).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_fajr_tathweeb",
      AzanNotificationHelper.prePrayerSoundUri(context, PrayerName.FAJR, useFajrTathweeb = true).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_dhuhr",
      AzanNotificationHelper.prePrayerSoundUri(context, PrayerName.DHUHR).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_asr",
      AzanNotificationHelper.prePrayerSoundUri(context, PrayerName.ASR).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_maghrib",
      AzanNotificationHelper.prePrayerSoundUri(context, PrayerName.MAGHRIB).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/pre_prayer_isha",
      AzanNotificationHelper.prePrayerSoundUri(context, PrayerName.ISHA).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/iqamah_hayya_ala_salah",
      AzanNotificationHelper.iqamahSoundUri(context).toString(),
    )
    assertEquals(
      "android.resource://$pkg/raw/salawat_human_voice",
      AzanNotificationHelper.salawatSoundUri(context).toString(),
    )
  }

  @Test
  fun ensureChannels_deletesLegacyCorruptedChannelsAndCreatesStableNamedChannels() {
    // Seed legacy channels that previously cached volatile integer resource IDs
    val legacyIds = listOf(
      "yaqeen_spiritual_reminders",
      "noor_azan_v2_makkah",
      "noor_azan_v2_athkar",
      "taha_pre_fajr_v1",
      "noor_azan_v3_iqamah_human",
      "yaqeen_periodic_salawat_alafasy_v4",
    )
    legacyIds.forEach { legacyId ->
      nm.createNotificationChannel(
        NotificationChannel(legacyId, "Legacy $legacyId", NotificationManager.IMPORTANCE_HIGH)
      )
      assertNotNull(nm.getNotificationChannel(legacyId))
    }

    AzanNotificationHelper.ensureChannels(context)

    // All legacy channels must be deleted
    legacyIds.forEach { legacyId ->
      assertNull("Legacy channel $legacyId should have been deleted", nm.getNotificationChannel(legacyId))
    }

    // Verify EVERY registered channel that uses android.resource:// uses /raw/<name>
    val numericResourcePattern = Regex("^android\\.resource://[^/]+/\\d+$")
    val pkg = context.packageName
    nm.notificationChannels.forEach { ch ->
      val soundStr = ch.sound?.toString() ?: return@forEach
      assertFalse(
        "Channel ${ch.id} has volatile numeric resource URI: $soundStr",
        numericResourcePattern.matches(soundStr),
      )
      if (soundStr.startsWith("android.resource://")) {
        assertTrue(
          "Channel ${ch.id} must use stable /raw/<name> path, got $soundStr",
          soundStr.startsWith("android.resource://$pkg/raw/"),
        )
      }
    }

    // Verify Daily Inspiration channel does NOT play pre-prayer Fajr or Azan audio
    val inspirationCh = nm.getNotificationChannel(AzanNotificationHelper.CHANNEL_DAILY_INSPIRATION)
    assertNotNull(inspirationCh)
    val inspirationSound = inspirationCh!!.sound?.toString().orEmpty()
    assertFalse("Daily Hadith channel must never use pre_prayer_fajr", inspirationSound.contains("pre_prayer"))
    assertFalse("Daily Hadith channel must never use azan", inspirationSound.contains("azan_"))

    // Verify Makkah Azan channel matches raw/azan_makkah
    val makkahCh = nm.getNotificationChannel(
      AzanNotificationHelper.channelIdFor(AlertMode.FULL_ADHAN, AdhanSound.MAKKAH)
    )
    assertNotNull(makkahCh)
    assertEquals("android.resource://$pkg/raw/azan_makkah", makkahCh!!.sound.toString())
  }

  @Test
  fun showDailyInspirationNotification_routesToDedicatedDailyInspirationChannel() {
    val shadowNm = Shadows.shadowOf(nm)
    val item = DailyInspirationItem(
      id = "hadith_sujood",
      type = InspirationType.HADITH,
      arabicText = "أقرب ما يكون العبد من ربه وهو ساجد فأكثروا الدعاء",
      englishText = "The closest a servant is to his Lord is while prostrating.",
      sourceAr = "صحيح مسلم",
      sourceEn = "Sahih Muslim",
    )

    AzanNotificationHelper.showDailyInspirationNotification(
      context = context,
      item = item,
      language = AppLanguage.AR,
      notificationId = 2452,
      isTest = true,
    )

    val posted = shadowNm.getNotification(2452)
    assertNotNull("Expected Daily Hadith notification to be posted", posted)
    assertEquals(AzanNotificationHelper.CHANNEL_DAILY_INSPIRATION, posted.channelId)
  }

  @Test
  fun duplicateSuppression_blocksDuplicateStageWithinWindowAndAllowsTests() {
    val dedupKey = AzanNotificationHelper.buildPrayerDedupKey("FAJR", "AT_PRAYER", 1_760_000_000_000L)
    assertFalse(AzanNotificationHelper.shouldSuppressDuplicateAlert(context, dedupKey, isTest = false))
    assertTrue(AzanNotificationHelper.shouldSuppressDuplicateAlert(context, dedupKey, isTest = false))
    assertFalse(AzanNotificationHelper.shouldSuppressDuplicateAlert(context, dedupKey, isTest = true))
  }
}
