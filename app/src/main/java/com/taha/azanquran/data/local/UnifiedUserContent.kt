package com.taha.azanquran.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

// 1. Unified Ayah notes table
@Entity(tableName = "ayah_notes", primaryKeys = ["surahNumber", "ayahNumber"])
data class AyahNoteEntity(
  val surahNumber: Int,
  val ayahNumber: Int,
  val noteText: String,
  val updatedAt: Long = System.currentTimeMillis(),
)

// 2. Unified Personal Duas table
@Entity(tableName = "personal_duas")
data class PersonalDuaEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val content: String,
  val category: String = "عام",
  val isAnswered: Boolean = false,
  val updatedAt: Long = System.currentTimeMillis(),
)

// 3. Unified DAO for personal user content & backup/restore snapshots
@Dao
interface UnifiedUserContentDao {
  @Query("SELECT * FROM ayah_notes ORDER BY updatedAt DESC")
  fun observeAllNotes(): Flow<List<AyahNoteEntity>>

  @Upsert
  suspend fun upsertNote(note: AyahNoteEntity)

  @Query("DELETE FROM ayah_notes WHERE surahNumber = :surahNumber AND ayahNumber = :ayahNumber")
  suspend fun deleteNote(surahNumber: Int, ayahNumber: Int)

  @Query("SELECT * FROM personal_duas ORDER BY updatedAt DESC")
  fun observeAllDuas(): Flow<List<PersonalDuaEntity>>

  @Upsert
  suspend fun upsertDua(dua: PersonalDuaEntity)

  @Query("DELETE FROM personal_duas")
  suspend fun clearAllDuas()

  @Transaction
  suspend fun replaceAllDuas(duas: List<PersonalDuaEntity>) {
    clearAllDuas()
    duas.forEach { upsertDua(it) }
  }

  @Query("DELETE FROM ayah_notes")
  suspend fun clearAllNotes()

  @Transaction
  suspend fun replaceAllNotes(notes: List<AyahNoteEntity>) {
    clearAllNotes()
    notes.forEach { upsertNote(it) }
  }

  @Query("SELECT * FROM ayah_notes")
  suspend fun getAllNotesSnapshot(): List<AyahNoteEntity>

  @Query("SELECT * FROM personal_duas")
  suspend fun getAllDuasSnapshot(): List<PersonalDuaEntity>

  @Transaction
  suspend fun restoreBackup(notes: List<AyahNoteEntity>, duas: List<PersonalDuaEntity>) {
    clearAllNotes()
    notes.forEach { upsertNote(it) }
    clearAllDuas()
    duas.forEach { upsertDua(it) }
  }
}
