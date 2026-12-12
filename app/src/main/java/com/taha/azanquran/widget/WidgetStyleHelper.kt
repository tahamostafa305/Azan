package com.taha.azanquran.widget

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes
import com.taha.azanquran.R

/**
 * Persists and applies the user-selected home-screen widget background color
 * (`widget_prefs` -> `widget_color`) across all Taha app widgets.
 */
object WidgetStyleHelper {
  const val PREFS_NAME = "widget_prefs"
  const val KEY_WIDGET_COLOR = "widget_color"

  const val COLOR_OLED_BLACK = 0xFF000000.toInt()
  const val COLOR_ROYAL_NAVY = 0xFF0F172A.toInt()
  const val COLOR_DEEP_EMERALD = 0xFF064E3B.toInt()
  const val COLOR_HERITAGE_UMBER = 0xFF292018.toInt()
  const val COLOR_TWILIGHT_PLUM = 0xFF2E1065.toInt()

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
   * Resolves the rounded 24dp + border shape drawable matching [colorArgb] (or the default
   * emerald gradient when `null`). Arbitrary custom colors use a rounded tintable shape on
   * API 31+ and a rounded light/dark fallback on API 24–30 so corners and borders are never lost.
   */
  @DrawableRes
  fun resolveBackgroundDrawableRes(@ColorInt colorArgb: Int?): Int = when (colorArgb) {
    null -> R.drawable.widget_bg_emerald
    COLOR_OLED_BLACK -> R.drawable.widget_bg_settings_oled_black
    COLOR_ROYAL_NAVY -> R.drawable.widget_bg_settings_royal_navy
    COLOR_DEEP_EMERALD -> R.drawable.widget_bg_settings_deep_emerald
    COLOR_HERITAGE_UMBER -> R.drawable.widget_bg_settings_heritage_umber
    COLOR_TWILIGHT_PLUM -> R.drawable.widget_bg_settings_twilight_plum
    else -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      R.drawable.widget_bg_settings_custom
    } else if (CountdownWidgetThemeStore.isLightColor(colorArgb)) {
      R.drawable.widget_bg_theme_warm_parchment
    } else {
      R.drawable.widget_bg_emerald
    }
  }

  /**
   * Applies the user's selected widget background color from `widget_prefs` onto
   * `R.id.widget_container` while preserving 24dp rounded corners and the border outline,
   * or uses the default emerald gradient if unset.
   */
  fun applyWidgetBackground(context: Context, views: RemoteViews) {
    val savedColor = getSavedWidgetColor(context)
    val bgRes = resolveBackgroundDrawableRes(savedColor)
    views.setInt(R.id.widget_container, "setBackgroundResource", bgRes)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val needsTint = savedColor != null && bgRes == R.drawable.widget_bg_settings_custom
      views.setColorStateList(
        R.id.widget_container,
        "setBackgroundTintList",
        if (needsTint) ColorStateList.valueOf(savedColor!!) else null,
      )
    }
  }
}
