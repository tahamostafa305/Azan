package com.taha.azanquran.notifications

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ShareCardBackground(
  val key: String,
  val labelEn: String,
  val labelAr: String,
  val startHex: String,
  val endHex: String,
  val accentHex: String,
  val primaryTextHex: String,
  val secondaryTextHex: String,
  val drawMosqueSilhouette: Boolean = false,
) {
  EMERALD(
    key = "emerald",
    labelEn = "Emerald",
    labelAr = "زمردي",
    startHex = "#063B2C",
    endHex = "#0F6A50",
    accentHex = "#E8B84B",
    primaryTextHex = "#FFFFFF",
    secondaryTextHex = "#D1FAE5",
  ),
  MIDNIGHT_OLED(
    key = "midnight_oled",
    labelEn = "Midnight OLED",
    labelAr = "ليلي داكن",
    startHex = "#05070A",
    endHex = "#111A28",
    accentHex = "#F59E0B",
    primaryTextHex = "#F9FAFB",
    secondaryTextHex = "#CBD5E1",
  ),
  PARCHMENT_GOLD(
    key = "parchment_gold",
    labelEn = "Parchment Gold",
    labelAr = "رقّ ذهبي",
    startHex = "#FAF4E4",
    endHex = "#EDE0C2",
    accentHex = "#9A6B1C",
    primaryTextHex = "#1C1917",
    secondaryTextHex = "#574D3C",
  ),
  MOSQUE_SILHOUETTE(
    key = "mosque_silhouette",
    labelEn = "Mosque Silhouette",
    labelAr = "ظلال المسجد",
    startHex = "#0D1B36",
    endHex = "#1E3F66",
    accentHex = "#FBBF24",
    primaryTextHex = "#FFFFFF",
    secondaryTextHex = "#DBEAFE",
    drawMosqueSilhouette = true,
  ),
  ROYAL_TEAL(
    key = "royal_teal",
    labelEn = "Royal Teal",
    labelAr = "فيروزي ملكي",
    startHex = "#072E36",
    endHex = "#13505E",
    accentHex = "#F3D08A",
    primaryTextHex = "#FFFFFF",
    secondaryTextHex = "#CCFBF1",
  ),
}

enum class ShareCardAspectRatio(
  val key: String,
  val labelEn: String,
  val labelAr: String,
  val widthPx: Int,
  val heightPx: Int,
) {
  SQUARE_1_1(
    key = "square_1_1",
    labelEn = "Square 1:1",
    labelAr = "مربع 1:1",
    widthPx = 1080,
    heightPx = 1080,
  ),
  STORY_9_16(
    key = "story_9_16",
    labelEn = "Story 9:16",
    labelAr = "قصة 9:16",
    widthPx = 1080,
    heightPx = 1920,
  ),
}

data class ShareCardContent(
  val arabicText: String,
  val translationText: String? = null,
  val referenceLabel: String,
  val badgeTitle: String = "",
)

data class ShareCardStyleConfig(
  val background: ShareCardBackground = ShareCardBackground.EMERALD,
  val aspectRatio: ShareCardAspectRatio = ShareCardAspectRatio.SQUARE_1_1,
  val fontSizeScale: Float = 1.0f,
  val includeTranslation: Boolean = true,
)

/**
 * Renders high-resolution Islamic Ayah and Dhikr share cards off the Main thread,
 * persists them into `cacheDir/shared_cards/`, and shares via FileProvider.
 */
object ShareCardDesignerHelper {

  const val FOOTER_BRANDING = "Taha Azan & Quran"

  fun renderCardBitmap(
    content: ShareCardContent,
    config: ShareCardStyleConfig,
  ): Bitmap {
    val width = config.aspectRatio.widthPx
    val height = config.aspectRatio.heightPx
    val bg = config.background
    val scale = config.fontSizeScale.coerceIn(0.75f, 1.4f)

    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)

    // 1. Calm gradient backdrop
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      shader = LinearGradient(
        0f,
        0f,
        width.toFloat(),
        height.toFloat(),
        bg.startHex.toColorInt(),
        bg.endHex.toColorInt(),
        Shader.TileMode.CLAMP,
      )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

    // 2. Subtle Islamic arch & mosque silhouette decoration
    if (bg.drawMosqueSilhouette) {
      drawMosqueSilhouette(canvas, width.toFloat(), height.toFloat(), bg.accentHex.toColorInt())
    }

