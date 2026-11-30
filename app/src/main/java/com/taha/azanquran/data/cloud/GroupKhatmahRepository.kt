package com.taha.azanquran.data.cloud

import android.content.Context
import androidx.annotation.Keep
import com.taha.azanquran.R
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

enum class KhatmahJuzState {
  AVAILABLE,
  CLAIMED,
  COMPLETED,
}

enum class JuzActionType {
  CLAIM,
  COMPLETE,
  RELEASE,
}

data class KhatmahJuzSlot(
  val juzNumber: Int,
  val status: KhatmahJuzState = KhatmahJuzState.AVAILABLE,
  val uid: String = "",
  val name: String = "",
  val updatedAtMillis: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class GroupKhatmahRoom(
  val roomCode: String = "",
  val title: String = "",
  val ownerId: String = "",
  val ownerName: String = "",
  val memberUids: List<String> = emptyList(),
  val juzStatuses: Map<String, Map<String, Any>> = emptyMap(),
  val completedCount: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun parsedSlots(): List<KhatmahJuzSlot> = GroupKhatmahRepository.parseJuzSlots(juzStatuses)
}

/**
 * Real-time collaborative 30-Juz Group Khatmah Rooms backed by Firebase Firestore.
 * Requires Google Sign-In via Credential Manager; adheres strictly to firestore.rules.
 */
object GroupKhatmahRepository {

  private const val COLLECTION = "khatmah_rooms"
  private const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
  private val ROOM_CODE_REGEX = Regex("^[A-Z0-9]{8,10}$")
  private val random = SecureRandom()

  fun normalizeRoomCode(raw: String): String =
    raw.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(10)

  fun isValidRoomCode(code: String): Boolean = ROOM_CODE_REGEX.matches(code)

  fun generateRoomCode(length: Int = 8): String {
    val safeLen = length.coerceIn(8, 10)
    return buildString(safeLen) {
      repeat(safeLen) {
        append(CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)])
      }
    }
  }

  fun parseJuzSlots(rawMap: Map<String, Any?>): List<KhatmahJuzSlot> {
    return (1..30).map { juz ->
      val entry = rawMap[juz.toString()] as? Map<*, *>
      if (entry == null) {
        KhatmahJuzSlot(juzNumber = juz, status = KhatmahJuzState.AVAILABLE)
      } else {
        val statusStr = (entry["status"] as? String)?.uppercase().orEmpty()
        val state = when (statusStr) {
          "COMPLETED" -> KhatmahJuzState.COMPLETED
          "CLAIMED" -> KhatmahJuzState.CLAIMED
          else -> KhatmahJuzState.AVAILABLE
        }
        KhatmahJuzSlot(
          juzNumber = juz,
          status = state,
          uid = (entry["uid"] as? String).orEmpty(),
          name = (entry["name"] as? String).orEmpty(),
          updatedAtMillis = (entry["updatedAtMillis"] as? Number)?.toLong() ?: 0L,
        )
      }
    }
  }

  fun computeCompletedCount(juzMap: Map<String, Map<String, Any>>): Int {
    var count = 0
    for (juz in 1..30) {
      val entry = juzMap[juz.toString()] ?: continue
      val status = (entry["status"] as? String)?.uppercase()
      if (status == "COMPLETED") count++
    }
    return count.coerceIn(0, 30)
  }

  /**
   * Pure state transition helper for a Juz slot (1..30).
   * Enforces safe collaborative rules:
   * - CLAIM: only if unassigned OR already held by actorUid
   * - COMPLETE: marks COMPLETED for actorUid (if unassigned or held by actorUid, or room owner)
   * - RELEASE: frees the slot only if held by actorUid or the room owner
   */
  fun applyJuzTransition(
    currentMap: Map<String, Map<String, Any>>,
    juzNumber: Int,
    action: JuzActionType,
    actorUid: String,
    actorName: String,
    ownerId: String,
    nowMillis: Long = System.currentTimeMillis(),
  ): Result<Pair<Map<String, Map<String, Any>>, Int>> {
    if (juzNumber !in 1..30) {
      return Result.failure(IllegalArgumentException("Juz must be between 1 and 30"))
    }
    if (actorUid.isBlank()) {
      return Result.failure(IllegalStateException("User must be signed in"))
    }
    val key = juzNumber.toString()
    val updated = currentMap.mapValues { (_, v) -> v.toMutableMap() }.toMutableMap()
    val existing = updated[key]
    val existingUid = existing?.get("uid") as? String ?: ""
    val existingStatus = (existing?.get("status") as? String)?.uppercase() ?: "AVAILABLE"
    val isActorOwner = actorUid == ownerId
    val safeName = actorName.trim().ifBlank { "Member" }.take(60)

    when (action) {
      JuzActionType.CLAIM -> {
        if (existing != null && existingStatus != "AVAILABLE" && existingUid.isNotBlank() && existingUid != actorUid) {
          return Result.failure(IllegalStateException("Juz $juzNumber is already assigned to another member."))
        }
        updated[key] = mutableMapOf(
          "status" to "CLAIMED",
          "uid" to actorUid,
          "name" to safeName,
          "updatedAtMillis" to nowMillis,
        )
      }
      JuzActionType.COMPLETE -> {
        if (existing != null && existingUid.isNotBlank() && existingUid != actorUid && !isActorOwner) {
          return Result.failure(IllegalStateException("Only the assigned reader or room creator can complete Juz $juzNumber."))
        }
        val finalUid = if (existingUid.isNotBlank()) existingUid else actorUid
        val finalName = (existing?.get("name") as? String)?.takeIf { it.isNotBlank() } ?: safeName
        updated[key] = mutableMapOf(
          "status" to "COMPLETED",
          "uid" to finalUid,
          "name" to finalName,
          "updatedAtMillis" to nowMillis,
        )
      }
      JuzActionType.RELEASE -> {
        if (existing != null && existingUid.isNotBlank() && existingUid != actorUid && !isActorOwner) {
          return Result.failure(IllegalStateException("Only the assigned reader or room creator can release Juz $juzNumber."))
        }
        updated.remove(key)
      }
    }

    val cleanMap = updated.mapValues { (_, v) -> v.toMap() }
    val completed = computeCompletedCount(cleanMap)
    return Result.success(cleanMap to completed)
  }

  private fun getDbOrNull(context: Context): FirebaseFirestore? {
    val appCtx = context.applicationContext
    if (runCatching { FirebaseApp.getApps(appCtx).isEmpty() }.getOrDefault(true)) {
      return null
    }
    return runCatching {
      val dbId = appCtx.getString(R.string.firestore_database_id)
      FirebaseFirestore.getInstance(dbId)
    }.getOrNull()
  }

  private fun requireSignedInUid(): Pair<String, String> {
    val user = FirebaseAuth.getInstance().currentUser
      ?: throw IllegalStateException("Google Sign-In is required for Cloud Group Khatmah.")
    val uid = user.uid.takeIf { it.isNotBlank() }
      ?: throw IllegalStateException("Authenticated user UID is missing.")
    val name = user.displayName?.trim()?.takeIf { it.isNotBlank() }
      ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
      ?: "Member"
    return uid to name.take(60)
  }

  private fun DocumentSnapshot.toKhatmahRoomOrNull(): GroupKhatmahRoom? {
    if (!exists()) return null
    val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
    val code = (data["roomCode"] as? String) ?: id
    val title = (data["title"] as? String).orEmpty()
    val ownerId = (data["ownerId"] as? String).orEmpty()
    val ownerName = (data["ownerName"] as? String).orEmpty()
    val memberUids = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    val rawJuz = (data["juzStatuses"] as? Map<*, *>)?.entries?.mapNotNull { (k, v) ->
      val key = k as? String ?: return@mapNotNull null
      val valueMap = (v as? Map<*, *>)?.entries?.mapNotNull { (ik, iv) ->
        val ikStr = ik as? String ?: return@mapNotNull null
        val ivVal = iv ?: return@mapNotNull null
        ikStr to ivVal
      }?.toMap() ?: return@mapNotNull null
      key to valueMap
    }?.toMap() ?: emptyMap()
    val completedCount = (data["completedCount"] as? Number)?.toInt()?.coerceIn(0, 30)
      ?: computeCompletedCount(rawJuz)
    return GroupKhatmahRoom(
      roomCode = code,
      title = title,
      ownerId = ownerId,
      ownerName = ownerName,
      memberUids = memberUids,
      juzStatuses = rawJuz,
      completedCount = completedCount,
      createdAt = data["createdAt"] as? Timestamp,
      updatedAt = data["updatedAt"] as? Timestamp,
    )
  }

  /**
   * Observes all Group Khatmah rooms the signed-in user belongs to.
   * Query strictly matches `allow list: request.auth.uid in resource.data.memberUids`.
   */
  fun observeJoinedRooms(context: Context, userId: String): Flow<List<GroupKhatmahRoom>> {
    if (userId.isBlank()) return flowOf(emptyList())
    val db = getDbOrNull(context) ?: return flowOf(emptyList())
    val query = db.collection(COLLECTION).whereArrayContains("memberUids", userId)

    return callbackFlow {
      val listener = query.addSnapshotListener { snapshot, error ->
        if (error != null) {
          close(handleFirestoreError(error, OperationType.LIST, COLLECTION))
          return@addSnapshotListener
        }
        val rooms = snapshot?.documents
          ?.mapNotNull { doc -> runCatching { doc.toKhatmahRoomOrNull() }.getOrNull() }
          ?.sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
          ?: emptyList()
        trySend(rooms)
      }
      awaitClose { listener.remove() }
    }
  }

  fun observeRoom(context: Context, roomCode: String): Flow<GroupKhatmahRoom?> {
    val cleanCode = normalizeRoomCode(roomCode)
    if (!isValidRoomCode(cleanCode)) return flowOf(null)
    val db = getDbOrNull(context) ?: return flowOf(null)
    val path = "$COLLECTION/$cleanCode"
    val docRef = db.collection(COLLECTION).document(cleanCode)

    return callbackFlow {
      val listener = docRef.addSnapshotListener { snapshot, error ->
        if (error != null) {
          close(handleFirestoreError(error, OperationType.GET, path))
          return@addSnapshotListener
        }
        trySend(runCatching { snapshot?.toKhatmahRoomOrNull() }.getOrNull())
      }
      awaitClose { listener.remove() }
    }
  }

  suspend fun createRoom(
    context: Context,
    title: String,
    initialJuzClaim: Int? = null,
  ): Result<GroupKhatmahRoom> = withContext(Dispatchers.IO) {
    val db = getDbOrNull(context)
      ?: return@withContext Result.failure(IllegalStateException("Cloud services are not configured."))
    var lastPath = COLLECTION
    try {
      val (uid, name) = requireSignedInUid()
      val cleanTitle = title.trim().ifBlank { "Family Khatmah" }.take(80)
      val code = generateRoomCode(8)
      lastPath = "$COLLECTION/$code"
      val now = System.currentTimeMillis()
      val initialJuzStatuses: Map<String, Map<String, Any>> = if (initialJuzClaim != null && initialJuzClaim in 1..30) {
        mapOf(
          initialJuzClaim.toString() to mapOf(
            "status" to "CLAIMED",
            "uid" to uid,
            "name" to name,
            "updatedAtMillis" to now,
          )
        )
      } else {
        emptyMap()
      }

      val payload = mapOf(
        "roomCode" to code,
        "title" to cleanTitle,
        "ownerId" to uid,
        "ownerName" to name,
        "memberUids" to listOf(uid),
        "juzStatuses" to initialJuzStatuses,
        "completedCount" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

      db.collection(COLLECTION).document(code).set(payload).await()
      Result.success(
        GroupKhatmahRoom(
          roomCode = code,
          title = cleanTitle,
          ownerId = uid,
          ownerName = name,
          memberUids = listOf(uid),
          juzStatuses = initialJuzStatuses,
          completedCount = 0,
        )
      )
    } catch (ce: CancellationException) {
      val cause = ce.cause
      if (cause is Exception) {
        handleFirestoreError(cause, OperationType.CREATE, lastPath)
        return@withContext Result.failure(cause)
      }
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, lastPath)
      Result.failure(e)
    }
  }

  suspend fun joinRoomByCode(context: Context, rawRoomCode: String): Result<GroupKhatmahRoom> =
    withContext(Dispatchers.IO) {
      val code = normalizeRoomCode(rawRoomCode)
      if (!isValidRoomCode(code)) {
        return@withContext Result.failure(
          IllegalArgumentException("Room code must be 8-10 letters or numbers.")
        )
      }
      val db = getDbOrNull(context)
        ?: return@withContext Result.failure(IllegalStateException("Cloud services are not configured."))
      val path = "$COLLECTION/$code"
      val docRef = db.collection(COLLECTION).document(code)

      try {
        val (uid, _) = requireSignedInUid()
        val room = db.runTransaction { tx ->
          val snap = tx.get(docRef)
          val current = snap.toKhatmahRoomOrNull()
            ?: throw IllegalStateException("Khatmah room $code was not found.")
          val updatedMembers = if (uid in current.memberUids) {
            current.memberUids
          } else {
            if (current.memberUids.size >= 50) {
              throw IllegalStateException("This Khatmah room has reached the 50-member limit.")
            }
            current.memberUids + uid
          }
          if (uid !in current.memberUids) {
            tx.update(
              docRef,
              mapOf(
                "memberUids" to updatedMembers,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          current.copy(memberUids = updatedMembers)
        }.await()
        Result.success(room)
      } catch (ce: CancellationException) {
        val cause = ce.cause
        if (cause is Exception) {
          handleFirestoreError(cause, OperationType.UPDATE, path)
          return@withContext Result.failure(cause)
        }
        throw ce
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, path)
        Result.failure(e)
      }
    }

  suspend fun updateJuzSlot(
    context: Context,
    roomCode: String,
    juzNumber: Int,
    action: JuzActionType,
  ): Result<Unit> = withContext(Dispatchers.IO) {
    val code = normalizeRoomCode(roomCode)
    if (!isValidRoomCode(code) || juzNumber !in 1..30) {
      return@withContext Result.failure(IllegalArgumentException("Invalid room code or Juz number."))
    }
    val db = getDbOrNull(context)
      ?: return@withContext Result.failure(IllegalStateException("Cloud services are not configured."))
    val path = "$COLLECTION/$code"
    val docRef = db.collection(COLLECTION).document(code)

    try {
      val (uid, name) = requireSignedInUid()
      db.runTransaction { tx ->
        val snap = tx.get(docRef)
        val current = snap.toKhatmahRoomOrNull()
          ?: throw IllegalStateException("Khatmah room $code no longer exists.")

        val updatedMembers = if (uid in current.memberUids) {
          current.memberUids
        } else {
          if (current.memberUids.size >= 50) {
            throw IllegalStateException("This Khatmah room has reached the 50-member limit.")
          }
          current.memberUids + uid
        }

        val transition = applyJuzTransition(
          currentMap = current.juzStatuses,
          juzNumber = juzNumber,
          action = action,
          actorUid = uid,
          actorName = name,
          ownerId = current.ownerId,
        ).getOrThrow()

        tx.update(
          docRef,
          mapOf(
            "memberUids" to updatedMembers,
            "juzStatuses" to transition.first,
            "completedCount" to transition.second,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (ce: CancellationException) {
      val cause = ce.cause
      if (cause is Exception) {
        handleFirestoreError(cause, OperationType.UPDATE, path)
        return@withContext Result.failure(cause)
      }
      throw ce
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteRoom(context: Context, roomCode: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      val code = normalizeRoomCode(roomCode)
      if (!isValidRoomCode(code)) {
        return@withContext Result.failure(IllegalArgumentException("Invalid room code."))
      }
      val db = getDbOrNull(context)
        ?: return@withContext Result.failure(IllegalStateException("Cloud services are not configured."))
      val path = "$COLLECTION/$code"
      try {
        val (uid, _) = requireSignedInUid()
        val snap = db.collection(COLLECTION).document(code).get().await()
        val room = snap.toKhatmahRoomOrNull()
          ?: return@withContext Result.success(Unit)
        if (room.ownerId != uid) {
          return@withContext Result.failure(IllegalStateException("Only the room creator can delete this room."))
        }
        db.collection(COLLECTION).document(code).delete().await()
        Result.success(Unit)
      } catch (ce: CancellationException) {
        val cause = ce.cause
        if (cause is Exception) {
          handleFirestoreError(cause, OperationType.DELETE, path)
          return@withContext Result.failure(cause)
        }
        throw ce
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, path)
        Result.failure(e)
      }
    }
}
