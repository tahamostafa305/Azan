package com.taha.azanquran.data.local

import android.content.Context
import android.os.Looper
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

data class AyahNoteEntry(
  val surahNumber: Int,
  val ayahNumber: Int,
  val noteText: String,
  val updatedAtMillis: Long = System.currentTimeMillis(),
) {
  val key: String get() = "${surahNumber}_${ayahNumber}"
}

/**
 * Thread-safe personal Quran Ayah reflections & study notes store.
 * Maintains immediate synchronous UI reactivity without blocking the Main thread on disk I/O,
 * persists JSON via atomic temp-file + rename, and serializes Room mirroring in FIFO order.
 */
@OptIn(ExperimentalCoroutinesApi::class)
object AyahNotesStore {

  private const val FILE_NAME = "ayah_notes.json"
  private val lock = Any()
  private val fileIoLock = Any()
  private val serialIo = Dispatchers.IO.limitedParallelism(1)
  private val ioScope = CoroutineScope(SupervisorJob() + serialIo)
  private val _notesFlow = MutableStateFlow<Map<String, AyahNoteEntry>>(emptyMap())
  private val importGeneration = AtomicLong(0L)
  private var loadedForPath: String? = null
  private var loadingForPath: String? = null
  private val pendingMutatedKeys = mutableSetOf<String>()

  fun observeNotes(context: Context): StateFlow<Map<String, AyahNoteEntry>> {
    ensureLoaded(context)
    return _notesFlow.asStateFlow()
  }

  fun getNote(context: Context, surahNumber: Int, ayahNumber: Int): String {
    ensureLoaded(context)
    return _notesFlow.value["${surahNumber}_${ayahNumber}"]?.noteText.orEmpty()
  }

  fun saveNote(
    context: Context,
    surahNumber: Int,
    ayahNumber: Int,
    noteText: String,
  ) {
    ensureLoaded(context)
    val appCtx = context.applicationContext
    val clean = noteText.trim()
    val key = "${surahNumber}_${ayahNumber}"
    val now = System.currentTimeMillis()
    val capturedGen: Long
    val snapshot: Map<String, AyahNoteEntry>
    synchronized(lock) {
      capturedGen = importGeneration.get()
      val updated = _notesFlow.value.toMutableMap()
      if (clean.isEmpty()) {
        updated.remove(key)
      } else {
        updated[key] = AyahNoteEntry(
          surahNumber = surahNumber,
          ayahNumber = ayahNumber,
          noteText = clean,
          updatedAtMillis = now,
        )
      }
      if (loadedForPath != storageFile(appCtx).absolutePath) {
        pendingMutatedKeys.add(key)
      }
      _notesFlow.value = updated
      snapshot = LinkedHashMap(updated)
    }

    ioScope.launch {
      if (importGeneration.get() != capturedGen) return@launch
      writeSnapshotAtomically(appCtx, snapshot)
      runCatching {
        if (importGeneration.get() != capturedGen) return@runCatching
        val dao = NoorAzanDatabase.getInstance(appCtx).unifiedUserContentDao()
        if (clean.isEmpty()) {
          dao.deleteNote(surahNumber, ayahNumber)
        } else {
          dao.upsertNote(
            AyahNoteEntity(
              surahNumber = surahNumber,
              ayahNumber = ayahNumber,
              noteText = clean,
              updatedAt = now,
            )
          )
        }
      }
    }
  }

  fun deleteNote(context: Context, surahNumber: Int, ayahNumber: Int) {
    saveNote(context, surahNumber, ayahNumber, "")
  }

  fun allNotes(context: Context): List<AyahNoteEntry> {
    ensureLoaded(context)
    return _notesFlow.value.values.sortedByDescending { it.updatedAtMillis }
  }

