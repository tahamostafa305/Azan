package com.taha.azanquran.widget

import android.content.Context
import android.graphics.Color
import android.widget.RemoteViews
import com.taha.azanquran.R

/**
 * Persists and applies the user-selected home-screen widget background color
 * (`widget_prefs` -> `widget_color`) across all Taha app widgets.
 */
object WidgetStyleHelper {
  const val PREFS_NAME = "widget_prefs"
  const val KEY_WIDGET_COLOR = "widget_color"

  /**
   * Returns the saved ARGB color Int if the user picked a custom solid background color,
   * or `null` when the default emerald drawable background should be used.
   */
  fun getSavedWidgetColor(context: Context): Int? {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return if (prefs.contains(KEY_WIDGET_COLOR)) {
      prefs.getInt(KEY_WIDGET_COLOR, Color.BLACK)
    } else {
      null
    }
  }

  /**
   * Saves a custom background color (or clears it when `colorArgb == null`) and
   * immediately refreshes all active home-screen widgets.
   */
  fun setWidgetColor(context: Context, colorArgb: Int?) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs.edit().apply {
      if (colorArgb == null) {
        remove(KEY_WIDGET_COLOR)
      } else {
        putInt(KEY_WIDGET_COLOR, colorArgb)
      }
    }.apply()
    NoorAzanWidgetProvider.requestUpdate(context.applicationContext)
  }

  /**
   * Applies the user's selected widget background color from `widget_prefs` onto
   * `R.id.widget_container`, or preserves the default emerald background if unset.
   */
  fun applyWidgetBackground(context: Context, views: RemoteViews) {
    val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (prefs.contains(KEY_WIDGET_COLOR)) {
      val color = prefs.getInt(KEY_WIDGET_COLOR, Color.BLACK)
      views.setInt(R.id.widget_container, "setBackgroundColor", color)
    } else {
      views.setInt(R.id.widget_container, "setBackgroundResource", R.drawable.widget_bg_emerald)
    }
  }
}
