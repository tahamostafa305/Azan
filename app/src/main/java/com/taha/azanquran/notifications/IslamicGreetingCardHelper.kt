package com.taha.azanquran.notifications

import android.content.ClipData
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.taha.azanquran.R
import java.io.File
import java.io.FileOutputStream

enum class GreetingCardTemplate(
  val key: String,
  val titleEn: String,
  val titleAr: String,
  val subtitleEn: String,
  val subtitleAr: String,
  val accentColorHex: String,
  val topBgHex: String,
  val bottomBgHex: String,
) {
  RAMADAN(
    "RAMADAN",
    "Ramadan Mubarak",
    "رمضان مبارك",
    "May this blessed month bring light, mercy, and accepted fasting.",
    "تقبل الله صيامكم وقيامكم وبارك لكم في الشهر الفضيل",
    "#F59E0B",
    "#2B1606",
    "#050505",
  ),
  EID_FITR(
    "EID_FITR",
    "Eid Mubarak",
    "عيد فطر مبارك",
    "Taqabbal Allahu minna wa minkum • Joy & peace to you and your family.",
    "تقبل الله منا ومنكم صالح الأعمال وكل عام وأنتم بخير",
    "#FCD34D",
    "#331C07",
    "#050505",
  ),
  JUMUAH(
    "JUMUAH",
    "Jumu'ah Mubarak",
    "جمعة مباركة",
    "Send abundant Salawat upon the Prophet ﷺ & remember Surah Al-Kahf.",
    "أكثروا من الصلاة على النبي ﷺ ولا تنسوا قراءة سورة الكهف",
    "#FBBF24",
    "#261708",
    "#060504",
  ),
  DUA(
    "DUA",
    "Taha Blessing",
    "دعاء ومودة",
    "O Allah, bless our hearts with tranquility, gratitude, and steadfast faith.",
    "اللهم بارك لنا في أوقاتنا وارزقنا السكينة واليقين",
    "#F59E0B",
    "#221307",
    "#050505",
  ),
}

object IslamicGreetingCardHelper {

  private const val TAG = "IslamicGreetingCard"

  // Signature Taha Azan & Quran palette (OLED Obsidian Black & Warm Amber Sunset)
  private const val COLOR_OBSIDIAN_DEEP = "#050505"
  private const val COLOR_OBSIDIAN_CARD = "#0E0C0A"
  private const val COLOR_AMBER_DARK = "#331A06"
  private const val COLOR_AMBER_BRONZE = "#92400E"
  private const val COLOR_AMBER_PRIMARY = "#F59E0B"
  private const val COLOR_AMBER_LIGHT = "#FCD34D"
  private const val COLOR_IVORY_TEXT = "#FAF7F2"
  private const val COLOR_WARM_SAND = "#E7D7BE"
  private const val COLOR_CREAM_SOFT = "#FEF3C7"

  fun renderGreetingCardPng(
    context: Context,
    template: GreetingCardTemplate,
    customMessage: String,
    senderName: String,
    useArabic: Boolean,
  ): File {
    val width = 1080
    val height = 1080
    val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val accentColor = template.accentColorHex.toColorInt()
    val amiriBold = loadArabicTypeface(context, bold = true)
    val amiriRegular = loadArabicTypeface(context, bold = false)
    val uiBold = loadUiTypeface(context, bold = true)

    drawObsidianMihrabBackdrop(
      context = context,
      canvas = canvas,
      width = width,
      height = height,
      midWarmHex = template.topBgHex,
      accentHex = template.accentColorHex,
    )

    // Top warm amber capsule badge
    val badgeLabel = if (useArabic) "بطاقة تهنئة" else "Islamic Greeting"
    drawAmberPill(
      canvas = canvas,
      centerX = width / 2f,
      centerY = 236f,
      text = badgeLabel,
      textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CREAM_SOFT.toColorInt()
        textSize = 30f
        textAlign = Paint.Align.CENTER
        typeface = uiBold
      },
      fillColor = Color.argb(56, 245, 158, 11),
      strokeColor = Color.argb(175, 252, 211, 77),
    )

