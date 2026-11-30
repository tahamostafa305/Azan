package com.taha.azanquran.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PrayerSettingsRoomTest {

  private lateinit var context: Context
  private lateinit var db: NoorAzanDatabase
  private lateinit var dao: PrayerSettingsDao
  private lateinit var settingsRepository: SettingsRepository

  @Before
  fun setup() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, NoorAzanDatabase::class.java)
      .allowMainThreadQueries()
      .build()
    dao = db.prayerSettingsDao()
    settingsRepository = SettingsRepository(context, dao)
  }

  @After
  fun teardown() {
    db.close()
  }

  @Test
  fun ensureDefaultsSeeded_populatesPortSaidAndFiveFardAlarmConfigs() = runBlocking {
    settingsRepository.ensureDefaultsSeeded()

    val entity = dao.getPrayerSettingsOnce()!!
    assertEquals("Port Said", entity.cityName)
    assertEquals("Egypt", entity.countryName)
    assertEquals(CalculationMethodType.EGYPTIAN_GENERAL_AUTHORITY, entity.calculationMethod)
    assertEquals(AsrJuristicMethod.SHAFII, entity.asrJuristicMethod)

    val configs = dao.getAlarmConfigsOnce()
    assertEquals(5, configs.size)
    assertTrue(configs.any { it.prayerName == "FAJR" && it.soundMode == AzanSoundMode.FULL_AZAN })
  }

  @Test
  fun settingsRepository_persistsSummerTimeManualOffsetsAndAlarmsInRoom() = runBlocking {
    settingsRepository.ensureDefaultsSeeded()
    settingsRepository.setCalculationMethod(CalculationMethod.GULF)
    settingsRepository.setAsrJuristic(AsrJuristic.HANAFI)
    settingsRepository.setSummerTimeActive(true)
    settingsRepository.updateManualOffset(PrayerName.FAJR, 4)
    settingsRepository.updateKhushuSettings(
      flipToSilenceEnabled = false,
      fadeInAzanEnabled = true,
      autoSilentDuringPrayer = true,
      silentDurationMinutes = 25,
    )
    settingsRepository.updatePrayerReminder(
      PrayerReminderConfig(
        prayerName = PrayerName.MAGHRIB,
        enabled = true,
        alertMode = AlertMode.SOFT_CHIME,
        sound = AdhanSound.ALAFASY,
        offsetMinutes = 5,
      )
    )

    val settings = settingsRepository.settingsFlow.first()
    assertEquals(CalculationMethod.GULF, settings.calculationMethod)
    assertEquals(AsrJuristic.HANAFI, settings.asrJuristic)
    assertTrue(settings.isSummerTimeActive)
    assertEquals(4, settings.manualOffsets[PrayerName.FAJR])
    assertEquals(false, settings.flipToSilenceEnabled)
    assertEquals(true, settings.autoSilentDuringPrayer)
    assertEquals(25, settings.silentDurationMinutes)
    assertEquals(AlertMode.SOFT_CHIME, settings.reminderConfigs[PrayerName.MAGHRIB]?.alertMode)
    assertEquals(AdhanSound.ALAFASY, settings.reminderConfigs[PrayerName.MAGHRIB]?.sound)
  }

  @Test
  fun prayerTimeCalculator_appliesManualOffsetsSummerTimeAndNextDayRollover() {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
      set(2026, Calendar.NOVEMBER, 15, 10, 0, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val base = PrayerSettingsEntity()
    val basePrayers = PrayerTimesCalculator.getPrayersForDate(base, cal.time)
    assertEquals(5, basePrayers.size)

    val adjusted = base.copy(fajrOffsetMinutes = 5, isSummerTimeActive = true)
    val adjustedPrayers = PrayerTimesCalculator.getPrayersForDate(adjusted, cal.time)

    // Manual offset shifts RTC_WAKEUP epochMillis by +5 min; manual DST toggle does NOT shift UTC epoch
    val fajrDiffMinutes = (adjustedPrayers.first().triggerAtMillis - basePrayers.first().triggerAtMillis) / 60_000L
    assertEquals(5L, fajrDiffMinutes)

    // In calculateDay, manual DST shifts displayed wall-clock hour (+1h) while keeping UTC epoch identical
    val stdDay = PrayerTimesCalculator.calculateDay(
      year = 2026, month = 11, day = 15,
      latitude = base.latitude, longitude = base.longitude, timeZoneId = base.timeZoneId,
      cityName = base.cityName, country = base.countryName,
      method = CalculationMethod.EGYPT, asrJuristic = AsrJuristic.STANDARD,
      isSummerTimeActive = false,
    )
    val dstDay = PrayerTimesCalculator.calculateDay(
      year = 2026, month = 11, day = 15,
      latitude = base.latitude, longitude = base.longitude, timeZoneId = base.timeZoneId,
      cityName = base.cityName, country = base.countryName,
      method = CalculationMethod.EGYPT, asrJuristic = AsrJuristic.STANDARD,
      isSummerTimeActive = true,
    )
    val stdFajr = stdDay.entries.first { it.prayer == PrayerName.FAJR }
    val dstFajr = dstDay.entries.first { it.prayer == PrayerName.FAJR }
    assertEquals(stdFajr.epochMillis, dstFajr.epochMillis)
    assertEquals((stdFajr.hour24 + 1) % 24, dstFajr.hour24)

    // After Isha at 23:50 should roll over to tomorrow's Fajr
    val lateNight = Calendar.getInstance(TimeZone.getTimeZone("Africa/Cairo")).apply {
      set(2026, Calendar.NOVEMBER, 15, 23, 50, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val nextPrayer = PrayerTimesCalculator.findNextPrayer(base, lateNight.timeInMillis)
    assertEquals("FAJR", nextPrayer.prayerName)
    assertTrue(nextPrayer.triggerAtMillis > lateNight.timeInMillis)
  }

  @Test
  fun calculationMethod_roundTrip_preservesAllMethodsIncludingTehranAndSingapore() = runBlocking {
    settingsRepository.ensureDefaultsSeeded()
    for (method in CalculationMethod.entries) {
      assertEquals(method, CalculationMethodType.fromDomain(method).toDomain())
      settingsRepository.setCalculationMethod(method)
      val reloaded = settingsRepository.settingsFlow.first()
      assertEquals("Method $method must round-trip through Room without loss", method, reloaded.calculationMethod)
      val entity = dao.getPrayerSettingsOnce()!!
      assertEquals(method, entity.calculationMethod.toDomain())
      val scheduled = PrayerTimesCalculator.getPrayersForDate(entity)
      assertEquals(5, scheduled.size)
    }
  }
}
