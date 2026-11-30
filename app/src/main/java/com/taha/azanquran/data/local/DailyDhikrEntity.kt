package com.taha.azanquran.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_dhikr_counts")
data class DailyDhikrEntity(
  @PrimaryKey val id: String,
  val dateKey: String,
  val phraseKey: String,
  val arabicPhrase: String,
  val transliteration: String,
  val targetCount: Int = 33,
  val count: Int = 0,
  val sortOrder: Int = 0,
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  companion object {
    fun buildId(dateKey: String, phraseKey: String): String = "${dateKey}_$phraseKey"

    fun defaultEntriesForDate(dateKey: String): List<DailyDhikrEntity> = listOf(
      DailyDhikrEntity(
        id = buildId(dateKey, "subhanallah"),
        dateKey = dateKey,
        phraseKey = "subhanallah",
        arabicPhrase = "سُبْحَانَ اللَّهِ",
        transliteration = "SubhanAllah",
        targetCount = 33,
        count = 0,
        sortOrder = 0,
      ),
      DailyDhikrEntity(
        id = buildId(dateKey, "alhamdulillah"),
        dateKey = dateKey,
        phraseKey = "alhamdulillah",
        arabicPhrase = "الْحَمْدُ لِلَّهِ",
        transliteration = "Alhamdulillah",
        targetCount = 33,
        count = 0,
        sortOrder = 1,
      ),
      DailyDhikrEntity(
        id = buildId(dateKey, "allahuakbar"),
        dateKey = dateKey,
        phraseKey = "allahuakbar",
        arabicPhrase = "اللَّهُ أَكْبَرُ",
        transliteration = "Allahu Akbar",
        targetCount = 34,
        count = 0,
        sortOrder = 2,
      ),
      DailyDhikrEntity(
        id = buildId(dateKey, "istighfar"),
        dateKey = dateKey,
        phraseKey = "istighfar",
        arabicPhrase = "أَسْتَغْفِرُ اللَّهَ",
        transliteration = "Astaghfirullah",
        targetCount = 100,
        count = 0,
        sortOrder = 3,
      ),
      DailyDhikrEntity(
        id = buildId(dateKey, "tahlil"),
        dateKey = dateKey,
        phraseKey = "tahlil",
        arabicPhrase = "لَا إِلَٰهَ إِلَّا اللَّهُ",
        transliteration = "La ilaha illallah",
        targetCount = 33,
        count = 0,
        sortOrder = 4,
      ),
      DailyDhikrEntity(
        id = buildId(dateKey, "salawat"),
        dateKey = dateKey,
        phraseKey = "salawat",
        arabicPhrase = "اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ",
        transliteration = "Salawat",
        targetCount = 33,
        count = 0,
        sortOrder = 5,
      ),
    )
  }
}