    // Primary greeting title
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_IVORY_TEXT.toColorInt()
      textSize = 76f
      textAlign = Paint.Align.CENTER
      typeface = amiriBold
      setShadowLayer(14f, 0f, 4f, Color.argb(160, 0, 0, 0))
    }
    val heading = if (useArabic) template.titleAr else template.titleEn
    canvas.drawText(heading, width / 2f, 402f, titlePaint)

    // Secondary bilingual subtitle
    val secondaryTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 40f
      textAlign = Paint.Align.CENTER
      typeface = if (useArabic) uiBold else amiriBold
    }
    canvas.drawText(
      if (useArabic) template.titleEn else template.titleAr,
      width / 2f,
      468f,
      secondaryTitlePaint,
    )

    drawOrnamentalDivider(canvas, width / 2f, 518f, halfWidth = 220f, accentColor = accentColor)

    // Body message wrapped by pixel width
    val bodyText = customMessage.trim().ifBlank {
      if (useArabic) template.subtitleAr else template.subtitleEn
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_WARM_SAND.toColorInt()
      textSize = if (useArabic) 42f else 34f
      textAlign = Paint.Align.CENTER
      typeface = if (useArabic) amiriRegular else uiBold
    }
    val lines = wrapTextByWidth(bodyText, bodyPaint, maxWidthPx = width - 260f)
    var y = 598f
    val step = if (useArabic) 62f else 48f
    for (line in lines.take(4)) {
      canvas.drawText(line, width / 2f, y, bodyPaint)
      y += step
    }

    if (senderName.isNotBlank()) {
      drawAmberPill(
        canvas = canvas,
        centerX = width / 2f,
        centerY = 842f,
        text = "— $senderName —",
        textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = COLOR_AMBER_LIGHT.toColorInt()
          textSize = 30f
          textAlign = Paint.Align.CENTER
          typeface = amiriBold
        },
        fillColor = Color.argb(42, 245, 158, 11),
        strokeColor = Color.argb(110, 252, 211, 77),
      )
    }

    drawBrandedFooter(context, canvas, width, footerY = 958f, useArabic = useArabic)

    val outFile = createFreshCardFile(context, "taha_card_v2_${template.key.lowercase()}")
    try {
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
      }
    } finally {
      bitmap.recycle()
    }
    return outFile
  }

  fun shareGreetingCard(
    context: Context,
    template: GreetingCardTemplate,
    customMessage: String,
    senderName: String,
    useArabic: Boolean,
  ): Boolean {
    return runCatching {
      val file = renderGreetingCardPng(context, template, customMessage, senderName, useArabic)
      launchImageShareChooser(
        context = context,
        file = file,
        chooserTitle = if (useArabic) "مشاركة بطاقة التهنئة" else "Share Greeting Card",
      )
    }.onFailure {
      Log.e(TAG, "Failed to share greeting card", it)
    }.getOrDefault(false)
  }

  fun renderDailyInspirationPng(
    context: Context,
    item: com.taha.azanquran.domain.dhikr.DailyInspirationItem,
    useArabic: Boolean,
  ): File {
    val width = 1080
    val height = 1080
    val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val isAyah = item.type == com.taha.azanquran.domain.dhikr.InspirationType.AYAH
    val warmMidHex = if (isAyah) COLOR_AMBER_DARK else "#2C1808"
    val accentHex = if (isAyah) COLOR_AMBER_PRIMARY else COLOR_AMBER_LIGHT
    val accentColor = accentHex.toColorInt()

    val amiriBold = loadArabicTypeface(context, bold = true)
    val uiBold = loadUiTypeface(context, bold = true)
    val uiRegular = loadUiTypeface(context, bold = false)

    drawObsidianMihrabBackdrop(
      context = context,
      canvas = canvas,
      width = width,
      height = height,
      midWarmHex = warmMidHex,
      accentHex = accentHex,
    )

    // Top luminous amber pill badge inside the Mihrab crown
    val badgeText = when {
      isAyah && useArabic -> "آية اليوم"
      isAyah -> "Daily Ayah"
      useArabic -> "حديث اليوم"
      else -> "Daily Hadith"
    }
    drawAmberPill(
      canvas = canvas,
      centerX = width / 2f,
      centerY = 242f,
      text = badgeText,
      textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CREAM_SOFT.toColorInt()
        textSize = 32f
        textAlign = Paint.Align.CENTER
        typeface = if (useArabic) amiriBold else uiBold
      },
      fillColor = Color.argb(58, 245, 158, 11),
      strokeColor = Color.argb(185, 252, 211, 77),
      horizontalPadding = 44f,
      verticalPadding = 16f,
    )

    // Format verse with authentic Quranic / Hadith framing marks
    val rawArabic = item.arabicText.trim()
    val framedArabic = when {
      isAyah && !rawArabic.startsWith("﴿") -> "﴿ $rawArabic ﴾"
      !isAyah && !rawArabic.startsWith("«") -> "« $rawArabic »"
      else -> rawArabic
    }

    // Dynamic typographic scale so short verses feel commanding and long verses stay airy
    val arabicSize = when {
      rawArabic.length <= 36 -> 74f
      rawArabic.length <= 72 -> 62f
      rawArabic.length <= 120 -> 54f
      rawArabic.length <= 185 -> 46f
      else -> 40f
    }
    val arabicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_IVORY_TEXT.toColorInt()
      textSize = arabicSize
      textAlign = Paint.Align.CENTER
      typeface = amiriBold
      setShadowLayer(16f, 0f, 5f, Color.argb(175, 0, 0, 0))
    }
    val maxTextWidth = width - 250f
    val arLines = wrapTextByWidth(framedArabic, arabicPaint, maxWidthPx = maxTextWidth).take(6)
    val arStep = arabicSize * 1.56f
    val arBlockHeight = (arLines.size - 1).coerceAtLeast(0) * arStep

    if (useArabic) {
      val blockCenterY = 528f
      val firstLineY = (blockCenterY - arBlockHeight / 2f + arabicSize * 0.25f).coerceIn(360f, 540f)
      val topOrnamentY = (firstLineY - arabicSize * 1.15f).coerceAtLeast(312f)
      val bottomOrnamentY = (firstLineY + arBlockHeight + arabicSize * 0.85f).coerceAtMost(752f)

      drawOrnamentalDivider(canvas, width / 2f, topOrnamentY, halfWidth = 190f, accentColor = accentColor)

      var y = firstLineY
      for (line in arLines) {
        canvas.drawText(line, width / 2f, y, arabicPaint)
        y += arStep
      }

      drawOrnamentalDivider(canvas, width / 2f, bottomOrnamentY, halfWidth = 190f, accentColor = accentColor)
    } else {
      drawOrnamentalDivider(canvas, width / 2f, 316f, halfWidth = 190f, accentColor = accentColor)
      var y = 398f
      for (line in arLines.take(4)) {
        canvas.drawText(line, width / 2f, y, arabicPaint)
        y += arStep
      }

      val enPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_WARM_SAND.toColorInt()
        textSize = 31f
        textAlign = Paint.Align.CENTER
        typeface = uiRegular
      }
      val enLines = wrapTextByWidth("\"${item.englishText}\"", enPaint, maxWidthPx = width - 240f).take(4)
      var ey = (y + 22f).coerceIn(560f, 650f)
      for (line in enLines) {
        canvas.drawText(line, width / 2f, ey, enPaint)
        ey += 44f
      }
      drawOrnamentalDivider(
        canvas,
        width / 2f,
        (ey + 14f).coerceAtMost(762f),
        halfWidth = 190f,
        accentColor = accentColor,
      )
    }

    // Source citation badge (e.g., سورة البقرة • آية ١٥٣)
    val sourceText = if (useArabic) item.sourceAr else item.sourceEn
    drawAmberPill(
      canvas = canvas,
      centerX = width / 2f,
      centerY = 824f,
      text = sourceText,
      textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_AMBER_LIGHT.toColorInt()
        textSize = 30f
        textAlign = Paint.Align.CENTER
        typeface = if (useArabic) amiriBold else uiBold
      },
      fillColor = Color.argb(38, 245, 158, 11),
      strokeColor = Color.argb(115, 252, 211, 77),
      horizontalPadding = 36f,
      verticalPadding = 14f,
    )

    // Branded footer with Taha launcher emblem
    drawBrandedFooter(context, canvas, width, footerY = 958f, useArabic = useArabic)

    val outFile = createFreshCardFile(context, "taha_inspiration_v2_${item.id}")
    try {
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
      }
    } finally {
      bitmap.recycle()
    }
    return outFile
  }

  fun shareDailyInspirationPng(
    context: Context,
    item: com.taha.azanquran.domain.dhikr.DailyInspirationItem,
    useArabic: Boolean,
  ): Boolean {
    return runCatching {
      val file = renderDailyInspirationPng(context, item, useArabic)
      launchImageShareChooser(
        context = context,
        file = file,
        chooserTitle = if (useArabic) "مشاركة بطاقة اليوم" else "Share Daily Inspiration Card",
      )
    }.onFailure {
      Log.e(TAG, "Failed to share daily inspiration card", it)
    }.getOrDefault(false)
  }

  fun shareDailyInspirationText(
    context: Context,
    item: com.taha.azanquran.domain.dhikr.DailyInspirationItem,
    useArabic: Boolean,
  ): Boolean {
    return runCatching {
      val text = if (useArabic) {
        "${item.arabicText}\n\n— ${item.sourceAr}\n\nعبر تطبيق طه أذان وقرآن • Taha"
      } else {
        "${item.arabicText}\n\n\"${item.englishText}\"\n— ${item.sourceEn}\n\nShared via Taha Azan & Quran"
      }
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
      }
      val chooser = Intent.createChooser(
        sendIntent,
        if (useArabic) "مشاركة النص" else "Share Inspiration",
      ).apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  data class RamadanImsakiyahRowData(
    val dayNumber: Int,
    val gregorianLabel: String,
    val imsak: String,
    val fajr: String,
    val maghrib: String,
  )

  fun renderRamadanImsakiyahPng(
    context: Context,
    hijriYear: Int,
    cityName: String,
    rows: List<RamadanImsakiyahRowData>,
    useArabic: Boolean,
  ): File {
    val width = 1080
    val height = 1620
    val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val amiriBold = loadArabicTypeface(context, bold = true)
    val uiBold = loadUiTypeface(context, bold = true)

    // Obsidian & Warm Amber Sunset vertical gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f, 0f, 0f, height.toFloat(),
        intArrayOf(
          COLOR_OBSIDIAN_DEEP.toColorInt(),
          "#2B1606".toColorInt(),
          "#170D05".toColorInt(),
          COLOR_OBSIDIAN_DEEP.toColorInt(),
        ),
        floatArrayOf(0f, 0.25f, 0.65f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // Subtle radial top sunset glow
    val topGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        width / 2f, 140f, width * 0.65f,
        intArrayOf(Color.argb(65, 245, 158, 11), Color.TRANSPARENT),
        floatArrayOf(0f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), 520f, topGlow)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 4f
      shader = LinearGradient(
        0f, 0f, width.toFloat(), height.toFloat(),
        intArrayOf(
          COLOR_AMBER_BRONZE.toColorInt(),
          COLOR_AMBER_LIGHT.toColorInt(),
          COLOR_AMBER_PRIMARY.toColorInt(),
          COLOR_AMBER_BRONZE.toColorInt(),
        ),
        null,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRoundRect(RectF(32f, 32f, width - 32f, height - 32f), 36f, 36f, borderPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_AMBER_LIGHT.toColorInt()
      textSize = 52f
      textAlign = Paint.Align.CENTER
      typeface = amiriBold
    }
    val title = if (useArabic) "إمساكية رمضان $hijriYear هـ" else "Ramadan $hijriYear AH Imsakiyah"
    canvas.drawText(title, width / 2f, 114f, titlePaint)

    val cityPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_WARM_SAND.toColorInt()
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = uiBold
    }
    canvas.drawText("$cityName • طه أذان وقرآن", width / 2f, 162f, cityPaint)

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_AMBER_PRIMARY.toColorInt()
      textSize = 26f
      textAlign = Paint.Align.CENTER
      typeface = uiBold
    }
    val colX = floatArrayOf(120f, 310f, 540f, 750f, 950f)
    val headers = if (useArabic) {
      arrayOf("اليوم", "التاريخ", "الإمساك", "الفجر", "المغرب")
    } else {
      arrayOf("Day", "Date", "Imsak", "Fajr", "Iftar")
    }
    for (i in headers.indices) {
      canvas.drawText(headers[i], colX[i], 224f, headerPaint)
    }

    val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#4B3B24".toColorInt()
      strokeWidth = 2f
    }
    canvas.drawLine(64f, 242f, width - 64f, 242f, dividerPaint)

    val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_IVORY_TEXT.toColorInt()
      textSize = 24f
      textAlign = Paint.Align.CENTER
    }
    val iftarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_AMBER_LIGHT.toColorInt()
      textSize = 24f
      textAlign = Paint.Align.CENTER
      typeface = uiBold
    }
    val altBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(24, 245, 158, 11)
    }

    var y = 280f
    rows.take(30).forEachIndexed { idx, row ->
      if (idx % 2 == 0) {
        canvas.drawRoundRect(RectF(60f, y - 26f, width - 60f, y + 12f), 8f, 8f, altBgPaint)
      }
      canvas.drawText(row.dayNumber.toString(), colX[0], y, rowPaint)
      canvas.drawText(row.gregorianLabel, colX[1], y, rowPaint)
      canvas.drawText(row.imsak, colX[2], y, rowPaint)
      canvas.drawText(row.fajr, colX[3], y, rowPaint)
      canvas.drawText(row.maghrib, colX[4], y, iftarPaint)
      y += 42f
    }

    drawBrandedFooter(context, canvas, width, footerY = height - 66f, useArabic = useArabic)

    val outFile = createFreshCardFile(context, "taha_ramadan_imsakiyah_v2_$hijriYear")
    try {
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
      }
    } finally {
      bitmap.recycle()
    }
    return outFile
  }

  fun shareRamadanImsakiyahPng(
    context: Context,
    hijriYear: Int,
    cityName: String,
    rows: List<RamadanImsakiyahRowData>,
    useArabic: Boolean,
  ): Boolean {
    return runCatching {
      val file = renderRamadanImsakiyahPng(context, hijriYear, cityName, rows, useArabic)
      launchImageShareChooser(
        context = context,
        file = file,
        chooserTitle = if (useArabic) "مشاركة إمساكية رمضان" else "Share Ramadan Imsakiyah",
      )
    }.onFailure {
      Log.e(TAG, "Failed to share Ramadan imsakiyah card", it)
    }.getOrDefault(false)
  }

  fun shareRamadanImsakiyahText(
    context: Context,
    hijriYear: Int,
    cityName: String,
    rows: List<RamadanImsakiyahRowData>,
    useArabic: Boolean,
  ): Boolean {
    return runCatching {
      val header = if (useArabic) {
        "إمساكية رمضان $hijriYear هـ • $cityName\n" +
          "اليوم | التاريخ | الإمساك | الفجر | المغرب\n"
      } else {
        "Ramadan $hijriYear AH Imsakiyah • $cityName\n" +
          "Day | Date | Imsak | Fajr | Maghrib (Iftar)\n"
      }
      val body = rows.joinToString("\n") { r ->
        "${r.dayNumber} | ${r.gregorianLabel} | ${r.imsak} | ${r.fajr} | ${r.maghrib}"
      }
      val fullText = "$header$body\n\nطه أذان وقرآن • Taha"
      val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, fullText)
      }
      val chooser = Intent.createChooser(
        sendIntent,
        if (useArabic) "مشاركة الإمساكية كنص" else "Share Imsakiyah as Text",
      ).apply {
        if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  fun renderAyahImageCardPng(
    context: Context,
    surahArabicName: String,
    surahEnglishName: String,
    surahNumber: Int,
    ayahNumber: Int,
    arabicText: String,
    translationText: String = "",
    useArabic: Boolean = true,
  ): File {
    val width = 1080
    val height = 1080
    val bitmap = createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val amiriBold = loadArabicTypeface(context, bold = true)
    val uiBold = loadUiTypeface(context, bold = true)
    val uiRegular = loadUiTypeface(context, bold = false)
    val accentColor = COLOR_AMBER_PRIMARY.toColorInt()

    drawObsidianMihrabBackdrop(
      context = context,
      canvas = canvas,
      width = width,
      height = height,
      midWarmHex = COLOR_AMBER_DARK,
      accentHex = COLOR_AMBER_PRIMARY,
    )

    val headerLabel = if (useArabic) {
      "$surahArabicName • آية $ayahNumber"
    } else {
      "$surahEnglishName ($surahNumber:$ayahNumber)"
    }
    drawAmberPill(
      canvas = canvas,
      centerX = width / 2f,
      centerY = 238f,
      text = headerLabel,
      textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_CREAM_SOFT.toColorInt()
        textSize = 31f
        textAlign = Paint.Align.CENTER
        typeface = if (useArabic) amiriBold else uiBold
      },
      fillColor = Color.argb(58, 245, 158, 11),
      strokeColor = Color.argb(180, 252, 211, 77),
      horizontalPadding = 40f,
      verticalPadding = 14f,
    )

    val cleanArabic = arabicText.trim()
    val framedArabic = if (cleanArabic.startsWith("﴿")) cleanArabic else "﴿ $cleanArabic ﴾"
    val arabicSize = when {
      cleanArabic.length <= 45 -> 68f
      cleanArabic.length <= 100 -> 56f
      cleanArabic.length <= 180 -> 46f
      cleanArabic.length <= 280 -> 39f
      else -> 34f
    }
    val arabicPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_IVORY_TEXT.toColorInt()
      textSize = arabicSize
      textAlign = Paint.Align.CENTER
      typeface = amiriBold
      setShadowLayer(14f, 0f, 4f, Color.argb(170, 0, 0, 0))
    }
    val arLines = wrapTextByWidth(framedArabic, arabicPaint, maxWidthPx = width - 250f).take(7)
    val arStep = arabicSize * 1.52f
    val showTranslation = translationText.isNotBlank() && !useArabic

    if (!showTranslation) {
      val blockHeight = (arLines.size - 1).coerceAtLeast(0) * arStep
      val firstY = (530f - blockHeight / 2f + arabicSize * 0.25f).coerceIn(340f, 540f)
      drawOrnamentalDivider(
        canvas,
        width / 2f,
        (firstY - arabicSize * 1.1f).coerceAtLeast(304f),
        halfWidth = 190f,
        accentColor = accentColor,
      )
      var y = firstY
      for (line in arLines) {
        canvas.drawText(line, width / 2f, y, arabicPaint)
        y += arStep
      }
      drawOrnamentalDivider(
        canvas,
        width / 2f,
        (firstY + blockHeight + arabicSize * 0.8f).coerceAtMost(790f),
        halfWidth = 190f,
        accentColor = accentColor,
      )
    } else {
      drawOrnamentalDivider(canvas, width / 2f, 308f, halfWidth = 190f, accentColor = accentColor)
      var y = 382f
      for (line in arLines.take(5)) {
        canvas.drawText(line, width / 2f, y, arabicPaint)
        y += arStep
      }
      val trPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = COLOR_WARM_SAND.toColorInt()
        textSize = 29f
        textAlign = Paint.Align.CENTER
        typeface = uiRegular
      }
      val trLines = wrapTextByWidth(translationText, trPaint, maxWidthPx = width - 240f).take(4)
      var ty = (y + 24f).coerceIn(590f, 675f)
      for (line in trLines) {
        canvas.drawText(line, width / 2f, ty, trPaint)
        ty += 40f
      }
      drawOrnamentalDivider(
        canvas,
        width / 2f,
        (ty + 14f).coerceAtMost(820f),
        halfWidth = 190f,
        accentColor = accentColor,
      )
    }

    drawBrandedFooter(context, canvas, width, footerY = 958f, useArabic = useArabic)

    val outFile = createFreshCardFile(context, "taha_ayah_v2_${surahNumber}_${ayahNumber}")
    try {
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
      }
    } finally {
      bitmap.recycle()
    }
    return outFile
  }

  fun shareAyahImageCard(
    context: Context,
    surahArabicName: String,
    surahEnglishName: String,
    surahNumber: Int,
    ayahNumber: Int,
    arabicText: String,
    translationText: String = "",
    useArabic: Boolean = true,
  ): Boolean {
    return runCatching {
      val file = renderAyahImageCardPng(
        context = context,
        surahArabicName = surahArabicName,
        surahEnglishName = surahEnglishName,
        surahNumber = surahNumber,
        ayahNumber = ayahNumber,
        arabicText = arabicText,
        translationText = translationText,
        useArabic = useArabic,
      )
      launchImageShareChooser(
        context = context,
        file = file,
        chooserTitle = if (useArabic) "مشاركة الآية كصورة" else "Share Ayah as Image",
      )
    }.onFailure {
      Log.e(TAG, "Failed to share Ayah image card", it)
    }.getOrDefault(false)
  }

  // =========================================================================
  // Shared Taha Obsidian & Warm Amber Sunset Mihrab Canvas Art Primitives
  // =========================================================================

  private fun drawObsidianMihrabBackdrop(
    context: Context,
    canvas: Canvas,
    width: Int,
    height: Int,
    midWarmHex: String,
    accentHex: String,
  ) {
    val w = width.toFloat()
    val h = height.toFloat()

    // 1. Deep OLED Obsidian -> Warm Amber Sunset base gradient
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f, 0f, 0f, h,
        intArrayOf(
          COLOR_OBSIDIAN_DEEP.toColorInt(),
          "#190F06".toColorInt(),
          midWarmHex.toColorInt(),
          "#160D05".toColorInt(),
          COLOR_OBSIDIAN_DEEP.toColorInt(),
        ),
        floatArrayOf(0f, 0.22f, 0.50f, 0.80f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, w, h, bgPaint)

    // 2. Subtle atmospheric Mihrab dawn artwork texture (graceful no-op if unavailable)
    decodeScaledDrawable(context, R.drawable.img_mihrab_dawn_wallpaper, width, height)?.let { bgBmp ->
      try {
        val texPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
          alpha = 48
        }
        val srcRect = centerCropRect(bgBmp.width, bgBmp.height, width, height)
        canvas.drawBitmap(bgBmp, srcRect, Rect(0, 0, width, height), texPaint)
      } finally {
        bgBmp.recycle()
      }
    }

    // 3. Dark obsidian edge vignette for luxury depth
    val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        w / 2f, h * 0.48f, w * 0.76f,
        intArrayOf(
          Color.argb(30, 5, 5, 5),
          Color.argb(145, 5, 5, 5),
          Color.argb(232, 5, 5, 5),
        ),
        floatArrayOf(0f, 0.58f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, w, h, vignettePaint)

    // 4. Warm golden-amber sunset radial halo behind the center verse
    val accentInt = accentHex.toColorInt()
    val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = RadialGradient(
        w / 2f, h * 0.48f, w * 0.46f,
        intArrayOf(
          Color.argb(72, Color.red(accentInt), Color.green(accentInt), Color.blue(accentInt)),
          Color.argb(26, 217, 119, 6),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.52f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawCircle(w / 2f, h * 0.48f, w * 0.46f, glowPaint)

    // 5. Outer brushed-gold card frame
    val outerGoldBrush = LinearGradient(
      0f, 0f, w, h,
      intArrayOf(
        Color.argb(140, 146, 64, 14),
        Color.argb(235, 252, 211, 77),
        Color.argb(190, 245, 158, 11),
        Color.argb(140, 146, 64, 14),
      ),
      null,
      Shader.TileMode.CLAMP,
    )
    val outerFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 3.5f
      shader = outerGoldBrush
    }
    canvas.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 46f, 46f, outerFramePaint)

    // 6. Signature Taha Islamic Pointed Mihrab Arch framing the verse canvas
    val left = 82f
    val right = w - 82f
    val archSpringY = 300f
    val archApexY = 92f
    val bottomY = h - 168f

    val mihrabPath = Path().apply {
      moveTo(left, bottomY - 34f)
      lineTo(left, archSpringY)
      cubicTo(
        left + 12f, archSpringY - 122f,
        w * 0.36f, archApexY + 62f,
        w / 2f, archApexY,
      )
      cubicTo(
        w * 0.64f, archApexY + 62f,
        right - 12f, archSpringY - 122f,
        right, archSpringY,
      )
      lineTo(right, bottomY - 34f)
      quadTo(right, bottomY, right - 34f, bottomY)
      lineTo(left + 34f, bottomY)
      quadTo(left, bottomY, left, bottomY - 34f)
      close()
    }

    // Translucent obsidian sanctuary interior inside the Mihrab arch
    val mihrabFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      shader = LinearGradient(
        0f, archApexY, 0f, bottomY,
        intArrayOf(
          Color.argb(135, 16, 12, 8),
          Color.argb(165, 12, 10, 8),
          Color.argb(195, 8, 7, 6),
        ),
        null,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawPath(mihrabPath, mihrabFillPaint)

    // Metallic brushed-gold stroke around the Mihrab arch
    val mihrabBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 4.2f
      strokeJoin = Paint.Join.ROUND
      strokeCap = Paint.Cap.ROUND
      shader = LinearGradient(
        left, archApexY, right, bottomY,
        intArrayOf(
          COLOR_AMBER_BRONZE.toColorInt(),
          COLOR_AMBER_LIGHT.toColorInt(),
          COLOR_AMBER_PRIMARY.toColorInt(),
          COLOR_AMBER_LIGHT.toColorInt(),
          COLOR_AMBER_BRONZE.toColorInt(),
        ),
        null,
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawPath(mihrabPath, mihrabBorderPaint)

    // Delicate inner shadow hairline mirroring the Mihrab arch
    val innerHairlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 1.6f
      color = Color.argb(82, 252, 211, 77)
    }
    canvas.save()
    canvas.scale(0.968f, 0.968f, w / 2f, (archApexY + bottomY) / 2f)
    canvas.drawPath(mihrabPath, innerHairlinePaint)
    canvas.restore()

    // 7. Subtle 8-pointed Rub el Hizb Islamic stars in upper spandrels + apex jewel
    drawRubElHizbStar(canvas, cx = 128f, cy = 128f, radius = 34f, color = Color.argb(95, 252, 211, 77))
    drawRubElHizbStar(canvas, cx = w - 128f, cy = 128f, radius = 34f, color = Color.argb(95, 252, 211, 77))
    drawDiamondJewel(canvas, cx = w / 2f, cy = archApexY, radius = 10f, color = COLOR_AMBER_LIGHT.toColorInt())
  }

  private fun drawRubElHizbStar(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Int,
  ) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      this.color = color
    }
    // Two overlapping rotated squares forming the classic 8-pointed Islamic star
    val half = radius * 0.72f
    canvas.save()
    canvas.translate(cx, cy)
    canvas.drawRect(-half, -half, half, half, paint)
    canvas.rotate(45f)
    canvas.drawRect(-half, -half, half, half, paint)
    canvas.restore()

    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      this.color = color
    }
    canvas.drawCircle(cx, cy, 4f, dotPaint)
  }

  private fun drawDiamondJewel(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    color: Int,
  ) {
    val path = Path().apply {
      moveTo(cx, cy - radius)
      lineTo(cx + radius * 0.85f, cy)
      lineTo(cx, cy + radius)
      lineTo(cx - radius * 0.85f, cy)
      close()
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      this.color = color
    }
    canvas.drawPath(path, paint)
  }

  private fun drawOrnamentalDivider(
    canvas: Canvas,
    centerX: Float,
    y: Float,
    halfWidth: Float,
    accentColor: Int,
  ) {
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      strokeWidth = 2.2f
      shader = LinearGradient(
        centerX - halfWidth, y, centerX + halfWidth, y,
        intArrayOf(
          Color.TRANSPARENT,
          Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
          COLOR_AMBER_LIGHT.toColorInt(),
          Color.argb(190, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor)),
          Color.TRANSPARENT,
        ),
        floatArrayOf(0f, 0.30f, 0.50f, 0.70f, 1f),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawLine(centerX - halfWidth, y, centerX - 24f, y, linePaint)
    canvas.drawLine(centerX + 24f, y, centerX + halfWidth, y, linePaint)

    // Tiny 8-point center rosette
    drawDiamondJewel(canvas, centerX, y, radius = 8.5f, color = COLOR_AMBER_LIGHT.toColorInt())
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.argb(180, 252, 211, 77)
    }
    canvas.drawCircle(centerX - 18f, y, 3f, dotPaint)
    canvas.drawCircle(centerX + 18f, y, 3f, dotPaint)
  }

  private fun drawAmberPill(
    canvas: Canvas,
    centerX: Float,
    centerY: Float,
    text: String,
    textPaint: Paint,
    fillColor: Int,
    strokeColor: Int,
    horizontalPadding: Float = 38f,
    verticalPadding: Float = 14f,
  ) {
    val textWidth = textPaint.measureText(text)
    val fm = textPaint.fontMetrics
    val textHeight = fm.descent - fm.ascent
    val pillW = (textWidth + horizontalPadding * 2f).coerceAtMost(840f)
    val pillH = textHeight + verticalPadding * 2f
    val rect = RectF(
      centerX - pillW / 2f,
      centerY - pillH / 2f,
      centerX + pillW / 2f,
      centerY + pillH / 2f,
    )
    val radius = pillH / 2f

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.FILL
      color = fillColor
    }
    canvas.drawRoundRect(rect, radius, radius, bgPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      style = Paint.Style.STROKE
      strokeWidth = 2f
      color = strokeColor
    }
    canvas.drawRoundRect(rect, radius, radius, borderPaint)

    val baseline = centerY - (fm.ascent + fm.descent) / 2f
    canvas.drawText(text, centerX, baseline, textPaint)
  }

  private fun drawBrandedFooter(
    context: Context,
    canvas: Canvas,
    width: Int,
    footerY: Float,
    useArabic: Boolean,
  ) {
    val label = if (useArabic) "طه أذان وقرآن • Taha" else "Taha Azan & Quran • طه"
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = COLOR_WARM_SAND.toColorInt()
      textSize = 27f
      textAlign = Paint.Align.LEFT
      typeface = loadUiTypeface(context, bold = true)
    }
    val textWidth = labelPaint.measureText(label)
    val iconSize = 44f
    val gap = 14f
    val logoBmp = decodeScaledDrawable(context, R.drawable.ic_taha_launcher_fg, 96, 96)

    if (logoBmp != null) {
      try {
        val totalWidth = iconSize + gap + textWidth
        val startX = (width - totalWidth) / 2f
        val iconRect = RectF(startX, footerY - iconSize / 2f, startX + iconSize, footerY + iconSize / 2f)

        // Rounded obsidian badge with subtle gold rim for the app emblem
        val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_OBSIDIAN_CARD.toColorInt() }
        canvas.drawRoundRect(iconRect, 12f, 12f, badgeBg)

        canvas.save()
        val clipPath = Path().apply { addRoundRect(iconRect, 11f, 11f, Path.Direction.CW) }
        canvas.clipPath(clipPath)
        canvas.drawBitmap(
          logoBmp,
          null,
          iconRect,
          Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
        )
        canvas.restore()

        val badgeStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          style = Paint.Style.STROKE
          strokeWidth = 2f
          color = Color.argb(180, 252, 211, 77)
        }
        canvas.drawRoundRect(iconRect, 12f, 12f, badgeStroke)

        val fm = labelPaint.fontMetrics
        val baseline = footerY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(label, startX + iconSize + gap, baseline, labelPaint)
      } finally {
        logoBmp.recycle()
      }
    } else {
      labelPaint.textAlign = Paint.Align.CENTER
      val fm = labelPaint.fontMetrics
      val baseline = footerY - (fm.ascent + fm.descent) / 2f
      canvas.drawText(label, width / 2f, baseline, labelPaint)
    }
  }

  private fun decodeScaledDrawable(
    context: Context,
    resId: Int,
    reqWidth: Int,
    reqHeight: Int,
  ): Bitmap? {
    return runCatching {
      val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeResource(context.resources, resId, opts)
      if (opts.outWidth <= 0 || opts.outHeight <= 0) return null
      var inSampleSize = 1
      while (opts.outWidth / (inSampleSize * 2) >= reqWidth &&
        opts.outHeight / (inSampleSize * 2) >= reqHeight
      ) {
        inSampleSize *= 2
      }
      val decodeOpts = BitmapFactory.Options().apply {
        this.inSampleSize = inSampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
      }
      BitmapFactory.decodeResource(context.resources, resId, decodeOpts)
    }.getOrNull()
  }

  private fun centerCropRect(srcW: Int, srcH: Int, dstW: Int, dstH: Int): Rect {
    val srcAspect = srcW.toFloat() / srcH.toFloat()
    val dstAspect = dstW.toFloat() / dstH.toFloat()
    return if (srcAspect > dstAspect) {
      val cropW = (srcH * dstAspect).toInt()
      val left = (srcW - cropW) / 2
      Rect(left, 0, left + cropW, srcH)
    } else {
      val cropH = (srcW / dstAspect).toInt()
      val top = (srcH - cropH) / 2
      Rect(0, top, srcW, top + cropH)
    }
  }

  fun shareExistingPngFile(
    context: Context,
    file: File,
    useArabic: Boolean,
  ): Boolean {
    return runCatching {
      launchImageShareChooser(
        context = context,
        file = file,
        chooserTitle = if (useArabic) "مشاركة بطاقة اليوم" else "Share Daily Inspiration Card",
      )
    }.onFailure {
      Log.e(TAG, "Failed to share existing PNG card", it)
    }.getOrDefault(false)
  }

  fun savePngToGallery(
    context: Context,
    file: File,
    displayName: String = file.name,
  ): Boolean {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Taha")
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: return false
        resolver.openOutputStream(uri)?.use { out ->
          file.inputStream().use { input -> input.copyTo(out) }
        } ?: return false
        val ready = ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }
        resolver.update(uri, ready, null, null)
        true
      } else {
        val picturesDir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES)
          ?: context.filesDir
        val targetDir = File(picturesDir, "Taha").apply { mkdirs() }
        val targetFile = File(targetDir, displayName)
        file.copyTo(targetFile, overwrite = true)
        true
      }
    }.onFailure {
      Log.e(TAG, "Failed to save PNG card to gallery", it)
    }.getOrDefault(false)
  }

  private fun createFreshCardFile(context: Context, prefix: String): File {
    val dir = File(context.cacheDir, "shared_cards").apply { mkdirs() }
    // Purge stale cached cards so Android Sharesheet never displays an old cached URI thumbnail
    runCatching {
      val now = System.currentTimeMillis()
      dir.listFiles()
        ?.sortedByDescending { it.lastModified() }
        ?.drop(3)
        ?.forEach { stale ->
          if (now - stale.lastModified() > 2_000L || !stale.name.contains("_v2_")) {
            stale.delete()
          }
        }
      dir.listFiles()?.forEach { old ->
        if (!old.name.contains("_v2_")) old.delete()
      }
    }
    return File(dir, "${prefix}_${System.currentTimeMillis()}.png")
  }

  private fun launchImageShareChooser(
    context: Context,
    file: File,
    chooserTitle: String,
  ): Boolean {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      clipData = ClipData.newRawUri(chooserTitle, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
    return true
  }

  private fun loadArabicTypeface(context: Context, bold: Boolean = true): Typeface {
    val style = if (bold) Typeface.BOLD else Typeface.NORMAL
    val bundled = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
    return bundled?.let { Typeface.create(it, style) }
      ?: Typeface.create(Typeface.SERIF, style)
  }

  private fun loadUiTypeface(context: Context, bold: Boolean = true): Typeface {
    val style = if (bold) Typeface.BOLD else Typeface.NORMAL
    val bundled = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) }.getOrNull()
    return bundled?.let { Typeface.create(it, style) }
      ?: Typeface.create(Typeface.DEFAULT, style)
  }

  private fun wrapTextByWidth(text: String, paint: Paint, maxWidthPx: Float): List<String> {
    val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    val result = mutableListOf<String>()
    var current = StringBuilder()
    for (w in words) {
      if (current.isEmpty()) {
        current.append(w)
      } else {
        val candidate = "$current $w"
        if (paint.measureText(candidate) <= maxWidthPx) {
          current.append(' ').append(w)
        } else {
          result.add(current.toString())
          current = StringBuilder(w)
        }
      }
    }
    if (current.isNotEmpty()) result.add(current.toString())
    return result
  }
}