  internal fun importFromEntities(context: Context, entities: List<AyahNoteEntity>) {
    val appCtx = context.applicationContext
    val path = storageFile(appCtx).absolutePath
    val snapshot: Map<String, AyahNoteEntry>
    val capturedGen: Long
    synchronized(lock) {
      capturedGen = importGeneration.incrementAndGet()
      val replaced = LinkedHashMap<String, AyahNoteEntry>()
      entities.forEach { entity ->
        if (entity.surahNumber > 0 && entity.ayahNumber > 0 && entity.noteText.isNotBlank()) {
          val entry = AyahNoteEntry(
            surahNumber = entity.surahNumber,
            ayahNumber = entity.ayahNumber,
            noteText = entity.noteText.trim(),
            updatedAtMillis = entity.updatedAt,
          )
          replaced[entry.key] = entry
        }
      }
      _notesFlow.value = replaced
      loadedForPath = path
      loadingForPath = null
      pendingMutatedKeys.clear()
      snapshot = LinkedHashMap(replaced)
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
      if (loadedForPath == path) return
      if (isMainThread()) {
        if (loadingForPath == path) return
        loadingForPath = path
        shouldLoadAsync = true
      } else {
        shouldLoadAsync = false
      }
    }

    if (shouldLoadAsync) {
      val startGen = importGeneration.get()
      ioScope.launch {
        val diskMap = readFromDisk(file)
        synchronized(lock) {
          if (importGeneration.get() != startGen || loadedForPath == path) {
            if (loadingForPath == path) loadingForPath = null
            return@synchronized
          }
          val merged = LinkedHashMap(diskMap)
          val inMemory = _notesFlow.value
          pendingMutatedKeys.forEach { mutatedKey ->
            val currentVal = inMemory[mutatedKey]
            if (currentVal != null) {
              merged[mutatedKey] = currentVal
            } else {
              merged.remove(mutatedKey)
            }
          }
          _notesFlow.value = merged
          loadedForPath = path
          loadingForPath = null
          pendingMutatedKeys.clear()
        }
      }
    } else {
      val diskMap = readFromDisk(file)
      synchronized(lock) {
        if (loadedForPath == path) return
        val merged = LinkedHashMap(diskMap)
        val inMemory = _notesFlow.value
        pendingMutatedKeys.forEach { mutatedKey ->
          val currentVal = inMemory[mutatedKey]
          if (currentVal != null) {
            merged[mutatedKey] = currentVal
          } else {
            merged.remove(mutatedKey)
          }
        }
        _notesFlow.value = merged
        loadedForPath = path
        loadingForPath = null
        pendingMutatedKeys.clear()
      }
    }
  }

  private fun readFromDisk(file: File): Map<String, AyahNoteEntry> = synchronized(fileIoLock) {
    val map = LinkedHashMap<String, AyahNoteEntry>()
    if (file.exists() && file.isFile) {
      runCatching {
        val json = JSONObject(file.readText())
        val keys = json.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val obj = json.optJSONObject(k) ?: continue
          val surah = obj.optInt("surah", 0)
          val ayah = obj.optInt("ayah", 0)
          val text = obj.optString("text", "").trim()
          val ts = obj.optLong("updatedAt", 0L)
          if (surah > 0 && ayah > 0 && text.isNotBlank()) {
            map[k] = AyahNoteEntry(surah, ayah, text, ts)
          }
        }
      }
    }
    map
  }

  private fun writeSnapshotAtomically(context: Context, map: Map<String, AyahNoteEntry>) {
    synchronized(fileIoLock) {
      runCatching {
        val root = JSONObject()
        map.forEach { (k, entry) ->
          val obj = JSONObject()
            .put("surah", entry.surahNumber)
            .put("ayah", entry.ayahNumber)
            .put("text", entry.noteText)
            .put("updatedAt", entry.updatedAtMillis)
          root.put(k, obj)
        }
        val target = storageFile(context)
        val parent = target.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val tmp = File(parent ?: context.applicationContext.filesDir, "${target.name}.tmp")
        val bytes = root.toString().toByteArray(Charsets.UTF_8)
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
