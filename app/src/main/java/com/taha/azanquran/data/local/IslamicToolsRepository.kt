package com.taha.azanquran.data.local

import com.taha.azanquran.domain.model.PrayerName
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class IslamicToolsRepository(
  private val dao: IslamicToolsDao,
) {
  val qadaProgressFlow: Flow<QadaProgressEntity> =
    dao.observeQada().map { it ?: QadaProgressEntity() }

  val savedMosquesFlow: Flow<List<SavedMosqueEntity>> =
    dao.observeSavedMosques()

  val customEventsFlow: Flow<List<CustomHijriEventEntity>> =
    dao.observeCustomEvents()

  suspend fun initializeQadaPlan(
    yearsMissed: Int,
    includeWitr: Boolean,
    fastsMissed: Int,
  ) {
    val days = (yearsMissed.coerceIn(0, 80)) * 354 // ~1 Hijri year = 354 days
    val existing = dao.getQadaOnce() ?: QadaProgressEntity()
    dao.upsertQada(
      existing.copy(
        fajrRemaining = days,
        dhuhrRemaining = days,
        asrRemaining = days,
        maghribRemaining = days,
        ishaRemaining = days,
        witrRemaining = if (includeWitr) days else 0,
        fastsRemaining = fastsMissed.coerceAtLeast(0),
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun adjustQadaPrayer(prayer: PrayerName, delta: Int) {
    val cur = dao.getQadaOnce() ?: QadaProgressEntity()
    fun applyDelta(currentRemaining: Int): Pair<Int, Int> {
      val nextRemaining = (currentRemaining + delta).coerceAtLeast(0)
      val completedDelta = if (delta < 0) (currentRemaining - nextRemaining).coerceAtLeast(0) else 0
      return nextRemaining to completedDelta
    }
    val updated = when (prayer) {
      PrayerName.FAJR -> {
        val (next, done) = applyDelta(cur.fajrRemaining)
        cur.copy(fajrRemaining = next, totalCompletedCount = cur.totalCompletedCount + done)
      }
      PrayerName.DHUHR -> {
        val (next, done) = applyDelta(cur.dhuhrRemaining)
        cur.copy(dhuhrRemaining = next, totalCompletedCount = cur.totalCompletedCount + done)
      }
      PrayerName.ASR -> {
        val (next, done) = applyDelta(cur.asrRemaining)
        cur.copy(asrRemaining = next, totalCompletedCount = cur.totalCompletedCount + done)
      }
      PrayerName.MAGHRIB -> {
        val (next, done) = applyDelta(cur.maghribRemaining)
        cur.copy(maghribRemaining = next, totalCompletedCount = cur.totalCompletedCount + done)
      }
      PrayerName.ISHA -> {
        val (next, done) = applyDelta(cur.ishaRemaining)
        cur.copy(ishaRemaining = next, totalCompletedCount = cur.totalCompletedCount + done)
      }
      PrayerName.SUNRISE -> cur
    }.copy(updatedAtMillis = System.currentTimeMillis())
    dao.upsertQada(updated)
  }

  suspend fun adjustQadaWitr(delta: Int) {
    val cur = dao.getQadaOnce() ?: QadaProgressEntity()
    val next = (cur.witrRemaining + delta).coerceAtLeast(0)
    val completedDelta = if (delta < 0) (cur.witrRemaining - next).coerceAtLeast(0) else 0
    val completed = cur.totalCompletedCount + completedDelta
    dao.upsertQada(cur.copy(witrRemaining = next, totalCompletedCount = completed, updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun adjustQadaFasts(delta: Int) {
    val cur = dao.getQadaOnce() ?: QadaProgressEntity()
    val next = (cur.fastsRemaining + delta).coerceAtLeast(0)
    val completedDelta = if (delta < 0) (cur.fastsRemaining - next).coerceAtLeast(0) else 0
    val completed = cur.totalCompletedCount + completedDelta
    dao.upsertQada(cur.copy(fastsRemaining = next, totalCompletedCount = completed, updatedAtMillis = System.currentTimeMillis()))
  }

  suspend fun logFullDayQada() {
    val cur = dao.getQadaOnce() ?: QadaProgressEntity()
    var completedToday = 0
    if (cur.fajrRemaining > 0) completedToday++
    if (cur.dhuhrRemaining > 0) completedToday++
    if (cur.asrRemaining > 0) completedToday++
    if (cur.maghribRemaining > 0) completedToday++
    if (cur.ishaRemaining > 0) completedToday++
    if (cur.witrRemaining > 0) completedToday++
    dao.upsertQada(
      cur.copy(
        fajrRemaining = (cur.fajrRemaining - 1).coerceAtLeast(0),
        dhuhrRemaining = (cur.dhuhrRemaining - 1).coerceAtLeast(0),
        asrRemaining = (cur.asrRemaining - 1).coerceAtLeast(0),
        maghribRemaining = (cur.maghribRemaining - 1).coerceAtLeast(0),
        ishaRemaining = (cur.ishaRemaining - 1).coerceAtLeast(0),
        witrRemaining = (cur.witrRemaining - 1).coerceAtLeast(0),
        totalCompletedCount = cur.totalCompletedCount + completedToday,
        updatedAtMillis = System.currentTimeMillis(),
      )
    )
  }

  suspend fun saveMosque(mosque: SavedMosqueEntity): Long =
    dao.saveMosqueAtomic(mosque)

  suspend fun deleteMosque(id: Long) {
    dao.deleteMosque(id)
  }

  suspend fun addCustomHijriEvent(title: String, hijriMonth: Int, hijriDay: Int, notes: String): Long =
    dao.upsertCustomEvent(
      CustomHijriEventEntity(
        title = title.trim(),
        hijriMonth = hijriMonth.coerceIn(1, 12),
        hijriDay = hijriDay.coerceIn(1, 30),
        notes = notes.trim(),
      )
    )

  suspend fun deleteCustomHijriEvent(id: Long) {
    dao.deleteCustomEvent(id)
  }
}
