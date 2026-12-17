package com.taha.azanquran.data.local

import android.content.Context
import androidx.core.content.edit
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
import com.taha.azanquran.domain.dhikr.PeriodicReminderMode
import com.taha.azanquran.domain.dhikr.PeriodicReminderScheduleWindow
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.HighLatitudeRuleOption
import com.taha.azanquran.domain.model.HomeLayoutConfig
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.model.QuranTranslationEdition
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.domain.model.TravelerCity
import com.google.firebase.Firebase
import com.google.firebase.analytics.analytics
import com.taha.azanquran.diagnostics.AppCrashReporter
import com.taha.azanquran.domain.prayer.IqamaPreferences
import com.taha.azanquran.domain.prayer.OfflineCities
import com.taha.azanquran.notifications.PrayerAlertStage
import com.taha.azanquran.notifications.PrayerNotificationService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "noor_azan_prefs",
  corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

data class UserAppSettings(
  val themeMode: ThemeMode = ThemeMode.DARK,
  val themePalette: ThemePalette = ThemePalette.TAHA_NAVY,
  val language: AppLanguage = AppLanguage.EN,
  val calculationMethod: CalculationMethod = CalculationMethod.EGYPT,
  val asrJuristic: AsrJuristic = AsrJuristic.STANDARD,
  val highLatitudeRule: HighLatitudeRuleOption = HighLatitudeRuleOption.MIDDLE_OF_THE_NIGHT,
  val use24Hour: Boolean = false,
  val useGpsLocation: Boolean = true,
  val autoTravelLocationSyncEnabled: Boolean = true,
  val isSummerTimeActive: Boolean = false,
  val manualOffsets: Map<PrayerName, Int> = emptyMap(),
  val flipToSilenceEnabled: Boolean = true,
  val fadeInAzanEnabled: Boolean = true,
  val autoSilentDuringPrayer: Boolean = false,
  val silentDurationMinutes: Int = 20,
  val preReminder15mEnabled: Boolean = true,
  val preReminderMinutes: Int = 15,
  val preReminderVolumePercent: Int = 100,
  val useFajrTathweebPreAlert: Boolean = false,
  val iqamah15mEnabled: Boolean = true,
  val iqamahDelayMinutes: Int = 15,
  val iqamahVolumePercent: Int = 100,
  val tasbeehAudioFeedbackEnabled: Boolean = true,
  val tasbeehHapticFeedbackEnabled: Boolean = true,
  val tasbeehHapticIntensity: String = "MEDIUM",
  val mushafReadingTheme: MushafReadingTheme = MushafReadingTheme.DARK_NIGHT,
  val tajweedHighlightEnabled: Boolean = false,
  val quranTranslationEdition: QuranTranslationEdition = QuranTranslationEdition.EN_SAHIH,
  val ongoingCountdownEnabled: Boolean = false,
  val fullScreenAzanEnabled: Boolean = true,
  val smartFajrChallengeEnabled: Boolean = false,
  val fridayKahfReminderEnabled: Boolean = true,
  val tahajjudReminderEnabled: Boolean = false,
  val duhaReminderEnabled: Boolean = false,
  val sunnahFastingReminderEnabled: Boolean = false,
  val prayerExemptionPauseEnabled: Boolean = false,
  val excusedDateKeys: Set<String> = emptySet(),
  val customAzanUri: String? = null,
  val morningAthkarEnabled: Boolean = true,
  val morningAthkarHour: Int = 7,
  val morningAthkarMinute: Int = 0,
  val eveningAthkarEnabled: Boolean = true,
  val eveningAthkarHour: Int = 17,
  val eveningAthkarMinute: Int = 0,
  val onboardingCompleted: Boolean = false,
  val hijriDayAdjustment: Int = 0,
  val dailyInspirationEnabled: Boolean = true,
  val dailyInspirationHour: Int = 8,
  val dailyInspirationMinute: Int = 30,
  val dailyDhikrGoal: Int = 266,
  val periodicReminderEnabled: Boolean = true,
  val periodicReminderMode: PeriodicReminderMode = PeriodicReminderMode.SALAWAT,
  val periodicReminderIntervalMinutes: Int = PeriodicReminderCatalog.DEFAULT_INTERVAL_MINUTES,
  val periodicReminderReciter: QuranReciter = QuranReciter.ALAFASY,
  val periodicReminderCursor: Int = 0,
  val periodicReminderStartMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_ACTIVE_START_MINUTES,
  val periodicReminderEndMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_ACTIVE_END_MINUTES,
  val periodicReminderSleepDndEnabled: Boolean = false,
  val periodicReminderSleepStartMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_START_MINUTES,
  val periodicReminderSleepEndMinutes: Int = PeriodicReminderScheduleWindow.DEFAULT_SLEEP_END_MINUTES,
  val periodicReminderVolumePercent: Int = PeriodicReminderScheduleWindow.DEFAULT_VOLUME_PERCENT,
  val analyticsEnabled: Boolean = false,
  val crashlyticsEnabled: Boolean = false,
  val smartwatchMirrorEnabled: Boolean = true,
  val smartwatchForceAllWatches: Boolean = false,
  val ramadanPreviewModeEnabled: Boolean = false,
  val ramadanImsakOffsetMinutes: Int = 10,
  val ramadanCheckinDateKey: String = "",
  val ramadanTaraweehDone: Boolean = false,
  val ramadanQiyamDone: Boolean = false,
  val ramadanKhatmahDone: Boolean = false,
  val ramadanMusaharatiEnabled: Boolean = false,
  val ramadanMusaharatiMinutesBeforeFajr: Int = 45,
  val ramadanLaylatAlQadrEnabled: Boolean = false,
  val zakatFitrPeopleCount: Int = 1,
  val zakatFitrAmountPerPerson: Double = 35.0,
  val lastReviewPromptMillis: Long = 0L,
  val prayerTrackerReminderEnabled: Boolean = true,
  val prayerTrackerReminderMinutes: Int = 21 * 60,
  val homeLayoutConfig: HomeLayoutConfig = HomeLayoutConfig(),
  val iqamaPreferences: IqamaPreferences = IqamaPreferences(),
  val activeCity: TravelerCity = OfflineCities.findById("port_said"),
  val reminderConfigs: Map<PrayerName, PrayerReminderConfig> = PrayerName.entries.associateWith {
    PrayerReminderConfig(it)
  },
)

