package com.taha.azanquran.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NoorAzanRoomMigrationInstrumentedTest {

  private val allMigrations = arrayOf(
    NoorAzanDatabase.MIGRATION_11_12,
    NoorAzanDatabase.MIGRATION_12_13,
    NoorAzanDatabase.MIGRATION_13_14,
    NoorAzanDatabase.MIGRATION_14_15,
    NoorAzanDatabase.MIGRATION_15_16,
  )

  @get:Rule
  val helper: MigrationTestHelper = MigrationTestHelper(
    instrumentation = InstrumentationRegistry.getInstrumentation(),
    databaseClass = NoorAzanDatabase::class.java,
  )

  @Test
  fun createSchemaV16_andOpenWithAllMigrations_succeeds() {
    val dbName = "noor_azan_migration_test_v16.db"

    // Validate exported 16.json schema can be instantiated cleanly by MigrationTestHelper.
    helper.createDatabase(dbName, 16).apply {
      val tables = mutableSetOf<String>()
      query("SELECT name FROM sqlite_master WHERE type = 'table'").use { cursor ->
        while (cursor.moveToNext()) {
          tables.add(cursor.getString(0))
        }
      }
      assertTrue("Expected hifz_progress table in v16 schema", tables.contains("hifz_progress"))
      assertTrue("Expected personal_duas table in v16 schema", tables.contains("personal_duas"))
      assertTrue("Expected ayah_notes table in v16 schema", tables.contains("ayah_notes"))
      assertTrue("Expected khatmah_plans table in v16 schema", tables.contains("khatmah_plans"))
      assertTrue("Expected prayer_alarm_configs table in v16 schema", tables.contains("prayer_alarm_configs"))
      close()
    }

    // Open the v16 database through Room with every registered migration to verify identity hash & config.
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val roomDb = Room.databaseBuilder(
      context,
      NoorAzanDatabase::class.java,
      dbName,
    )
      .addMigrations(*allMigrations)
      .build()

    try {
      roomDb.openHelper.writableDatabase.apply {
        assertEquals(16, version)
      }
    } finally {
      roomDb.close()
      context.deleteDatabase(dbName)
    }
  }

  @Test
  fun registeredMigrations_formContiguousChainToVersion16() {
    val sorted = allMigrations.sortedBy { it.startVersion }
    assertEquals(11, sorted.first().startVersion)
    assertEquals(16, sorted.last().endVersion)
    for (i in 0 until sorted.lastIndex) {
      assertEquals(
        "Gap detected between migration ${sorted[i].startVersion}->${sorted[i].endVersion} " +
          "and ${sorted[i + 1].startVersion}->${sorted[i + 1].endVersion}",
        sorted[i].endVersion,
        sorted[i + 1].startVersion,
      )
    }
  }
}
