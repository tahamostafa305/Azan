package com.taha.azanquran.data.local

import android.content.Context
import android.os.Looper
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class PersonalDuaCategory(
  val key: String,
  val titleAr: String,
  val titleEn: String,
) {
  FAMILY("FAMILY", "الأهل والذرية", "Family"),
  PROVISION("PROVISION", "الرزق والبركة", "Provision"),
  HEALTH("HEALTH", "الصحة والعافية", "Health"),
  GUIDANCE("GUIDANCE", "الهداية والتوفيق", "Guidance"),
  DECEASED("DECEASED", "للمتوفين", "Deceased"),
  GENERAL("GENERAL", "أدعية عامة", "General");

  companion object {
    fun fromKey(key: String?): PersonalDuaCategory =
      entries.firstOrNull {
        it.key.equals(key, ignoreCase = true) ||
          it.titleAr.equals(key, ignoreCase = true) ||
          it.titleEn.equals(key, ignoreCase = true)
      } ?: GENERAL
  }
}

data class PersonalDuaEntry(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val body: String,
  val category: PersonalDuaCategory = PersonalDuaCategory.GENERAL,
  val isAnswered: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Local personal Duas store mirrored into Room's unified `personal_duas` table
 * (`UnifiedUserContentDao`) for unified backup/restore and cloud sync.
 * Avoids blocking the Main thread on disk I/O, uses atomic temp-file + rename writes,
 * and serializes all Room mirror operations in FIFO order.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object PersonalDuaStore {

  private const val FILE_NAME = "personal_duas.json"
  private val lock = Any()
  private val fileIoLock = Any()
  private val serialIo = Dispatchers.IO.limitedParallelism(1)
  private val ioScope = CoroutineScope(SupervisorJob() + serialIo)
  private val _duasFlow = MutableStateFlow<List<PersonalDuaEntry>>(emptyList())
  private val importGeneration = AtomicLong(0L)
  private var loadedPath: String? = null
  private var loadingPath: String? = null
  private val pendingUpserts = LinkedHashMap<String, PersonalDuaEntry>()
  private val pendingDeletions = mutableSetOf<String>()
  private val pendingToggleAnswered = mutableSetOf<String>()

  internal fun resetForTest() {
    synchronized(lock) {
      importGeneration.incrementAndGet()
      _duasFlow.value = emptyList()
      loadedPath = null
      loadingPath = null
      pendingUpserts.clear()
      pendingDeletions.clear()
      pendingToggleAnswered.clear()
    }
  }

  internal suspend fun awaitPendingIoForTest() {
    withContext(serialIo) { }
  }

  fun observeDuas(context: Context): StateFlow<List<PersonalDuaEntry>> {
    ensureLoaded(context)
    return _duasFlow.asStateFlow()
  }

  fun listDuas(context: Context): List<PersonalDuaEntry> {
    ensureLoaded(context)
    return _duasFlow.value
  }

  fun addOrUpdateDua(
    context: Context,
    title: String,
    body: String,
    category: PersonalDuaCategory,
    existingId: String? = null,
  ): PersonalDuaEntry {
    ensureLoaded(context)
    val appCtx = context.applicationContext
    val cleanTitle = title.trim()
    val cleanBody = body.trim()
    val snapshot: List<PersonalDuaEntry>
    val capturedGen: Long
    val shouldPersistNow: Boolean
    val entry = synchronized(lock) {
      capturedGen = importGeneration.get()
      val current = _duasFlow.value.toMutableList()
      val existingIndex = existingId?.let { id -> current.indexOfFirst { it.id == id } } ?: -1
      val result = if (existingIndex >= 0) {
        current[existingIndex].copy(
          title = cleanTitle,
          body = cleanBody,
          category = category,
        ).also { current[existingIndex] = it }
      } else {
        PersonalDuaEntry(
          title = cleanTitle,
          body = cleanBody,
          category = category,
        ).also { current.add(0, it) }
      }
      val isLoaded = loadedPath == storageFile(appCtx).absolutePath
      if (!isLoaded) {
        pendingDeletions.remove(result.id)
        pendingToggleAnswered.remove(result.id)
        pendingUpserts[result.id] = result
      }
      shouldPersistNow = isLoaded
      _duasFlow.value = current
      snapshot = current.toList()
      result
    }
    if (shouldPersistNow) {
      persistAndMirrorAsync(appCtx, snapshot, capturedGen)
    }
    return entry
  }

  fun toggleAnswered(context: Context, id: String) {
    ensureLoaded(context)
    val appCtx = context.applicationContext
    val capturedGen: Long
    val shouldPersistNow: Boolean
    val snapshot = synchronized(lock) {
      capturedGen = importGeneration.get()
      val updated = _duasFlow.value.map {
        if (it.id == id) it.copy(isAnswered = !it.isAnswered) else it
      }
      val isLoaded = loadedPath == storageFile(appCtx).absolutePath
      if (!isLoaded) {
        val pending = pendingUpserts[id]
        if (pending != null) {
          pendingUpserts[id] = pending.copy(isAnswered = !pending.isAnswered)
        } else if (id !in pendingDeletions) {
          if (!pendingToggleAnswered.remove(id)) {
            pendingToggleAnswered.add(id)
          }
        }
      }
      shouldPersistNow = isLoaded
      _duasFlow.value = updated
      updated
    }
    if (shouldPersistNow) {
      persistAndMirrorAsync(appCtx, snapshot, capturedGen)
    }
  }

  fun deleteDua(context: Context, id: String) {
    ensureLoaded(context)
    val appCtx = context.applicationContext
    val capturedGen: Long
    val shouldPersistNow: Boolean
    val snapshot = synchronized(lock) {
      capturedGen = importGeneration.get()
      val updated = _duasFlow.value.filterNot { it.id == id }
      val isLoaded = loadedPath == storageFile(appCtx).absolutePath
      if (!isLoaded) {
        pendingUpserts.remove(id)
        pendingToggleAnswered.remove(id)
        pendingDeletions.add(id)
      }
      shouldPersistNow = isLoaded
      _duasFlow.value = updated
      updated
    }
    if (shouldPersistNow) {
      persistAndMirrorAsync(appCtx, snapshot, capturedGen)
    }
  }

  internal fun importFromEntities(context: Context, entities: List<PersonalDuaEntity>) {
    val appCtx = context.applicationContext
    val path = storageFile(appCtx).absolutePath
    val snapshot: List<PersonalDuaEntry>
    val capturedGen: Long
    synchronized(lock) {
      capturedGen = importGeneration.incrementAndGet()
      val seen = HashSet<String>()
      val replaced = mutableListOf<PersonalDuaEntry>()
      entities.forEach { entity ->
        val cleanTitle = entity.title.trim()
        val cleanBody = entity.content.trim()
        if (cleanBody.isNotBlank() && seen.add("$cleanTitle|$cleanBody")) {
          replaced.add(
            PersonalDuaEntry(
              title = cleanTitle,
              body = cleanBody,
              category = PersonalDuaCategory.fromKey(entity.category),
              isAnswered = entity.isAnswered,
              createdAtMillis = entity.updatedAt,
            )
          )
        }
      }
      _duasFlow.value = replaced
      loadedPath = path
      loadingPath = null
      pendingUpserts.clear()
      pendingDeletions.clear()
      pendingToggleAnswered.clear()
      snapshot = replaced.toList()
    }
    if (isMainThread()) {
      ioScope.launch {
        if (importGeneration.get() == capturedGen) {
          writeSnapshotAtomically(appCtx, snapshot)
        }
      }
    } else {
      writeSnapshotAtomically(appCtx, snapshot)
    }
  }

  private fun persistAndMirrorAsync(
    appCtx: Context,
    list: List<PersonalDuaEntry>,
    capturedGen: Long,
  ) {
    ioScope.launch {
      if (importGeneration.get() != capturedGen) return@launch
      writeSnapshotAtomically(appCtx, list)
      mirrorToRoom(appCtx, list, capturedGen)
    }
  }

  private suspend fun mirrorToRoom(
    appCtx: Context,
    list: List<PersonalDuaEntry>,
    capturedGen: Long,
  ) {
    runCatching {
      if (importGeneration.get() != capturedGen) return@runCatching
      val entities = list.map { d ->
        PersonalDuaEntity(
          title = d.title,
          content = d.body,
          category = d.category.key,
          isAnswered = d.isAnswered,
          updatedAt = d.createdAtMillis,
        )
      }
      NoorAzanDatabase.getInstance(appCtx).unifiedUserContentDao().replaceAllDuas(entities)
    }
  }

  private fun mergeLoadedWithPendingLocked(
    loaded: List<PersonalDuaEntry>,
  ): Pair<List<PersonalDuaEntry>, Boolean> {
    val hadPending =
      pendingUpserts.isNotEmpty() || pendingDeletions.isNotEmpty() || pendingToggleAnswered.isNotEmpty()
    if (!hadPending) {
      return loaded to false
    }
    val loadedIds = HashSet<String>(loaded.size)
    val mergedExisting = mutableListOf<PersonalDuaEntry>()
    for (entry in loaded) {
      loadedIds.add(entry.id)
      if (entry.id in pendingDeletions) continue
      val upserted = pendingUpserts[entry.id]
      when {
        upserted != null -> mergedExisting.add(upserted)
        entry.id in pendingToggleAnswered -> mergedExisting.add(entry.copy(isAnswered = !entry.isAnswered))
        else -> mergedExisting.add(entry)
      }
    }
    val newFromFlow = _duasFlow.value.filter {
      it.id in pendingUpserts && it.id !in loadedIds && it.id !in pendingDeletions
    }
    val coveredNewIds = newFromFlow.mapTo(HashSet()) { it.id }
    val extraNew = pendingUpserts.values
      .filter { it.id !in loadedIds && it.id !in pendingDeletions && it.id !in coveredNewIds }
      .reversed()
    pendingUpserts.clear()
    pendingDeletions.clear()
    pendingToggleAnswered.clear()
    return (newFromFlow + extraNew + mergedExisting) to true
  }

  private fun isMainThread(): Boolean =
    runCatching { Looper.getMainLooper()?.thread === Thread.currentThread() }.getOrDefault(false)

  private fun storageFile(context: Context): File =
    File(context.applicationContext.filesDir, FILE_NAME)

  private fun ensureLoaded(context: Context) {
    val appCtx = context.applicationContext
    val file = storageFile(appCtx)
    val path = file.absolutePath
    val shouldLoadAsync: Boolean
    synchronized(lock) {
      if (loadedPath == path) return
      if (isMainThread()) {
        if (loadingPath == path) return
        loadingPath = path
        shouldLoadAsync = true
      } else {
        shouldLoadAsync = false
      }
    }

    if (shouldLoadAsync) {
      val startGen = importGeneration.get()
      ioScope.launch {
        val loaded = readFromDisk(file)
        var mergedToPersist: List<PersonalDuaEntry>? = null
        synchronized(lock) {
          if (importGeneration.get() != startGen || loadedPath == path) {
            if (loadingPath == path) loadingPath = null
            return@synchronized
          }
          val (merged, hadPending) = mergeLoadedWithPendingLocked(loaded)
          _duasFlow.value = merged
          loadedPath = path
          loadingPath = null
          if (hadPending) {
            mergedToPersist = merged
          }
        }
        val toPersist = mergedToPersist
        if (toPersist != null && importGeneration.get() == startGen) {
          writeSnapshotAtomically(appCtx, toPersist)
          mirrorToRoom(appCtx, toPersist, startGen)
        }
      }
    } else {
      val startGen = importGeneration.get()
      val loaded = readFromDisk(file)
      var mergedToPersist: List<PersonalDuaEntry>? = null
      synchronized(lock) {
        if (loadedPath == path) return
        val (merged, hadPending) = mergeLoadedWithPendingLocked(loaded)
        _duasFlow.value = merged
        loadedPath = path
        loadingPath = null
        if (hadPending) {
          mergedToPersist = merged
        }
      }
      val toPersist = mergedToPersist
      if (toPersist != null) {
        persistAndMirrorAsync(appCtx, toPersist, startGen)
      }
    }
  }

  private fun readFromDisk(file: File): List<PersonalDuaEntry> = synchronized(fileIoLock) {
    val loaded = mutableListOf<PersonalDuaEntry>()
    if (file.exists() && file.isFile) {
      runCatching {
        val arr = JSONArray(file.readText())
        for (i in 0 until arr.length()) {
          val obj = arr.optJSONObject(i) ?: continue
          val id = obj.optString("id", "")
          val title = obj.optString("title", "")
          val body = obj.optString("body", "")
          if (id.isNotBlank() && body.isNotBlank()) {
            loaded.add(
              PersonalDuaEntry(
                id = id,
                title = title,
                body = body,
                category = PersonalDuaCategory.fromKey(obj.optString("category")),
                isAnswered = obj.optBoolean("answered", false),
                createdAtMillis = obj.optLong("createdAt", System.currentTimeMillis()),
              )
            )
          }
        }
      }
    }
    loaded
  }

  private fun writeSnapshotAtomically(context: Context, list: List<PersonalDuaEntry>) {
    synchronized(fileIoLock) {
      runCatching {
        val arr = JSONArray()
        list.forEach { d ->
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
        val target = storageFile(context)
        val parent = target.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val tmp = File(parent ?: context.applicationContext.filesDir, "${target.name}.tmp")
        val bytes = arr.toString().toByteArray(Charsets.UTF_8)
        FileOutputStream(tmp).use { fos ->
          fos.write(bytes)
          fos.flush()
          runCatching { fos.fd.sync() }
        }
        if (!tmp.renameTo(target)) {
          tmp.copyTo(target, overwrite = true)
          tmp.delete()
        }
      }
    }
  }
}