class SettingsRepository(
  private val context: Context,
  private val prayerSettingsDao: PrayerSettingsDao =
    NoorAzanDatabase.getInstance(context).prayerSettingsDao(),
) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val THEME_PALETTE = stringPreferencesKey("theme_palette")
    val LANGUAGE = stringPreferencesKey("language_code")
    val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
    val PRE_REMINDER_15M = booleanPreferencesKey("pre_reminder_15m_enabled")
    val PRE_REMINDER_MINUTES = intPreferencesKey("pre_reminder_minutes")
    val PRE_REMINDER_VOLUME_PERCENT = intPreferencesKey("pre_reminder_volume_percent")
    val USE_FAJR_TATHWEEB_PRE_ALERT = booleanPreferencesKey("use_fajr_tathweeb_pre_alert")
    val IQAMAH_15M = booleanPreferencesKey("iqamah_15m_enabled")
    val IQAMAH_DELAY_MINUTES = intPreferencesKey("iqamah_delay_minutes")
    val IQAMAH_VOLUME_PERCENT = intPreferencesKey("iqamah_volume_percent")
    val TASBEEH_AUDIO_FEEDBACK = booleanPreferencesKey("tasbeeh_audio_feedback_enabled")
    val TASBEEH_HAPTIC_FEEDBACK = booleanPreferencesKey("tasbeeh_haptic_feedback_enabled")
    val TASBEEH_HAPTIC_INTENSITY = stringPreferencesKey("tasbeeh_haptic_intensity")
    val MUSHAF_READING_THEME = stringPreferencesKey("mushaf_reading_theme")
    val TAJWEED_HIGHLIGHT = booleanPreferencesKey("tajweed_highlight_enabled")
    val QURAN_TRANSLATION_EDITION = stringPreferencesKey("quran_translation_edition")
    val ONGOING_COUNTDOWN = booleanPreferencesKey("ongoing_countdown_enabled")
    val FULL_SCREEN_AZAN = booleanPreferencesKey("full_screen_azan_enabled")
    val SMART_FAJR_CHALLENGE = booleanPreferencesKey("smart_fajr_challenge_enabled")
    val FRIDAY_KAHF_REMINDER = booleanPreferencesKey("friday_kahf_reminder_enabled")
    val TAHAJJUD_REMINDER = booleanPreferencesKey("tahajjud_reminder_enabled")
    val DUHA_REMINDER = booleanPreferencesKey("duha_reminder_enabled")
    val SUNNAH_FASTING_REMINDER = booleanPreferencesKey("sunnah_fasting_reminder_enabled")
    val PRAYER_EXEMPTION_PAUSE = booleanPreferencesKey("prayer_exemption_pause_enabled")
    val EXCUSED_DATE_KEYS = stringSetPreferencesKey("excused_date_keys")
    val CUSTOM_AZAN_URI = stringPreferencesKey("custom_azan_uri")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val HIJRI_DAY_ADJUSTMENT = intPreferencesKey("hijri_day_adjustment")
    val DAILY_INSPIRATION_ENABLED = booleanPreferencesKey("daily_inspiration_enabled")
    val DAILY_INSPIRATION_HOUR = intPreferencesKey("daily_inspiration_hour")
    val DAILY_INSPIRATION_MINUTE = intPreferencesKey("daily_inspiration_minute")
    val DAILY_DHIKR_GOAL = intPreferencesKey("daily_dhikr_goal")
    val PERIODIC_REMINDER_ENABLED = booleanPreferencesKey("periodic_reminder_enabled")
    val PERIODIC_REMINDER_MODE = stringPreferencesKey("periodic_reminder_mode")
    val PERIODIC_REMINDER_INTERVAL_MIN = intPreferencesKey("periodic_reminder_interval_min")
    val PERIODIC_REMINDER_RECITER = stringPreferencesKey("periodic_reminder_reciter")
    val PERIODIC_REMINDER_CURSOR = intPreferencesKey("periodic_reminder_cursor")
    val PERIODIC_REMINDER_START_MIN = intPreferencesKey("periodic_reminder_start_min")
    val PERIODIC_REMINDER_END_MIN = intPreferencesKey("periodic_reminder_end_min")
    val PERIODIC_REMINDER_SLEEP_DND_ENABLED = booleanPreferencesKey("periodic_reminder_sleep_dnd_enabled")
    val PERIODIC_REMINDER_SLEEP_START_MIN = intPreferencesKey("periodic_reminder_sleep_start_min")
    val PERIODIC_REMINDER_SLEEP_END_MIN = intPreferencesKey("periodic_reminder_sleep_end_min")
    val PERIODIC_REMINDER_VOLUME_PERCENT = intPreferencesKey("periodic_reminder_volume_percent")
    val AUTO_TRAVEL_LOCATION_SYNC = booleanPreferencesKey("auto_travel_location_sync")
    val DEFAULT_ADHAN_MIGRATED_QATAMI_V1 = booleanPreferencesKey("default_adhan_migrated_qatami_v1")
    val DEFAULT_PERIODIC_SALAWAT_MIGRATED_V1 = booleanPreferencesKey("default_periodic_salawat_migrated_v1")
    val ANALYTICS_ENABLED = booleanPreferencesKey("analytics_enabled")
    val CRASHLYTICS_ENABLED = booleanPreferencesKey("crashlytics_enabled")
    val SMARTWATCH_MIRROR_ENABLED = booleanPreferencesKey("smartwatch_mirror_enabled")
    val SMARTWATCH_FORCE_ALL_WATCHES = booleanPreferencesKey("smartwatch_force_all_watches")
    val RAMADAN_PREVIEW_MODE_ENABLED = booleanPreferencesKey("ramadan_preview_mode_enabled")
    val RAMADAN_IMSAK_OFFSET_MIN = intPreferencesKey("ramadan_imsak_offset_min")
    val RAMADAN_CHECKIN_DATE = stringPreferencesKey("ramadan_checkin_date")
    val RAMADAN_TARAWEEH_DONE = booleanPreferencesKey("ramadan_taraweeh_done")
    val RAMADAN_QIYAM_DONE = booleanPreferencesKey("ramadan_qiyam_done")
    val RAMADAN_KHATMAH_DONE = booleanPreferencesKey("ramadan_khatmah_done")
    val RAMADAN_MUSAHARATI_ENABLED = booleanPreferencesKey("ramadan_musaharati_enabled")
    val RAMADAN_MUSAHARATI_MINUTES_BEFORE_FAJR = intPreferencesKey("ramadan_musaharati_minutes_before_fajr")
    val RAMADAN_LAYLAT_AL_QADR_ENABLED = booleanPreferencesKey("ramadan_laylat_al_qadr_enabled")
    val ZAKAT_FITR_PEOPLE_COUNT = intPreferencesKey("zakat_fitr_people_count")
    val ZAKAT_FITR_AMOUNT_PER_PERSON = doublePreferencesKey("zakat_fitr_amount_per_person")
    val LAST_REVIEW_PROMPT_MILLIS = longPreferencesKey("last_review_prompt_millis")
    val PRAYER_TRACKER_REMINDER_ENABLED = booleanPreferencesKey("prayer_tracker_reminder_enabled")
    val PRAYER_TRACKER_REMINDER_MINUTES = intPreferencesKey("prayer_tracker_reminder_minutes")
    val HOME_LAYOUT_CONFIG = stringPreferencesKey("home_layout_config")
    val IQAMA_PREFERENCES = stringPreferencesKey("iqama_preferences")

    fun azanVolumeKey(prayer: PrayerName) = intPreferencesKey("azan_volume_${prayer.name}")
  }

  val prayerSettingsFlow: Flow<PrayerSettingsEntity> =
    prayerSettingsDao.observePrayerSettings().map { it ?: PrayerSettingsEntity() }

  val alarmConfigsFlow: Flow<List<PrayerAlarmConfigEntity>> =
    prayerSettingsDao.observeAlarmConfigs()

  private val safePrefsData: Flow<Preferences> = context.settingsDataStore.data.catch { error ->
    if (error is IOException) {
      emit(emptyPreferences())
    } else {
      throw error
    }
  }

  val settingsFlow: Flow<UserAppSettings> = combine(
    safePrefsData,
    prayerSettingsDao.observePrayerSettings(),
    prayerSettingsDao.observeAlarmConfigs(),
  ) { prefs, roomSettings, alarmRows ->
    val ps = roomSettings ?: PrayerSettingsEntity()
    val alarmByPrayer = alarmRows.associateBy { it.prayerName }

    val cityId = OfflineCities.all.firstOrNull {
      it.name.equals(ps.cityName, ignoreCase = true)
    }?.id ?: if (ps.autoDetectLocation) "gps_current" else "custom"

    val city = TravelerCity(
      id = cityId,
      name = ps.cityName,
      country = ps.countryName,
      latitude = ps.latitude,
      longitude = ps.longitude,
      timeZoneId = ps.timeZoneId,
    )

    val reminders = PrayerName.entries.associateWith { prayer ->
      val row = alarmByPrayer[prayer.name]
      val volume = (prefs[Keys.azanVolumeKey(prayer)] ?: row?.volume ?: 100).coerceIn(0, 100)
      val def = PrayerReminderConfig(prayer).copy(volumePercent = volume)
      if (row != null) {
        PrayerReminderConfig(
          prayerName = prayer,
          enabled = row.enabled,
          alertMode = row.soundMode.toAlertMode(),
          sound = AdhanSound.fromKey(row.adhanSoundKey),
          offsetMinutes = row.reminderOffsetMinutes,
          preAzanEnabled = row.preAzanEnabled,
          preAzanMinutes = row.preAzanMinutes.coerceIn(5, 30),
          iqamaEnabled = row.iqamaEnabled,
          iqamaDelayMinutes = row.iqamaDelayMinutes.coerceIn(5, 30),
          volumePercent = volume,
          customSoundUri = row.customSoundUri?.takeIf { it.isNotBlank() },
        )
      } else {
        def
      }
    }

    UserAppSettings(
      themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
      themePalette = ThemePalette.fromKey(prefs[Keys.THEME_PALETTE]),
      language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
      calculationMethod = ps.calculationMethod.toDomain(),
      asrJuristic = ps.asrJuristicMethod.toDomain(),
      highLatitudeRule = HighLatitudeRuleOption.fromKey(ps.highLatitudeRule),
      use24Hour = prefs[Keys.USE_24_HOUR] ?: false,
      useGpsLocation = ps.autoDetectLocation,
      autoTravelLocationSyncEnabled = prefs[Keys.AUTO_TRAVEL_LOCATION_SYNC] ?: true,
      isSummerTimeActive = ps.isSummerTimeActive,
      manualOffsets = ps.manualOffsetsMap(),
      flipToSilenceEnabled = ps.flipToSilenceEnabled,
      fadeInAzanEnabled = ps.fadeInAzanEnabled,
      autoSilentDuringPrayer = ps.autoSilentDuringPrayer,
      silentDurationMinutes = ps.silentDurationMinutes.coerceIn(15, 30),
      preReminder15mEnabled = prefs[Keys.PRE_REMINDER_15M] ?: true,
      preReminderMinutes = (prefs[Keys.PRE_REMINDER_MINUTES] ?: 15).coerceIn(5, 30),
      preReminderVolumePercent = (prefs[Keys.PRE_REMINDER_VOLUME_PERCENT] ?: 100).coerceIn(0, 100),
      useFajrTathweebPreAlert = prefs[Keys.USE_FAJR_TATHWEEB_PRE_ALERT] ?: false,
      iqamah15mEnabled = prefs[Keys.IQAMAH_15M] ?: true,
      iqamahDelayMinutes = (prefs[Keys.IQAMAH_DELAY_MINUTES] ?: 15).coerceIn(5, 30),
      iqamahVolumePercent = (prefs[Keys.IQAMAH_VOLUME_PERCENT] ?: 100).coerceIn(0, 100),
      tasbeehAudioFeedbackEnabled = prefs[Keys.TASBEEH_AUDIO_FEEDBACK] ?: true,
      tasbeehHapticFeedbackEnabled = prefs[Keys.TASBEEH_HAPTIC_FEEDBACK] ?: true,
      tasbeehHapticIntensity = prefs[Keys.TASBEEH_HAPTIC_INTENSITY] ?: "MEDIUM",
      mushafReadingTheme = MushafReadingTheme.fromKey(prefs[Keys.MUSHAF_READING_THEME]),
      tajweedHighlightEnabled = prefs[Keys.TAJWEED_HIGHLIGHT] ?: false,
      quranTranslationEdition = QuranTranslationEdition.fromId(prefs[Keys.QURAN_TRANSLATION_EDITION]),
      ongoingCountdownEnabled = prefs[Keys.ONGOING_COUNTDOWN] ?: false,
      fullScreenAzanEnabled = prefs[Keys.FULL_SCREEN_AZAN] ?: true,
      smartFajrChallengeEnabled = prefs[Keys.SMART_FAJR_CHALLENGE] ?: false,
      fridayKahfReminderEnabled = prefs[Keys.FRIDAY_KAHF_REMINDER] ?: true,
      tahajjudReminderEnabled = prefs[Keys.TAHAJJUD_REMINDER] ?: false,
      duhaReminderEnabled = prefs[Keys.DUHA_REMINDER] ?: false,
      sunnahFastingReminderEnabled = prefs[Keys.SUNNAH_FASTING_REMINDER] ?: false,
      prayerExemptionPauseEnabled = prefs[Keys.PRAYER_EXEMPTION_PAUSE] ?: false,
      excusedDateKeys = prefs[Keys.EXCUSED_DATE_KEYS] ?: emptySet(),
      customAzanUri = prefs[Keys.CUSTOM_AZAN_URI]?.takeIf { it.isNotBlank() },
      morningAthkarEnabled = ps.morningAthkarEnabled,
      morningAthkarHour = ps.morningAthkarHour.coerceIn(0, 23),
      morningAthkarMinute = ps.morningAthkarMinute.coerceIn(0, 59),
      eveningAthkarEnabled = ps.eveningAthkarEnabled,
      eveningAthkarHour = ps.eveningAthkarHour.coerceIn(0, 23),
      eveningAthkarMinute = ps.eveningAthkarMinute.coerceIn(0, 59),
      onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
      hijriDayAdjustment = (prefs[Keys.HIJRI_DAY_ADJUSTMENT] ?: 0).coerceIn(-2, 2),
      dailyInspirationEnabled = prefs[Keys.DAILY_INSPIRATION_ENABLED] ?: true,
      dailyInspirationHour = (prefs[Keys.DAILY_INSPIRATION_HOUR] ?: 8).coerceIn(0, 23),
      dailyInspirationMinute = (prefs[Keys.DAILY_INSPIRATION_MINUTE] ?: 30).coerceIn(0, 59),
      dailyDhikrGoal = (prefs[Keys.DAILY_DHIKR_GOAL] ?: 266).coerceIn(10, 10_000),
      periodicReminderEnabled = prefs[Keys.PERIODIC_REMINDER_ENABLED] ?: true,
      periodicReminderMode = PeriodicReminderMode.fromKey(prefs[Keys.PERIODIC_REMINDER_MODE]),
      periodicReminderIntervalMinutes = PeriodicReminderCatalog.sanitizeIntervalMinutes(
        prefs[Keys.PERIODIC_REMINDER_INTERVAL_MIN] ?: PeriodicReminderCatalog.DEFAULT_INTERVAL_MINUTES
      ),
      periodicReminderReciter = QuranReciter.fromId(prefs[Keys.PERIODIC_REMINDER_RECITER]),
      periodicReminderCursor = (prefs[Keys.PERIODIC_REMINDER_CURSOR] ?: 0).coerceAtLeast(0),
      periodicReminderStartMinutes = (prefs[Keys.PERIODIC_REMINDER_START_MIN]
        ?: PeriodicReminderScheduleWindow.DEFAULT_ACTIVE_START_MINUTES).coerceIn(0, 1439),
      periodicReminderEndMinutes = (prefs[Keys.PERIODIC_REMINDER_END_MIN]
        ?: PeriodicReminderScheduleWindow.DEFAULT_ACTIVE_END_MINUTES).coerceIn(0, 1439),
      periodicReminderSleepDndEnabled = prefs[Keys.PERIODIC_REMINDER_SLEEP_DND_ENABLED] ?: false,
      periodicReminderSleepStartMinutes = (prefs[Keys.PERIODIC_REMINDER_SLEEP_START_MIN]
        ?: PeriodicReminderScheduleWindow.DEFAULT_SLEEP_START_MINUTES).coerceIn(0, 1439),
      periodicReminderSleepEndMinutes = (prefs[Keys.PERIODIC_REMINDER_SLEEP_END_MIN]
        ?: PeriodicReminderScheduleWindow.DEFAULT_SLEEP_END_MINUTES).coerceIn(0, 1439),
      periodicReminderVolumePercent = (prefs[Keys.PERIODIC_REMINDER_VOLUME_PERCENT]
        ?: PeriodicReminderScheduleWindow.DEFAULT_VOLUME_PERCENT).coerceIn(0, 100),
      analyticsEnabled = prefs[Keys.ANALYTICS_ENABLED] ?: false,
      crashlyticsEnabled = prefs[Keys.CRASHLYTICS_ENABLED] ?: false,
      smartwatchMirrorEnabled = prefs[Keys.SMARTWATCH_MIRROR_ENABLED] ?: true,
      smartwatchForceAllWatches = prefs[Keys.SMARTWATCH_FORCE_ALL_WATCHES] ?: false,
      ramadanPreviewModeEnabled = prefs[Keys.RAMADAN_PREVIEW_MODE_ENABLED] ?: false,
      ramadanImsakOffsetMinutes = (prefs[Keys.RAMADAN_IMSAK_OFFSET_MIN] ?: 10).coerceIn(5, 30),
      ramadanCheckinDateKey = prefs[Keys.RAMADAN_CHECKIN_DATE].orEmpty(),
      ramadanTaraweehDone = prefs[Keys.RAMADAN_TARAWEEH_DONE] ?: false,
      ramadanQiyamDone = prefs[Keys.RAMADAN_QIYAM_DONE] ?: false,
      ramadanKhatmahDone = prefs[Keys.RAMADAN_KHATMAH_DONE] ?: false,
      ramadanMusaharatiEnabled = prefs[Keys.RAMADAN_MUSAHARATI_ENABLED] ?: false,
      ramadanMusaharatiMinutesBeforeFajr = (prefs[Keys.RAMADAN_MUSAHARATI_MINUTES_BEFORE_FAJR] ?: 45).coerceIn(15, 120),
      ramadanLaylatAlQadrEnabled = prefs[Keys.RAMADAN_LAYLAT_AL_QADR_ENABLED] ?: false,
      zakatFitrPeopleCount = (prefs[Keys.ZAKAT_FITR_PEOPLE_COUNT] ?: 1).coerceIn(1, 99),
      zakatFitrAmountPerPerson = (prefs[Keys.ZAKAT_FITR_AMOUNT_PER_PERSON] ?: 35.0).coerceAtLeast(0.0),
      lastReviewPromptMillis = prefs[Keys.LAST_REVIEW_PROMPT_MILLIS] ?: 0L,
      prayerTrackerReminderEnabled = prefs[Keys.PRAYER_TRACKER_REMINDER_ENABLED] ?: true,
      prayerTrackerReminderMinutes = (prefs[Keys.PRAYER_TRACKER_REMINDER_MINUTES] ?: (21 * 60)).coerceIn(0, 1439),
      homeLayoutConfig = HomeLayoutConfig.fromStorageString(prefs[Keys.HOME_LAYOUT_CONFIG]),
      iqamaPreferences = IqamaPreferences.fromStorageString(prefs[Keys.IQAMA_PREFERENCES]),
      activeCity = city,
      reminderConfigs = reminders,
    )
  }

  suspend fun ensureDefaultsSeeded() {
    if (prayerSettingsDao.getPrayerSettingsOnce() == null) {
      prayerSettingsDao.upsertPrayerSettings(PrayerSettingsEntity())
    }
    val existingConfigs = prayerSettingsDao.getAlarmConfigsOnce()
    if (existingConfigs.isEmpty()) {
      prayerSettingsDao.upsertAlarmConfigs(PrayerAlarmConfigEntity.defaultFardRows())
    }

    val prefs = safePrefsData.first()
    if (prefs[Keys.DEFAULT_ADHAN_MIGRATED_QATAMI_V1] != true) {
      val currentConfigs = if (existingConfigs.isEmpty()) {
        prayerSettingsDao.getAlarmConfigsOnce()
      } else {
        existingConfigs
      }
      val migratedConfigs = currentConfigs.map { row ->
        if (row.adhanSoundKey == AdhanSound.MAKKAH.key) {
          row.copy(
            adhanSoundKey = AdhanSound.NASSER_QATAMI.key,
            updatedAtMillis = System.currentTimeMillis(),
          )
        } else {
          row
        }
      }
      if (migratedConfigs != currentConfigs) {
        prayerSettingsDao.upsertAlarmConfigs(migratedConfigs)
      }
      context.settingsDataStore.edit {
        it[Keys.DEFAULT_ADHAN_MIGRATED_QATAMI_V1] = true
      }
    }

    if (prefs[Keys.DEFAULT_PERIODIC_SALAWAT_MIGRATED_V1] != true) {
      context.settingsDataStore.edit {
        it[Keys.PERIODIC_REMINDER_ENABLED] = true
        it[Keys.DEFAULT_PERIODIC_SALAWAT_MIGRATED_V1] = true
      }
    }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.key }
  }

  suspend fun setThemePalette(palette: ThemePalette) {
    context.settingsDataStore.edit { it[Keys.THEME_PALETTE] = palette.key }
  }

  suspend fun setLanguage(lang: AppLanguage) {
    context.settingsDataStore.edit { it[Keys.LANGUAGE] = lang.code }
  }

  suspend fun setUse24Hour(use24Hour: Boolean) {
    context.settingsDataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
  }

  suspend fun setPreReminder15mEnabled(enabled: Boolean) {
    if (!enabled) {
      PrayerName.entries.forEach { prayer ->
        PrayerNotificationService.markSlotDisabled(
          context,
          PrayerNotificationService.prayerSlotKey(prayer, PrayerAlertStage.PRE_15_MIN),
        )
      }
    }
    context.settingsDataStore.edit { it[Keys.PRE_REMINDER_15M] = enabled }
  }

  suspend fun setPreReminderMinutes(minutes: Int) {
    context.settingsDataStore.edit { it[Keys.PRE_REMINDER_MINUTES] = minutes.coerceIn(5, 30) }
  }

  suspend fun setPreReminderVolumePercent(percent: Int) {
    val clamped = percent.coerceIn(0, 100)
    AlertVolumePrefs.savePreVolume(context, clamped)
    context.settingsDataStore.edit { it[Keys.PRE_REMINDER_VOLUME_PERCENT] = clamped }
  }

  suspend fun setUseFajrTathweebPreAlert(enabled: Boolean) {
    AlertVolumePrefs.saveUseFajrTathweeb(context, enabled)
    context.settingsDataStore.edit { it[Keys.USE_FAJR_TATHWEEB_PRE_ALERT] = enabled }
  }

  suspend fun setIqamah15mEnabled(enabled: Boolean) {
    if (!enabled) {
      PrayerName.entries.forEach { prayer ->
        PrayerNotificationService.markSlotDisabled(
          context,
          PrayerNotificationService.prayerSlotKey(prayer, PrayerAlertStage.IQAMAH_15_MIN),
        )
      }
    }
    context.settingsDataStore.edit { it[Keys.IQAMAH_15M] = enabled }
  }

  suspend fun setIqamahDelayMinutes(minutes: Int) {
    context.settingsDataStore.edit { it[Keys.IQAMAH_DELAY_MINUTES] = minutes.coerceIn(5, 30) }
  }

  suspend fun setIqamahVolumePercent(percent: Int) {
    val clamped = percent.coerceIn(0, 100)
    AlertVolumePrefs.saveIqamahVolume(context, clamped)
    context.settingsDataStore.edit { it[Keys.IQAMAH_VOLUME_PERCENT] = clamped }
  }

  suspend fun setTasbeehAudioFeedbackEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.TASBEEH_AUDIO_FEEDBACK] = enabled }
  }

  suspend fun setTasbeehHapticFeedbackEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.TASBEEH_HAPTIC_FEEDBACK] = enabled }
  }

  suspend fun setTasbeehHapticIntensity(intensity: String) {
    val clean = when (intensity.uppercase()) {
      "SOFT", "MEDIUM", "STRONG" -> intensity.uppercase()
      else -> "MEDIUM"
    }
    context.settingsDataStore.edit { it[Keys.TASBEEH_HAPTIC_INTENSITY] = clean }
  }

  suspend fun setMushafReadingTheme(theme: MushafReadingTheme) {
    context.settingsDataStore.edit { it[Keys.MUSHAF_READING_THEME] = theme.key }
  }

  suspend fun setTajweedHighlightEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.TAJWEED_HIGHLIGHT] = enabled }
  }

  suspend fun setQuranTranslationEdition(edition: QuranTranslationEdition) {
    context.settingsDataStore.edit { it[Keys.QURAN_TRANSLATION_EDITION] = edition.editionId }
  }

  suspend fun setOngoingCountdownEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.ONGOING_COUNTDOWN] = enabled }
  }

  suspend fun setFullScreenAzanEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.FULL_SCREEN_AZAN] = enabled }
  }

  suspend fun setSmartFajrChallengeEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.SMART_FAJR_CHALLENGE] = enabled }
  }

  suspend fun setAutoTravelLocationSyncEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.AUTO_TRAVEL_LOCATION_SYNC] = enabled }
  }

  suspend fun setFridayKahfReminderEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.FRIDAY_KAHF_REMINDER] = enabled }
  }

  suspend fun setTahajjudReminderEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.TAHAJJUD_REMINDER] = enabled }
  }

  suspend fun setDuhaReminderEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.DUHA_REMINDER] = enabled }
  }

  suspend fun setSunnahFastingReminderEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.SUNNAH_FASTING_REMINDER] = enabled }
  }

  suspend fun setPrayerExemptionPauseEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { prefs ->
      prefs[Keys.PRAYER_EXEMPTION_PAUSE] = enabled
      if (enabled) {
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val existing = prefs[Keys.EXCUSED_DATE_KEYS] ?: emptySet()
        prefs[Keys.EXCUSED_DATE_KEYS] = existing + todayKey
      }
    }
  }

  suspend fun markDateExcused(dateKey: String) {
    val cleanKey = dateKey.trim()
    if (cleanKey.isEmpty()) return
    context.settingsDataStore.edit { prefs ->
      val existing = prefs[Keys.EXCUSED_DATE_KEYS] ?: emptySet()
      if (cleanKey !in existing) {
        prefs[Keys.EXCUSED_DATE_KEYS] = existing + cleanKey
      }
    }
  }

  suspend fun setCustomAzanUri(uri: String?) {
    context.settingsDataStore.edit {
      if (uri.isNullOrBlank()) it.remove(Keys.CUSTOM_AZAN_URI) else it[Keys.CUSTOM_AZAN_URI] = uri
    }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.settingsDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
  }

  suspend fun setHijriDayAdjustment(days: Int) {
    context.settingsDataStore.edit { it[Keys.HIJRI_DAY_ADJUSTMENT] = days.coerceIn(-2, 2) }
  }

  suspend fun setDailyInspirationReminder(enabled: Boolean, hour: Int = 8, minute: Int = 30) {
    context.settingsDataStore.edit {
      it[Keys.DAILY_INSPIRATION_ENABLED] = enabled
      it[Keys.DAILY_INSPIRATION_HOUR] = hour.coerceIn(0, 23)
      it[Keys.DAILY_INSPIRATION_MINUTE] = minute.coerceIn(0, 59)
    }
  }

  suspend fun setDailyDhikrGoal(goal: Int) {
    context.settingsDataStore.edit {
      it[Keys.DAILY_DHIKR_GOAL] = goal.coerceIn(10, 10_000)
    }
  }

  suspend fun setPeriodicReminderEnabled(enabled: Boolean) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_ENABLED] = enabled
    }
  }

  suspend fun setPeriodicReminderMode(mode: PeriodicReminderMode) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_MODE] = mode.key
    }
  }

  suspend fun setPeriodicReminderIntervalMinutes(minutes: Int) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_INTERVAL_MIN] = PeriodicReminderCatalog.sanitizeIntervalMinutes(minutes)
    }
  }

  suspend fun setPeriodicReminderReciter(reciter: QuranReciter) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_RECITER] = reciter.editionId
    }
  }

  suspend fun setPeriodicReminderWindow(startMinutes: Int, endMinutes: Int) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_START_MIN] = startMinutes.coerceIn(0, 1439)
      it[Keys.PERIODIC_REMINDER_END_MIN] = endMinutes.coerceIn(0, 1439)
    }
  }

  suspend fun setPeriodicReminderSleepDnd(enabled: Boolean, startMinutes: Int, endMinutes: Int) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_SLEEP_DND_ENABLED] = enabled
      it[Keys.PERIODIC_REMINDER_SLEEP_START_MIN] = startMinutes.coerceIn(0, 1439)
      it[Keys.PERIODIC_REMINDER_SLEEP_END_MIN] = endMinutes.coerceIn(0, 1439)
    }
  }

  suspend fun setPeriodicReminderVolumePercent(volumePercent: Int) {
    context.settingsDataStore.edit {
      it[Keys.PERIODIC_REMINDER_VOLUME_PERCENT] = volumePercent.coerceIn(0, 100)
    }
  }

  suspend fun advancePeriodicReminderCursor(): Int {
    var current = 0
    context.settingsDataStore.edit { prefs ->
      current = (prefs[Keys.PERIODIC_REMINDER_CURSOR] ?: 0).coerceAtLeast(0)
      prefs[Keys.PERIODIC_REMINDER_CURSOR] = (current + 1) % 10_000
    }
    return current
  }

  suspend fun setHighLatitudeRule(rule: HighLatitudeRuleOption) {
    updateRoomSettings {
      copy(
        highLatitudeRule = rule.key,
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun setMorningAthkarSettings(enabled: Boolean, hour: Int, minute: Int) {
    updateRoomSettings {
      copy(
        morningAthkarEnabled = enabled,
        morningAthkarHour = hour.coerceIn(0, 23),
        morningAthkarMinute = minute.coerceIn(0, 59),
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun setEveningAthkarSettings(enabled: Boolean, hour: Int, minute: Int) {
    updateRoomSettings {
      copy(
        eveningAthkarEnabled = enabled,
        eveningAthkarHour = hour.coerceIn(0, 23),
        eveningAthkarMinute = minute.coerceIn(0, 59),
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun setCalculationMethod(method: CalculationMethod) {
    updateRoomSettings {
      copy(
        calculationMethod = CalculationMethodType.fromDomain(method),
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun setAsrJuristic(juristic: AsrJuristic) {
    updateRoomSettings {
      copy(
        asrJuristicMethod = AsrJuristicMethod.fromDomain(juristic),
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun setSummerTimeActive(active: Boolean) {
    updateRoomSettings {
      copy(
        isSummerTimeActive = active,
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun updateManualOffset(prayer: PrayerName, offsetMinutes: Int) {
    updateRoomSettings { withOffset(prayer, offsetMinutes) }
  }

  suspend fun updateKhushuSettings(
    flipToSilenceEnabled: Boolean,
    fadeInAzanEnabled: Boolean,
    autoSilentDuringPrayer: Boolean,
    silentDurationMinutes: Int,
  ) {
    updateRoomSettings {
      copy(
        flipToSilenceEnabled = flipToSilenceEnabled,
        fadeInAzanEnabled = fadeInAzanEnabled,
        autoSilentDuringPrayer = autoSilentDuringPrayer,
        silentDurationMinutes = silentDurationMinutes.coerceIn(15, 30),
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun selectCity(city: TravelerCity, fromGps: Boolean) {
    updateRoomSettings {
      copy(
        cityName = city.name,
        countryName = city.country,
        latitude = city.latitude,
        longitude = city.longitude,
        timeZoneId = city.timeZoneId,
        autoDetectLocation = fromGps,
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun updateGpsCoordinates(
    lat: Double,
    lng: Double,
    cityName: String,
    country: String,
  ) {
    updateRoomSettings {
      copy(
        cityName = cityName,
        countryName = country,
        latitude = lat,
        longitude = lng,
        timeZoneId = TimeZone.getDefault().id,
        autoDetectLocation = true,
        lastUpdatedEpochMillis = System.currentTimeMillis(),
      )
    }
  }

  suspend fun syncTimeZoneIfUsingGps() {
    val systemTzId = TimeZone.getDefault().id
    val current = prayerSettingsDao.getPrayerSettingsOnce() ?: return
    val matchesKnownOfflineCity = OfflineCities.all.any {
      it.name.equals(current.cityName, ignoreCase = true)
    }
    if (current.autoDetectLocation && !matchesKnownOfflineCity && current.timeZoneId != systemTzId) {
      prayerSettingsDao.upsertPrayerSettings(
        current.copy(
          timeZoneId = systemTzId,
          lastUpdatedEpochMillis = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun setAnalyticsEnabled(enabled: Boolean) {
    toggleAnalytics(enabled)
  }

  suspend fun toggleAnalytics(enabled: Boolean) {
    TelemetryConsentPrefs.setAnalyticsEnabled(context, enabled)
    runCatching {
      Firebase.analytics.setAnalyticsCollectionEnabled(enabled)
    }
    context.settingsDataStore.edit { it[Keys.ANALYTICS_ENABLED] = enabled }
  }

  suspend fun setCrashlyticsEnabled(enabled: Boolean) {
    toggleCrashlytics(enabled)
  }

  suspend fun toggleCrashlytics(enabled: Boolean) {
    TelemetryConsentPrefs.setCrashlyticsEnabled(context, enabled)
    AppCrashReporter.applyConsent(enabled)
    if (enabled) {
      val langCode = safePrefsData.first()[Keys.LANGUAGE] ?: java.util.Locale.getDefault().language
      AppCrashReporter.initialize(context, langCode)
    }
    context.settingsDataStore.edit { it[Keys.CRASHLYTICS_ENABLED] = enabled }
  }

  suspend fun setSmartwatchMirrorEnabled(enabled: Boolean) {
    SmartwatchMirrorPrefs.setMirrorEnabled(context, enabled)
    context.settingsDataStore.edit { it[Keys.SMARTWATCH_MIRROR_ENABLED] = enabled }
  }

  suspend fun setSmartwatchForceAllWatches(enabled: Boolean) {
    SmartwatchMirrorPrefs.setForceAllWatches(context, enabled)
    context.settingsDataStore.edit { it[Keys.SMARTWATCH_FORCE_ALL_WATCHES] = enabled }
  }

  suspend fun setRamadanPreviewModeEnabled(enabled: Boolean) {
    context.settingsDataStore.edit { it[Keys.RAMADAN_PREVIEW_MODE_ENABLED] = enabled }
  }

  suspend fun setRamadanImsakOffsetMinutes(minutes: Int) {
    context.settingsDataStore.edit { it[Keys.RAMADAN_IMSAK_OFFSET_MIN] = minutes.coerceIn(5, 30) }
  }

  suspend fun toggleRamadanDailyCheckin(dateKey: String, checkinKey: String) {
    context.settingsDataStore.edit { prefs ->
      val savedDate = prefs[Keys.RAMADAN_CHECKIN_DATE].orEmpty()
      val sameDay = savedDate == dateKey
      val curTaraweeh = if (sameDay) prefs[Keys.RAMADAN_TARAWEEH_DONE] ?: false else false
      val curQiyam = if (sameDay) prefs[Keys.RAMADAN_QIYAM_DONE] ?: false else false
      val curKhatmah = if (sameDay) prefs[Keys.RAMADAN_KHATMAH_DONE] ?: false else false

      prefs[Keys.RAMADAN_CHECKIN_DATE] = dateKey
      prefs[Keys.RAMADAN_TARAWEEH_DONE] = if (checkinKey == "taraweeh") !curTaraweeh else curTaraweeh
      prefs[Keys.RAMADAN_QIYAM_DONE] = if (checkinKey == "qiyam") !curQiyam else curQiyam
      prefs[Keys.RAMADAN_KHATMAH_DONE] = if (checkinKey == "khatmah") !curKhatmah else curKhatmah
    }
  }

  suspend fun setRamadanMusaharati(enabled: Boolean, minutesBeforeFajr: Int) {
    context.settingsDataStore.edit {
      it[Keys.RAMADAN_MUSAHARATI_ENABLED] = enabled
      it[Keys.RAMADAN_MUSAHARATI_MINUTES_BEFORE_FAJR] = minutesBeforeFajr.coerceIn(15, 120)
    }
  }

  suspend fun setRamadanLaylatAlQadrEnabled(enabled: Boolean) {
    context.settingsDataStore.edit {
      it[Keys.RAMADAN_LAYLAT_AL_QADR_ENABLED] = enabled
    }
  }

  suspend fun setZakatAlFitrDefaults(peopleCount: Int, amountPerPerson: Double) {
    val safeAmount = if (amountPerPerson.isNaN() || amountPerPerson.isInfinite() || amountPerPerson < 0.0) {
      0.0
    } else {
      amountPerPerson
    }
    context.settingsDataStore.edit {
      it[Keys.ZAKAT_FITR_PEOPLE_COUNT] = peopleCount.coerceIn(1, 99)
      it[Keys.ZAKAT_FITR_AMOUNT_PER_PERSON] = safeAmount
    }
  }

  suspend fun getLastReviewPromptMillis(): Long {
    return safePrefsData.first()[Keys.LAST_REVIEW_PROMPT_MILLIS] ?: 0L
  }

  suspend fun recordReviewPromptShown(nowMillis: Long = System.currentTimeMillis()) {
    context.settingsDataStore.edit { it[Keys.LAST_REVIEW_PROMPT_MILLIS] = nowMillis }
  }

  suspend fun setPrayerTrackerReminder(enabled: Boolean, minutesOfDay: Int) {
    context.settingsDataStore.edit {
      it[Keys.PRAYER_TRACKER_REMINDER_ENABLED] = enabled
      it[Keys.PRAYER_TRACKER_REMINDER_MINUTES] = minutesOfDay.coerceIn(0, 1439)
    }
  }

  suspend fun updateHomeLayoutConfig(config: HomeLayoutConfig) {
    context.settingsDataStore.edit {
      it[Keys.HOME_LAYOUT_CONFIG] = config.normalized().toStorageString()
    }
  }

  suspend fun updateIqamaPreferences(prefs: IqamaPreferences) {
    context.settingsDataStore.edit {
      it[Keys.IQAMA_PREFERENCES] = prefs.toStorageString()
    }
  }

  suspend fun updatePrayerVolume(prayer: PrayerName, volumePercent: Int) {
    val clamped = volumePercent.coerceIn(0, 100)
    context.settingsDataStore.edit {
      it[Keys.azanVolumeKey(prayer)] = clamped
    }
    roomSettingsMutex.withLock {
      val existing = prayerSettingsDao.getAlarmConfigsOnce()
        .firstOrNull { it.prayerName == prayer.name }
        ?: PrayerAlarmConfigEntity(prayerName = prayer.name)
      prayerSettingsDao.upsertAlarmConfig(
        existing.copy(
          volume = clamped,
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
    }
  }

  suspend fun updatePrayerReminder(config: PrayerReminderConfig) {
    if (!config.enabled) {
      PrayerNotificationService.markSlotDisabled(
        context,
        PrayerNotificationService.prayerSlotKey(config.prayerName, PrayerAlertStage.AT_PRAYER),
      )
      PrayerNotificationService.markSlotDisabled(
        context,
        PrayerNotificationService.prayerSlotKey(config.prayerName, PrayerAlertStage.PRE_15_MIN),
      )
      PrayerNotificationService.markSlotDisabled(
        context,
        PrayerNotificationService.prayerSlotKey(config.prayerName, PrayerAlertStage.IQAMAH_15_MIN),
      )
    } else {
      if (!config.preAzanEnabled) {
        PrayerNotificationService.markSlotDisabled(
          context,
          PrayerNotificationService.prayerSlotKey(config.prayerName, PrayerAlertStage.PRE_15_MIN),
        )
      }
      if (!config.iqamaEnabled) {
        PrayerNotificationService.markSlotDisabled(
          context,
          PrayerNotificationService.prayerSlotKey(config.prayerName, PrayerAlertStage.IQAMAH_15_MIN),
        )
      }
    }
    val clampedVolume = config.volumePercent.coerceIn(0, 100)
    context.settingsDataStore.edit {
      it[Keys.azanVolumeKey(config.prayerName)] = clampedVolume
    }
    roomSettingsMutex.withLock {
      val existing = prayerSettingsDao.getAlarmConfigsOnce()
        .firstOrNull { it.prayerName == config.prayerName.name }
        ?: PrayerAlarmConfigEntity(prayerName = config.prayerName.name)
      prayerSettingsDao.upsertAlarmConfig(
        existing.copy(
          soundMode = AzanSoundMode.fromAlertMode(config.alertMode),
          enabled = config.enabled,
          adhanSoundKey = config.sound.key,
          customSoundUri = config.customSoundUri?.takeIf { it.isNotBlank() },
          volume = clampedVolume,
          reminderOffsetMinutes = config.offsetMinutes,
          preAzanEnabled = config.preAzanEnabled,
          preAzanMinutes = config.preAzanMinutes.coerceIn(5, 30),
          iqamaEnabled = config.iqamaEnabled,
          iqamaDelayMinutes = config.iqamaDelayMinutes.coerceIn(5, 30),
          updatedAtMillis = System.currentTimeMillis(),
        )
      )
    }
  }

  private suspend fun updateRoomSettings(
    transform: PrayerSettingsEntity.() -> PrayerSettingsEntity,
  ) {
    roomSettingsMutex.withLock {
      val current = prayerSettingsDao.getPrayerSettingsOnce() ?: PrayerSettingsEntity()
      prayerSettingsDao.upsertPrayerSettings(current.transform())
    }
  }

  companion object {
    private val roomSettingsMutex = Mutex()
  }
}

object AlertVolumePrefs {
  private const val PREFS_NAME = "taha_alert_volume_prefs"
  private const val KEY_PRE_VOLUME = "pre_reminder_volume_percent"
  private const val KEY_IQAMAH_VOLUME = "iqamah_volume_percent"
  private const val KEY_USE_FAJR_TATHWEEB = "use_fajr_tathweeb_pre_alert"

  fun savePreVolume(context: Context, percent: Int) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putInt(KEY_PRE_VOLUME, percent.coerceIn(0, 100))
      }
  }

  fun getPreVolume(context: Context, fallback: Int = 100): Int =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getInt(KEY_PRE_VOLUME, fallback.coerceIn(0, 100))
      .coerceIn(0, 100)

  fun saveIqamahVolume(context: Context, percent: Int) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putInt(KEY_IQAMAH_VOLUME, percent.coerceIn(0, 100))
      }
  }

  fun getIqamahVolume(context: Context, fallback: Int = 100): Int =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getInt(KEY_IQAMAH_VOLUME, fallback.coerceIn(0, 100))
      .coerceIn(0, 100)

  fun saveUseFajrTathweeb(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putBoolean(KEY_USE_FAJR_TATHWEEB, enabled)
      }
  }

  fun getUseFajrTathweeb(context: Context, fallback: Boolean = false): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_USE_FAJR_TATHWEEB, fallback)
}

object SmartwatchMirrorPrefs {
  private const val PREFS_NAME = "taha_smartwatch_mirror_prefs"
  private const val KEY_MIRROR_ENABLED = "smartwatch_mirror_enabled"
  private const val KEY_FORCE_ALL_WATCHES = "smartwatch_force_all_watches"

  fun setMirrorEnabled(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putBoolean(KEY_MIRROR_ENABLED, enabled)
      }
  }

  fun isMirrorEnabled(context: Context, fallback: Boolean = true): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_MIRROR_ENABLED, fallback)

  fun setForceAllWatches(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putBoolean(KEY_FORCE_ALL_WATCHES, enabled)
      }
  }

  fun isForceAllWatches(context: Context, fallback: Boolean = false): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_FORCE_ALL_WATCHES, fallback)
}

/**
 * Lightweight synchronous mirror of DataStore privacy choices so [com.taha.azanquran.NoorAzanApplication]
 * can enforce Firebase Analytics and Crashlytics opt-in state (both disabled by default) before
 * any Activity, Worker, or Service initializes.
 */
object TelemetryConsentPrefs {
  private const val PREFS_NAME = "taha_telemetry_consent_prefs"
  private const val KEY_ANALYTICS_ENABLED = "analytics_enabled"
  private const val KEY_CRASHLYTICS_ENABLED = "crashlytics_enabled"

  fun setAnalyticsEnabled(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putBoolean(KEY_ANALYTICS_ENABLED, enabled)
      }
  }

  fun isAnalyticsEnabled(context: Context): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_ANALYTICS_ENABLED, false)

  fun setCrashlyticsEnabled(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit {
        putBoolean(KEY_CRASHLYTICS_ENABLED, enabled)
      }
  }

  fun isCrashlyticsEnabled(context: Context): Boolean =
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getBoolean(KEY_CRASHLYTICS_ENABLED, false)
}
