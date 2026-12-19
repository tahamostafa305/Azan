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
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.worship.PrayerStreakSummary
import java.io.File
import java.io.FileOutputStream

/**
 * Renders a high-contrast shareable prayer streak card PNG (1080x1080) using the
 * app's obsidian/emerald/gold palette and shares it via FileProvider.
 */
object PrayerStreakShareHelper {

  const val CARD_WIDTH_PX = 1080
  const val CARD_HEIGHT_PX = 1080
  const val SHARED_CARDS_DIR = "shared_cards"
  const val STREAK_FILE_NAME = "taha_azan_streak.png"

  private const val COLOR_OBSIDIAN = "#0B1210"
  private const val COLOR_EMERALD = "#142620"
  private const val COLOR_EMERALD_CARD = "#1A332A"
  private const val COLOR_GOLD = "#F5D77F"
  private const val COLOR_TEXT_PRIMARY = "#F8FAFC"
  private const val COLOR_TEXT_SECONDARY = "#CBD5E1"

  fun renderStreakCardBitmap(
    summary: PrayerStreakSummary,
    language: AppLanguage,
    displayName: String = "",
  ): Bitmap {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val brandName = if (isAr) "طه أذان" else "Taha Azan"

    val bitmap = createBitmap(CARD_WIDTH_PX, CARD_HEIGHT_PX)
    val canvas = Canvas(bitmap)
    val w = CARD_WIDTH_PX.toFloat()
    val h = CARD_HEIGHT_PX.toFloat()

    // 1. Obsidian -> Emerald vertical gradient background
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
      alpha = 150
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
    borderPaint.alpha = 65
    borderPaint.strokeWidth = 1.5f
    canvas.drawRoundRect(
      RectF(margin + 14f, margin + 14f, w - margin - 14f, h - margin - 14f),
      26f,
      26f,
      borderPaint,
    )

    // 3. Top brand title & subtitle
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      textSize = 54f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText(brandName, w / 2f, 150f, brandPaint)

    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val subtitleText = if (isAr) {
      "سلسلة المحافظة على الصلوات الخمس"
    } else {
      "Daily Five Prayers Streak"
    }
    canvas.drawText(subtitleText, w / 2f, 202f, subtitlePaint)

    // Gold divider
    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 130
      strokeWidth = 2.5f
    }
    canvas.drawLine(w * 0.30f, 234f, w * 0.70f, 234f, dividerPaint)

    // 4. Center Hero Streak Badge
    val heroCenterX = w / 2f
    val heroCenterY = 445f
    val heroRadius = 152f

    val heroFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_EMERALD_CARD.toColorInt()
      style = Paint.Style.FILL
    }
    canvas.drawCircle(heroCenterX, heroCenterY, heroRadius, heroFillPaint)

    val heroRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      style = Paint.Style.STROKE
      strokeWidth = 6f
    }
    canvas.drawCircle(heroCenterX, heroCenterY, heroRadius, heroRingPaint)

    val heroNumberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      textSize = 132f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    canvas.drawText("${summary.currentStreakDays}", heroCenterX, heroCenterY + 32f, heroNumberPaint)

    val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY.toColorInt()
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val streakUnitLabel = if (isAr) {
      "يوم متتالي"
    } else {
      if (summary.currentStreakDays == 1) "Day Streak" else "Days Streak"
    }
    canvas.drawText(streakUnitLabel, heroCenterX, heroCenterY + 92f, heroLabelPaint)

    // 5. Two side-by-side stat cards (Best Streak & Today's Progress)
    val cardTop = 650f
    val cardBottom = 815f
    val cardGap = 32f
    val leftCardRect = RectF(96f, cardTop, w / 2f - cardGap / 2f, cardBottom)
    val rightCardRect = RectF(w / 2f + cardGap / 2f, cardTop, w - 96f, cardBottom)

    val statCardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_EMERALD_CARD.toColorInt()
      style = Paint.Style.FILL
    }
    val statCardBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 100
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }

    listOf(leftCardRect, rightCardRect).forEach { rect ->
      canvas.drawRoundRect(rect, 24f, 24f, statCardBg)
      canvas.drawRoundRect(rect, 24f, 24f, statCardBorder)
    }

    val statTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      textSize = 26f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY.toColorInt()
      textSize = 46f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val bestTitle = if (isAr) "أفضل سلسلة" else "Best Streak"
    val bestValue = if (isAr) "${summary.bestStreakDays} يوم" else "${summary.bestStreakDays} days"
    val todayTitle = if (isAr) "صلوات اليوم" else "Today's Prayers"
    val todayValue = "${summary.todayCompletedCount} / ${summary.todayTotalCount}"

    // In RTL, place Best Streak on the right card and Today on the left card for natural reading order
    val bestRect = if (isAr) rightCardRect else leftCardRect
    val todayRect = if (isAr) leftCardRect else rightCardRect

    canvas.drawText(bestTitle, bestRect.centerX(), bestRect.top + 56f, statTitlePaint)
    canvas.drawText(bestValue, bestRect.centerX(), bestRect.top + 122f, statValuePaint)

    canvas.drawText(todayTitle, todayRect.centerX(), todayRect.top + 56f, statTitlePaint)
    canvas.drawText(todayValue, todayRect.centerX(), todayRect.top + 122f, statValuePaint)

    // 6. Five-prayer progress dots bar
    val totalDots = summary.todayTotalCount.coerceAtLeast(1)
    val dotRadius = 14f
    val dotSpacing = 52f
    val totalWidth = (totalDots - 1) * dotSpacing
    val startX = (w - totalWidth) / 2f
    val dotY = 885f

    val filledDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      style = Paint.Style.FILL
    }
    val emptyDotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 110
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }

    for (i in 0 until totalDots) {
      val visualIndex = if (isAr) (totalDots - 1 - i) else i
      val cx = startX + visualIndex * dotSpacing
      if (i < summary.todayCompletedCount) {
        canvas.drawCircle(cx, dotY, dotRadius, filledDotPaint)
      } else {
        canvas.drawCircle(cx, dotY, dotRadius, emptyDotPaint)
      }
    }

    // 7. Footer branding
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      alpha = 200
      textSize = 24f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val cleanName = displayName.trim()
    val footerText = if (cleanName.isNotEmpty() && !cleanName.equals("Taha", ignoreCase = true) && !cleanName.equals("Taha Azan", ignoreCase = true)) {
      "$cleanName • $brandName"
    } else {
      brandName
    }
    canvas.drawText(footerText, w / 2f, h - 86f, footerPaint)

    return bitmap
  }

  fun saveStreakCardForShare(
    context: Context,
    bitmap: Bitmap,
  ): Uri? = runCatching {
    val appCtx = context.applicationContext
    val dir = File(appCtx.cacheDir, SHARED_CARDS_DIR).apply { mkdirs() }
    val outFile = File(dir, STREAK_FILE_NAME)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
    }
    FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", outFile)
  }.getOrNull()

  fun shareStreakCard(
    context: Context,
    summary: PrayerStreakSummary,
    language: AppLanguage,
    displayName: String = "",
  ): Boolean {
    val isAr = language == AppLanguage.AR || language == AppLanguage.UR
    val title = if (isAr) {
      "سلسلة صلواتي في طه أذان"
    } else {
      "My Prayer Streak on Taha Azan"
    }
    val bitmap = renderStreakCardBitmap(
      summary = summary,
      language = language,
      displayName = displayName,
    )
    val uri = try {
      saveStreakCardForShare(context, bitmap)
    } finally {
      bitmap.recycle()
    } ?: return false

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
