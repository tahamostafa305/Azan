package com.taha.azanquran.ui.share

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a shareable 1080x1080 Daily Ramadan Imsakiyah PNG card in the app's
 * obsidian (#0B1210) / emerald (#142620) / gold (#F5D77F) palette and shares it
 * via FileProvider.
 */
object DailyImsakiyahShareHelper {

  const val CARD_WIDTH_PX = 1080
  const val CARD_HEIGHT_PX = 1080
  const val SHARED_CARDS_DIR = "shared_cards"
  const val IMSAKIYAH_FILE_NAME = "taha_azan_daily_imsakiyah.png"

  private const val COLOR_OBSIDIAN = "#0B1210"
  private const val COLOR_EMERALD = "#142620"
  private const val COLOR_EMERALD_CARD = "#1A332A"
  private const val COLOR_GOLD = "#F5D77F"
  private const val COLOR_TEXT_PRIMARY = "#F8FAFC"
  private const val COLOR_TEXT_SECONDARY = "#CBD5E1"

  fun renderDailyImsakiyahBitmap(
    cityName: String,
    hijriDateText: String,
    gregorianDateText: String,
    imsakTime: String,
    fajrTime: String,
    iftarTime: String,
    isRtl: Boolean,
  ): Bitmap {
    val brandName = if (isRtl) "طه أذان" else "Taha Azan"
    val bitmap = createBitmap(CARD_WIDTH_PX, CARD_HEIGHT_PX)
    val canvas = Canvas(bitmap)
    val w = CARD_WIDTH_PX.toFloat()
    val h = CARD_HEIGHT_PX.toFloat()

    // 1. Obsidian -> Emerald diagonal gradient background
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        w,
        h,
        COLOR_OBSIDIAN.toColorInt(),
        COLOR_EMERALD.toColorInt(),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, w, h, bgPaint)

    // 2. Ornamental double gold frame
    val goldColor = COLOR_GOLD.toColorInt()
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 160
      style = Paint.Style.STROKE
      strokeWidth = 3.5f
    }
    val margin = 44f
    canvas.drawRoundRect(
      RectF(margin, margin, w - margin, h - margin),
      36f,
      36f,
      borderPaint,
    )
    borderPaint.alpha = 70
    borderPaint.strokeWidth = 1.5f
    canvas.drawRoundRect(
      RectF(margin + 14f, margin + 14f, w - margin - 14f, h - margin - 14f),
      26f,
      26f,
      borderPaint,
    )

    // 3. Brand header & title
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      textSize = 56f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText(brandName, w / 2f, 148f, brandPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY.toColorInt()
      textSize = 40f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val titleText = if (isRtl) "إمساكية اليوم في رمضان" else "Today's Ramadan Imsakiyah"
    canvas.drawText(titleText, w / 2f, 214f, titlePaint)

    // Gold divider
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 135
      strokeWidth = 2.5f
    }
    canvas.drawLine(w * 0.28f, 246f, w * 0.72f, 246f, dividerPaint)

    // 4. City & Date banner card
    val cardFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_EMERALD_CARD.toColorInt()
      style = Paint.Style.FILL
    }
    val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 110
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }

    val headerRect = RectF(92f, 282f, w - 92f, 434f)
    canvas.drawRoundRect(headerRect, 26f, 26f, cardFillPaint)
    canvas.drawRoundRect(headerRect, 26f, 26f, cardStrokePaint)

    val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      textSize = 42f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText(cityName.ifBlank { brandName }, w / 2f, 344f, cityPaint)

    val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      textSize = 28f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val dateLine = listOf(hijriDateText.trim(), gregorianDateText.trim())
      .filter { it.isNotEmpty() }
      .joinToString("  •  ")
    canvas.drawText(dateLine, w / 2f, 398f, datePaint)

    // 5. Three timing cards: Imsak, Fajr, Iftar
    val rows = listOf(
      Triple(
        if (isRtl) "وقت الإمساك" else "Imsak",
        imsakTime.ifBlank { "--:--" },
        false,
      ),
      Triple(
        if (isRtl) "أذان الفجر" else "Fajr",
        fajrTime.ifBlank { "--:--" },
        false,
      ),
      Triple(
        if (isRtl) "الإفطار (المغرب)" else "Iftar (Maghrib)",
        iftarTime.ifBlank { "--:--" },
        true,
      ),
    )

    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      textSize = 34f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY.toColorInt()
      textSize = 52f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val iftarStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 215
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }

    var rowTop = 478f
    val rowHeight = 132f
    val rowGap = 24f
    rows.forEach { (label, timeValue, highlight) ->
      val rect = RectF(92f, rowTop, w - 92f, rowTop + rowHeight)
      canvas.drawRoundRect(rect, 24f, 24f, cardFillPaint)
      canvas.drawRoundRect(rect, 24f, 24f, if (highlight) iftarStrokePaint else cardStrokePaint)

      val baselineY = rect.centerY() + 16f
      labelPaint.color = if (highlight) goldColor else COLOR_TEXT_SECONDARY.toColorInt()
      timePaint.color = if (highlight) goldColor else COLOR_TEXT_PRIMARY.toColorInt()

      if (isRtl) {
        labelPaint.textAlign = Paint.Align.RIGHT
        timePaint.textAlign = Paint.Align.LEFT
        canvas.drawText(label, rect.right - 44f, baselineY, labelPaint)
        canvas.drawText(timeValue, rect.left + 44f, baselineY, timePaint)
      } else {
        labelPaint.textAlign = Paint.Align.LEFT
        timePaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(label, rect.left + 44f, baselineY, labelPaint)
        canvas.drawText(timeValue, rect.right - 44f, baselineY, timePaint)
      }
      rowTop += rowHeight + rowGap
    }

    // 6. Footer branding
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      alpha = 200
      textSize = 26f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val footerText = if (isRtl) {
      "تقبّل الله صيامكم وقيامكم • $brandName"
    } else {
      "May Allah accept your fasting • $brandName"
    }
    canvas.drawText(footerText, w / 2f, h - 82f, footerPaint)

    return bitmap
  }

  fun saveDailyImsakiyahForShare(
    context: Context,
    bitmap: Bitmap,
  ): File {
    val appCtx = context.applicationContext
    val dir = File(appCtx.cacheDir, SHARED_CARDS_DIR).apply { mkdirs() }
    val outFile = File(dir, IMSAKIYAH_FILE_NAME)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
    }
    return outFile
  }

  fun shareDailyImsakiyah(
    context: Context,
    cityName: String,
    hijriDateText: String,
    gregorianDateText: String,
    imsakTime: String,
    fajrTime: String,
    iftarTime: String,
    isRtl: Boolean,
  ): Boolean {
    val title = if (isRtl) {
      "إمساكية اليوم • طه أذان"
    } else {
      "Daily Ramadan Imsakiyah • Taha Azan"
    }
    val bitmap = renderDailyImsakiyahBitmap(
      cityName = cityName,
      hijriDateText = hijriDateText,
      gregorianDateText = gregorianDateText,
      imsakTime = imsakTime,
      fajrTime = fajrTime,
      iftarTime = iftarTime,
      isRtl = isRtl,
    )
    val file = try {
      saveDailyImsakiyahForShare(context, bitmap)
    } catch (_: Throwable) {
      return false
    } finally {
      bitmap.recycle()
    }

    val appCtx = context.applicationContext
    val uri = runCatching {
      FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", file)
    }.getOrNull() ?: return false

    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      clipData = ClipData.newRawUri(title, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, title).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }
}
