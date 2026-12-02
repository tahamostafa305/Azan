package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.AppLanguage
import java.util.Calendar
import java.util.TimeZone

enum class SeasonalReminderCategory {
  FRIDAY_KAHF,
  AYYAM_AL_BEED,
  SUNNAH_FASTING,
  DHUL_HIJJAH,
  ARAFAH,
  ASHURA,
}

data class SeasonalReminder(
  val id: String,
  val titleAr: String,
  val titleEn: String,
  val bodyAr: String,
  val bodyEn: String,
  val category: SeasonalReminderCategory,
)

/**
 * Pure Kotlin evaluator for Islamic seasonal occasions & Sunnah fasting reminders.
 * Uses [HijriDateConverter] and [IslamicCalendarEvents] so it works identically offline
 * across all Android API levels (24+).
 */
object SeasonalReminderEngine {

  private const val DAY_OF_WEEK_SUNDAY = 0
  private const val DAY_OF_WEEK_MONDAY = 1
  private const val DAY_OF_WEEK_WEDNESDAY = 3
  private const val DAY_OF_WEEK_THURSDAY = 4
  private const val DAY_OF_WEEK_FRIDAY = 5

  fun evaluateForToday(
    nowMillis: Long = System.currentTimeMillis(),
    timeZone: TimeZone = TimeZone.getDefault(),
    hijriDayAdjustment: Int = 0,
  ): List<SeasonalReminder> {
    val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
    val greg = GregorianDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
    )
    val hourOfDay = cal.get(Calendar.HOUR_OF_DAY)
    return evaluate(
      gregorianDate = greg,
      hourOfDay = hourOfDay,
      hijriDayAdjustment = hijriDayAdjustment,
    )
  }

  fun evaluate(
    gregorianDate: GregorianDate,
    hourOfDay: Int = 9,
    hijriDayAdjustment: Int = 0,
  ): List<SeasonalReminder> {
    val conversion = HijriDateConverter.convertFromGregorian(
      year = gregorianDate.year,
      month = gregorianDate.month,
      day = gregorianDate.day,
      dayAdjustment = hijriDayAdjustment,
    )
    val hijri = conversion.hijri
    val dow = conversion.dayOfWeekIndex // 0 = Sun .. 5 = Fri .. 6 = Sat
    val fastingStatus = IslamicCalendarEvents.inspectFastingDay(gregorianDate, hijri)
    val dateKey = fastingStatus.dateKey

    val reminders = mutableListOf<SeasonalReminder>()

    // 1. Day of Arafah (9 Dhul-Hijjah)
    if (hijri.month == 12 && hijri.day == 9) {
      reminders += SeasonalReminder(
        id = "arafah_${hijri.year}",
        titleAr = "يوم عرفة المبارك • ٩ ذو الحجة",
        titleEn = "Blessed Day of Arafah • 9 Dhul-Hijjah",
        bodyAr = "صيام يوم عرفة يكفّر السنة الماضية والباقية؛ أكثر من الدعاء والتهليل والتكبير.",
        bodyEn = "Fasting the Day of Arafah expiates the sins of the past and coming year. Increase in Dua, Takbir, and Dhikr.",
        category = SeasonalReminderCategory.ARAFAH,
      )
    }

    // 2. First 10 days of Dhul-Hijjah (1..9 Dhul-Hijjah)
    if (hijri.month == 12 && hijri.day in 1..9) {
      reminders += SeasonalReminder(
        id = "dhul_hijjah_${hijri.year}_${hijri.day}",
        titleAr = "عشر ذي الحجة المباركة • اليوم ${hijri.day}",
        titleEn = "First 10 Days of Dhul-Hijjah • Day ${hijri.day}",
        bodyAr = "ما من أيام العمل الصالح فيها أحب إلى الله من هذه الأيام؛ أكثر من التكبير والذكر والصدقة.",
        bodyEn = "No days are more beloved to Allah for righteous deeds than these ten days. Increase in Takbir, Dhikr, and charity.",
        category = SeasonalReminderCategory.DHUL_HIJJAH,
      )
    }

    // 3. Day of Ashura & Tasu'a (9–10 Muharram)
    if (hijri.month == 1 && hijri.day in 9..10) {
      val isTenth = hijri.day == 10
      reminders += SeasonalReminder(
        id = "ashura_${hijri.year}_${hijri.day}",
        titleAr = if (isTenth) "يوم عاشوراء • ١٠ محرم" else "تاسوعاء وغداً عاشوراء • ٩ محرم",
        titleEn = if (isTenth) "Day of Ashura • 10 Muharram" else "Tasu'a (9 Muharram) • Ashura Tomorrow",
        bodyAr = if (isTenth) {
          "صيام يوم عاشوراء أحتسب على الله أن يكفّر السنة التي قبله."
        } else {
          "تُستحب مخالفة بصيام يوم تاسوعاء (اليوم) مع يوم عاشوراء (غداً)."
        },
        bodyEn = if (isTenth) {
          "Fasting the Day of Ashura expiates the sins of the previous year."
        } else {
          "It is Sunnah to fast Tasu'a (9th Muharram) together with the Day of Ashura tomorrow."
        },
        category = SeasonalReminderCategory.ASHURA,
      )
    }

    // 4. Friday — Surah Al-Kahf & Hour of Response before Maghrib
    if (dow == DAY_OF_WEEK_FRIDAY) {
      reminders += SeasonalReminder(
        id = "friday_kahf_$dateKey",
        titleAr = "يوم الجمعة • سورة الكهف وساعة الإجابة",
        titleEn = "Jumu'ah • Surah Al-Kahf & Hour of Response",
        bodyAr = "اقرأ سورة الكهف وأكثر من الصلاة على النبي ﷺ وتحرَّ ساعة الإجابة قبل المغرب.",
        bodyEn = "Read Surah Al-Kahf, send abundant Salawat upon Prophet Muhammad ﷺ, and seek the Hour of Response before Maghrib.",
        category = SeasonalReminderCategory.FRIDAY_KAHF,
      )
    }

    // 5. Ayyam al-Beed (13..15 Hijri), excluding Dhul-Hijjah 13 (Tashreeq day)
    val isTashreeq13 = hijri.month == 12 && hijri.day == 13
    if (hijri.day in 13..15 && !isTashreeq13) {
      val monthAr = HijriDateConverter.hijriMonthName(hijri.month, AppLanguage.AR)
      val monthEn = HijriDateConverter.hijriMonthName(hijri.month, AppLanguage.EN)
      reminders += SeasonalReminder(
        id = "ayyam_al_beed_${hijri.year}_${hijri.month}_${hijri.day}",
        titleAr = "أيام البيض • ${hijri.day} $monthAr",
        titleEn = "Ayyam al-Beed (White Days) • ${hijri.day} $monthEn",
        bodyAr = "صيام ثلاثة أيام من كل شهر كصيام الدهر؛ اغتنم فضل أيام البيض.",
        bodyEn = "Fasting the three White Days (13th, 14th, 15th) each Hijri month carries the reward of fasting the whole year.",
        category = SeasonalReminderCategory.AYYAM_AL_BEED,
      )
    }

    // 6. Monday & Thursday Sunnah fasting (Sunday/Wednesday evening OR Monday/Thursday morning)
    val sunnahFastReminder = when {
      dow == DAY_OF_WEEK_SUNDAY && hourOfDay >= 17 -> SeasonalReminder(
        id = "sunnah_fast_mon_eve_$dateKey",
        titleAr = "تذكير بصيام الإثنين غداً",
        titleEn = "Monday Sunnah Fast Tomorrow",
        bodyAr = "غداً الإثنين تُعرض الأعمال على الله؛ انوِ الصيام الليلة واغتنم الأجر.",
        bodyEn = "Deeds are presented on Mondays; set your intention tonight for tomorrow's Sunnah fast.",
        category = SeasonalReminderCategory.SUNNAH_FASTING,
      )
      dow == DAY_OF_WEEK_MONDAY && hourOfDay < 12 -> SeasonalReminder(
        id = "sunnah_fast_mon_$dateKey",
        titleAr = "صيام سنة يوم الإثنين",
        titleEn = "Monday Sunnah Fast Today",
        bodyAr = "اليوم الإثنين من الأيام التي كان النبي ﷺ يتحرى صيامها وتُعرض فيها الأعمال.",
        bodyEn = "Today is Monday — a blessed day the Prophet ﷺ regularly fasted when deeds are presented.",
        category = SeasonalReminderCategory.SUNNAH_FASTING,
      )
      dow == DAY_OF_WEEK_WEDNESDAY && hourOfDay >= 17 -> SeasonalReminder(
        id = "sunnah_fast_thu_eve_$dateKey",
        titleAr = "تذكير بصيام الخميس غداً",
        titleEn = "Thursday Sunnah Fast Tomorrow",
        bodyAr = "غداً الخميس تُعرض الأعمال على الله؛ انوِ الصيام الليلة واغتنم الأجر.",
        bodyEn = "Deeds are presented on Thursdays; set your intention tonight for tomorrow's Sunnah fast.",
        category = SeasonalReminderCategory.SUNNAH_FASTING,
      )
      dow == DAY_OF_WEEK_THURSDAY && hourOfDay < 12 -> SeasonalReminder(
        id = "sunnah_fast_thu_$dateKey",
        titleAr = "صيام سنة يوم الخميس",
        titleEn = "Thursday Sunnah Fast Today",
        bodyAr = "اليوم الخميس من الأيام التي كان النبي ﷺ يتحرى صيامها وتُعرض فيها الأعمال.",
        bodyEn = "Today is Thursday — a blessed day the Prophet ﷺ regularly fasted when deeds are presented.",
        category = SeasonalReminderCategory.SUNNAH_FASTING,
      )
      else -> null
    }
    if (sunnahFastReminder != null) {
      reminders += sunnahFastReminder
    }

    return reminders
  }
}
