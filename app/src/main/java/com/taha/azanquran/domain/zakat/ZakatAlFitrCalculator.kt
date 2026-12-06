package com.taha.azanquran.domain.zakat

data class ZakatAlFitrResult(
  val peopleCount: Int,
  val amountPerPerson: Double,
  val totalAmount: Double,
  val eidPrayerNoteAr: String,
  val eidPrayerNoteEn: String,
)

/**
 * Pure Kotlin calculator for Zakat al-Fitr (زكاة الفطر).
 * Clamps negative or non-finite inputs to 0 and computes peopleCount * amountPerPerson.
 */
object ZakatAlFitrCalculator {

  const val EID_PRAYER_NOTE_AR: String = "تجب زكاة الفطر قبل صلاة العيد."
  const val EID_PRAYER_NOTE_EN: String = "Zakat al-Fitr must be paid before the Eid prayer."

  fun calculate(
    peopleCount: Int,
    amountPerPerson: Double,
  ): ZakatAlFitrResult {
    val safePeople = peopleCount.coerceAtLeast(0)
    val safeAmount = if (amountPerPerson.isNaN() || amountPerPerson.isInfinite() || amountPerPerson < 0.0) {
      0.0
    } else {
      amountPerPerson
    }
    val total = safePeople * safeAmount
    return ZakatAlFitrResult(
      peopleCount = safePeople,
      amountPerPerson = safeAmount,
      totalAmount = total,
      eidPrayerNoteAr = EID_PRAYER_NOTE_AR,
      eidPrayerNoteEn = EID_PRAYER_NOTE_EN,
    )
  }
}
