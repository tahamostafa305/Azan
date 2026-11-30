package com.taha.azanquran.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "fasting_logs")
data class FastingLogEntity(
  @PrimaryKey val dateKey: String, // "yyyy-MM-dd"
  val hijriDateLabel: String,
  val fastType: String, // MONDAY, THURSDAY, WHITE_DAYS, ASHURA, ARAFAH, VOLUNTARY
  val completed: Boolean = true,
  val notes: String = "",
  val updatedAtMillis: Long = System.currentTimeMillis(),
)
