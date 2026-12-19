package com.taha.azanquran

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.data.local.DailyDhikrEntity
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.dhikr.HisnAlMuslimCatalog
import com.taha.azanquran.domain.dhikr.SmartAthkarReminderCalculator
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerTimeEntry
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.notifications.OngoingCountdownNotificationHelper
import com.taha.azanquran.ui.screens.DailyDhikrScreen
import com.taha.azanquran.ui.theme.NoorAzanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V390SmartAthkarAndLiveUpdateTest {

  @get:Rule
  val composeRule = createComposeRule()

  private lateinit var app: Application
  private lateinit var context: Context
  private lateinit var notificationManager: NotificationManager

  @Before
  fun setup() {
    app = ApplicationProvider.getApplicationContext()
    context = app
    Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    OngoingCountdownNotificationHelper.cancelOngoingNotification(context)
    context.getSharedPreferences(SmartAthkarReminderCalculator.PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    context.getSharedPreferences("taha_hisn_daily_progress", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
  }

  @Test
  fun smartAthkarReminderCalculator_computesExactFajrPlus15AndAsrPlus20_andClampsInvalidOffsets() {
    val utc = TimeZone.getTimeZone("UTC")
    val fajrMillis = calendarMillis(utc, 2026, Calendar.NOVEMBER, 20, 4, 45)
    val asrMillis = calendarMillis(utc, 2026, Calendar.NOVEMBER, 20, 15, 10)
    val schedule = DailyPrayerSchedule(
      dateKey = "2026-11-20",
      hijriDate = "10 Jumada al-Awwal 1448",
      gregorianDate = "2026-11-20",
      cityName = "Cairo",
      country = "Egypt",
      latitude = 30.0444,
      longitude = 31.2357,
      method = CalculationMethod.EGYPT,
      entries = listOf(
        PrayerTimeEntry(PrayerName.FAJR, 4, 45, fajrMillis, "04:45"),
        PrayerTimeEntry(PrayerName.SUNRISE, 6, 15, fajrMillis + 90 * 60_000L, "06:15"),
        PrayerTimeEntry(PrayerName.DHUHR, 12, 0, fajrMillis + 435 * 60_000L, "12:00"),
        PrayerTimeEntry(PrayerName.ASR, 15, 10, asrMillis, "15:10"),
        PrayerTimeEntry(PrayerName.MAGHRIB, 17, 35, asrMillis + 145 * 60_000L, "17:35"),
        PrayerTimeEntry(PrayerName.ISHA, 18, 55, asrMillis + 225 * 60_000L, "18:55"),
      ),
      qiblaBearingDegrees = 136.0,
      distanceToMakkahKm = 1285,
    )

    assertEquals(15, SmartAthkarReminderCalculator.DEFAULT_AFTER_FAJR_MINUTES)
    assertEquals(20, SmartAthkarReminderCalculator.DEFAULT_AFTER_ASR_MINUTES)

    // Default offsets: Fajr + 15m, Asr + 20m
    assertEquals(
      fajrMillis + 15 * 60_000L,
      SmartAthkarReminderCalculator.computeMorningAthkarTriggerMillis(schedule),
    )
    assertEquals(
      asrMillis + 20 * 60_000L,
      SmartAthkarReminderCalculator.computeEveningAthkarTriggerMillis(schedule),
    )

    // Custom valid offset
    assertEquals(
      fajrMillis + 45 * 60_000L,
      SmartAthkarReminderCalculator.computeMorningAthkarTriggerMillis(schedule, afterFajrMinutes = 45),
    )

    // Negative offsets clamp safely to 0
    assertEquals(
      fajrMillis,
      SmartAthkarReminderCalculator.computeMorningAthkarTriggerMillis(schedule, afterFajrMinutes = -30),
    )
    assertEquals(
      asrMillis,
      SmartAthkarReminderCalculator.computeEveningAthkarTriggerMillis(schedule, afterAsrMinutes = -15),
    )

    // Oversized offsets clamp safely to 180
    assertEquals(
      fajrMillis + 180 * 60_000L,
      SmartAthkarReminderCalculator.computeMorningAthkarTriggerMillis(schedule, afterFajrMinutes = 500),
    )
    assertEquals(
      asrMillis + 180 * 60_000L,
      SmartAthkarReminderCalculator.computeEveningAthkarTriggerMillis(schedule, afterAsrMinutes = 240),
    )

    // Missing prayer entry returns null safely
    val emptySchedule = schedule.copy(entries = emptyList())
    assertNull(SmartAthkarReminderCalculator.computeMorningAthkarTriggerMillis(emptySchedule))
    assertNull(SmartAthkarReminderCalculator.computeEveningAthkarTriggerMillis(emptySchedule))
  }

  @Test
  fun smartAthkarReminderCalculator_persistsPrayerRelativeToggle() {
    assertFalse(SmartAthkarReminderCalculator.isPrayerRelativeEnabled(context))

    SmartAthkarReminderCalculator.setPrayerRelativeEnabled(context, true)
    assertTrue(SmartAthkarReminderCalculator.isPrayerRelativeEnabled(context))
    assertTrue(
      context.getSharedPreferences("taha_smart_athkar_prefs", Context.MODE_PRIVATE)
        .getBoolean("prayer_relative_enabled", false),
    )

    SmartAthkarReminderCalculator.setPrayerRelativeEnabled(context, false)
    assertFalse(SmartAthkarReminderCalculator.isPrayerRelativeEnabled(context))
  }

  @Test
  fun ongoingCountdownNotification_preservesArabicFormatAndAppliesApi36ShortCriticalText() {
    assertEquals("2:29 م", OngoingCountdownNotificationHelper.formatDisplayTime("02:29 PM", AppLanguage.AR))
    assertEquals("5:10 ص", OngoingCountdownNotificationHelper.formatDisplayTime("05:10 AM", AppLanguage.AR))

    val nowMillis = calendarMillis(TimeZone.getTimeZone("Asia/Riyadh"), 2026, Calendar.NOVEMBER, 14, 10, 0)
    val settings = UserAppSettings(
      language = AppLanguage.AR,
      calculationMethod = CalculationMethod.MAKKAH,
      ongoingCountdownEnabled = true,
      activeCity = TravelerCity(
        id = "makkah",
        name = "Makkah",
        country = "Saudi Arabia",
        latitude = 21.4225,
        longitude = 39.8262,
        timeZoneId = "Asia/Riyadh",
      ),
    )

    OngoingCountdownNotificationHelper.updateOngoingNotification(
      context = context,
      settings = settings,
      nowMillis = nowMillis,
    )

    val notification = Shadows.shadowOf(notificationManager)
      .getNotification(OngoingCountdownNotificationHelper.ONGOING_NOTIFICATION_ID)
    assertNotNull(notification)
    assertEquals(OngoingCountdownNotificationHelper.CHANNEL_ONGOING_COUNTDOWN, notification.channelId)
    assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)
    assertTrue(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    assertTrue(notification.extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN))

    val title = notification.extras.getString(Notification.EXTRA_TITLE).orEmpty()
    assertTrue("Expected Arabic brand title, got: $title", title.startsWith("طه أذان •"))
    assertTrue("Expected Arabic meridiem, got: $title", title.contains("م") || title.contains("ص"))
    assertFalse(notification.shortCriticalText.isNullOrBlank())
  }

  @Test
  @Config(qualifiers = "w360dp-h640dp")
  fun dailyDhikrScreen_focusDeckToggle_displaysPagerAutoAdvancesAndResets() {
    val dateKey = "2026-11-20"
    val items = DailyDhikrEntity.defaultEntriesForDate(dateKey)
    val morningItems = HisnAlMuslimCatalog.morningItems()
    val firstItem = morningItems.first()

    composeRule.setContent {
      NoorAzanTheme {
        DailyDhikrScreen(
          dhikrItems = items,
          todayTotal = 0,
          todayDateKey = dateKey,
          onIncrement = { _, _ -> },
          onReset = {},
          language = AppLanguage.AR,
        )
      }
    }

    composeRule.waitForIdle()
    // Default view remains the list view
    composeRule.onNodeWithTag("athkar_focus_deck_pager").assertDoesNotExist()

    composeRule.onNodeWithTag("daily_dhikr_screen_list").performScrollToKey("athkar_daily_guide")
    composeRule.onNodeWithTag("athkar_focus_deck_toggle")
      .performScrollTo()
      .assertIsDisplayed()
      .assertTextContains("وضع التركيز")
      .performClick()

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("daily_dhikr_screen_list").performScrollToKey("athkar_focus_deck")
    composeRule.onNodeWithTag("athkar_focus_deck_pager").assertIsDisplayed()
    composeRule.onNodeWithTag("athkar_focus_deck_progress").assertTextContains("1 / ${morningItems.size}")

    // First morning item has targetCount == 1, so tapping once completes it and auto-advances to page 2
    composeRule.onNodeWithTag("hisn_focus_card_${firstItem.id}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("athkar_focus_deck_progress").assertTextContains("2 / ${morningItems.size}")

    // Navigate back to page 1 and verify explicit reset restores 0 / 1
    composeRule.onNodeWithTag("athkar_focus_deck_prev").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("athkar_focus_deck_progress").assertTextContains("1 / ${morningItems.size}")
    composeRule.onNodeWithTag("hisn_focus_reset_${firstItem.id}").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hisn_focus_count_${firstItem.id}").assertTextContains("0 / 1")
  }

  private fun calendarMillis(
    tz: TimeZone,
    year: Int,
    month: Int,
    day: Int,
    hour: Int,
    minute: Int,
  ): Long = Calendar.getInstance(tz).apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month)
    set(Calendar.DAY_OF_MONTH, day)
    set(Calendar.HOUR_OF_DAY, hour)
    set(Calendar.MINUTE, minute)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
  }.timeInMillis
}
