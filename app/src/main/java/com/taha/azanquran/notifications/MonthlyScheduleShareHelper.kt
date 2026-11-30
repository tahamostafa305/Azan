package com.taha.azanquran.notifications

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.taha.azanquran.data.local.UserAppSettings
import com.taha.azanquran.domain.model.DailyPrayerSchedule
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.prayer.GregorianDate
import com.taha.azanquran.domain.prayer.HijriDate
import com.taha.azanquran.domain.prayer.HijriDateConverter
import com.taha.azanquran.domain.prayer.PrayerTimesCalculator
import com.taha.azanquran.localization.AppStrings
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.TimeZone

object MonthlyScheduleShareHelper {

  fun buildFormattedMonthScheduleText(
    year: Int,
    month: Int,
    hijriSpanLabel: String,
    monthSchedules: List<DailyPrayerSchedule>,
    hijriDates: List<HijriDate>,
    settings: UserAppSettings,
    strings: AppStrings,
  ): String {
    val monthTitle = "${HijriDateConverter.gregorianMonthName(month, settings.language)} $year"
    return buildString {
      appendLine("${strings.appName} — $monthTitle ($hijriSpanLabel)")
      appendLine("${settings.activeCity.name}, ${settings.activeCity.country} • ${settings.calculationMethod.key}")
      appendLine("Day | Fajr | Sunrise | Dhuhr | Asr | Maghrib | Isha")
      appendLine("---------------------------------------------------")
      monthSchedules.forEachIndexed { idx, day ->
        val byPrayer = day.entries.associateBy { it.prayer }
        val hDate = hijriDates.getOrNull(idx)
        val hijriDay = hDate?.day?.toString() ?: ""
        val f = byPrayer[PrayerName.FAJR]?.formattedTime ?: "--"
        val sr = byPrayer[PrayerName.SUNRISE]?.formattedTime ?: "--"
        val d = byPrayer[PrayerName.DHUHR]?.formattedTime ?: "--"
        val a = byPrayer[PrayerName.ASR]?.formattedTime ?: "--"
        val m = byPrayer[PrayerName.MAGHRIB]?.formattedTime ?: "--"
        val i = byPrayer[PrayerName.ISHA]?.formattedTime ?: "--"
        appendLine("${idx + 1} (${hijriDay}H) | $f | $sr | $d | $a | $m | $i")
      }
    }.trim()
  }

  fun renderMonthScheduleBitmap(
    year: Int,
    month: Int,
    hijriSpanLabel: String,
    monthSchedules: List<DailyPrayerSchedule>,
    hijriDates: List<HijriDate>,
    settings: UserAppSettings,
    strings: AppStrings,
  ): Bitmap {
    val width = 1080
    val headerHeight = 195
    val rowHeight = 44
    val footerHeight = 64
    val rowsCount = monthSchedules.size
    val height = headerHeight + rowHeight + (rowsCount * rowHeight) + footerHeight

    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)

    // Soft cream parchment background
    canvas.drawColor("#F8F4EC".toColorInt())

