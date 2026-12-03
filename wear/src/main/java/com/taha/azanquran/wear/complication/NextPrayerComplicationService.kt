package com.taha.azanquran.wear.complication

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.RangedValueComplicationData
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.taha.azanquran.wear.R
import com.taha.azanquran.wear.WearMainActivity
import com.taha.azanquran.wear.data.WearPrayerEntry
import com.taha.azanquran.wear.data.WearPrayerSnapshot
import com.taha.azanquran.wear.data.WearPrayerStore
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure-Kotlin representation of complication content so unit tests can verify
 * SHORT_TEXT, LONG_TEXT, RANGED_VALUE, live countdown eligibility, and progress clamping
 * without requiring Android framework mocks.
 */
internal data class NextPrayerComplicationSpec(
  val type: ComplicationType,
  val text: String,
  val title: String?,
  val contentDescription: String,
  val countdownTargetEpochMillis: Long? = null,
  val rangedValue: Float? = null,
  val rangedMin: Float = 0f,
  val rangedMax: Float = 1f,
)

/**
 * Watch face complication displaying the next upcoming prayer name, scheduled time,
 * live countdown text, and elapsed progress arc (`RANGED_VALUE`).
 * Tapping the complication opens the Taha Azan Wear OS companion app.
 */
class NextPrayerComplicationService : SuspendingComplicationDataSourceService() {

  override fun getPreviewData(type: ComplicationType): ComplicationData? {
    val spec = buildPreviewSpec(
      type = type,
      previewPrayer = getString(R.string.complication_preview_prayer),
      previewShortTime = getString(R.string.complication_preview_short_time),
      previewLongText = getString(R.string.complication_preview_long_text),
      contentDescription = getString(R.string.complication_next_prayer_desc),
    ) ?: return null

    val icon = MonochromaticImage.Builder(
      Icon.createWithResource(this, R.drawable.ic_complication_mosque),
    ).build()

    return buildComplicationData(
      spec = spec,
      icon = icon,
      tapAction = null,
    )
  }

  override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
    val snapshot = withContext(Dispatchers.IO) {
      WearPrayerStore.readFromPrefs(applicationContext)
    }
    val nowMillis = System.currentTimeMillis()
    val spec = buildRequestSpec(
      type = request.complicationType,
      snapshot = snapshot,
      nowMillis = nowMillis,
      fallbackAppName = getString(R.string.wear_app_name),
      azanRingingLabel = getString(R.string.wear_azan_ringing),
    ) ?: return null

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

