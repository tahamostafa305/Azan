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
import java.io.File
import java.io.FileOutputStream

/**
 * Formats and renders a shareable weekly/monthly worship report card PNG (1080x1080)
 * in the app's obsidian/emerald/gold palette and shares it via FileProvider.
 */
object WorshipReportShareHelper {

  const val CARD_WIDTH_PX = 1080
  const val CARD_HEIGHT_PX = 1080
  const val SHARED_CARDS_DIR = "shared_cards"
  const val REPORT_FILE_NAME = "taha_azan_worship_report.png"

  private const val COLOR_OBSIDIAN = "#0B1210"
  private const val COLOR_EMERALD = "#142620"
  private const val COLOR_EMERALD_CARD = "#1A332A"
  private const val COLOR_GOLD = "#F5D77F"
  private const val COLOR_TEXT_PRIMARY = "#F8FAFC"
  private const val COLOR_TEXT_SECONDARY = "#CBD5E1"

  fun buildWorshipReportText(
    periodLabel: String,
    prayersLogged: Int,
    currentStreak: Int,
    onTimeCount: Int,
    jamaahCount: Int,
    qadaCount: Int,
    dhikrTotal: Int,
    quranPages: Int,
    isArabic: Boolean,
  ): String {
    val cleanPeriod = periodLabel.trim()
    return if (isArabic) {
      buildString {
        appendLine("تقرير العبادة — طه أذان")
        if (cleanPeriod.isNotEmpty()) appendLine("الفترة: $cleanPeriod")
        appendLine("الصلوات المسجلة: $prayersLogged")
        appendLine("السلسلة الحالية: $currentStreak يوم")
        appendLine("في وقتها: $onTimeCount | جماعة: $jamaahCount | قضاء: $qadaCount")
        appendLine("الأذكار والتسبيح: $dhikrTotal")
        append("صفحات القرآن: $quranPages")
      }
    } else {
      buildString {
        appendLine("Worship Report — Taha Azan")
        if (cleanPeriod.isNotEmpty()) appendLine("Period: $cleanPeriod")
        appendLine("Prayers Logged: $prayersLogged")
        appendLine("Current Streak: $currentStreak days")
        appendLine("On Time: $onTimeCount | Jama'ah: $jamaahCount | Qada: $qadaCount")
        appendLine("Dhikr & Tasbih: $dhikrTotal")
        append("Quran Pages: $quranPages")
      }
    }
  }

  fun renderWorshipReportBitmap(
    periodLabel: String,
    prayersLogged: Int,
    currentStreak: Int,
    onTimeCount: Int,
    jamaahCount: Int,
    qadaCount: Int,
    dhikrTotal: Int,
    quranPages: Int,
    isArabic: Boolean,
    displayName: String = "",
  ): Bitmap {
    val brandName = if (isArabic) "طه أذان" else "Taha Azan"
    val bitmap = createBitmap(CARD_WIDTH_PX, CARD_HEIGHT_PX)
    val canvas = Canvas(bitmap)
    val w = CARD_WIDTH_PX.toFloat()
    val h = CARD_HEIGHT_PX.toFloat()

    // 1. Obsidian -> Emerald gradient background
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

    // 3. Brand title & report subtitle
    val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      textSize = 54f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    canvas.drawText(brandName, w / 2f, 142f, brandPaint)

    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      textSize = 32f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val subtitleText = if (isArabic) {
      "تقرير العبادة • $periodLabel"
    } else {
      "Worship Report • $periodLabel"
    }
    canvas.drawText(subtitleText, w / 2f, 198f, subtitlePaint)

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 130
      strokeWidth = 2.5f
    }
    canvas.drawLine(w * 0.28f, 230f, w * 0.72f, 230f, dividerPaint)

