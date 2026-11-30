package com.taha.azanquran.data.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests for [GroupKhatmahRepository] room code validation,
 * Juz slot parsing, completion counting, and collaborative state transitions.
 */
class GroupKhatmahRepositoryTest {

  @Test
  fun normalizeRoomCode_trimsUppercasesFiltersAndCapsLength() {
    assertEquals("AB12CD34", GroupKhatmahRepository.normalizeRoomCode("  ab-12 cd_34  "))
    assertEquals("ABCDEFGHIJ", GroupKhatmahRepository.normalizeRoomCode("abcdefghijklmno"))
    assertEquals("", GroupKhatmahRepository.normalizeRoomCode("   ---!!!   "))
  }

  @Test
  fun isValidRoomCode_enforcesEightToTenUppercaseAlphanumeric() {
    assertFalse("6-char code must be rejected", GroupKhatmahRepository.isValidRoomCode("ABC123"))
    assertFalse("7-char code must be rejected", GroupKhatmahRepository.isValidRoomCode("ABC1234"))
    assertTrue("8-char code must be valid", GroupKhatmahRepository.isValidRoomCode("ABCD1234"))
    assertTrue("10-char code must be valid", GroupKhatmahRepository.isValidRoomCode("ABCDE12345"))
    assertFalse("11-char code must be rejected", GroupKhatmahRepository.isValidRoomCode("ABCDE123456"))
    assertFalse("Lowercase must be rejected", GroupKhatmahRepository.isValidRoomCode("abcd1234"))
    assertFalse("Symbols must be rejected", GroupKhatmahRepository.isValidRoomCode("ABCD-1234"))
  }

  @Test
  fun generateRoomCode_producesValidCodesWithinRange() {
    repeat(20) {
      val code8 = GroupKhatmahRepository.generateRoomCode(8)
      assertEquals(8, code8.length)
      assertTrue(GroupKhatmahRepository.isValidRoomCode(code8))

      val code10 = GroupKhatmahRepository.generateRoomCode(10)
      assertEquals(10, code10.length)
      assertTrue(GroupKhatmahRepository.isValidRoomCode(code10))
    }
  }

  @Test
  fun parseJuzSlots_returnsAll30SlotsWithParsedStates() {
    val rawMap: Map<String, Any?> = mapOf(
      "1" to mapOf(
        "status" to "CLAIMED",
        "uid" to "user-1",
        "name" to "Ahmad",
        "updatedAtMillis" to 12345L,
      ),
      "30" to mapOf(
        "status" to "completed",
        "uid" to "user-2",
        "name" to "Fatima",
        "updatedAtMillis" to 67890L,
      ),
    )

    val slots = GroupKhatmahRepository.parseJuzSlots(rawMap)
    assertEquals(30, slots.size)

    assertEquals(1, slots[0].juzNumber)
    assertEquals(KhatmahJuzState.CLAIMED, slots[0].status)
    assertEquals("user-1", slots[0].uid)
    assertEquals("Ahmad", slots[0].name)
    assertEquals(12345L, slots[0].updatedAtMillis)

    assertEquals(2, slots[1].juzNumber)
    assertEquals(KhatmahJuzState.AVAILABLE, slots[1].status)

    assertEquals(30, slots[29].juzNumber)
    assertEquals(KhatmahJuzState.COMPLETED, slots[29].status)
    assertEquals("user-2", slots[29].uid)
    assertEquals("Fatima", slots[29].name)
  }

  @Test
  fun computeCompletedCount_countsOnlyCompletedJuzWithin1To30() {
    val juzMap: Map<String, Map<String, Any>> = mapOf(
      "1" to mapOf("status" to "COMPLETED"),
      "2" to mapOf("status" to "CLAIMED"),
      "15" to mapOf("status" to "completed"),
      "31" to mapOf("status" to "COMPLETED"), // out of range, must be ignored
    )
    assertEquals(2, GroupKhatmahRepository.computeCompletedCount(juzMap))
  }

  @Test
  fun applyJuzTransition_enforcesOwnershipAndCompletionRules() {
    // 1. User A claims Juz 5
    val claimResult = GroupKhatmahRepository.applyJuzTransition(
      currentMap = emptyMap(),
      juzNumber = 5,
      action = JuzActionType.CLAIM,
      actorUid = "user-a",
      actorName = "Amina",
      ownerId = "owner-1",
      nowMillis = 1000L,
    )
    assertTrue(claimResult.isSuccess)
    val (afterClaim, completedAfterClaim) = claimResult.getOrThrow()
    assertEquals(0, completedAfterClaim)
    assertEquals("CLAIMED", afterClaim["5"]?.get("status"))
    assertEquals("user-a", afterClaim["5"]?.get("uid"))

    // 2. User B cannot claim Juz 5 while held by User A
    val conflictClaim = GroupKhatmahRepository.applyJuzTransition(
      currentMap = afterClaim,
      juzNumber = 5,
      action = JuzActionType.CLAIM,
      actorUid = "user-b",
      actorName = "Bilal",
      ownerId = "owner-1",
    )
    assertTrue(conflictClaim.isFailure)

    // 3. User A completes Juz 5
    val completeResult = GroupKhatmahRepository.applyJuzTransition(
      currentMap = afterClaim,
      juzNumber = 5,
      action = JuzActionType.COMPLETE,
      actorUid = "user-a",
      actorName = "Amina",
      ownerId = "owner-1",
      nowMillis = 2000L,
    )
    assertTrue(completeResult.isSuccess)
    val (afterComplete, completedCount) = completeResult.getOrThrow()
    assertEquals(1, completedCount)
    assertEquals("COMPLETED", afterComplete["5"]?.get("status"))

    // 4. Room owner can release Juz 5
    val ownerRelease = GroupKhatmahRepository.applyJuzTransition(
      currentMap = afterComplete,
      juzNumber = 5,
      action = JuzActionType.RELEASE,
      actorUid = "owner-1",
      actorName = "Owner",
      ownerId = "owner-1",
    )
    assertTrue(ownerRelease.isSuccess)
    val (afterRelease, completedAfterRelease) = ownerRelease.getOrThrow()
    assertEquals(0, completedAfterRelease)
    assertFalse(afterRelease.containsKey("5"))

    // 5. Invalid Juz number fails
    val invalidJuz = GroupKhatmahRepository.applyJuzTransition(
      currentMap = emptyMap(),
      juzNumber = 0,
      action = JuzActionType.CLAIM,
      actorUid = "user-a",
      actorName = "Amina",
      ownerId = "owner-1",
    )
    assertTrue(invalidJuz.isFailure)
  }
}
