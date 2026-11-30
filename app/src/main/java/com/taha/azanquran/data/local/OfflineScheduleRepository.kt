package com.taha.azanquran.data.local

import com.taha.azanquran.domain.model.AsrJuristic
import com.taha.azanquran.domain.model.CalculationMethod
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.TravelerCity
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import java.util.TimeZone

class OfflineScheduleRepository(private val dao: OfflineScheduleDao) {

  fun observeCachedSchedules(
    cityId: String,
    method: CalculationMethod,
    asrJuristic: AsrJuristic,
  ): Flow<List<OfflineScheduleEntity>> =
    dao.observeSchedulesForCity(cityId, method.key, asrJuristic.key)

  fun observeSavedCities(): Flow<List<SavedCityEntity>> = dao.observeSavedCities()

  suspend fun cacheThirtyDaySchedule(
    city: TravelerCity,
    method: CalculationMethod,
    asrJuristic: AsrJuristic,
    use24Hour: Boolean,
  ) {
    val tz = TimeZone.getTimeZone(city.timeZoneId)
    val cal = Calendar.getInstance(tz)
    val entities = mutableListOf<OfflineScheduleEntity>()

    repeat(30) { offset ->
      val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
      val year = dayCal.get(Calendar.YEAR)
      val month = dayCal.get(Calendar.MONTH) + 1
      val day = dayCal.get(Calendar.DAY_OF_MONTH)
      val schedule = PrayerTimesCalculator.calculateDay(
        year = year,
        month = month,
        day = day,
        latitude = city.latitude,
        longitude = city.longitude,
        timeZoneId = city.timeZoneId,
        cityName = city.name,
        country = city.country,
        method = method,
        asrJuristic = asrJuristic,
        use24Hour = use24Hour,
      )
      val byName = schedule.entries.associateBy { it.prayer }
      entities.add(
        OfflineScheduleEntity(
          key = "${city.id}_${schedule.dateKey}_${method.key}_${asrJuristic.key}",
          cityId = city.id,
          cityName = city.name,
          country = city.country,
          dateKey = schedule.dateKey,
          hijriDate = schedule.hijriDate,
          gregorianDate = schedule.gregorianDate,
          methodKey = method.key,
          asrKey = asrJuristic.key,
          fajrTime = byName[PrayerName.FAJR]?.formattedTime.orEmpty(),
          sunriseTime = byName[PrayerName.SUNRISE]?.formattedTime.orEmpty(),
          dhuhrTime = byName[PrayerName.DHUHR]?.formattedTime.orEmpty(),
          asrTime = byName[PrayerName.ASR]?.formattedTime.orEmpty(),
          maghribTime = byName[PrayerName.MAGHRIB]?.formattedTime.orEmpty(),
          ishaTime = byName[PrayerName.ISHA]?.formattedTime.orEmpty(),
          qiblaBearing = schedule.qiblaBearingDegrees,
        )
      )
    }
    dao.upsertCity(
      SavedCityEntity(
        id = city.id,
        name = city.name,
        country = city.country,
        latitude = city.latitude,
        longitude = city.longitude,
        timeZoneId = city.timeZoneId,
      )
    )
    dao.upsertSchedules(entities)
  }

  suspend fun removeSavedCity(cityId: String) {
    dao.deleteSchedulesForCity(cityId)
    dao.deleteCity(cityId)
  }
}
