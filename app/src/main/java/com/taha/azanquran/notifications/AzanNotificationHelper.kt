package com.taha.azanquran.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.taha.azanquran.MainActivity
import com.taha.azanquran.R
import com.taha.azanquran.audio.OkHttpAyahAudioFetcher
import com.taha.azanquran.audio.QuranMediaPlaybackService
import com.taha.azanquran.audio.QuranOfflineAudioManager
import com.taha.azanquran.data.local.PrayerAlarmConfigEntity
import com.taha.azanquran.domain.dhikr.PeriodicQuranAyah
import com.taha.azanquran.domain.dhikr.PeriodicReminderCatalog
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.PrayerReminderConfig
import com.taha.azanquran.domain.model.QuranReciter
import com.taha.azanquran.domain.prayer.SeasonalReminder
import com.taha.azanquran.localization.EnhancementCopy
import com.taha.azanquran.localization.stringsFor
import java.io.File
import java.io.FileInputStream

object AzanNotificationHelper {

  private const val LEGACY_CHANNEL_PREFIX_V2 = "noor_azan_v2_"
  private const val CHANNEL_PREFIX = "taha_azan_v3_"
  private const val LEGACY_CHANNEL_PRE_REMINDER_V3 = "noor_azan_v3_pre_human"
  private const val CHANNEL_PRE_REMINDER = "taha_pre_human_v4"
  private const val LEGACY_CHANNEL_PRE_FAJR_V1 = "taha_pre_fajr_v1"
  private const val LEGACY_CHANNEL_PRE_FAJR_TATHWEEB_V1 = "taha_pre_fajr_tathweeb_v1"
  private const val LEGACY_CHANNEL_PRE_DHUHR_V1 = "taha_pre_dhuhr_v1"
  private const val LEGACY_CHANNEL_PRE_ASR_V1 = "taha_pre_asr_v1"
  private const val LEGACY_CHANNEL_PRE_MAGHRIB_V1 = "taha_pre_maghrib_v1"
  private const val LEGACY_CHANNEL_PRE_ISHA_V1 = "taha_pre_isha_v1"
  private const val CHANNEL_PRE_FAJR = "taha_pre_fajr_v2"
  private const val CHANNEL_PRE_FAJR_TATHWEEB = "taha_pre_fajr_tathweeb_v2"
  private const val CHANNEL_PRE_DHUHR = "taha_pre_dhuhr_v2"
  private const val CHANNEL_PRE_ASR = "taha_pre_asr_v2"
  private const val CHANNEL_PRE_MAGHRIB = "taha_pre_maghrib_v2"
  private const val CHANNEL_PRE_ISHA = "taha_pre_isha_v2"
  private const val LEGACY_CHANNEL_IQAMAH_V3 = "noor_azan_v3_iqamah_human"
  private const val CHANNEL_IQAMAH = "taha_iqamah_v4"
  private const val LEGACY_CHANNEL_ATHKAR_V2 = "noor_azan_v2_athkar"
  const val CHANNEL_ATHKAR = "taha_athkar_v3"
  private const val LEGACY_CHANNEL_SPIRITUAL_V1 = "yaqeen_spiritual_reminders"
  const val CHANNEL_SPIRITUAL = "taha_spiritual_v2"
  const val CHANNEL_DAILY_INSPIRATION = "taha_daily_inspiration_v2"
  private const val LEGACY_CHANNEL_PERIODIC_SALAWAT_V1 = "yaqeen_periodic_salawat_human_v1"
  private const val LEGACY_CHANNEL_PERIODIC_SALAWAT_V2 = "yaqeen_periodic_salawat_alafasy_v2"
  private const val LEGACY_CHANNEL_PERIODIC_SALAWAT_V3 = "yaqeen_periodic_salawat_alafasy_v3"
  private const val LEGACY_CHANNEL_PERIODIC_SALAWAT_V4 = "yaqeen_periodic_salawat_alafasy_v4"
  const val CHANNEL_PERIODIC_SALAWAT = "taha_periodic_salawat_v5"
  const val CHANNEL_PERIODIC_QURAN_AYAH = "yaqeen_periodic_quran_ayah_v1"
  private const val CHANNEL_SILENT = "noor_azan_silent"
  internal const val CHANNEL_VIBRATE = "noor_azan_vibrate"

  const val EXTRA_NAV_DESTINATION = "extra_nav_destination"
  const val EXTRA_ATHKAR_PERIOD = "extra_athkar_period"
  const val EXTRA_HOME_SECTION = "extra_home_section"
  const val EXTRA_QURAN_SURAH = "extra_quran_surah"
  const val NAV_DESTINATION_PRAYERS = "prayers"
  const val NAV_DESTINATION_DHIKR = "dhikr"
  const val NAV_DESTINATION_PROFILE = "profile"
  const val NAV_DESTINATION_QURAN = "quran"
  const val NAV_DESTINATION_OPTIMIZATION_GUIDE = "optimization_guide"
  const val IQAMAH_PHRASE_AR = "حَيَّ عَلَى الصَّلَاةِ، حَيَّ عَلَى الْفَلَاحِ"

  private const val PREFS_NOTIFICATION_DEDUP = "taha_notification_dedup_prefs"
  private const val PREFS_NOTIFICATION_STATUS = "taha_notification_status_prefs"
  private const val KEY_LAST_BLOCKED_AT_MILLIS = "last_blocked_at_millis"
  private const val KEY_LAST_BLOCKED_PRAYER = "last_blocked_prayer"
  private const val KEY_BLOCKED_COUNT = "blocked_count"
  internal const val NOTIFICATION_DEDUP_WINDOW_MILLIS = 15L * 60_000L

  @Volatile private var previewPlayer: MediaPlayer? = null
  @Volatile private var previewFadeOutRunnable: Runnable? = null
  @Volatile private var previewBaseVolume: Float = 1f
  @Volatile private var humanVoiceAlertPlayer: MediaPlayer? = null
  @Volatile private var periodicAudioPlayer: MediaPlayer? = null
  private val previewLock = Any()
  private val wakeLockLock = Any()
  private var azanWakeLock: PowerManager.WakeLock? = null
  private val mainHandler by lazy { android.os.Handler(android.os.Looper.getMainLooper()) }

  fun buildPrayerDedupKey(
    prayerName: String,
    stage: String,
    dateMillis: Long = System.currentTimeMillis(),
    timeZone: java.util.TimeZone = java.util.TimeZone.getDefault(),
  ): String {
    val dateKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply {
      this.timeZone = timeZone
    }.format(java.util.Date(dateMillis))
    val cleanPrayer = prayerName.trim().lowercase(java.util.Locale.US).replace(Regex("\\s+"), "_")
    val cleanStage = stage.trim().uppercase(java.util.Locale.US)
    return "${cleanPrayer}_${cleanStage}_${dateKey}"
  }

  private fun recordNotificationsBlocked(
    context: Context,
    prayerName: String,
    stage: String,
  ) {
    android.util.Log.w(
      "AzanNotificationHelper",
      "Blocked notification ($stage) for $prayerName: app notifications permission or toggle disabled",
    )
    com.taha.azanquran.diagnostics.AppCrashReporter.logBreadcrumb(
      "Notification blocked ($stage) for $prayerName: canPostNotifications=false",
    )
    val prefs = context.applicationContext.getSharedPreferences(
      PREFS_NOTIFICATION_STATUS,
      Context.MODE_PRIVATE,
    )
    val count = prefs.getInt(KEY_BLOCKED_COUNT, 0) + 1
    prefs.edit {
      putLong(KEY_LAST_BLOCKED_AT_MILLIS, System.currentTimeMillis())
      putString(KEY_LAST_BLOCKED_PRAYER, "$prayerName:$stage")
      putInt(KEY_BLOCKED_COUNT, count)
    }
  }

  fun lastBlockedNotificationCount(context: Context): Int =
    context.applicationContext
      .getSharedPreferences(PREFS_NOTIFICATION_STATUS, Context.MODE_PRIVATE)
      .getInt(KEY_BLOCKED_COUNT, 0)

  /**
   * Prevents duplicate alerts when both AlarmManager and WorkManager fire for the same stage,
   * including delayed WorkManager wakeups after Android Doze.
   */
  fun shouldSuppressDuplicateAlert(
    context: Context,
    key: String,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ): Boolean {
    if (isTest) return false
    val prefs = context.applicationContext.getSharedPreferences(
      PREFS_NOTIFICATION_DEDUP,
      Context.MODE_PRIVATE,
    )
    val now = System.currentTimeMillis()
    val last = prefs.getLong(key, 0L)
    if (now - last in 0L until NOTIFICATION_DEDUP_WINDOW_MILLIS) {
      return true
    }
    if (scheduledTriggerAtMillis > 0L) {
      val occKey = "${key}_occ"
      val prevOccurrence = prefs.getLong(occKey, 0L)
      if (prevOccurrence > 0L && kotlin.math.abs(scheduledTriggerAtMillis - prevOccurrence) <= 30_000L) {
        return true
      }
      prefs.edit {
        putLong(key, now)
        putLong(occKey, scheduledTriggerAtMillis)
      }
    } else {
      prefs.edit { putLong(key, now) }
    }
    return false
  }

