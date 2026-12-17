package com.taha.azanquran.domain.prayer

import com.taha.azanquran.domain.model.AppLanguage

/**
 * Formats display prayer times with Arabic AM/PM markers ("ص" / "م") strictly for Arabic UI,
 * leaving Urdu, English, and all other languages unchanged.
 */
object PrayerTimeDisplayFormatter {
  fun format(formattedTime: String, language: AppLanguage): String {
    if (language != AppLanguage.AR || formattedTime.isEmpty()) return formattedTime
    return formattedTime
      .replace(" AM", " ص", ignoreCase = true)
      .replace(" PM", " م", ignoreCase = true)
      .replace("AM", "ص", ignoreCase = true)
      .replace("PM", "م", ignoreCase = true)
  }
}
