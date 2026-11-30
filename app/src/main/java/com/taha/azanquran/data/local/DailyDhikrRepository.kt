package com.taha.azanquran.data.local

import kotlinx.coroutines.flow.Flow

class DailyDhikrRepository(private val dao: DailyDhikrDao) {

  fun observeDailyDhikr(dateKey: String): Flow<List<DailyDhikrEntity>> =
    dao.observeDailyDhikr(dateKey)

  fun observeDailyTotal(dateKey: String): Flow<Int> =
    dao.observeDailyTotal(dateKey)

  fun observeDailyHistory(limit: Int = 30): Flow<List<DhikrDailyHistoryRow>> =
    dao.observeDailyHistory(limit)

  suspend fun ensureDateSeeded(dateKey: String) {
    dao.insertDefaults(DailyDhikrEntity.defaultEntriesForDate(dateKey))
  }

  suspend fun increment(entry: DailyDhikrEntity, delta: Int = 1): Result<Unit> = runCatching {
    if (delta <= 0) return@runCatching
    val existing = dao.getById(entry.id)
    if (existing == null) {
      dao.upsertDhikr(entry.copy(count = delta, updatedAtMillis = System.currentTimeMillis()))
    } else {
      dao.incrementCount(entry.id, delta, System.currentTimeMillis())
    }
  }

  suspend fun updateTarget(entry: DailyDhikrEntity, newTarget: Int): Result<Unit> = runCatching {
    val safeTarget = newTarget.coerceIn(1, 10_000)
    val existing = dao.getById(entry.id)
    if (existing == null) {
      dao.upsertDhikr(entry.copy(targetCount = safeTarget, updatedAtMillis = System.currentTimeMillis()))
    } else {
      dao.updateTargetCount(entry.id, safeTarget, System.currentTimeMillis())
    }
  }

  suspend fun addCustomDhikr(
    dateKey: String,
    arabicPhrase: String,
    transliteration: String,
    targetCount: Int,
  ): Result<Unit> = runCatching {
    val cleanArabic = arabicPhrase.trim().take(120)
    val cleanLabel = transliteration.trim().ifBlank { cleanArabic }.take(80)
    if (cleanArabic.isEmpty() && cleanLabel.isEmpty()) return@runCatching
    val existing = dao.getForDateOnce(dateKey)
    val nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: 5) + 1
    val phraseKey = "custom_${System.currentTimeMillis()}"
    val entry = DailyDhikrEntity(
      id = DailyDhikrEntity.buildId(dateKey, phraseKey),
      dateKey = dateKey,
      phraseKey = phraseKey,
      arabicPhrase = cleanArabic.ifBlank { cleanLabel },
      transliteration = cleanLabel,
      targetCount = targetCount.coerceIn(1, 10_000),
      count = 0,
      sortOrder = nextOrder,
      updatedAtMillis = System.currentTimeMillis(),
    )
    dao.upsertDhikr(entry)
  }

  suspend fun reset(entry: DailyDhikrEntity): Result<Unit> = runCatching {
    dao.resetCount(entry.id, System.currentTimeMillis())
  }

  suspend fun delete(entry: DailyDhikrEntity): Result<Unit> = runCatching {
    dao.deleteById(entry.id)
  }
}
