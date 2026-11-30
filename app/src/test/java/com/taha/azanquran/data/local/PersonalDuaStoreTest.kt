package com.taha.azanquran.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Verifies [PersonalDuaStore] cold-start concurrent mutation merging so adding, toggling,
 * or deleting a dua before the initial async disk load completes never wipes existing disk duas.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PersonalDuaStoreTest {

  private lateinit var context: Context
  private lateinit var storageFile: File

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    PersonalDuaStore.resetForTest()
    storageFile = File(context.filesDir, "personal_duas.json")
    if (storageFile.exists()) {
      storageFile.delete()
    }
  }

  private fun seedDiskDuas(vararg duas: PersonalDuaEntry) {
    val arr = JSONArray()
    duas.forEach { d ->
      arr.put(
        JSONObject()
          .put("id", d.id)
          .put("title", d.title)
          .put("body", d.body)
          .put("category", d.category.key)
          .put("answered", d.isAnswered)
          .put("createdAt", d.createdAtMillis)
      )
    }
    storageFile.parentFile?.mkdirs()
    storageFile.writeText(arr.toString())
  }

  @Test
  fun coldStartAddBeforeLoadCompletes_mergesWithExistingDiskDuas() = runBlocking {
    val existing1 = PersonalDuaEntry(
      id = "disk-1",
      title = "Family",
      body = "O Allah bless my family",
      category = PersonalDuaCategory.FAMILY,
      isAnswered = false,
      createdAtMillis = 1_700_000_001_000L,
    )
    val existing2 = PersonalDuaEntry(
      id = "disk-2",
      title = "Guidance",
      body = "Guide us to the straight path",
      category = PersonalDuaCategory.GUIDANCE,
      isAnswered = true,
      createdAtMillis = 1_700_000_002_000L,
    )
    seedDiskDuas(existing1, existing2)

    // Cold-start mutation on the Main thread (Robolectric test thread is Main looper thread)
    val added = PersonalDuaStore.addOrUpdateDua(
      context = context,
      title = "Health",
      body = "Grant us good health",
      category = PersonalDuaCategory.HEALTH,
    )

    PersonalDuaStore.awaitPendingIoForTest()

    val inMemory = PersonalDuaStore.listDuas(context)
    assertEquals("Expected all 3 duas after cold-start merge", 3, inMemory.size)
    assertEquals(added.id, inMemory.first().id)
    assertTrue(inMemory.any { it.id == "disk-1" && it.body == "O Allah bless my family" })
    assertTrue(inMemory.any { it.id == "disk-2" && it.isAnswered })

    // Verify merged snapshot was persisted back to disk
    val persistedJson = JSONArray(storageFile.readText())
    assertEquals("Merged snapshot on disk must contain all 3 duas", 3, persistedJson.length())
  }

  @Test
  fun coldStartDeleteAndToggleBeforeLoadCompletes_applyCleanlyToDiskDuas() = runBlocking {
    val keepDua = PersonalDuaEntry(
      id = "disk-keep",
      title = "Keep",
      body = "Keep this dua",
      category = PersonalDuaCategory.GENERAL,
      isAnswered = false,
      createdAtMillis = 1_700_000_010_000L,
    )
    val deleteDua = PersonalDuaEntry(
      id = "disk-delete",
      title = "Delete",
      body = "Delete this dua",
      category = PersonalDuaCategory.PROVISION,
      isAnswered = false,
      createdAtMillis = 1_700_000_020_000L,
    )
    seedDiskDuas(keepDua, deleteDua)

    // Trigger cold-start mutations before initial disk load completes
    PersonalDuaStore.deleteDua(context, "disk-delete")
    PersonalDuaStore.toggleAnswered(context, "disk-keep")

    PersonalDuaStore.awaitPendingIoForTest()

    val result = PersonalDuaStore.listDuas(context)
    assertEquals(1, result.size)
    assertEquals("disk-keep", result.single().id)
    assertTrue("Pending toggleAnswered should have been applied to disk dua", result.single().isAnswered)
    assertFalse(result.any { it.id == "disk-delete" })

    val persistedJson = JSONArray(storageFile.readText())
    assertEquals(1, persistedJson.length())
    assertEquals("disk-keep", persistedJson.getJSONObject(0).getString("id"))
    assertTrue(persistedJson.getJSONObject(0).getBoolean("answered"))
  }
}