  internal fun clearDedupStateForTests(context: Context) {
    context.applicationContext
      .getSharedPreferences(PREFS_NOTIFICATION_DEDUP, Context.MODE_PRIVATE)
      .edit {
        clear()
      }
    context.applicationContext
      .getSharedPreferences(PREFS_NOTIFICATION_STATUS, Context.MODE_PRIVATE)
      .edit {
        clear()
      }
  }

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
      .build()

    // Remove legacy notification channels that stored numeric R.raw integer IDs,
    // which can shift across APK releases and play the wrong sound clip.
    AdhanSound.entries.forEach { sound ->
      runCatching { nm.deleteNotificationChannel("$LEGACY_CHANNEL_PREFIX_V2${sound.key.lowercase()}") }
    }
    listOf(
      LEGACY_CHANNEL_PRE_REMINDER_V3,
      LEGACY_CHANNEL_PRE_FAJR_V1,
      LEGACY_CHANNEL_PRE_FAJR_TATHWEEB_V1,
      LEGACY_CHANNEL_PRE_DHUHR_V1,
      LEGACY_CHANNEL_PRE_ASR_V1,
      LEGACY_CHANNEL_PRE_MAGHRIB_V1,
      LEGACY_CHANNEL_PRE_ISHA_V1,
      LEGACY_CHANNEL_IQAMAH_V3,
      LEGACY_CHANNEL_ATHKAR_V2,
      LEGACY_CHANNEL_SPIRITUAL_V1,
      LEGACY_CHANNEL_PERIODIC_SALAWAT_V1,
      LEGACY_CHANNEL_PERIODIC_SALAWAT_V2,
      LEGACY_CHANNEL_PERIODIC_SALAWAT_V3,
      LEGACY_CHANNEL_PERIODIC_SALAWAT_V4,
    ).forEach { legacyId ->
      runCatching { nm.deleteNotificationChannel(legacyId) }
    }

