package com.taha.azanquran.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AlertMode
import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName

enum class CalculationMethodType {
  EGYPTIAN_GENERAL_AUTHORITY, // الهيئة المصرية العامة للمساحة
  UMM_AL_QURA, // تقويم أم القرى (مكة المكرمة)
  MUSLIM_WORLD_LEAGUE, // رابطة العالم الإسلامي
  KARACHI, // جامعة العلوم الإسلامية بكراتشي
  ISNA, // الجمعية الإسلامية لأمريكا الشمالية
  DUBAI, // دبي / الخليج
  TEHRAN, // معهد الجيوفيزياء بطهران
  SINGAPORE; // مجلس سنغافورة الإسلامي

  fun toDomain(): CalculationMethod = when (this) {
    EGYPTIAN_GENERAL_AUTHORITY -> CalculationMethod.EGYPT
    UMM_AL_QURA -> CalculationMethod.MAKKAH
    MUSLIM_WORLD_LEAGUE -> CalculationMethod.MWL
    KARACHI -> CalculationMethod.KARACHI
    ISNA -> CalculationMethod.ISNA
    DUBAI -> CalculationMethod.GULF
    TEHRAN -> CalculationMethod.TEHRAN
    SINGAPORE -> CalculationMethod.SINGAPORE
  }

  companion object {
    fun fromDomain(method: CalculationMethod): CalculationMethodType = when (method) {
      CalculationMethod.EGYPT -> EGYPTIAN_GENERAL_AUTHORITY
      CalculationMethod.MAKKAH -> UMM_AL_QURA
      CalculationMethod.MWL -> MUSLIM_WORLD_LEAGUE
      CalculationMethod.KARACHI -> KARACHI
      CalculationMethod.ISNA -> ISNA
      CalculationMethod.GULF -> DUBAI
      CalculationMethod.TEHRAN -> TEHRAN
      CalculationMethod.SINGAPORE -> SINGAPORE
    }
  }
}

enum class AsrJuristicMethod {
  SHAFII, // الجمهور (الشافعي، المالكي، الحنبلي) - ظل الشيء مثله
  HANAFI; // المذهب الحنفي - ظل الشيء مثليه

  fun toDomain(): AsrJuristic = when (this) {
    SHAFII -> AsrJuristic.STANDARD
    HANAFI -> AsrJuristic.HANAFI
  }

  companion object {
    fun fromDomain(asr: AsrJuristic): AsrJuristicMethod = when (asr) {
      AsrJuristic.STANDARD -> SHAFII
      AsrJuristic.HANAFI -> HANAFI
    }
  }
}

enum class AzanSoundMode {
  FULL_AZAN, // أذان كامل
  TAKBEERAT, // تكبيرات قصيرة فقط
  BEEP, // نغمة تنبيه خفيفة
  VIBRATE, // اهتزاز فقط
  SILENT; // صامت (إشعار مرئي فقط)

  fun toAlertMode(): AlertMode = when (this) {
    FULL_AZAN -> AlertMode.FULL_ADHAN
    TAKBEERAT, BEEP -> AlertMode.SOFT_CHIME
    VIBRATE -> AlertMode.VIBRATE_ONLY
    SILENT -> AlertMode.SILENT
  }

  companion object {
    fun fromAlertMode(mode: AlertMode): AzanSoundMode = when (mode) {
      AlertMode.FULL_ADHAN -> FULL_AZAN
      AlertMode.SOFT_CHIME -> TAKBEERAT
      AlertMode.VIBRATE_ONLY -> VIBRATE
      AlertMode.SILENT -> SILENT
    }
  }
}

/**
 * جدول الإعدادات العامة للموقع وطريقة الحساب (صف واحد فقط id = 1)
 */
