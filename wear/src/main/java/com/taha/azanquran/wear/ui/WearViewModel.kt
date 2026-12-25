package com.taha.azanquran.wear.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Node
import com.google.android.gms.wearable.Wearable
import com.taha.azanquran.wear.data.WearDataSyncListenerService
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.data.WearPrayerStore
import com.taha.azanquran.wear.data.WearSyncProtocol
import com.taha.azanquran.wear.tile.NextPrayerTileService
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class WearTasbeehPhrase(
  val arabic: String,
  val english: String,
  val target: Int = 33,
)

data class WearUiState(
  val snapshot: WearPrayerSnapshot = WearPrayerSnapshot(),
  val isSyncing: Boolean = false,
  val phoneReachable: Boolean? = null,
  val tasbeehCount: Int = 0,
  val tasbeehTotal: Int = 0,
  val tasbeehPhraseIndex: Int = 0,
) {
  val currentPhrase: WearTasbeehPhrase
    get() = TASBEEH_PHRASES[tasbeehPhraseIndex.coerceIn(0, TASBEEH_PHRASES.lastIndex)]

  companion object {
    val TASBEEH_PHRASES = listOf(
      WearTasbeehPhrase("سُبْحَانَ اللَّهِ", "SubhanAllah", 33),
      WearTasbeehPhrase("الْحَمْدُ لِلَّهِ", "Alhamdulillah", 33),
      WearTasbeehPhrase("اللَّهُ أَكْبَرُ", "Allahu Akbar", 33),
      WearTasbeehPhrase("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", 33),
      WearTasbeehPhrase("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", 33),
    )
  }
}

class WearViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val _uiState = MutableStateFlow(WearUiState())
  val uiState: StateFlow<WearUiState> = _uiState.asStateFlow()

  init {
    val cached = WearPrayerStore.ensureLoaded(appContext)
    val (count, total, phraseIdx) = WearPrayerStore.readTasbeehState(appContext)
    _uiState.value = WearUiState(
      snapshot = cached,
      tasbeehCount = count,
      tasbeehTotal = total,
      tasbeehPhraseIndex = phraseIdx.coerceIn(0, WearUiState.TASBEEH_PHRASES.lastIndex),
    )

    viewModelScope.launch {
      WearPrayerStore.snapshot.collect { snap ->
        _uiState.update { it.copy(snapshot = snap) }
      }
    }

    refreshFromPhone()
  }

  fun refreshFromPhone() {
    if (_uiState.value.isSyncing) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSyncing = true) }
      val reachable = WearPrayerStore.requestSyncFromPhone(appContext)
      _uiState.update { it.copy(isSyncing = false, phoneReachable = reachable) }
    }
  }

  fun silenceAzanOnPhone() {
    WearDataSyncListenerService.cancelLocalAzanNotification(appContext)
    NextPrayerTileService.requestUpdate(appContext)
    viewModelScope.launch {
      WearPrayerStore.sendSilenceAzanToPhone(appContext)
    }
  }

  fun sendMarkPrayerDone(prayerKey: String, dateKey: String) {
    val cleanPrayer = prayerKey.trim()
    val cleanDate = dateKey.trim()
    if (cleanPrayer.isEmpty() || cleanDate.isEmpty()) return
    val payload = WearSyncProtocol.buildMarkPrayerDonePayload(cleanPrayer, cleanDate)
    sendMessageToPhoneAsync(WearSyncProtocol.PATH_MARK_PRAYER_DONE, payload)
  }

  fun syncTasbeehDelta(delta: Int) {
    if (delta !in 1..MAX_TASBEEH_DELTA) return
    val payload = WearSyncProtocol.buildTasbeehSyncPayload(delta)
    sendMessageToPhoneAsync(WearSyncProtocol.PATH_TASBEEH_SYNC, payload)
  }

  private fun sendMessageToPhoneAsync(path: String, payload: ByteArray) {
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        val hasGms = runCatching {
          GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(appContext) ==
            ConnectionResult.SUCCESS
        }.onFailure { if (it is CancellationException) throw it }.getOrDefault(false)
        if (!hasGms) return@withContext

        val nodesById = LinkedHashMap<String, Node>()
        runCatching {
          for (node in Wearable.getNodeClient(appContext).connectedNodes.await()) {
            nodesById[node.id] = node
          }
        }.onFailure { if (it is CancellationException) throw it }

        runCatching {
          val capInfo = Wearable.getCapabilityClient(appContext)
            .getCapability(WearSyncProtocol.CAPABILITY_PHONE_APP, CapabilityClient.FILTER_REACHABLE)
            .await()
          for (node in capInfo.nodes) {
            nodesById[node.id] = node
          }
        }.onFailure { if (it is CancellationException) throw it }

        if (nodesById.isEmpty()) return@withContext

        val msgClient = Wearable.getMessageClient(appContext)
        for (node in nodesById.values) {
          runCatching {
            msgClient.sendMessage(node.id, path, payload).await()
          }.onFailure { if (it is CancellationException) throw it }
        }
      }
    }
  }

  /**
   * Increments the Tasbeeh counter and returns `true` when the user completes a 33-count cycle.
   */
  fun incrementTasbeeh(): Boolean {
    val current = _uiState.value
    val target = current.currentPhrase.target
    val nextCount = current.tasbeehCount + 1
    val completedCycle = nextCount >= target
    val savedCount = if (completedCycle) 0 else nextCount
    val nextPhraseIdx = if (completedCycle) {
      (current.tasbeehPhraseIndex + 1) % WearUiState.TASBEEH_PHRASES.size
    } else {
      current.tasbeehPhraseIndex
    }
    val nextTotal = current.tasbeehTotal + 1

    WearPrayerStore.saveTasbeehState(appContext, savedCount, nextTotal, nextPhraseIdx)
    NextPrayerTileService.requestUpdate(appContext)
    _uiState.update {
      it.copy(
        tasbeehCount = savedCount,
        tasbeehTotal = nextTotal,
        tasbeehPhraseIndex = nextPhraseIdx,
      )
    }
    return completedCycle
  }

  fun cycleTasbeehPhrase() {
    val current = _uiState.value
    val nextIdx = (current.tasbeehPhraseIndex + 1) % WearUiState.TASBEEH_PHRASES.size
    WearPrayerStore.saveTasbeehState(appContext, 0, current.tasbeehTotal, nextIdx)
    NextPrayerTileService.requestUpdate(appContext)
    _uiState.update { it.copy(tasbeehCount = 0, tasbeehPhraseIndex = nextIdx) }
  }

  fun resetTasbeeh() {
    val current = _uiState.value
    WearPrayerStore.saveTasbeehState(appContext, 0, 0, current.tasbeehPhraseIndex)
    NextPrayerTileService.requestUpdate(appContext)
    _uiState.update { it.copy(tasbeehCount = 0, tasbeehTotal = 0) }
  }

  private companion object {
    const val MAX_TASBEEH_DELTA = 10_000
  }
}