    val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_EMERALD_CARD.toColorInt()
      style = Paint.Style.FILL
    }
    val cardBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      alpha = 100
      style = Paint.Style.STROKE
      strokeWidth = 2f
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      textSize = 26f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val heroValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = goldColor
      textSize = 68f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    val statValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_PRIMARY.toColorInt()
      textSize = 46f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    // 4. Top row: Prayers Logged & Current Streak
    val topRowTop = 278f
    val topRowBottom = 472f
    val gap = 28f
    val leftTopCard = RectF(92f, topRowTop, w / 2f - gap / 2f, topRowBottom)
    val rightTopCard = RectF(w / 2f + gap / 2f, topRowTop, w - 92f, topRowBottom)
    listOf(leftTopCard, rightTopCard).forEach { rect ->
      canvas.drawRoundRect(rect, 24f, 24f, cardBgPaint)
      canvas.drawRoundRect(rect, 24f, 24f, cardBorderPaint)
    }

    val prayersCard = if (isArabic) rightTopCard else leftTopCard
    val streakCard = if (isArabic) leftTopCard else rightTopCard

    canvas.drawText(
      if (isArabic) "الصلوات المسجلة" else "Prayers Logged",
      prayersCard.centerX(),
      prayersCard.top + 56f,
      labelPaint,
    )
    canvas.drawText(
      "$prayersLogged",
      prayersCard.centerX(),
      prayersCard.top + 142f,
      heroValuePaint,
    )

    canvas.drawText(
      if (isArabic) "السلسلة الحالية" else "Current Streak",
      streakCard.centerX(),
      streakCard.top + 56f,
      labelPaint,
    )
    canvas.drawText(
      if (isArabic) "$currentStreak يوم" else "$currentStreak d",
      streakCard.centerX(),
      streakCard.top + 142f,
      heroValuePaint,
    )

    // 5. Middle row: On Time / Jama'ah / Qada breakdown
    val midTop = 510f
    val midBottom = 682f
    val innerWidth = w - 184f
    val colWidth = (innerWidth - gap * 2f) / 3f
    val col1 = RectF(92f, midTop, 92f + colWidth, midBottom)
    val col2 = RectF(col1.right + gap, midTop, col1.right + gap + colWidth, midBottom)
    val col3 = RectF(col2.right + gap, midTop, w - 92f, midBottom)

    val breakdownItems = if (isArabic) {
      listOf(
        Triple(col3, "في وقتها", onTimeCount),
        Triple(col2, "جماعة", jamaahCount),
        Triple(col1, "قضاء", qadaCount),
      )
    } else {
      listOf(
        Triple(col1, "On Time", onTimeCount),
        Triple(col2, "Jama'ah", jamaahCount),
        Triple(col3, "Qada", qadaCount),
      )
    }
    breakdownItems.forEach { (rect, title, value) ->
      canvas.drawRoundRect(rect, 22f, 22f, cardBgPaint)
      canvas.drawRoundRect(rect, 22f, 22f, cardBorderPaint)
      canvas.drawText(title, rect.centerX(), rect.top + 54f, labelPaint)
      canvas.drawText("$value", rect.centerX(), rect.top + 124f, statValuePaint)
    }

    // 6. Bottom row: Dhikr Total & Quran Pages
    val botTop = 720f
    val botBottom = 892f
    val leftBotCard = RectF(92f, botTop, w / 2f - gap / 2f, botBottom)
    val rightBotCard = RectF(w / 2f + gap / 2f, botTop, w - 92f, botBottom)
    listOf(leftBotCard, rightBotCard).forEach { rect ->
      canvas.drawRoundRect(rect, 24f, 24f, cardBgPaint)
      canvas.drawRoundRect(rect, 24f, 24f, cardBorderPaint)
    }

    val dhikrCard = if (isArabic) rightBotCard else leftBotCard
    val quranCard = if (isArabic) leftBotCard else rightBotCard

    canvas.drawText(
      if (isArabic) "الأذكار والتسبيح" else "Dhikr & Tasbih",
      dhikrCard.centerX(),
      dhikrCard.top + 54f,
      labelPaint,
    )
    canvas.drawText("$dhikrTotal", dhikrCard.centerX(), dhikrCard.top + 124f, statValuePaint)

    canvas.drawText(
      if (isArabic) "صفحات القرآن" else "Quran Pages",
      quranCard.centerX(),
      quranCard.top + 54f,
      labelPaint,
    )
    canvas.drawText("$quranPages", quranCard.centerX(), quranCard.top + 124f, statValuePaint)

    // 7. Footer branding
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_TEXT_SECONDARY.toColorInt()
      alpha = 200
      textSize = 24f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val cleanName = displayName.trim()
    val footerText = if (
      cleanName.isNotEmpty() &&
      !cleanName.equals("Taha", ignoreCase = true) &&
      !cleanName.equals("Taha Azan", ignoreCase = true)
    ) {
      "$cleanName • $brandName"
    } else {
      brandName
    }
    canvas.drawText(footerText, w / 2f, h - 86f, footerPaint)

    return bitmap
  }

  fun saveWorshipReportForShare(
    context: Context,
    bitmap: Bitmap,
  ): Uri? = runCatching {
    val appCtx = context.applicationContext
    val dir = File(appCtx.cacheDir, SHARED_CARDS_DIR).apply { mkdirs() }
    val outFile = File(dir, REPORT_FILE_NAME)
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 96, stream)
    }
    FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", outFile)
  }.getOrNull()

  fun shareWorshipReportCard(
    context: Context,
    periodLabel: String,
    prayersLogged: Int,
    currentStreak: Int,
    onTimeCount: Int,
    jamaahCount: Int,
    qadaCount: Int,
    dhikrTotal: Int,
    quranPages: Int,
    isArabic: Boolean,
    displayName: String = "",
  ): Boolean = runCatching {
    val title = if (isArabic) {
      "تقرير عبادتي في طه أذان"
    } else {
      "My Worship Report on Taha Azan"
    }
    val shareText = buildWorshipReportText(
      periodLabel = periodLabel,
      prayersLogged = prayersLogged,
      currentStreak = currentStreak,
      onTimeCount = onTimeCount,
      jamaahCount = jamaahCount,
      qadaCount = qadaCount,
      dhikrTotal = dhikrTotal,
      quranPages = quranPages,
      isArabic = isArabic,
    )
    val bitmap = renderWorshipReportBitmap(
      periodLabel = periodLabel,
      prayersLogged = prayersLogged,
      currentStreak = currentStreak,
      onTimeCount = onTimeCount,
      jamaahCount = jamaahCount,
      qadaCount = qadaCount,
      dhikrTotal = dhikrTotal,
      quranPages = quranPages,
      isArabic = isArabic,
      displayName = displayName,
    )
    val uri = try {
      saveWorshipReportForShare(context, bitmap)
    } finally {
      bitmap.recycle()
    } ?: return false

    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, shareText)
      putExtra(Intent.EXTRA_SUBJECT, title)
      clipData = ClipData.newRawUri(title, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, title).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
    true
  }.getOrDefault(false)
}
