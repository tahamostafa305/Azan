package com.taha.azanquran.notifications

import com.taha.azanquran.domain.model.PrayerName
import kotlin.math.abs
import kotlin.random.Random

data class FajrMathProblem(
  val first: Int,
  val second: Int,
  val answer: Int,
  val options: List<Int>,
) {
  val questionLabel: String get() = "$first + $second = ?"
}

object SmartFajrChallengeHelper {

  const val WAKE_UP_DHIKR_AR = "الْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ"
  const val WAKE_UP_DHIKR_EN =
    "All praise is for Allah who gave us life after having taken it from us, and unto Him is the resurrection."
  const val DHIKR_REQUIRED_TAPS = 3

  fun isChallengeRequired(
    prayer: PrayerName?,
    smartFajrChallengeEnabled: Boolean,
  ): Boolean = smartFajrChallengeEnabled && prayer == PrayerName.FAJR

  fun generateMathProblem(random: Random = Random.Default): FajrMathProblem {
    val first = random.nextInt(12, 46)
    val second = random.nextInt(11, 39)
    val answer = first + second
    val distractors = linkedSetOf<Int>()
    val offsets = listOf(-10, -3, -2, -1, 1, 2, 3, 10, 4, -4, 5, -5)
    while (distractors.size < 3) {
      val candidate = answer + offsets[random.nextInt(offsets.size)]
      if (candidate > 5 && candidate != answer && abs(candidate - answer) <= 15) {
        distractors.add(candidate)
      }
    }
    val options = (distractors + answer).toList().shuffled(random)
    return FajrMathProblem(
      first = first,
      second = second,
      answer = answer,
      options = options,
    )
  }
}