    // 3. Ornamental border frame
    val accentColor = bg.accentHex.toColorInt()
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      alpha = 110
      style = Paint.Style.STROKE
      strokeWidth = 3f
    }
    val margin = 48f
    canvas.drawRoundRect(
      RectF(margin, margin, width - margin, height - margin),
      32f,
      32f,
      borderPaint,
    )
    borderPaint.alpha = 55
    borderPaint.strokeWidth = 1.5f
    canvas.drawRoundRect(
      RectF(margin + 14f, margin + 14f, width - margin - 14f, height - margin - 14f),
      24f,
      24f,
      borderPaint,
    )

    // 4. Optional top badge pill
    val primaryColor = bg.primaryTextHex.toColorInt()
    val secondaryColor = bg.secondaryTextHex.toColorInt()
    val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val topCenterY = if (config.aspectRatio == ShareCardAspectRatio.STORY_9_16) 170f else 135f
    if (content.badgeTitle.isNotBlank()) {
      canvas.drawText(content.badgeTitle, width / 2f, topCenterY, badgePaint)
      val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = accentColor
        alpha = 130
        strokeWidth = 2.5f
      }
      canvas.drawLine(width * 0.34f, topCenterY + 26f, width * 0.66f, topCenterY + 26f, linePaint)
    }

    // 5. Measure Arabic & optional translation layouts centered vertically
    val contentMaxWidth = (width - 176).coerceAtLeast(300)
    val baseArabicSize = when {
      content.arabicText.length > 260 -> 38f
      content.arabicText.length > 150 -> 46f
      else -> 56f
    }
    val arabicPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = primaryColor
      textSize = baseArabicSize * scale
      typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
    }
    val arabicLayout = StaticLayout.Builder
      .obtain(content.arabicText.trim(), 0, content.arabicText.trim().length, arabicPaint, contentMaxWidth)
      .setAlignment(Layout.Alignment.ALIGN_CENTER)
      .setLineSpacing(14f, 1.25f)
      .build()

    val translationClean = content.translationText?.trim().orEmpty()
    val showTranslation = config.includeTranslation && translationClean.isNotBlank()
    val translationPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = secondaryColor
      textSize = (if (translationClean.length > 220) 28f else 33f) * scale.coerceAtMost(1.2f)
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    val translationLayout = if (showTranslation) {
      StaticLayout.Builder
        .obtain(translationClean, 0, translationClean.length, translationPaint, contentMaxWidth)
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(8f, 1.2f)
        .build()
    } else {
      null
    }

    val refPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      textSize = 30f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }

    val spacingBetween = if (translationLayout != null) 46f else 0f
    val refSpacing = 54f
    val totalBlockHeight = arabicLayout.height + spacingBetween + (translationLayout?.height ?: 0) + refSpacing + 34f
    val availableTop = topCenterY + 60f
    val availableBottom = height - (if (bg.drawMosqueSilhouette) 240f else 150f)
    val blockTop = (availableTop + ((availableBottom - availableTop) - totalBlockHeight) / 2f)
      .coerceAtLeast(availableTop)

    // Draw Arabic block
    canvas.save()
    canvas.translate((width - contentMaxWidth) / 2f, blockTop)
    arabicLayout.draw(canvas)
    canvas.restore()

    var cursorY = blockTop + arabicLayout.height

    // Draw translation block if enabled
    if (translationLayout != null) {
      cursorY += spacingBetween
      canvas.save()
      canvas.translate((width - contentMaxWidth) / 2f, cursorY)
      translationLayout.draw(canvas)
      canvas.restore()
      cursorY += translationLayout.height
    }

    // Draw reference label
    if (content.referenceLabel.isNotBlank()) {
      cursorY += refSpacing
      canvas.drawText(content.referenceLabel, width / 2f, cursorY, refPaint)
    }

    // 6. Subtle Taha Azan & Quran footer
    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = secondaryColor
      alpha = 185
      textSize = 24f
      textAlign = Paint.Align.CENTER
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    canvas.drawText(FOOTER_BRANDING, width / 2f, height - 76f, footerPaint)

    return bitmap
  }

  private fun drawMosqueSilhouette(canvas: Canvas, width: Float, height: Float, accentColor: Int) {
    val silhouettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = accentColor
      alpha = 32
      style = Paint.Style.FILL
    }
    val baseY = height - 48f
    val path = Path().apply {
      moveTo(48f, baseY)
      lineTo(48f, baseY - 90f)
      // Left minaret
      lineTo(135f, baseY - 90f)
      lineTo(135f, baseY - 230f)
      lineTo(155f, baseY - 275f)
      lineTo(175f, baseY - 230f)
      lineTo(175f, baseY - 90f)
      // Left side dome
      quadTo(270f, baseY - 175f, 360f, baseY - 90f)
      // Central grand dome
      quadTo(width / 2f, baseY - 290f, width - 360f, baseY - 90f)
      // Right side dome
      quadTo(width - 270f, baseY - 175f, width - 175f, baseY - 90f)
      // Right minaret
      lineTo(width - 175f, baseY - 230f)
      lineTo(width - 155f, baseY - 275f)
      lineTo(width - 135f, baseY - 230f)
      lineTo(width - 135f, baseY - 90f)
      lineTo(width - 48f, baseY - 90f)
      lineTo(width - 48f, baseY)
      close()
    }
    canvas.drawPath(path, silhouettePaint)
  }

  suspend fun renderAndSaveCardUri(
    context: Context,
    content: ShareCardContent,
    config: ShareCardStyleConfig,
  ): Uri? = withContext(Dispatchers.Default) {
    val appCtx = context.applicationContext
    val bitmap = renderCardBitmap(content, config)
    try {
      val dir = File(appCtx.cacheDir, "shared_cards").apply { mkdirs() }
      runCatching {
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(8)?.forEach { it.delete() }
      }
      val outFile = File(dir, "taha_card_${config.background.key}_${System.currentTimeMillis()}.png")
      FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 96, fos)
      }
      FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", outFile)
    } catch (_: Throwable) {
      null
    } finally {
      bitmap.recycle()
    }
  }

  fun shareCardUri(
    context: Context,
    uri: Uri,
    title: String,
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
}