@Entity(tableName = "prayer_settings")
data class PrayerSettingsEntity(
  @PrimaryKey
  val id: Int = 1,
  val cityName: String = "Port Said",
  val countryName: String = "Egypt",
  val latitude: Double = 31.2653,
  val longitude: Double = 32.3019,
  val timeZoneId: String = "Africa/Cairo",
  val autoDetectLocation: Boolean = true,

  // طرق الحساب الفلكي
  val calculationMethod: CalculationMethodType = CalculationMethodType.EGYPTIAN_GENERAL_AUTHORITY,
  val asrJuristicMethod: AsrJuristicMethod = AsrJuristicMethod.SHAFII,
  val highLatitudeRule: String = "MIDDLE_OF_THE_NIGHT",
  val isSummerTimeActive: Boolean = false, // التوقيت الصيفي (+60 دقيقة إذا لم يحسب تلقائياً)

  // تعديل الدقائق يدوياً (بالزائد أو الناقص) لضبط التوقيت مع المسجد المجاور
  val fajrOffsetMinutes: Int = 0,
  val sunriseOffsetMinutes: Int = 0,
  val dhuhrOffsetMinutes: Int = 0,
  val asrOffsetMinutes: Int = 0,
  val maghribOffsetMinutes: Int = 0,
  val ishaOffsetMinutes: Int = 0,

  // ميزات الخشوع والبطارية
  val flipToSilenceEnabled: Boolean = true,
  val fadeInAzanEnabled: Boolean = true,
  val autoSilentDuringPrayer: Boolean = false,
  val silentDurationMinutes: Int = 20,

  // تنبيهات أذكار الصباح والمساء المجدولة
  val morningAthkarEnabled: Boolean = true,
  val morningAthkarHour: Int = 7,
  val morningAthkarMinute: Int = 0,
  val eveningAthkarEnabled: Boolean = true,
  val eveningAthkarHour: Int = 17,
  val eveningAthkarMinute: Int = 0,

  val lastUpdatedEpochMillis: Long = System.currentTimeMillis(),
) {
  fun manualOffsetsMap(): Map<PrayerName, Int> = mapOf(
    PrayerName.FAJR to fajrOffsetMinutes,
    PrayerName.SUNRISE to sunriseOffsetMinutes,
    PrayerName.DHUHR to dhuhrOffsetMinutes,
    PrayerName.ASR to asrOffsetMinutes,
    PrayerName.MAGHRIB to maghribOffsetMinutes,
    PrayerName.ISHA to ishaOffsetMinutes,
  )

  fun withOffset(prayer: PrayerName, offsetMinutes: Int): PrayerSettingsEntity {
    val clamped = offsetMinutes.coerceIn(-30, 30)
    return when (prayer) {
      PrayerName.FAJR -> copy(fajrOffsetMinutes = clamped, lastUpdatedEpochMillis = System.currentTimeMillis())
      PrayerName.SUNRISE -> copy(sunriseOffsetMinutes = clamped, lastUpdatedEpochMillis = System.currentTimeMillis())
      PrayerName.DHUHR -> copy(dhuhrOffsetMinutes = clamped, lastUpdatedEpochMillis = System.currentTimeMillis())
      PrayerName.ASR -> copy(asrOffsetMinutes = clamped, lastUpdatedEpochMillis = System.currentTimeMillis())
      PrayerName.MAGHRIB -> copy(maghribOffsetMinutes = clamped, lastUpdatedEpochMillis = System.currentTimeMillis())
      PrayerName.ISHA -> copy(ishaOffsetMinutes = clamped, lastUpdatedEpochMillis = System.currentTimeMillis())
    }
  }
}

/**
 * جدول إعدادات الصوت والمؤذن والإقامة لكل صلاة على حدة (5 صفوف: FAJR, DHUHR, ASR, MAGHRIB, ISHA)
 */
@Entity(tableName = "prayer_alarm_configs")
data class PrayerAlarmConfigEntity(
  @PrimaryKey
  val prayerName: String, // "FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA"
  val soundMode: AzanSoundMode = AzanSoundMode.FULL_AZAN,
  val enabled: Boolean = true,
  val adhanSoundKey: String = AdhanSound.NASSER_QATAMI.key,
  val customSoundUri: String? = null,
  val volume: Int = 100,
  val vibrationEnabled: Boolean = true,
  val reminderOffsetMinutes: Int = 0,
  val preAzanEnabled: Boolean = true,
  val preAzanMinutes: Int = 15,
  val iqamaEnabled: Boolean = true,
  val iqamaDelayMinutes: Int = 15,
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  companion object {
    fun defaultFardRows(): List<PrayerAlarmConfigEntity> =
      PrayerName.entries
        .filter { it.isFard }
        .map { prayer ->
          PrayerAlarmConfigEntity(
            prayerName = prayer.name,
            soundMode = AzanSoundMode.FULL_AZAN,
            enabled = true,
            adhanSoundKey = if (prayer == PrayerName.FAJR) {
              AdhanSound.FAJR_SPECIAL.key
            } else {
              AdhanSound.NASSER_QATAMI.key
            },
            reminderOffsetMinutes = 0,
            preAzanEnabled = true,
            preAzanMinutes = 15,
            iqamaEnabled = true,
            iqamaDelayMinutes = if (prayer == PrayerName.MAGHRIB) 10 else 15,
          )
        }
  }
}

class PrayerSettingsConverters {
  @TypeConverter
  fun fromCalculationMethod(value: CalculationMethodType): String = value.name

  @TypeConverter
  fun toCalculationMethod(value: String): CalculationMethodType =
    runCatching { CalculationMethodType.valueOf(value) }
      .getOrDefault(CalculationMethodType.EGYPTIAN_GENERAL_AUTHORITY)

  @TypeConverter
  fun fromAsrJuristic(value: AsrJuristicMethod): String = value.name

  @TypeConverter
  fun toAsrJuristic(value: String): AsrJuristicMethod =
    runCatching { AsrJuristicMethod.valueOf(value) }
      .getOrDefault(AsrJuristicMethod.SHAFII)

  @TypeConverter
  fun fromAzanSoundMode(value: AzanSoundMode): String = value.name

  @TypeConverter
  fun toAzanSoundMode(value: String): AzanSoundMode =
    runCatching { AzanSoundMode.valueOf(value) }
      .getOrDefault(AzanSoundMode.FULL_AZAN)
}