    return buildComplicationData(
      spec = spec,
      icon = icon,
      tapAction = tapPendingIntent,
    )
  }

  private fun buildComplicationData(
    spec: NextPrayerComplicationSpec,
    icon: MonochromaticImage,
    tapAction: PendingIntent?,
  ): ComplicationData? {
    val contentDesc = PlainComplicationText.Builder(spec.contentDescription).build()
    val titleText = spec.title?.takeIf { it.isNotBlank() }?.let {
      PlainComplicationText.Builder(it).build()
    }
    val mainText: ComplicationText = spec.countdownTargetEpochMillis?.let { targetEpochMillis ->
      TimeDifferenceComplicationText.Builder(
        TimeDifferenceStyle.SHORT_SINGLE_UNIT,
        CountDownTimeReference(Instant.ofEpochMilli(targetEpochMillis)),
      ).build()
    } ?: PlainComplicationText.Builder(spec.text).build()

    return when (spec.type) {
      ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(
        text = mainText,
        contentDescription = contentDesc,
      )
        .setTitle(titleText)
        .setMonochromaticImage(icon)
        .setTapAction(tapAction)
        .build()

      ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
        text = mainText,
        contentDescription = contentDesc,
      )
        .setTitle(titleText)
        .setMonochromaticImage(icon)
        .setTapAction(tapAction)
        .build()

      ComplicationType.RANGED_VALUE -> RangedValueComplicationData.Builder(
        value = (spec.rangedValue ?: 0f).coerceIn(spec.rangedMin, spec.rangedMax),
        min = spec.rangedMin,
        max = spec.rangedMax,
        contentDescription = contentDesc,
      )
        .setText(mainText)
        .setTitle(titleText)
        .setMonochromaticImage(icon)
        .setTapAction(tapAction)
        .build()

      else -> null
    }
  }

  companion object {
    internal const val PREVIEW_RANGED_PROGRESS = 0.65f

    internal fun computeClampedProgress(
      snapshot: WearPrayerSnapshot,
      upcoming: WearPrayerEntry?,
      nowMillis: Long,
    ): Float {
      if (upcoming == null) return 0f
      return snapshot.progressToward(upcoming, nowMillis).coerceIn(0f, 1f)
    }

    internal fun buildPreviewSpec(
      type: ComplicationType,
      previewPrayer: String,
      previewShortTime: String,
      previewLongText: String,
      contentDescription: String,
    ): NextPrayerComplicationSpec? = when (type) {
      ComplicationType.SHORT_TEXT -> NextPrayerComplicationSpec(
        type = ComplicationType.SHORT_TEXT,
        text = previewShortTime,
        title = previewPrayer,
        contentDescription = contentDescription,
      )

      ComplicationType.LONG_TEXT -> NextPrayerComplicationSpec(
        type = ComplicationType.LONG_TEXT,
        text = previewLongText,
        title = null,
        contentDescription = contentDescription,
      )

      ComplicationType.RANGED_VALUE -> NextPrayerComplicationSpec(
        type = ComplicationType.RANGED_VALUE,
        text = previewShortTime,
        title = previewPrayer,
        contentDescription = contentDescription,
        rangedValue = PREVIEW_RANGED_PROGRESS.coerceIn(0f, 1f),
        rangedMin = 0f,
        rangedMax = 1f,
      )

      else -> null
    }

    internal fun buildRequestSpec(
      type: ComplicationType,
      snapshot: WearPrayerSnapshot,
      nowMillis: Long,
      fallbackAppName: String,
      azanRingingLabel: String,
    ): NextPrayerComplicationSpec? {
      val upcoming = if (snapshot.hasData) snapshot.resolveUpcomingPrayer(nowMillis) else null
      val isAzanActive = snapshot.isAzanAlertActive(nowMillis)
      val prayerLabel = if (isAzanActive && snapshot.azanPrayerName.isNotBlank()) {
        snapshot.azanPrayerName
      } else {
        upcoming?.label?.ifBlank { fallbackAppName } ?: fallbackAppName
      }
      val formattedTime = if (isAzanActive && snapshot.azanFormattedTime.isNotBlank()) {
        snapshot.azanFormattedTime
      } else {
        upcoming?.formattedTime?.ifBlank { "--:--" } ?: "--:--"
      }
      val countdownTarget = if (upcoming != null && upcoming.epochMillis > nowMillis && !isAzanActive) {
        upcoming.epochMillis
      } else {
        null
      }
      val progress = computeClampedProgress(snapshot, upcoming, nowMillis)
      val contentDescription = "$prayerLabel $formattedTime"

      return when (type) {
        ComplicationType.SHORT_TEXT -> NextPrayerComplicationSpec(
          type = ComplicationType.SHORT_TEXT,
          text = formattedTime,
          title = prayerLabel,
          contentDescription = contentDescription,
        )

        ComplicationType.LONG_TEXT -> if (countdownTarget != null) {
          NextPrayerComplicationSpec(
            type = ComplicationType.LONG_TEXT,
            text = "$prayerLabel • $formattedTime",
            title = "$prayerLabel • $formattedTime",
            contentDescription = contentDescription,
            countdownTargetEpochMillis = countdownTarget,
          )
        } else {
          NextPrayerComplicationSpec(
            type = ComplicationType.LONG_TEXT,
            text = "$prayerLabel • $formattedTime",
            title = when {
              isAzanActive -> azanRingingLabel
              snapshot.cityName.isNotBlank() -> snapshot.cityName
              else -> null
            },
            contentDescription = contentDescription,
          )
        }

        ComplicationType.RANGED_VALUE -> NextPrayerComplicationSpec(
          type = ComplicationType.RANGED_VALUE,
          text = formattedTime,
          title = prayerLabel,
          contentDescription = contentDescription,
          countdownTargetEpochMillis = countdownTarget,
          rangedValue = progress,
          rangedMin = 0f,
          rangedMax = 1f,
        )

        else -> null
      }
    }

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
