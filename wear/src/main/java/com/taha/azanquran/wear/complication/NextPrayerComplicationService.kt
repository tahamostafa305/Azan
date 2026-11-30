package com.taha.azanquran.wear.complication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.taha.azanquran.wear.R
import com.taha.azanquran.wear.WearMainActivity
import com.taha.azanquran.wear.data.WearPrayerStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Watch face complication displaying the next upcoming prayer name and scheduled time.
 * Tapping the complication opens the Taha Azan Wear OS companion app.
 */
class NextPrayerComplicationService : SuspendingComplicationDataSourceService() {

  override fun getPreviewData(type: ComplicationType): ComplicationData? {
    val icon = MonochromaticImage.Builder(
      Icon.createWithResource(this, R.drawable.ic_complication_mosque),
    ).build()
    val previewPrayer = getString(R.string.complication_preview_prayer)
    val previewShortTime = getString(R.string.complication_preview_short_time)
    val previewLongText = getString(R.string.complication_preview_long_text)
    return when (type) {
      ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
        text = PlainComplicationText.Builder(previewShortTime).build(),
        contentDescription = PlainComplicationText.Builder(getString(R.string.complication_next_prayer_desc)).build(),
      )
        .setTitle(PlainComplicationText.Builder(previewPrayer).build())
        .setMonochromaticImage(icon)
        .build()

      ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
        text = PlainComplicationText.Builder(previewLongText).build(),
        contentDescription = PlainComplicationText.Builder(getString(R.string.complication_next_prayer_desc)).build(),
      )
        .setMonochromaticImage(icon)
        .build()

      else -> null
    }
  }

  override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
    val snapshot = withContext(Dispatchers.IO) {
      WearPrayerStore.readFromPrefs(applicationContext)
    }
    val upcoming = snapshot.resolveUpcomingPrayer()
    val prayerLabel = upcoming?.label?.ifBlank { getString(R.string.wear_app_name) }
      ?: getString(R.string.wear_app_name)
    val formattedTime = upcoming?.formattedTime?.ifBlank { "--:--" } ?: "--:--"

    val tapIntent = Intent(this, WearMainActivity::class.java)
    val tapPendingIntent = PendingIntent.getActivity(
      this,
      4001,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val icon = MonochromaticImage.Builder(
      Icon.createWithResource(this, R.drawable.ic_complication_mosque),
    ).build()

    return when (request.complicationType) {
      ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
        text = PlainComplicationText.Builder(formattedTime).build(),
        contentDescription = PlainComplicationText.Builder("$prayerLabel $formattedTime").build(),
      )
        .setTitle(PlainComplicationText.Builder(prayerLabel).build())
        .setMonochromaticImage(icon)
        .setTapAction(tapPendingIntent)
        .build()

      ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
        text = PlainComplicationText.Builder("$prayerLabel • $formattedTime").build(),
        contentDescription = PlainComplicationText.Builder("$prayerLabel $formattedTime").build(),
      )
        .setTitle(
          if (snapshot.cityName.isNotBlank()) {
            PlainComplicationText.Builder(snapshot.cityName).build()
          } else {
            null
          },
        )
        .setMonochromaticImage(icon)
        .setTapAction(tapPendingIntent)
        .build()

      else -> null
    }
  }

  companion object {
    fun requestUpdate(context: Context) {
      runCatching {
        val requester = ComplicationDataSourceUpdateRequester.create(
          context = context.applicationContext,
          complicationDataSourceComponent = ComponentName(
            context.applicationContext,
            NextPrayerComplicationService::class.java,
          ),
        )
        requester.requestUpdateAll()
      }
    }
  }
}