    AdhanSound.entries.forEach { sound ->
      val channelId = channelIdFor(AlertMode.FULL_ADHAN, sound)
      val rawUri = soundUri(context, sound)
      val channelName = if (sound == AdhanSound.TWO_TAKBEERS) {
        "تكبيرتان فقط / Two Takbeers Only"
      } else {
        "Taha Azan Alerts (${sound.key})"
      }
      val channelDesc = if (sound == AdhanSound.TWO_TAKBEERS) {
        "Short prayer time alert playing two Takbeers only"
      } else {
        "Taha Azan prayer time notifications with ${sound.key} tone"
      }
      val ch = NotificationChannel(
        channelId,
        channelName,
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = channelDesc
        setSound(rawUri, audioAttrs)
        enableVibration(true)
      }
      nm.createNotificationChannel(ch)
    }

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_PRE_REMINDER,
        "Pre-Prayer Reminder (Human Voice)",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Approaching prayer alert with authentic human Muezzin voice"
        setSound(prePrayerSoundUri(context), audioAttrs)
        enableVibration(true)
      }
    )

    val perPrayerPreChannels = listOf(
      Triple(CHANNEL_PRE_FAJR, "Pre-Prayer Reminder • Fajr", prePrayerSoundUri(context, PrayerName.FAJR, useFajrTathweeb = false)),
      Triple(CHANNEL_PRE_FAJR_TATHWEEB, "Pre-Prayer Reminder • Fajr Awakening", prePrayerSoundUri(context, PrayerName.FAJR, useFajrTathweeb = true)),
      Triple(CHANNEL_PRE_DHUHR, "Pre-Prayer Reminder • Dhuhr", prePrayerSoundUri(context, PrayerName.DHUHR)),
      Triple(CHANNEL_PRE_ASR, "Pre-Prayer Reminder • Asr", prePrayerSoundUri(context, PrayerName.ASR)),
      Triple(CHANNEL_PRE_MAGHRIB, "Pre-Prayer Reminder • Maghrib", prePrayerSoundUri(context, PrayerName.MAGHRIB)),
      Triple(CHANNEL_PRE_ISHA, "Pre-Prayer Reminder • Isha", prePrayerSoundUri(context, PrayerName.ISHA)),
    )
    perPrayerPreChannels.forEach { (id, title, uri) ->
      nm.createNotificationChannel(
        NotificationChannel(id, title, NotificationManager.IMPORTANCE_HIGH).apply {
          description = "Spoken approaching prayer alert ($title)"
          setSound(uri, audioAttrs)
          enableVibration(true)
        }
      )
    }

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_IQAMAH,
        "Iqamah Reminder (Hayya 'ala as-Salah • Human Voice)",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Post-prayer Iqamah call (Hayya 'ala as-Salah, Hayya 'ala al-Falah) in authentic human Muezzin voice"
        setSound(iqamahSoundUri(context), audioAttrs)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_ATHKAR,
        "Morning & Evening Athkar",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Daily scheduled reminders for Morning and Evening Athkar"
        setSound(soundUri(context, AdhanSound.SOFT_TAKBIR), audioAttrs)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_SPIRITUAL,
        "Tahajjud & Jumu'ah Reminders",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Last Third of the Night (Tahajjud) and Friday Surah Al-Kahf alerts"
        setSound(soundUri(context, AdhanSound.SOFT_TAKBIR), audioAttrs)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_DAILY_INSPIRATION,
        "Daily Ayah & Hadith",
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = "Gentle daily Ayah and Hadith inspiration notification"
        setSound(
          RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_PERIODIC_SALAWAT,
        "Periodic Salawat Reminder (Mishary Alafasy)",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Optional periodic reminder to send blessings upon Prophet Muhammad ﷺ recited by Sheikh Mishary Rashid Alafasy"
        setSound(salawatSoundUri(context), audioAttrs)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_PERIODIC_QURAN_AYAH,
        "Periodic Quran Ayah Recitation",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        description = "Optional periodic Quran Ayah notification recited by a real Qari"
        setSound(null, null)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_VIBRATE,
        "Taha Azan Vibrate Alerts",
        NotificationManager.IMPORTANCE_HIGH,
      ).apply {
        setSound(null, null)
        enableVibration(true)
      }
    )

    nm.createNotificationChannel(
      NotificationChannel(
        CHANNEL_SILENT,
        "Taha Azan Silent Reminders",
        NotificationManager.IMPORTANCE_LOW,
      ).apply {
        setSound(null, null)
        enableVibration(false)
      }
    )

    com.taha.azanquran.wear.SmartwatchBridgeManager.ensureChannels(context)
  }

  /**
   * Builds a stable, name-based `android.resource://<package>/raw/<name>` URI.
   * Never embed numeric `R.raw.*` IDs in NotificationChannel sound URIs because
   * AAPT2 resource IDs can shift across APK builds while Android caches the URI.
   */
  fun rawResourceUri(context: Context, rawResName: String): Uri =
    "android.resource://${context.packageName}/raw/$rawResName".toUri()

  fun soundUri(context: Context, sound: AdhanSound): Uri =
    rawResourceUri(context, sound.rawResName)

  fun getStandardAzanUri(context: Context, adhanSoundKey: String): Uri =
    soundUri(context, AdhanSound.fromKey(adhanSoundKey))

  fun getSoundUri(context: Context, config: PrayerAlarmConfigEntity): Uri {
    return config.customSoundUri
      ?.takeIf { it.isNotBlank() }
      ?.let { raw -> runCatching { raw.toUri() }.getOrNull() }
      ?: getStandardAzanUri(context, config.adhanSoundKey)
  }

  fun prePrayerRawResId(): Int = R.raw.pre_prayer_human_alert

  fun prePrayerRawResName(
    prayer: PrayerName?,
    useFajrTathweeb: Boolean = false,
  ): String = when (prayer) {
    PrayerName.FAJR -> if (useFajrTathweeb) "pre_prayer_fajr_tathweeb" else "pre_prayer_fajr"
    PrayerName.SUNRISE -> "pre_prayer_fajr_tathweeb"
    PrayerName.DHUHR -> "pre_prayer_dhuhr"
    PrayerName.ASR -> "pre_prayer_asr"
    PrayerName.MAGHRIB -> "pre_prayer_maghrib"
    PrayerName.ISHA -> "pre_prayer_isha"
    null -> "pre_prayer_human_alert"
  }

  fun prePrayerRawResId(
    prayer: PrayerName?,
    useFajrTathweeb: Boolean = false,
  ): Int = when (prayer) {
    PrayerName.FAJR -> if (useFajrTathweeb) R.raw.pre_prayer_fajr_tathweeb else R.raw.pre_prayer_fajr
    PrayerName.SUNRISE -> R.raw.pre_prayer_fajr_tathweeb
    PrayerName.DHUHR -> R.raw.pre_prayer_dhuhr
    PrayerName.ASR -> R.raw.pre_prayer_asr
    PrayerName.MAGHRIB -> R.raw.pre_prayer_maghrib
    PrayerName.ISHA -> R.raw.pre_prayer_isha
    null -> R.raw.pre_prayer_human_alert
  }

  fun iqamahRawResId(): Int = R.raw.iqamah_hayya_ala_salah

  fun salawatRawResId(): Int = R.raw.salawat_human_voice

  fun ayahFallbackRawResId(): Int = R.raw.ayah_reminder_alafasy

  fun prePrayerSoundUri(context: Context): Uri =
    rawResourceUri(context, "pre_prayer_human_alert")

  fun prePrayerSoundUri(
    context: Context,
    prayer: PrayerName?,
    useFajrTathweeb: Boolean = false,
  ): Uri =
    rawResourceUri(context, prePrayerRawResName(prayer, useFajrTathweeb))

  fun iqamahSoundUri(context: Context): Uri =
    rawResourceUri(context, "iqamah_hayya_ala_salah")

  fun salawatSoundUri(context: Context): Uri =
    rawResourceUri(context, "salawat_human_voice")

  fun periodicSalawatChannelId(): String = CHANNEL_PERIODIC_SALAWAT

  fun periodicAyahChannelId(): String = CHANNEL_PERIODIC_QURAN_AYAH

  internal fun rawResIdFor(sound: AdhanSound): Int = when (sound) {
    AdhanSound.MAKKAH -> R.raw.azan_makkah
    AdhanSound.MADINAH -> R.raw.azan_madinah
    AdhanSound.AL_AQSA -> R.raw.azan_al_aqsa
    AdhanSound.ALAFASY -> R.raw.azan_alafasy
    AdhanSound.ABDUL_BASIT -> R.raw.azan_abdul_basit
    AdhanSound.MINSHAWI -> R.raw.azan_minshawi
    AdhanSound.HUSARY -> R.raw.azan_husary
    AdhanSound.YASSER_DOSARI -> R.raw.azan_yasser_dosari
    AdhanSound.NASSER_QATAMI -> R.raw.azan_nasser_qatami
    AdhanSound.MUSTAFA_ISMAIL -> R.raw.azan_mustafa_ismail
    AdhanSound.MAHMUD_BANNA -> R.raw.azan_mahmud_banna
    AdhanSound.NAQSHABANDI -> R.raw.azan_naqshabandi
    AdhanSound.CAIRO -> R.raw.azan_cairo
    AdhanSound.ABDULLAH_DHAHABI -> R.raw.azan_abdullah_dhahabi
    AdhanSound.ABU_AINAIN_SHUAISHA -> R.raw.azan_abu_ainain_shuaisha
    AdhanSound.ADEL_MALEK -> R.raw.azan_adel_malek
    AdhanSound.AHMAD_ALI -> R.raw.azan_ahmad_ali
    AdhanSound.AHMED_NAINAA -> R.raw.azan_ahmed_nainaa
    AdhanSound.MAHMOUD_HIJAZI -> R.raw.azan_mahmoud_hijazi
    AdhanSound.MAHMOUD_TAWWAKH -> R.raw.azan_mahmoud_tawwakh
    AdhanSound.OMRAN_MANSOUR -> R.raw.azan_omran_mansour
    AdhanSound.TUBAR -> R.raw.azan_tubar
    AdhanSound.FAJR_SPECIAL -> R.raw.azan_fajr
    AdhanSound.SOFT_TAKBIR -> R.raw.soft_takbir
    AdhanSound.TWO_TAKBEERS -> R.raw.azan_two_takbeers
  }

  fun channelIdFor(mode: AlertMode, sound: AdhanSound): String = when (mode) {
    AlertMode.FULL_ADHAN -> "$CHANNEL_PREFIX${sound.key.lowercase()}"
    AlertMode.SOFT_CHIME -> "${CHANNEL_PREFIX}two_takbeers"
    AlertMode.VIBRATE_ONLY -> CHANNEL_VIBRATE
    AlertMode.SILENT -> CHANNEL_SILENT
  }

  fun preReminderChannelId(): String = CHANNEL_PRE_REMINDER

  fun preReminderChannelId(
    prayer: PrayerName?,
    useFajrTathweeb: Boolean = false,
  ): String = when (prayer) {
    PrayerName.FAJR -> if (useFajrTathweeb) CHANNEL_PRE_FAJR_TATHWEEB else CHANNEL_PRE_FAJR
    PrayerName.SUNRISE -> CHANNEL_PRE_FAJR_TATHWEEB
    PrayerName.DHUHR -> CHANNEL_PRE_DHUHR
    PrayerName.ASR -> CHANNEL_PRE_ASR
    PrayerName.MAGHRIB -> CHANNEL_PRE_MAGHRIB
    PrayerName.ISHA -> CHANNEL_PRE_ISHA
    null -> CHANNEL_PRE_REMINDER
  }

  fun iqamahChannelId(): String = CHANNEL_IQAMAH

  fun scheduleDailyPrayerAlarms(
    context: Context,
    schedule: DailyPrayerSchedule,
    configs: Map<PrayerName, PrayerReminderConfig>,
  ) {
    PrayerNotificationService.scheduleAllPrayers(
      context = context,
      schedule = schedule,
      configs = configs,
    )
  }

  internal fun cancelLegacyPrayerAlarms(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    PrayerName.entries.forEach { prayer ->
      val intent = Intent(context, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_PRAYER_ALERT
      }
      val pending = PendingIntent.getBroadcast(
        context,
        1000 + prayer.ordinal,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
      )
      if (pending != null) {
        alarmManager.cancel(pending)
        pending.cancel()
      }
    }
  }

  fun showPrayerNotification(
    context: Context,
    prayerName: String,
    formattedTime: String,
    cityName: String,
    mode: AlertMode,
    sound: AdhanSound,
    offsetMinutes: Int,
    soundDisplayLabel: String? = null,
    notificationId: Int = prayerName.hashCode(),
    language: AppLanguage = AppLanguage.EN,
    fullScreenAzanEnabled: Boolean = false,
    volumePercent: Int = 100,
    customAzanUri: String? = null,
    fadeInAzanEnabled: Boolean = true,
    flipToSilenceEnabled: Boolean = true,
    prayerEnum: PrayerName? = null,
    isTest: Boolean = false,
    smartFajrChallengeEnabled: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
    isSnooze: Boolean = false,
  ) {
    val resolvedPrayer = prayerEnum ?: PrayerName.entries.firstOrNull {
      it.name.equals(prayerName, ignoreCase = true) || it.key.equals(prayerName, ignoreCase = true)
    }
    val stageLabel = if (isSnooze) "SNOOZE" else "AT_PRAYER"
    if (!canPostNotifications(context)) {
      recordNotificationsBlocked(context, resolvedPrayer?.name ?: prayerName, stageLabel)
      return
    }
    val dedupKey = buildPrayerDedupKey(
      prayerName = resolvedPrayer?.name ?: prayerName,
      stage = stageLabel,
      dateMillis = scheduledTriggerAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
    if (shouldSuppressDuplicateAlert(context, dedupKey, isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val openAppIntent = createOpenAppPendingIntent(context, requestCode = 0)
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val clampedVol = volumePercent.coerceIn(0, 100)
    val effectiveSound = if (mode == AlertMode.SOFT_CHIME) AdhanSound.TWO_TAKBEERS else sound
    val usesAudioMode = mode == AlertMode.FULL_ADHAN || mode == AlertMode.SOFT_CHIME
    val hasCustomAzan = mode == AlertMode.FULL_ADHAN && !customAzanUri.isNullOrBlank()
    val requireSmartFajrChallenge = SmartFajrChallengeHelper.isChallengeRequired(
      prayer = resolvedPrayer,
      smartFajrChallengeEnabled = smartFajrChallengeEnabled,
    ) && mode == AlertMode.FULL_ADHAN && clampedVol > 0
    val canLaunchFullScreen = (fullScreenAzanEnabled || requireSmartFajrChallenge) &&
      mode == AlertMode.FULL_ADHAN &&
      DeviceCompatibilityHelper.canUseFullScreenIntent(context)
    // On Android 10–15, setFullScreenIntent ONLY auto-launches the Activity when the screen
    // is OFF or device is LOCKED. When the screen is ON & unlocked, Android shows a heads-up
    // notification instead — so routing audio exclusively to FullScreenAzanActivity would
    // result in a silent notification! Always start AzanPlaybackForegroundService for FULL_ADHAN
    // (including locked screen and unlocked test alerts) so audio plays reliably even if the OS
    // or OEM demotes or suppresses FullScreenAzanActivity.
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
    val isDeviceLockedOrScreenOff = (pm?.isInteractive == false) || (km?.isKeyguardLocked == true)
    val shouldAutoLaunchFullScreen = canLaunchFullScreen && isDeviceLockedOrScreenOff

    val effectiveVoiceLabel = if (hasCustomAzan) {
      if (isArabic) "أذان مخصص" else "Custom Azan"
    } else {
      soundDisplayLabel
    }

    // Route real Full-Adhan playback through dedicated ForegroundService (mediaPlayback) so Android
    // 13–15 Doze / OEM battery managers never cut off the Azan mid-call and audio always plays
    // even if FullScreenAzanActivity is suppressed or demoted, including when a prayer offset is set.
    // Keep isTest on the direct notification channel path so test assertions remain intact.
    var startedForeground = false
    if (mode == AlertMode.FULL_ADHAN && clampedVol > 0 && !isTest) {
      startedForeground = AzanPlaybackForegroundService.start(
        context = context,
        prayerDisplay = prayerName,
        prayerEnumName = resolvedPrayer?.name,
        formattedTime = formattedTime,
        cityName = cityName,
        sound = sound,
        soundLabel = effectiveVoiceLabel.orEmpty(),
        language = language,
        volumePercent = clampedVol,
        customAzanUri = customAzanUri,
        fadeInEnabled = fadeInAzanEnabled,
        flipToSilenceEnabled = flipToSilenceEnabled && !requireSmartFajrChallenge,
        openFullScreenOnTap = fullScreenAzanEnabled || requireSmartFajrChallenge,
        smartFajrChallengeEnabled = requireSmartFajrChallenge,
        offsetMinutes = offsetMinutes,
      )
      if (startedForeground && !shouldAutoLaunchFullScreen) return
    }

    val playViaMediaPlayer = !startedForeground && !shouldAutoLaunchFullScreen && usesAudioMode && clampedVol > 0 &&
      (clampedVol in 1..99 || hasCustomAzan)
    val effectiveChannelId = when {
      usesAudioMode && clampedVol == 0 -> CHANNEL_VIBRATE
      startedForeground -> CHANNEL_VIBRATE
      shouldAutoLaunchFullScreen -> CHANNEL_VIBRATE
      playViaMediaPlayer -> CHANNEL_VIBRATE
      else -> channelIdFor(mode, effectiveSound)
    }

    val voiceSuffix = if (mode == AlertMode.FULL_ADHAN && !effectiveVoiceLabel.isNullOrBlank()) {
      " • $effectiveVoiceLabel"
    } else {
      ""
    }
    val subtitle = when {
      offsetMinutes > 0 && isArabic ->
        "متبقي $offsetMinutes د على صلاة $prayerName ($formattedTime) • $cityName$voiceSuffix"
      offsetMinutes > 0 ->
        "$prayerName in $offsetMinutes min ($formattedTime) • $cityName$voiceSuffix"
      isArabic ->
        "حان الآن وقت صلاة $prayerName ($formattedTime) • $cityName$voiceSuffix"
      else ->
        "It is time for $prayerName ($formattedTime) • $cityName$voiceSuffix"
    }

    val builder = NotificationCompat.Builder(context, effectiveChannelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $prayerName")
      .setContentText(subtitle)
      .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setAutoCancel(true)
      .setContentIntent(openAppIntent)

    if (startedForeground) {
      builder.setLocalOnly(true)
    }

    if (resolvedPrayer != null && resolvedPrayer.isFard) {
      val prayedIntent = Intent(context, AzanAlarmReceiver::class.java).apply {
        action = AzanAlarmReceiver.ACTION_MARK_PRAYER_DONE
        putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, resolvedPrayer.name)
        putExtra(AzanAlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        putExtra(AzanAlarmReceiver.EXTRA_LANGUAGE_CODE, language.code)
      }
      val prayedPending = PendingIntent.getBroadcast(
        context,
        6100 + resolvedPrayer.ordinal,
        prayedIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder.addAction(
        android.R.drawable.checkbox_on_background,
        if (isArabic) "صليت ✓" else "Prayed ✓",
        prayedPending,
      )
    }

    val silenceFromWearIntent = Intent(context, AzanAlarmReceiver::class.java).apply {
      action = AzanAlarmReceiver.ACTION_SILENCE_AZAN_FROM_WEAR
      putExtra(AzanAlarmReceiver.EXTRA_PRAYER_NAME, prayerName)
      putExtra(AzanAlarmReceiver.EXTRA_FORMATTED_TIME, formattedTime)
      putExtra(AzanAlarmReceiver.EXTRA_NOTIFICATION_ID, notificationId)
    }
    val silenceFromWearPending = PendingIntent.getBroadcast(
      context,
      6200 + (notificationId and 0xFF),
      silenceFromWearIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val wearSilenceAction = NotificationCompat.Action.Builder(
      android.R.drawable.ic_lock_silent_mode,
      if (isArabic) "كتم الأذان" else "Silence Azan",
      silenceFromWearPending,
    ).build()

    val wearableExtender = NotificationCompat.WearableExtender()
      .setBridgeTag("taha_azan_alert")
      .apply {
        if (!requireSmartFajrChallenge) addAction(wearSilenceAction)
      }

    if (!requireSmartFajrChallenge) {
      builder.addAction(wearSilenceAction)
    }
    builder.extend(wearableExtender)

    if (shouldAutoLaunchFullScreen) {
      val fsIntent = FullScreenAzanActivity.createIntent(
        context = context,
        prayerName = resolvedPrayer?.name ?: prayerName,
        formattedTime = formattedTime,
        cityName = cityName,
        soundKey = sound.key,
        languageCode = language.code,
        playAudio = !startedForeground && clampedVol > 0,
        volumePercent = clampedVol,
        notificationId = notificationId,
        customAzanUri = customAzanUri,
        fadeInAzanEnabled = fadeInAzanEnabled,
        flipToSilenceEnabled = flipToSilenceEnabled && !requireSmartFajrChallenge,
        smartFajrChallengeEnabled = requireSmartFajrChallenge,
      )
      val fsPending = PendingIntent.getActivity(
        context,
        500 + (notificationId and 0xFF),
        fsIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
      builder
        .setTimeoutAfter(FullScreenAzanActivity.AUTO_DISMISS_TIMEOUT_MILLIS)
        .setFullScreenIntent(fsPending, true)
    } else if (playViaMediaPlayer) {
      if (hasCustomAzan && !customAzanUri.isNullOrBlank()) {
        previewCustomUri(context = context, uriString = customAzanUri, volumePercent = clampedVol) {}
      } else {
        previewSound(context = context, sound = effectiveSound, volumePercent = clampedVol) {}
      }
    }

    if (!startedForeground && mode == AlertMode.FULL_ADHAN && clampedVol > 0) {
      com.taha.azanquran.wear.WearOsSyncManager.syncAzanPlaybackStateAsync(
        context = context,
        prayerName = prayerName,
        formattedTime = formattedTime,
        isActive = true,
      )
    }

    runCatching { nm.notify(notificationId, builder.build()) }
  }

  fun silenceAllAzanAlerts(
    context: Context,
    prayerName: String = "",
    formattedTime: String = "",
    cancelNotificationId: Int = -1,
  ) {
    val appCtx = context.applicationContext
    FullScreenAzanActivity.silenceActiveIfRunning()
    AzanPlaybackForegroundService.stop(appCtx)
    stopPreview()
    com.taha.azanquran.wear.SmartwatchBridgeManager.cancelAzanWatchMirrorAlert(appCtx)
    runCatching {
      val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        ?: return@runCatching
      nm.cancel(AzanPlaybackForegroundService.NOTIFICATION_ID)
      for (id in 2100..2105) {
        nm.cancel(id)
      }
      nm.cancel(2199)
      if (cancelNotificationId > 0) {
        nm.cancel(cancelNotificationId)
      }
    }
    com.taha.azanquran.wear.WearOsSyncManager.syncAzanPlaybackStateAsync(
      context = appCtx,
      prayerName = prayerName,
      formattedTime = formattedTime,
      isActive = false,
    )
  }

  fun showPrePrayerReminderNotification(
    context: Context,
    title: String,
    subtitle: String,
    notificationId: Int,
    language: AppLanguage = AppLanguage.EN,
    isTest: Boolean = false,
    prayer: PrayerName? = null,
    volumePercent: Int = 100,
    useFajrTathweeb: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    val clampedVol = volumePercent.coerceIn(0, 100)
    val soundResId = prePrayerRawResId(prayer, useFajrTathweeb)
    if (!canPostNotifications(context)) {
      recordNotificationsBlocked(context, prayer?.name ?: title, "PRE")
      if (isTest && clampedVol > 0) {
        playHumanVoiceRaw(
          context = context,
          rawResId = soundResId,
          volumePercent = clampedVol,
          isUserPreview = true,
        )
      }
      return
    }
    val preDedupKey = buildPrayerDedupKey(
      prayerName = prayer?.name ?: "prayer_$notificationId",
      stage = "PRE",
      dateMillis = scheduledTriggerAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
    if (shouldSuppressDuplicateAlert(context, preDedupKey, isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val openAppIntent = createOpenAppPendingIntent(context, requestCode = 2)
    val appBrand = stringsFor(language).appName
    val playViaMediaPlayer = clampedVol in 1..99 || Build.VERSION.SDK_INT < Build.VERSION_CODES.O
    val targetChannelId = if (playViaMediaPlayer) {
      CHANNEL_VIBRATE
    } else {
      preReminderChannelId(prayer, useFajrTathweeb)
    }
    val soundUri = prePrayerSoundUri(context, prayer, useFajrTathweeb)

    val builder = NotificationCompat.Builder(context, targetChannelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(subtitle)
      .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(openAppIntent)

    if (clampedVol == 0) {
      // 0% produces a silent visual reminder.
      builder.setSilent(true)
    } else if (!playViaMediaPlayer) {
      builder.setSound(soundUri)
    }

    runCatching { nm.notify(notificationId, builder.build()) }
    if (clampedVol > 0 && playViaMediaPlayer) {
      playHumanVoiceRaw(
        context = context,
        rawResId = soundResId,
        volumePercent = clampedVol,
        isUserPreview = isTest,
      )
    }
  }

  fun showDailyInspirationNotification(
    context: Context,
    item: com.taha.azanquran.domain.dhikr.DailyInspirationItem,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2452,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    if (!canPostNotifications(context)) return
    if (shouldSuppressDuplicateAlert(context, "inspiration_$notificationId", isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val isAyah = item.type == com.taha.azanquran.domain.dhikr.InspirationType.AYAH
    val title = when {
      isAyah && isArabic -> "آية اليوم"
      isAyah -> "Daily Ayah"
      isArabic -> "حديث اليوم"
      else -> "Daily Hadith"
    }
    val body = if (isArabic) {
      "${item.arabicText} — ${item.sourceAr}"
    } else {
      "\"${item.englishText}\" — ${item.sourceEn}"
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_DAILY_INSPIRATION)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(
        createNavPendingIntent(
          context = context,
          requestCode = 405,
          destination = NAV_DESTINATION_PRAYERS,
          homeSection = "inspiration",
        ),
      )
      .build()
    runCatching { nm.notify(notificationId, notification) }
  }

  fun showIqamahNotification(
    context: Context,
    title: String,
    subtitle: String,
    notificationId: Int,
    speakPhrase: Boolean = true,
    language: AppLanguage = AppLanguage.EN,
    isTest: Boolean = false,
    volumePercent: Int = 100,
    scheduledTriggerAtMillis: Long = 0L,
    prayer: PrayerName? = null,
  ) {
    val tooLate = !isTest && PrayerNotificationService.isIqamahAlertTooLate(scheduledTriggerAtMillis)
    val clampedVol = volumePercent.coerceIn(0, 100)
    if (tooLate || !canPostNotifications(context)) {
      if (!tooLate) {
        recordNotificationsBlocked(context, prayer?.name ?: title, "IQAMAH")
        if (isTest && speakPhrase && clampedVol > 0) {
          speakHayyaAlaSalah(context, volumePercent = clampedVol, isUserPreview = true)
        }
      }
      return
    }
    val iqamahDedupKey = buildPrayerDedupKey(
      prayerName = prayer?.name ?: "prayer_$notificationId",
      stage = "IQAMAH",
      dateMillis = scheduledTriggerAtMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
    )
    if (shouldSuppressDuplicateAlert(context, iqamahDedupKey, isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val openAppIntent = createOpenAppPendingIntent(context, requestCode = 3)
    val appBrand = stringsFor(language).appName
    val playViaMediaPlayer = speakPhrase && (clampedVol in 1..99 || Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
    val targetChannelId = if (playViaMediaPlayer) CHANNEL_VIBRATE else CHANNEL_IQAMAH

    val builder = NotificationCompat.Builder(context, targetChannelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(subtitle)
      .setStyle(NotificationCompat.BigTextStyle().bigText(subtitle))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setAutoCancel(true)
      .setContentIntent(openAppIntent)

    if (clampedVol == 0 || !speakPhrase) {
      builder.setSilent(true)
    } else if (!playViaMediaPlayer) {
      builder.setSound(iqamahSoundUri(context))
    }

    runCatching { nm.notify(notificationId, builder.build()) }
    // Play via MediaPlayer for scaled volumes (<100%), user test previews, or pre-Oreo devices
    // while keeping the notification channel muted on those paths to prevent overlapping echo.
    if (clampedVol > 0 && playViaMediaPlayer) {
      speakHayyaAlaSalah(
        context = context,
        volumePercent = clampedVol,
        isUserPreview = isTest,
      )
    }
  }

  fun showAthkarNotification(
    context: Context,
    isMorning: Boolean,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = if (isMorning) 2401 else 2402,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    if (!canPostNotifications(context)) return
    if (shouldSuppressDuplicateAlert(context, "athkar_$notificationId", isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val copy = EnhancementCopy.forLanguage(language)
    val appBrand = stringsFor(language).appName
    val title = if (isMorning) copy.morningNotificationTitle else copy.eveningNotificationTitle
    val body = if (isMorning) copy.morningNotificationBody else copy.eveningNotificationBody
    val period = if (isMorning) "MORNING" else "EVENING"

    val openAthkarIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_NAV_DESTINATION, NAV_DESTINATION_DHIKR)
      putExtra(EXTRA_ATHKAR_PERIOD, period)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      if (isMorning) 401 else 402,
      openAthkarIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val notification = NotificationCompat.Builder(context, CHANNEL_ATHKAR)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    runCatching { nm.notify(notificationId, notification) }
  }

  fun showTravelCityUpdatedNotification(
    context: Context,
    cityName: String,
    country: String,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2490,
  ) {
    if (!canPostNotifications(context)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val locationLabel = if (country.isNotBlank()) "$cityName، $country" else cityName
    val locationLabelEn = if (country.isNotBlank()) "$cityName, $country" else cityName
    val title = if (isArabic) "تم تحديث مواقيت الصلاة تلقائياً" else "Prayer Times Updated for New City"
    val body = if (isArabic) {
      "أهلاً بك في $locationLabel — تم ضبط مواقيت الصلاة والتنبيهات تلقائياً لموقعك الجديد."
    } else {
      "Welcome to $locationLabelEn — prayer times and alerts have been refreshed automatically."
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_SILENT)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setAutoCancel(true)
      .setContentIntent(createOpenAppPendingIntent(context, requestCode = 412))
      .build()
    runCatching { nm.notify(notificationId, notification) }
  }

  fun showTahajjudNotification(
    context: Context,
    formattedTime: String,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2450,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    if (!canPostNotifications(context)) return
    if (shouldSuppressDuplicateAlert(context, "tahajjud_$notificationId", isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isArabic) "الثلث الأخير من الليل • قيام الليل" else "Last Third of the Night • Tahajjud"
    val body = if (isArabic) {
      "بدأ وقت قيام الليل ($formattedTime). ينزل ربنا إلى السماء الدنيا، فاغتنم الدعاء والاستغفار."
    } else {
      "Last third of the night begins at $formattedTime. Rise for Tahajjud and heartfelt Dua."
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(createOpenAppPendingIntent(context, requestCode = 403))
      .build()
    runCatching { nm.notify(notificationId, notification) }
  }

  fun showFridayKahfNotification(
    context: Context,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2451,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    if (!canPostNotifications(context)) return
    if (shouldSuppressDuplicateAlert(context, "kahf_$notificationId", isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isArabic) "سنن يوم الجمعة • سورة الكهف" else "Jumu'ah Reminder • Surah Al-Kahf"
    val body = if (isArabic) {
      "جمعة مباركة! لا تنسَ قراءة سورة الكهف والإكثار من الصلاة على النبي ﷺ."
    } else {
      "Jumu'ah Mubarak! Illuminate your Friday by reading Surah Al-Kahf and sending Salawat."
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(
        createNavPendingIntent(
          context = context,
          requestCode = 404,
          destination = NAV_DESTINATION_QURAN,
          surahNumber = 18,
        ),
      )
      .build()
    runCatching { nm.notify(notificationId, notification) }
  }

  fun showDuhaNotification(
    context: Context,
    formattedTime: String,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2453,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    if (!canPostNotifications(context)) return
    if (shouldSuppressDuplicateAlert(context, "duha_$notificationId", isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isArabic) "صلاة الضحى • صلاة الأوابين" else "Duha Prayer Reminder"
    val body = if (isArabic) {
      "دخل وقت صلاة الضحى ($formattedTime). ركعتا الضحى تجزئان عن صدقة كل مفصل من جسمك."
    } else {
      "Duha prayer time has begun ($formattedTime). Praying two rak'ahs fulfills charity for every joint."
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(createOpenAppPendingIntent(context, requestCode = 409))
      .build()
    runCatching { nm.notify(notificationId, notification) }
  }

  fun showSunnahFastingNotification(
    context: Context,
    occasionAr: String,
    occasionEn: String,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2454,
    isTest: Boolean = false,
    scheduledTriggerAtMillis: Long = 0L,
  ) {
    if (!canPostNotifications(context)) return
    if (shouldSuppressDuplicateAlert(context, "fasting_$notificationId", isTest, scheduledTriggerAtMillis)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isArabic) "تذكير بصيام السنة غداً" else "Sunnah Fasting Tomorrow"
    val body = if (isArabic) {
      "غداً $occasionAr — انوِ الصيام واغتنم الأجر العظيم."
    } else {
      "Tomorrow is $occasionEn — set your intention tonight for a blessed Sunnah fast."
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(
        createNavPendingIntent(
          context = context,
          requestCode = 410,
          destination = NAV_DESTINATION_PRAYERS,
          homeSection = "fasting",
        ),
      )
      .build()
    runCatching { nm.notify(notificationId, notification) }
  }

  /**
   * Posts an Islamic seasonal reminder (Friday Al-Kahf, Ayyam al-Beed, Dhul-Hijjah, Arafah,
   * Ashura, Monday/Thursday Sunnah fasting) on [CHANNEL_SPIRITUAL] with daily SharedPreferences
   * deduplication (max 1 seasonal reminder per day key unless [isTest] is true).
   */
  fun showSeasonalReminderNotification(
    context: Context,
    reminder: SeasonalReminder,
    language: AppLanguage = AppLanguage.EN,
    notificationId: Int = 2460,
    isTest: Boolean = false,
    dateKey: String? = null,
  ): Boolean {
    if (!canPostNotifications(context)) return false
    val effectiveDateKey = dateKey ?: java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
      .format(java.util.Date())
    val prefs = context.applicationContext.getSharedPreferences(
      PREFS_NOTIFICATION_DEDUP,
      Context.MODE_PRIVATE,
    )
    val dailyKey = "seasonal_reminder_day_$effectiveDateKey"
    if (!isTest && prefs.getBoolean(dailyKey, false)) {
      return false
    }
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isArabic = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isArabic) reminder.titleAr else reminder.titleEn
    val body = if (isArabic) reminder.bodyAr else reminder.bodyEn
    val notification = NotificationCompat.Builder(context, CHANNEL_SPIRITUAL)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(
        createNavPendingIntent(
          context = context,
          requestCode = 415,
          destination = NAV_DESTINATION_PRAYERS,
          homeSection = "events",
        ),
      )
      .build()
    val posted = runCatching { nm.notify(notificationId, notification) }.isSuccess
    if (posted && !isTest) {
      prefs.edit { putBoolean(dailyKey, true) }
    }
    return posted
  }

  /**
   * Shows an optional periodic "Send blessings upon Prophet Muhammad ﷺ" notification
   * with authentic human voice audio (`R.raw.salawat_human_voice`, zero AI/TTS).
   */
  fun showPeriodicSalawatNotification(
    context: Context,
    language: AppLanguage = AppLanguage.AR,
    cursor: Int = 0,
    notificationId: Int = 2480,
    forcePlayAudio: Boolean = false,
    volumePercent: Int = 100,
  ) {
    val clampedVol = volumePercent.coerceIn(0, 100)
    if (!canPostNotifications(context)) {
      if (forcePlayAudio && clampedVol > 0) {
        playSalawatHumanVoice(context, isUserPreview = true, volumePercent = clampedVol)
      }
      return
    }
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isAr) "صلِّ على محمد ﷺ" else "Send Blessings on Prophet Muhammad ﷺ"
    val body = PeriodicReminderCatalog.salawatMessageFor(cursor, language)

    val playViaMediaPlayer = clampedVol > 0 &&
      (clampedVol in 1..99 || forcePlayAudio || Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
    val targetChannelId = if (playViaMediaPlayer) CHANNEL_VIBRATE else CHANNEL_PERIODIC_SALAWAT

    val builder = NotificationCompat.Builder(context, targetChannelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(createOpenAppPendingIntent(context, requestCode = 406))

    if (clampedVol == 0) {
      builder.setSilent(true)
    } else if (playViaMediaPlayer) {
      // Scaled volumes (1..99%) and test alerts play directly via MediaPlayer on CHANNEL_VIBRATE
      // without echoing against the 100% notification channel sound.
      builder.setSilent(true)
    } else {
      builder.setSound(salawatSoundUri(context))
    }

    runCatching { nm.cancel(notificationId) }
    runCatching { nm.notify(notificationId, builder.build()) }
    if (playViaMediaPlayer) {
      playSalawatHumanVoice(
        context = context,
        isUserPreview = forcePlayAudio,
        volumePercent = clampedVol,
      )
    }
  }

  /**
   * Resolves (or downloads & caches) a real Qari MP3 for a periodic Quran Ayah reminder.
   * Must be invoked on a background/IO thread. Returns null if offline or unreachable.
   */
  fun resolveOrCachePeriodicAyahAudio(
    context: Context,
    ayah: PeriodicQuranAyah,
    reciter: QuranReciter,
  ): File? {
    val offlineManager = QuranOfflineAudioManager(context)
    offlineManager.localAyahFile(reciter, ayah.globalAyahNumber)?.let { return it }

    val cacheDir = File(context.applicationContext.cacheDir, "periodic_ayah_audio/${reciter.editionId}")
    val cachedFile = File(cacheDir, "${ayah.globalAyahNumber}.mp3")
    if (cachedFile.exists() && cachedFile.isFile && cachedFile.length() > 1_024L) {
      return cachedFile
    }
    return runCatching {
      if (!cacheDir.exists()) cacheDir.mkdirs()
      val bytes = OkHttpAyahAudioFetcher().fetchAudioBytes(ayah.audioUrl(reciter))
      if (bytes.size <= 1_024) return null
      val tmp = File(cacheDir, "${ayah.globalAyahNumber}.mp3.tmp")
      tmp.writeBytes(bytes)
      if (cachedFile.exists()) cachedFile.delete()
      if (!tmp.renameTo(cachedFile)) {
        cachedFile.writeBytes(bytes)
        tmp.delete()
      }
      cachedFile
    }.getOrNull()
  }

  /**
   * Shows an optional periodic Quran Ayah notification and plays the real Qari recitation.
   * If no cached/downloaded audio file is available (offline), gracefully matches & plays
   * the bundled Alafasy recitation of Surah Ar-Ra'd 13:28 so text and recitation always match.
   */
  fun showPeriodicQuranAyahNotification(
    context: Context,
    ayah: PeriodicQuranAyah,
    reciter: QuranReciter,
    language: AppLanguage = AppLanguage.AR,
    localAudioFile: File? = null,
    playAudio: Boolean = true,
    notificationId: Int = 2481,
    volumePercent: Int = 100,
  ) {
    val clampedVol = volumePercent.coerceIn(0, 100)
    if (!canPostNotifications(context)) return
    ensureChannels(context)
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    val appBrand = stringsFor(language).appName
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val hasReciterFile = localAudioFile != null && localAudioFile.exists() && localAudioFile.length() > 1_024L
    val effectiveAyah = if (hasReciterFile) ayah else PeriodicReminderCatalog.offlineFallbackAyah
    val effectiveReciter = if (hasReciterFile) reciter else QuranReciter.ALAFASY
    val reciterLabel = PeriodicReminderCatalog.reciterDisplayLabel(effectiveReciter, language)
    val title = if (isAr) {
      "آية قرآنية • ${effectiveAyah.referenceLabel(language)}"
    } else {
      "Quran Ayah • ${effectiveAyah.referenceLabel(language)}"
    }
    val body = if (isAr) {
      "﴿${effectiveAyah.arabicText}﴾\nبصوت القارئ: $reciterLabel"
    } else {
      "\"${effectiveAyah.englishText}\"\nRecited by $reciterLabel"
    }

    val stopIntent = Intent(context, AzanAlarmReceiver::class.java).apply {
      action = AzanAlarmReceiver.ACTION_STOP_PERIODIC_AUDIO
    }
    val stopPending = PendingIntent.getBroadcast(
      context,
      408,
      stopIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val targetChannelId = if (clampedVol in 1..99) CHANNEL_VIBRATE else CHANNEL_PERIODIC_QURAN_AYAH
    val builder = NotificationCompat.Builder(context, targetChannelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle("$appBrand • $title")
      .setContentText(effectiveAyah.arabicText)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setDeleteIntent(stopPending)
      .setContentIntent(createOpenAppPendingIntent(context, requestCode = 407))
      .addAction(
        R.drawable.ic_launcher_foreground,
        if (isAr) "إيقاف التلاوة" else "Stop Recitation",
        stopPending,
      )
    if (clampedVol == 0 || !playAudio) {
      builder.setSilent(true)
    }

    runCatching { nm.notify(notificationId, builder.build()) }
    if (playAudio && clampedVol > 0) {
      playPeriodicAyahAudio(
        context = context,
        localFile = if (hasReciterFile) localAudioFile else null,
        volumePercent = clampedVol,
      )
    }
  }

  /**
   * Plays the authentic human voice recording of Salawat upon Prophet Muhammad ﷺ
   * (Sheikh Mishary Rashid Alafasy).
   */
  fun playSalawatHumanVoice(
    context: Context,
    isUserPreview: Boolean = false,
    volumePercent: Int = 100,
    onComplete: () -> Unit = {},
  ) {
    stopPeriodicReminderAudio()
    playPeriodicRaw(
      context = context,
      rawResId = R.raw.salawat_human_voice,
      isUserPreview = isUserPreview,
      volumePercent = volumePercent,
      onComplete = onComplete,
    )
  }

  /**
   * Previews a real Qari recitation of a Quran Ayah (uses cached file, streams online,
   * or falls back to the bundled Alafasy Ayah recitation when offline).
   */
  fun previewPeriodicAyahVoice(
    context: Context,
    ayah: PeriodicQuranAyah,
    reciter: QuranReciter,
    volumePercent: Int = 100,
    onComplete: () -> Unit = {},
  ) {
    stopPeriodicReminderAudio()
    val appCtx = context.applicationContext
    val cached = QuranOfflineAudioManager(appCtx).localAyahFile(reciter, ayah.globalAyahNumber)
      ?: File(appCtx.cacheDir, "periodic_ayah_audio/${reciter.editionId}/${ayah.globalAyahNumber}.mp3")
        .takeIf { it.exists() && it.length() > 1_024L }
    if (cached != null) {
      playPeriodicAyahAudio(appCtx, localFile = cached, isUserPreview = true, volumePercent = volumePercent, onComplete = onComplete)
      return
    }
    if (reciter == QuranReciter.ALAFASY && ayah.globalAyahNumber == PeriodicReminderCatalog.offlineFallbackAyah.globalAyahNumber) {
      playPeriodicRaw(appCtx, R.raw.ayah_reminder_alafasy, isUserPreview = true, volumePercent = volumePercent, onComplete = onComplete)
      return
    }
    val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    Thread {
      val downloaded = runCatching {
        val dir = File(appCtx.cacheDir, "periodic_ayah_audio/${reciter.editionId}").apply { mkdirs() }
        val target = File(dir, "${ayah.globalAyahNumber}.mp3")
        val candidates = com.taha.azanquran.domain.quran.QuranFallbackData.candidateAudioUrlsFor(
          globalAyah = ayah.globalAyahNumber,
          reciter = reciter,
          primaryUrl = ayah.audioUrl(reciter),
        )
        val bytes = OkHttpAyahAudioFetcher().fetchFirstValidAudio(candidates)
        val tmp = File(dir, "${ayah.globalAyahNumber}.mp3.tmp")
        tmp.writeBytes(bytes)
        if (target.exists()) target.delete()
        if (!tmp.renameTo(target)) {
          target.writeBytes(bytes)
          tmp.delete()
        }
        target
      }.getOrNull()
      mainHandler.post {
        if (downloaded != null && downloaded.exists() && downloaded.length() > 1_024L) {
          playPeriodicAyahAudio(appCtx, localFile = downloaded, isUserPreview = true, volumePercent = volumePercent, onComplete = onComplete)
        } else {
          playPeriodicRaw(appCtx, R.raw.ayah_reminder_alafasy, isUserPreview = true, volumePercent = volumePercent, onComplete = onComplete)
        }
      }
    }.start()
  }

  private fun runOnMainLooper(block: () -> Unit) {
    val mainLooper = android.os.Looper.getMainLooper()
    if (android.os.Looper.myLooper() == mainLooper) {
      block()
    } else {
      android.os.Handler(mainLooper).post(block)
    }
  }

  private fun isPeriodicAudioCacheFile(context: Context, file: File): Boolean = runCatching {
    val cacheRoot = File(context.applicationContext.cacheDir, "periodic_ayah_audio").canonicalPath
    val filePath = file.canonicalPath
    filePath.startsWith(cacheRoot + File.separator)
  }.getOrDefault(false)

  fun playPeriodicAyahAudio(
    context: Context,
    localFile: File?,
    isUserPreview: Boolean = false,
    volumePercent: Int = 100,
    onComplete: () -> Unit = {},
  ) {
    val clampedVol = volumePercent.coerceIn(0, 100)
    if (clampedVol == 0) {
      stopPeriodicReminderAudio()
      onComplete()
      return
    }
    val scalar = clampedVol / 100f
    val appCtx = context.applicationContext
    runOnMainLooper {
      stopPeriodicReminderAudio()
      QuranMediaPlaybackService.pauseAllQuranPlayback()
      if (localFile == null || !localFile.exists() || localFile.length() <= 1_024L) {
        playPeriodicRaw(appCtx, R.raw.ayah_reminder_alafasy, isUserPreview = isUserPreview, volumePercent = clampedVol, onComplete = onComplete)
        return@runOnMainLooper
      }
      try {
        val player = MediaPlayer()
        periodicAudioPlayer = player
        player.setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(if (isUserPreview) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        )
        runCatching {
          player.setDataSource(localFile.absolutePath)
        }.onFailure {
          FileInputStream(localFile).use { fis -> player.setDataSource(fis.fd) }
        }
        player.setOnCompletionListener {
          if (periodicAudioPlayer === player) {
            stopPeriodicReminderAudio()
            onComplete()
          }
        }
        player.setOnErrorListener { _, _, _ ->
          if (periodicAudioPlayer === player) {
            if (isPeriodicAudioCacheFile(appCtx, localFile)) {
              runCatching { localFile.delete() }
            }
            playPeriodicRaw(appCtx, R.raw.ayah_reminder_alafasy, isUserPreview = isUserPreview, volumePercent = clampedVol, onComplete = onComplete)
          }
          true
        }
        player.prepare()
        if (periodicAudioPlayer === player) {
          player.setVolume(scalar, scalar)
          player.start()
        }
      } catch (_: Exception) {
        if (isPeriodicAudioCacheFile(appCtx, localFile)) {
          runCatching { localFile.delete() }
        }
        playPeriodicRaw(appCtx, R.raw.ayah_reminder_alafasy, isUserPreview = isUserPreview, volumePercent = clampedVol, onComplete = onComplete)
      }
    }
  }

  private fun playPeriodicRaw(
    context: Context,
    rawResId: Int,
    isUserPreview: Boolean = false,
    volumePercent: Int = 100,
    onComplete: () -> Unit = {},
  ) {
    val clampedVol = volumePercent.coerceIn(0, 100)
    if (clampedVol == 0) {
      stopPeriodicReminderAudio()
      onComplete()
      return
    }
    val scalar = clampedVol / 100f
    val appCtx = context.applicationContext
    runOnMainLooper {
      stopPeriodicReminderAudio()
      QuranMediaPlaybackService.pauseAllQuranPlayback()
      try {
        val afd = appCtx.resources.openRawResourceFd(rawResId)
        if (afd == null) {
          onComplete()
          return@runOnMainLooper
        }
        val player = MediaPlayer()
        periodicAudioPlayer = player
        afd.use { descriptor ->
          player.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(if (isUserPreview) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_NOTIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
          player.setOnCompletionListener {
            if (periodicAudioPlayer === player) {
              stopPeriodicReminderAudio()
              onComplete()
            }
          }
          player.setOnErrorListener { _, _, _ ->
            if (periodicAudioPlayer === player) {
              stopPeriodicReminderAudio()
              onComplete()
            }
            true
          }
          player.prepare()
        }
        if (periodicAudioPlayer === player) {
          player.setVolume(scalar, scalar)
          player.start()
        }
      } catch (_: Exception) {
        stopPeriodicReminderAudio()
        onComplete()
      }
    }
  }

  fun stopPeriodicReminderAudio() {
    val player = periodicAudioPlayer
    periodicAudioPlayer = null
    player?.run {
      runCatching { if (isPlaying) stop() }
      runCatching { release() }
    }
  }

  /**
   * Plays the authentic human Muezzin recording of "Hayya 'ala as-Salah, Hayya 'ala al-Falah"
   * (zero robotic TTS/AI voice).
   */
  fun speakHayyaAlaSalah(
    context: Context,
    volumePercent: Int = 100,
    isUserPreview: Boolean = false,
    onComplete: () -> Unit = {},
  ) {
    playHumanVoiceRaw(
      context = context,
      rawResId = R.raw.iqamah_hayya_ala_salah,
      volumePercent = volumePercent,
      isUserPreview = isUserPreview,
      onComplete = onComplete,
    )
  }

  /**
   * Plays the authentic human voice recording for the approaching prayer pre-reminder.
   */
  fun playPrePrayerHumanVoice(
    context: Context,
    prayer: PrayerName? = null,
    useFajrTathweeb: Boolean = false,
    volumePercent: Int = 100,
    isUserPreview: Boolean = false,
    onComplete: () -> Unit = {},
  ) {
    playHumanVoiceRaw(
      context = context,
      rawResId = prePrayerRawResId(prayer, useFajrTathweeb),
      volumePercent = volumePercent,
      isUserPreview = isUserPreview,
      onComplete = onComplete,
    )
  }

  fun updateHumanVoiceVolume(volumePercent: Int) {
    val volume = volumePercent.coerceIn(0, 100) / 100f
    runCatching {
      humanVoiceAlertPlayer?.setVolume(volume, volume)
    }
  }

  private fun playHumanVoiceRaw(
    context: Context,
    rawResId: Int,
    volumePercent: Int = 100,
    isUserPreview: Boolean = false,
    onComplete: () -> Unit = {},
  ) {
    val clamped = volumePercent.coerceIn(0, 100)
    if (clamped == 0) {
      stopIqamahSpeech()
      onComplete()
      return
    }
    val volume = clamped / 100f
    val appCtx = context.applicationContext
    runOnMainLooper {
      stopIqamahSpeech()
      QuranMediaPlaybackService.pauseAllQuranPlayback()
      try {
        val afd = appCtx.resources.openRawResourceFd(rawResId)
        if (afd == null) {
          onComplete()
          return@runOnMainLooper
        }
        val player = MediaPlayer()
        humanVoiceAlertPlayer = player
        afd.use { descriptor ->
          player.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(if (isUserPreview) AudioAttributes.USAGE_MEDIA else AudioAttributes.USAGE_NOTIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build()
          )
          player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
          player.setVolume(volume, volume)
          player.setOnCompletionListener {
            if (humanVoiceAlertPlayer === player) {
              stopIqamahSpeech()
              onComplete()
            }
          }
          player.setOnErrorListener { _, _, _ ->
            if (humanVoiceAlertPlayer === player) {
              stopIqamahSpeech()
              onComplete()
            }
            true
          }
          player.prepare()
        }
        if (humanVoiceAlertPlayer === player) {
          player.setVolume(volume, volume)
          player.start()
        }
      } catch (_: Exception) {
        stopIqamahSpeech()
        onComplete()
      }
    }
  }

  fun stopIqamahSpeech() {
    val player = humanVoiceAlertPlayer
    humanVoiceAlertPlayer = null
    player?.run {
      runCatching { if (isPlaying) stop() }
      runCatching { release() }
    }
  }

  fun previewSound(
    context: Context,
    sound: AdhanSound,
    volumePercent: Int = 100,
    onComplete: () -> Unit,
  ) {
    val appCtx = context.applicationContext
    val volume = volumePercent.coerceIn(0, 100) / 100f
    runOnMainLooper {
      var shouldCompleteImmediately = false
      synchronized(previewLock) {
        stopPreviewLocked()
        QuranMediaPlaybackService.pauseAllQuranPlayback()
        try {
          val resId = rawResIdFor(sound)
          val afd = appCtx.resources.openRawResourceFd(resId)
          if (afd == null) {
            shouldCompleteImmediately = true
            return@synchronized
          }
          acquireAzanWakeLock(appCtx)
          val player = MediaPlayer()
          previewPlayer = player
          afd.use { descriptor ->
            player.setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            )
            player.setDataSource(descriptor.fileDescriptor, descriptor.startOffset, descriptor.length)
            player.setVolume(volume, volume)
            player.setOnCompletionListener {
              val isCurrent = synchronized(previewLock) {
                if (previewPlayer === player) {
                  stopPreviewLocked()
                  true
                } else {
                  false
                }
              }
              if (isCurrent) onComplete()
            }
            player.setOnErrorListener { _, _, _ ->
              val isCurrent = synchronized(previewLock) {
                if (previewPlayer === player) {
                  stopPreviewLocked()
                  true
                } else {
                  false
                }
              }
              if (isCurrent) onComplete()
              true
            }
            player.prepare()
          }
          if (previewPlayer === player) {
            previewBaseVolume = volume
            player.setVolume(volume, volume)
            player.start()
            if (sound == AdhanSound.TWO_TAKBEERS) {
              schedulePreviewShortFadeOutLocked(player)
            }
          }
        } catch (_: Exception) {
          stopPreviewLocked()
          shouldCompleteImmediately = true
        }
      }
      if (shouldCompleteImmediately) {
        onComplete()
      }
    }
  }

  fun updatePreviewVolume(volumePercent: Int) {
    val volume = volumePercent.coerceIn(0, 100) / 100f
    runOnMainLooper {
      synchronized(previewLock) {
        previewBaseVolume = volume
        runCatching {
          previewPlayer?.setVolume(volume, volume)
        }
      }
    }
  }

  fun previewCustomUri(
    context: Context,
    uriString: String,
    volumePercent: Int = 100,
    onComplete: () -> Unit,
  ) {
    val appCtx = context.applicationContext
    val volume = volumePercent.coerceIn(0, 100) / 100f
    runOnMainLooper {
      var shouldCompleteImmediately = false
      synchronized(previewLock) {
        stopPreviewLocked()
        QuranMediaPlaybackService.pauseAllQuranPlayback()
        try {
          acquireAzanWakeLock(appCtx)
          val player = MediaPlayer()
          previewPlayer = player
          player.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ALARM)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          player.setDataSource(appCtx, uriString.toUri())
          player.setVolume(volume, volume)
          player.setOnPreparedListener { mp ->
            synchronized(previewLock) {
              if (previewPlayer === player) {
                mp.setVolume(volume, volume)
                mp.start()
              }
            }
          }
          player.setOnCompletionListener {
            val isCurrent = synchronized(previewLock) {
              if (previewPlayer === player) {
                stopPreviewLocked()
                true
              } else {
                false
              }
            }
            if (isCurrent) onComplete()
          }
          player.setOnErrorListener { _, _, _ ->
            val isCurrent = synchronized(previewLock) {
              if (previewPlayer === player) {
                stopPreviewLocked()
                true
              } else {
                false
              }
            }
            if (isCurrent) onComplete()
            true
          }
          player.prepareAsync()
        } catch (_: Exception) {
          stopPreviewLocked()
          shouldCompleteImmediately = true
        }
      }
      if (shouldCompleteImmediately) {
        onComplete()
      }
    }
  }

  fun stopPreview() {
    runOnMainLooper {
      synchronized(previewLock) {
        stopPreviewLocked()
      }
    }
  }

  private fun schedulePreviewShortFadeOutLocked(player: MediaPlayer) {
    previewFadeOutRunnable?.let { mainHandler.removeCallbacks(it) }
    previewFadeOutRunnable = null
    val durationMs = runCatching { player.duration }.getOrDefault(0)
    if (durationMs <= 800) return
    val fadeWindowMs = 300L
    val fadeSteps = 6
    val stepDelayMs = fadeWindowMs / fadeSteps
    val startDelayMs = (durationMs - fadeWindowMs).coerceAtLeast(0L)
    var step = 1
    val runnable = object : Runnable {
      override fun run() {
        synchronized(previewLock) {
          if (previewPlayer !== player) return
          val factor = ((fadeSteps - step).toFloat() / fadeSteps.toFloat()).coerceIn(0f, 1f)
          val vol = (previewBaseVolume * factor).coerceIn(0f, 1f)
          runCatching { player.setVolume(vol, vol) }
          if (step < fadeSteps) {
            step += 1
            mainHandler.postDelayed(this, stepDelayMs)
          }
        }
      }
    }
    previewFadeOutRunnable = runnable
    mainHandler.postDelayed(runnable, startDelayMs)
  }

  private fun stopPreviewLocked() {
    previewFadeOutRunnable?.let { mainHandler.removeCallbacks(it) }
    previewFadeOutRunnable = null
    val player = previewPlayer
    previewPlayer = null
    player?.run {
      try {
        if (isPlaying) stop()
      } catch (_: Exception) {
      }
      try {
        release()
      } catch (_: Exception) {
      }
    }
    releaseAzanWakeLock()
  }

  private fun acquireAzanWakeLock(context: Context) {
    synchronized(wakeLockLock) {
      releaseAzanWakeLockLocked()
      runCatching {
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
          ?: return
        val lock = pm.newWakeLock(
          PowerManager.PARTIAL_WAKE_LOCK,
          "TahaAzan:AzanPlaybackWakeLock",
        ).apply {
          setReferenceCounted(false)
          acquire(FullScreenAzanActivity.AUTO_DISMISS_TIMEOUT_MILLIS)
        }
        azanWakeLock = lock
      }
    }
  }

  private fun releaseAzanWakeLock() {
    synchronized(wakeLockLock) {
      releaseAzanWakeLockLocked()
    }
  }

  private fun releaseAzanWakeLockLocked() {
    val lock = azanWakeLock
    azanWakeLock = null
    if (lock != null) {
      runCatching {
        if (lock.isHeld) lock.release()
      }
    }
  }

  private fun canPostNotifications(context: Context): Boolean {
    val runtimeGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
    return runtimeGranted && DeviceCompatibilityHelper.areNotificationsEnabled(context)
  }

  private fun createOpenAppPendingIntent(context: Context, requestCode: Int): PendingIntent =
    createNavPendingIntent(
      context = context,
      requestCode = requestCode,
      destination = NAV_DESTINATION_PRAYERS,
    )

  private fun createNavPendingIntent(
    context: Context,
    requestCode: Int,
    destination: String,
    homeSection: String? = null,
    surahNumber: Int = 0,
  ): PendingIntent =
    PendingIntent.getActivity(
      context,
      requestCode,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(EXTRA_NAV_DESTINATION, destination)
        if (!homeSection.isNullOrBlank()) {
          putExtra(EXTRA_HOME_SECTION, homeSection)
        }
        if (surahNumber in 1..114) {
          putExtra(EXTRA_QURAN_SURAH, surahNumber)
        }
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
