package com.taha.azanquran.widget

import android.content.Context
import android.content.res.Configuration
import android.widget.RemoteViews
import androidx.annotation.ColorInt
import androidx.annotation.IdRes
import androidx.annotation.StringRes
import com.taha.azanquran.R
import com.taha.azanquran.audio.QuranRadioPlayer
import com.taha.azanquran.domain.model.AppLanguage
import java.util.Locale

internal fun widgetString(
  context: Context,
  @StringRes resId: Int,
  language: AppLanguage,
): String {
  val config = Configuration(context.resources.configuration).apply {
    setLocale(Locale.forLanguageTag(language.code))
  }
  return context.createConfigurationContext(config).getString(resId)
}

internal object WidgetRadioRowBinder {

  @Suppress("LongParameterList")
  fun bind(
    context: Context,
    views: RemoteViews,
    language: AppLanguage,
    @IdRes iconViewId: Int,
    @IdRes stationViewId: Int,
    @IdRes playViewId: Int,
    @IdRes nextViewId: Int,
    @ColorInt primaryTextColor: Int,
    @ColorInt accentTextColor: Int,
    @ColorInt playIconTintColor: Int = accentTextColor,
  ) {
    val isArabic = language.code == "ar" || language.code == "ur"
    val radioState = QuranRadioPlayer.state.value
    val station = radioState.currentStation ?: QuranRadioPlayer.getPersistedStation(context)
    val stationLabel = if (isArabic) station.nameAr else station.nameEn
    val livePrefix = when {
      radioState.isBuffering -> widgetString(context, R.string.widget_radio_connecting_prefix, language)
      radioState.isPlaying -> widgetString(context, R.string.widget_radio_live_prefix, language)
      else -> ""
    }
    views.setTextViewText(stationViewId, "$livePrefix$stationLabel")
    views.setTextColor(stationViewId, primaryTextColor)
    views.setInt(iconViewId, "setColorFilter", accentTextColor)
    views.setImageViewResource(
      playViewId,
      if (radioState.isPlaying || radioState.isBuffering) {
        R.drawable.ic_widget_pause
      } else {
        R.drawable.ic_widget_play
      },
    )
    views.setInt(playViewId, "setColorFilter", playIconTintColor)
    views.setInt(nextViewId, "setColorFilter", accentTextColor)
    views.setOnClickPendingIntent(
      playViewId,
      QuranRadioWidgetProvider.togglePlayPendingIntent(context, requestCode = 7411),
    )
    views.setOnClickPendingIntent(
      nextViewId,
      QuranRadioWidgetProvider.nextStationPendingIntent(context, requestCode = 7412),
    )
  }
}
