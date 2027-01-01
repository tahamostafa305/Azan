package com.taha.azanquran.ui.screens.redesign

import android.content.Context
import com.taha.azanquran.ui.components.CardMotionMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Local preference controlling whether Taha Azan renders the new `ui-redesign-v1`
 * screens (default: true) or the classic screens (false).
 * Pure UI toggle — does NOT touch backup format, AlarmManager, or existing settings.
 */
object UiModePreferences {
  private const val PREFS_NAME = "taha_ui_mode_prefs"
  private const val KEY_USE_NEW_UI = "use_new_ui_redesign_v1"
  private const val KEY_UI_DEFAULT_440_APPLIED = "ui_default_440_applied"
  private const val KEY_CARD_MOTION_MODE = "card_motion_mode"

  @Volatile
  private var stateFlow: MutableStateFlow<Boolean>? = null

  @Volatile
  private var cardMotionStateFlow: MutableStateFlow<CardMotionMode>? = null

  fun isEnabled(context: Context): Boolean {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_UI_DEFAULT_440_APPLIED, false)) {
      prefs.edit().putBoolean(KEY_USE_NEW_UI, true).putBoolean(KEY_UI_DEFAULT_440_APPLIED, true).apply()
    }
    return prefs.getBoolean(KEY_USE_NEW_UI, true)
  }

  fun observe(context: Context): StateFlow<Boolean> {
    val existing = stateFlow
    if (existing != null) return existing.asStateFlow()
    return synchronized(this) {
      val doubleCheck = stateFlow
      if (doubleCheck != null) {
        doubleCheck.asStateFlow()
      } else {
        MutableStateFlow(isEnabled(context)).also { stateFlow = it }.asStateFlow()
      }
    }
  }

  fun setUseNewUi(context: Context, enabled: Boolean) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_USE_NEW_UI, enabled)
      .apply()
    val flow = stateFlow
    if (flow != null) {
      flow.value = enabled
    } else {
      synchronized(this) {
        stateFlow?.value = enabled
      }
    }
  }

  fun getCardMotionMode(context: Context): CardMotionMode {
    val raw = context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .getString(KEY_CARD_MOTION_MODE, CardMotionMode.BEFORE_AZAN_ONLY.storageKey)
    return CardMotionMode.fromStorageKey(raw)
  }

  fun observeCardMotionMode(context: Context): StateFlow<CardMotionMode> {
    val existing = cardMotionStateFlow
    if (existing != null) return existing.asStateFlow()
    return synchronized(this) {
      val doubleCheck = cardMotionStateFlow
      if (doubleCheck != null) {
        doubleCheck.asStateFlow()
      } else {
        MutableStateFlow(getCardMotionMode(context)).also { cardMotionStateFlow = it }.asStateFlow()
      }
    }
  }

  fun setCardMotionMode(context: Context, mode: CardMotionMode) {
    context.applicationContext
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putString(KEY_CARD_MOTION_MODE, mode.storageKey)
      .apply()
    val flow = cardMotionStateFlow
    if (flow != null) {
      flow.value = mode
    } else {
      synchronized(this) {
        cardMotionStateFlow?.value = mode
      }
    }
  }
}
