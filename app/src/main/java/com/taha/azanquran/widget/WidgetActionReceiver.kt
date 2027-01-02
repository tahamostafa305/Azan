package com.taha.azanquran.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.taha.azanquran.audio.QuranRadioPlayer
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Internal (android:exported="false") receiver for all custom widget interactive actions and
 * periodic refresh alarms. Keeping custom actions out of exported AppWidgetProvider components
 * prevents third-party apps from triggering radio playback or widget actions.
 */
class WidgetActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val appContext = context.applicationContext

    when (action) {
      QuranRadioWidgetProvider.ACTION_TOGGLE_PLAY,
      QuranRadioWidgetProvider.ACTION_PREV_STATION,
      QuranRadioWidgetProvider.ACTION_NEXT_STATION,
      QuranRadioWidgetProvider.ACTION_STOP_RADIO -> {
        handleRadioAction(appContext, action)
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              val manager = AppWidgetManager.getInstance(appContext)
              val radioIds = manager.getAppWidgetIds(
                ComponentName(appContext, QuranRadioWidgetProvider::class.java)
              )
              if (radioIds.isNotEmpty()) {
                QuranRadioWidgetProvider.updateWidgets(appContext, manager, radioIds)
              }
              NoorAzanWidgetProvider.updateIfPresent(appContext)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      DailyAyahWidgetProvider.ACTION_CYCLE_AYAH -> {
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              DailyAyahWidgetProvider.cycleAyahAndRefresh(appContext)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      NoorAzanWidgetProvider.ACTION_PERIODIC_REFRESH,
      NoorAzanWidgetProvider.ACTION_MANUAL_REFRESH -> {
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              NoorAzanWidgetProvider.requestUpdate(appContext)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      CompactPrayerWidgetProvider.ACTION_PERIODIC_REFRESH -> {
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
          ComponentName(appContext, CompactPrayerWidgetProvider::class.java)
        )
        if (ids.isEmpty()) return
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              CompactPrayerWidgetProvider.updateWidgets(appContext, manager, ids)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      BigNextPrayerWidget4x2Provider.ACTION_PERIODIC_REFRESH -> {
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
          ComponentName(appContext, BigNextPrayerWidget4x2Provider::class.java),
        )
        if (ids.isEmpty()) return
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              BigNextPrayerWidget4x2Provider.updateWidgets(appContext, manager, ids)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      BigNextPrayerWidget4x3Provider.ACTION_PERIODIC_REFRESH -> {
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
          ComponentName(appContext, BigNextPrayerWidget4x3Provider::class.java),
        )
        if (ids.isEmpty()) return
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              BigNextPrayerWidget4x3Provider.updateWidgets(appContext, manager, ids)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }

      BigNextPrayerWidget4x4Provider.ACTION_PERIODIC_REFRESH -> {
        val manager = AppWidgetManager.getInstance(appContext)
        val ids = manager.getAppWidgetIds(
          ComponentName(appContext, BigNextPrayerWidget4x4Provider::class.java)
        )
        if (ids.isEmpty()) return
        val pendingResult = goAsync()
        receiverScope.launch {
          try {
            withTimeoutOrNull(8_000L) {
              BigNextPrayerWidget4x4Provider.updateWidgets(appContext, manager, ids)
            }
          } finally {
            pendingResult?.finish()
          }
        }
      }
    }
  }

  private companion object {
    val receiverScope = CoroutineScope(
      SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
  }

  private fun handleRadioAction(context: Context, action: String) {
    when (action) {
      QuranRadioWidgetProvider.ACTION_TOGGLE_PLAY -> {
        val state = QuranRadioPlayer.state.value
        val active = state.currentStation ?: QuranRadioPlayer.getPersistedStation(context)
        if (state.isPlaying || state.isBuffering) {
          QuranRadioPlayer.togglePlayPause(context)
        } else {
          QuranRadioPlayer.playStation(context, active)
        }
      }
      QuranRadioWidgetProvider.ACTION_PREV_STATION -> {
        QuranRadioPlayer.selectAndPlayAdjacentStation(context, delta = -1)
      }
      QuranRadioWidgetProvider.ACTION_NEXT_STATION -> {
        QuranRadioPlayer.selectAndPlayAdjacentStation(context, delta = 1)
      }
      QuranRadioWidgetProvider.ACTION_STOP_RADIO -> {
        QuranRadioPlayer.stop()
      }
    }
  }
}