    // Taha OLED Obsidian & Warm Amber header banner
    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#140C05".toColorInt()
    }
    canvas.drawRect(0f, 0f, width.toFloat(), headerHeight.toFloat(), headerPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#FAF7F2".toColorInt()
      textSize = 42f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#F59E0B".toColorInt()
      textSize = 26f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#FDE68A".toColorInt()
      textSize = 22f
    }

    val monthTitle = "${HijriDateConverter.gregorianMonthName(month, settings.language)} $year"
    canvas.drawText("${strings.appName} — $monthTitle", 40f, 64f, titlePaint)
    canvas.drawText(hijriSpanLabel, 40f, 108f, subtitlePaint)
    canvas.drawText(
      "${settings.activeCity.name}, ${settings.activeCity.country} • ${settings.calculationMethod.key}",
      40f,
      148f,
      metaPaint,
    )

    // Column positions
    val colX = floatArrayOf(36f, 165f, 305f, 445f, 590f, 735f, 890f)
    val tableHeaderBg = Paint().apply { color = "#E7DFCA".toColorInt() }
    canvas.drawRect(0f, headerHeight.toFloat(), width.toFloat(), (headerHeight + rowHeight).toFloat(), tableHeaderBg)

    val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#3E1E06".toColorInt()
      textSize = 22f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val headers = listOf(
      strings.dayLabel,
      strings.prayerFajr,
      strings.prayerSunrise,
      strings.prayerDhuhr,
      strings.prayerAsr,
      strings.prayerMaghrib,
      strings.prayerIsha,
    )
    headers.forEachIndexed { idx, label ->
      canvas.drawText(label.take(8), colX[idx], headerHeight + 30f, colHeaderPaint)
    }

    val altRowBg = Paint().apply { color = "#EFE8D9".toColorInt() }
    val linePaint = Paint().apply {
      color = "#D8CCB4".toColorInt()
      strokeWidth = 1.5f
    }
    val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#1C1917".toColorInt()
      textSize = 21f
    }
    val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#B45309".toColorInt()
      textSize = 21f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    monthSchedules.forEachIndexed { idx, daySchedule ->
      val top = headerHeight + rowHeight + (idx * rowHeight)
      if (idx % 2 == 1) {
        canvas.drawRect(0f, top.toFloat(), width.toFloat(), (top + rowHeight).toFloat(), altRowBg)
      }
      val byPrayer = daySchedule.entries.associateBy { it.prayer }
      val hijriDay = hijriDates.getOrNull(idx)?.day?.toString() ?: ""
      val yBaseline = top + 29f

      canvas.drawText("${idx + 1} ($hijriDay)", colX[0], yBaseline, dayPaint)
      val times = listOf(
        byPrayer[PrayerName.FAJR]?.formattedTime ?: "--",
        byPrayer[PrayerName.SUNRISE]?.formattedTime ?: "--",
        byPrayer[PrayerName.DHUHR]?.formattedTime ?: "--",
        byPrayer[PrayerName.ASR]?.formattedTime ?: "--",
        byPrayer[PrayerName.MAGHRIB]?.formattedTime ?: "--",
        byPrayer[PrayerName.ISHA]?.formattedTime ?: "--",
      )
      times.forEachIndexed { pIdx, rawTime ->
        val compact = rawTime.replace(" AM", "").replace(" PM", "")
        canvas.drawText(compact, colX[pIdx + 1], yBaseline, cellPaint)
      }
      canvas.drawLine(0f, (top + rowHeight).toFloat(), width.toFloat(), (top + rowHeight).toFloat(), linePaint)
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = "#6B6456".toColorInt()
      textSize = 20f
    }
    canvas.drawText("${strings.appName} • Prayer Timetable", 40f, (height - 22).toFloat(), footerPaint)
    return bitmap
  }

  fun saveScheduleImageForShare(
    context: Context,
    year: Int,
    month: Int,
    bitmap: Bitmap,
  ): Uri? = runCatching {
    val dir = File(context.cacheDir, "shared_schedules").apply { mkdirs() }
    runCatching {
      dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(2)?.forEach { it.delete() }
    }
    val outFile = File(dir, "azan_schedule_v2_${year}_${month}_${System.currentTimeMillis()}.png")
    FileOutputStream(outFile).use { stream ->
      bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
    }
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
  }.getOrNull()

  fun shareMonthScheduleAsText(
    context: Context,
    title: String,
    formattedText: String,
  ) {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, title)
      putExtra(Intent.EXTRA_TEXT, formattedText)
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
      context.startActivity(Intent.createChooser(intent, title))
    }
  }

  fun generateMonthScheduleImageUri(
    context: Context,
    year: Int,
    month: Int,
    hijriSpanLabel: String,
    monthSchedules: List<DailyPrayerSchedule>,
    hijriDates: List<HijriDate>,
    settings: UserAppSettings,
    strings: AppStrings,
  ): Uri? {
    val appCtx = context.applicationContext
    val bitmap = renderMonthScheduleBitmap(
      year = year,
      month = month,
      hijriSpanLabel = hijriSpanLabel,
      monthSchedules = monthSchedules,
      hijriDates = hijriDates,
      settings = settings,
      strings = strings,
    )
    return try {
      saveScheduleImageForShare(appCtx, year, month, bitmap)
    } finally {
      bitmap.recycle()
    }
  }

  fun launchImageShareChooser(
    context: Context,
    title: String,
    uri: Uri,
  ): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "image/png"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, title)
      clipData = ClipData.newRawUri(title, uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, title).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  fun shareMonthScheduleAsImage(
    context: Context,
    title: String,
    year: Int,
    month: Int,
    hijriSpanLabel: String,
    monthSchedules: List<DailyPrayerSchedule>,
    hijriDates: List<HijriDate>,
    settings: UserAppSettings,
    strings: AppStrings,
  ): Boolean {
    val uri = generateMonthScheduleImageUri(
      context = context,
      year = year,
      month = month,
      hijriSpanLabel = hijriSpanLabel,
      monthSchedules = monthSchedules,
      hijriDates = hijriDates,
      settings = settings,
      strings = strings,
    ) ?: return false
    return launchImageShareChooser(context, title, uri)
  }

  /**
   * Generates a clean, printable A4 PDF document for the given month's prayer schedule
   * and returns its FileProvider URI.
   */
  fun exportMonthSchedulePdf(
    context: Context,
    year: Int,
    month: Int,
    settings: UserAppSettings,
    strings: AppStrings,
  ): Result<Uri> = runCatching {
    val monthSchedules = PrayerTimesCalculator.calculateMonth(
      year = year,
      month = month,
      latitude = settings.activeCity.latitude,
      longitude = settings.activeCity.longitude,
      timeZoneId = settings.activeCity.timeZoneId,
      cityName = settings.activeCity.name,
      country = settings.activeCity.country,
      method = settings.calculationMethod,
      asrJuristic = settings.asrJuristic,
      use24Hour = settings.use24Hour,
      isSummerTimeActive = settings.isSummerTimeActive,
      manualOffsets = settings.manualOffsets,
      language = settings.language,
      hijriDayAdjustment = settings.hijriDayAdjustment,
    )
    val hijriDates = monthSchedules.indices.map { idx ->
      HijriDateConverter.gregorianToHijri(
        year = year,
        month = month,
        day = idx + 1,
        dayAdjustment = settings.hijriDayAdjustment,
      )
    }
    val firstHijri = hijriDates.firstOrNull()
    val lastHijri = hijriDates.lastOrNull()
    val hijriSpanLabel = if (firstHijri != null && lastHijri != null) {
      if (firstHijri.month == lastHijri.month) {
        "${HijriDateConverter.hijriMonthName(firstHijri.month, settings.language)} ${firstHijri.year}"
      } else {
        "${HijriDateConverter.hijriMonthName(firstHijri.month, settings.language)} - ${HijriDateConverter.hijriMonthName(lastHijri.month, settings.language)} ${lastHijri.year}"
      }
    } else {
      ""
    }

    val pdf = PdfDocument()
    try {
      // Standard A4 in PostScript points (72 dpi): 595 x 842
      val pageWidth = 595
      val pageHeight = 842
      val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
      val page = pdf.startPage(pageInfo)
      val canvas = page.canvas

      canvas.drawColor("#FAF7F2".toColorInt())

      val headerHeight = 96f
      val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#140C05".toColorInt() }
      canvas.drawRect(0f, 0f, pageWidth.toFloat(), headerHeight, headerBg)

      val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#FAF7F2".toColorInt()
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#F59E0B".toColorInt()
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#FDE68A".toColorInt()
        textSize = 10.5f
      }

      val monthTitle = "${HijriDateConverter.gregorianMonthName(month, settings.language)} $year"
      canvas.drawText("${strings.appName} — $monthTitle", 24f, 34f, titlePaint)
      canvas.drawText(hijriSpanLabel, 24f, 56f, subPaint)
      canvas.drawText(
        "${settings.activeCity.name}, ${settings.activeCity.country} • ${settings.calculationMethod.key}",
        24f,
        78f,
        metaPaint,
      )

      val tableTop = headerHeight + 10f
      val rowHeight = 21.5f
      val colX = floatArrayOf(20f, 102f, 180f, 260f, 340f, 420f, 502f)

      val tableHeaderBg = Paint().apply { color = "#E7DFCA".toColorInt() }
      canvas.drawRect(14f, tableTop, pageWidth - 14f, tableTop + rowHeight, tableHeaderBg)

      val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#3E1E06".toColorInt()
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val headers = listOf(
        strings.dayLabel,
        strings.prayerFajr,
        strings.prayerSunrise,
        strings.prayerDhuhr,
        strings.prayerAsr,
        strings.prayerMaghrib,
        strings.prayerIsha,
      )
      headers.forEachIndexed { idx, label ->
        canvas.drawText(label.take(9), colX[idx], tableTop + 15f, colHeaderPaint)
      }

      val altRowBg = Paint().apply { color = "#EFE8D9".toColorInt() }
      val dividerPaint = Paint().apply {
        color = "#D8CCB4".toColorInt()
        strokeWidth = 0.75f
      }
      val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#B45309".toColorInt()
        textSize = 10f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#1C1917".toColorInt()
        textSize = 10f
      }

      monthSchedules.forEachIndexed { idx, daySchedule ->
        val yTop = tableTop + rowHeight + (idx * rowHeight)
        if (idx % 2 == 1) {
          canvas.drawRect(14f, yTop, pageWidth - 14f, yTop + rowHeight, altRowBg)
        }
        val byPrayer = daySchedule.entries.associateBy { it.prayer }
        val hijriDay = hijriDates.getOrNull(idx)?.day?.toString() ?: ""
        val baseline = yTop + 14.5f

        canvas.drawText("${idx + 1} ($hijriDay)", colX[0], baseline, dayPaint)
        val times = listOf(
          byPrayer[PrayerName.FAJR]?.formattedTime ?: "--",
          byPrayer[PrayerName.SUNRISE]?.formattedTime ?: "--",
          byPrayer[PrayerName.DHUHR]?.formattedTime ?: "--",
          byPrayer[PrayerName.ASR]?.formattedTime ?: "--",
          byPrayer[PrayerName.MAGHRIB]?.formattedTime ?: "--",
          byPrayer[PrayerName.ISHA]?.formattedTime ?: "--",
        )
        times.forEachIndexed { pIdx, raw ->
          val compact = raw.replace(" AM", "").replace(" PM", "")
          canvas.drawText(compact, colX[pIdx + 1], baseline, cellPaint)
        }
        canvas.drawLine(14f, yTop + rowHeight, pageWidth - 14f, yTop + rowHeight, dividerPaint)
      }

      val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#6B6456".toColorInt()
        textSize = 9.5f
      }
      canvas.drawText(
        "${strings.appName} • $monthTitle",
        24f,
        pageHeight - 20f,
        footerPaint,
      )

      pdf.finishPage(page)

      val dir = File(context.cacheDir, "shared_schedules").apply { mkdirs() }
      val outFile = File(dir, "taha_prayer_schedule_${year}_${month}.pdf")
      FileOutputStream(outFile).use { fos ->
        pdf.writeTo(fos)
      }
      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    } finally {
      pdf.close()
    }
  }

  data class GeneratedSchedulePdf(
    val uri: Uri,
    val title: String,
  )

  /**
   * Generates the current month's prayer schedule PDF using applicationContext so it can safely
   * run on Dispatchers.IO without retaining an Activity reference.
   */
  fun generateCurrentMonthSchedulePdf(
    context: Context,
    settings: UserAppSettings,
    strings: AppStrings,
  ): GeneratedSchedulePdf? {
    val appContext = context.applicationContext
    val tz = runCatching { TimeZone.getTimeZone(settings.activeCity.timeZoneId) }
      .getOrDefault(TimeZone.getDefault())
    val cal = Calendar.getInstance(tz)
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val uri = exportMonthSchedulePdf(
      context = appContext,
      year = year,
      month = month,
      settings = settings,
      strings = strings,
    ).getOrNull() ?: return null

    val title = "${strings.appName} — ${HijriDateConverter.gregorianMonthName(month, settings.language)} $year"
    return GeneratedSchedulePdf(uri = uri, title = title)
  }

  /**
   * Launches the system share chooser for an already-generated schedule PDF.
   * Should be called on Dispatchers.Main with an active Activity context when available.
   */
  fun launchPdfShareChooser(
    context: Context,
    pdf: GeneratedSchedulePdf,
  ): Boolean {
    val intent = Intent(Intent.ACTION_SEND).apply {
      type = "application/pdf"
      putExtra(Intent.EXTRA_STREAM, pdf.uri)
      putExtra(Intent.EXTRA_SUBJECT, pdf.title)
      clipData = ClipData.newRawUri(pdf.title, pdf.uri)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(intent, pdf.title).apply {
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(chooser)
      true
    }.getOrDefault(false)
  }

  fun shareCurrentMonthScheduleAsPdf(
    context: Context,
    settings: UserAppSettings,
    strings: AppStrings,
  ): Boolean {
    val generated = generateCurrentMonthSchedulePdf(
      context = context,
      settings = settings,
      strings = strings,
    ) ?: return false
    return launchPdfShareChooser(context = context, pdf = generated)
  }

  /**
   * Generates a printable A4 30-day Ramadan Imsakiyah PDF using applicationContext so it can
   * safely run on Dispatchers.IO without retaining an Activity reference.
   */
  fun generateRamadanImsakiyahPdf(
    context: Context,
    hijriYear: Int,
    cityName: String,
    imsakOffsetMinutes: Int,
    rows: List<IslamicGreetingCardHelper.RamadanImsakiyahRowData>,
    useArabic: Boolean,
  ): GeneratedSchedulePdf? = runCatching {
    val appCtx = context.applicationContext
    val pdf = PdfDocument()
    try {
      val pageWidth = 595
      val pageHeight = 842
      val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
      val page = pdf.startPage(pageInfo)
      val canvas = page.canvas

      canvas.drawColor("#FAF7F2".toColorInt())

      val headerHeight = 96f
      val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#0C2D23".toColorInt() }
      canvas.drawRect(0f, 0f, pageWidth.toFloat(), headerHeight, headerBg)

      val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#FAF7F2".toColorInt()
        textSize = 20f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#E8B84B".toColorInt()
        textSize = 12f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#D1FAE5".toColorInt()
        textSize = 10.5f
      }

      val titleText = if (useArabic) {
        "إمساكية شهر رمضان المبارك $hijriYear هـ"
      } else {
        "Ramadan Imsakiyah $hijriYear AH"
      }
      canvas.drawText(titleText, 24f, 36f, titlePaint)
      canvas.drawText(cityName, 24f, 58f, subPaint)
      canvas.drawText(
        if (useArabic) {
          "الإمساك قبل الفجر بـ $imsakOffsetMinutes دقائق • طه أذان والقرآن"
        } else {
          "Imsak $imsakOffsetMinutes min before Fajr • Taha Azan & Quran"
        },
        24f,
        78f,
        metaPaint,
      )

      val tableTop = headerHeight + 10f
      val rowHeight = 22.5f
      val colX = floatArrayOf(24f, 115f, 230f, 355f, 470f)

      val tableHeaderBg = Paint().apply { color = "#E2EFEA".toColorInt() }
      canvas.drawRect(16f, tableTop, pageWidth - 16f, tableTop + rowHeight, tableHeaderBg)

      val colHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#0C2D23".toColorInt()
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val headers = if (useArabic) {
        listOf("رمضان", "الميلادي", "الإمساك", "الفجر", "الإفطار (المغرب)")
      } else {
        listOf("Ramadan", "Date", "Imsak", "Fajr", "Iftar (Maghrib)")
      }
      headers.forEachIndexed { idx, label ->
        canvas.drawText(label, colX[idx], tableTop + 15.5f, colHeaderPaint)
      }

      val altRowBg = Paint().apply { color = "#F1F5F2".toColorInt() }
      val dividerPaint = Paint().apply {
        color = "#D1DDD8".toColorInt()
        strokeWidth = 0.75f
      }
      val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#0F5132".toColorInt()
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
      val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#1C1917".toColorInt()
        textSize = 10.5f
      }

      rows.take(30).forEachIndexed { idx, row ->
        val yTop = tableTop + rowHeight + (idx * rowHeight)
        if (idx % 2 == 1) {
          canvas.drawRect(16f, yTop, pageWidth - 16f, yTop + rowHeight, altRowBg)
        }
        val baseline = yTop + 15f
        canvas.drawText("${row.dayNumber}", colX[0], baseline, dayPaint)
        canvas.drawText(row.gregorianLabel, colX[1], baseline, cellPaint)
        canvas.drawText(row.imsak, colX[2], baseline, cellPaint)
        canvas.drawText(row.fajr, colX[3], baseline, cellPaint)
        canvas.drawText(row.maghrib, colX[4], baseline, dayPaint)
        canvas.drawLine(16f, yTop + rowHeight, pageWidth - 16f, yTop + rowHeight, dividerPaint)
      }

      val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = "#6B6456".toColorInt()
        textSize = 9.5f
      }
      canvas.drawText(
        "Taha Azan & Quran • $titleText • $cityName",
        24f,
        pageHeight - 18f,
        footerPaint,
      )
      pdf.finishPage(page)

      val dir = File(appCtx.cacheDir, "shared_schedules").apply { mkdirs() }
      val outFile = File(dir, "taha_ramadan_imsakiyah_${hijriYear}.pdf")
      FileOutputStream(outFile).use { fos -> pdf.writeTo(fos) }
      val uri = FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", outFile)
      GeneratedSchedulePdf(uri = uri, title = "$titleText — $cityName")
    } finally {
      pdf.close()
    }
  }.getOrNull()
}
