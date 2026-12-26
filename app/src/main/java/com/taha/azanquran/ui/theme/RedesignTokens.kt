package com.taha.azanquran.ui.theme

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.taha.azanquran.R

/**
 * Single-source-of-truth design tokens for Taha Azan `ui-redesign-v1`.
 * Every hex color, alpha, dp/sp, radius, and stroke matches the specification verbatim.
 */
object RedesignColors {
  // Background (180° vertical gradient: 0% base, 62% mid, 100% deep)
  val bgBase = Color(0xFF070A11)
  val bgMid = Color(0xFF05070C)
  val bgDeep = Color(0xFF04060A)
  val bgScrimTarget = Color(0xFF06090F)

  val backgroundBrush: Brush = Brush.verticalGradient(
    0.0f to bgBase,
    0.62f to bgMid,
    1.0f to bgDeep,
  )

  // Surfaces & borders
  val surfaceCard = Color(0x0BFFFFFF)     // rgba(255,255,255,0.045) -> ~0x0B
  val surfaceIcon = Color(0x0DFFFFFF)     // rgba(255,255,255,0.05)
  val borderHairline = Color(0x12FFFFFF)  // rgba(255,255,255,0.07)
  val borderStrong = Color(0x17FFFFFF)    // rgba(255,255,255,0.09)
  val borderField = Color(0x14FFFFFF)     // rgba(255,255,255,0.08)
  val borderChip = Color(0x1AFFFFFF)      // rgba(255,255,255,0.10)

  // Gold & identity
  val goldBase = Color(0xFFC9A265)
  val goldBright = Color(0xFFF0C07A)
  val goldSoft = Color(0xFFE6C48C)
  val goldDim = Color(0xFFA98D5F)
  val goldDeco = Color(0xFFD9BE8C)
  val goldReadout = Color(0xFFF6E3BE)
  val goldText = Color(0xFFF3CE93)

  // Texts
  val textPrimary = Color(0xFFFCF7ED)
  val textBody = Color(0xFFF4EFE6)
  val textMushaf = Color(0xFFF1E9DA)
  val textBasmala = Color(0xFFE8DCC4)
  val textDhikr = Color(0xFFF3EBDD)
  val textSecondary = Color(0xFFEDE7DC)
  val textMuted = Color(0xFF8B94A6)
  val textMuted2 = Color(0xFF79838F)
  val textFaint = Color(0xFF6B7484)
  val textFaintest = Color(0xFF5F6773)
  val textDock = Color(0xFF98A1B0)
  val textRailPast = Color(0x66D5D0C5) // #D5D0C5 with opacity 0.40

  // Glows & overlays (Section 4.5)
  val heroTextShadow = Color(0xD90A0E16)      // rgba(10,14,22,0.85)
  val progressDotHalo = Color(0x26C9A265)     // rgba(201,162,101,0.15)
  val qiblaReadoutGlow = Color(0x38F0C07A)    // rgba(240,192,122,0.22)
  val ringTrack = Color(0x1AFFFFFF)           // rgba(255,255,255,0.10)
  val dhikrTrack = Color(0x17FFFFFF)          // rgba(255,255,255,0.09)
  val resumeCardBorder = Color(0x38C9A265)    // rgba(201,162,101,0.22)
  val resumeCardTop = Color(0x12C9A265)       // rgba(201,162,101,0.07)
  val resumeCardBottom = Color(0x05C9A265)    // rgba(201,162,101,0.02)
  val readerOuterBorder = Color(0x4DC9A265)   // rgba(201,162,101,0.30)
  val readerInnerBorder = Color(0x21C9A265)   // rgba(201,162,101,0.13)
  val readerFillTop = Color(0x0DC9A265)       // rgba(201,162,101,0.05)
  val readerFillBottom = Color(0x03FFFFFF)    // rgba(255,255,255,0.012)
  val surahBadgeBg = Color(0x1CC9A265)        // rgba(201,162,101,0.11)
  val ayahBadgeBorder = Color(0x8CC9A265)     // rgba(201,162,101,0.55)
  val bottomBarBgTop = Color(0x08FFFFFF)      // rgba(255,255,255,0.03)
  val switchOffBg = Color(0x1AFFFFFF)         // rgba(255,255,255,0.10)
  val switchOnBg = Color(0x4DC9A265)          // rgba(201,162,101,0.30)
}

object RedesignFonts {
  val Cairo = FontFamily(
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
  )

  val Tajawal = FontFamily(
    Font(R.font.tajawal_regular, FontWeight.Normal),
    Font(R.font.tajawal_medium, FontWeight.Medium),
    Font(R.font.tajawal_bold, FontWeight.Bold),
  )

  val NotoNaskh = FontFamily(
    Font(R.font.noto_naskh_arabic_regular, FontWeight.Normal),
  )
}

object RedesignType {
  // Exact scale from Section 4.3 (Latin digits enforced via tnum/lnum)
  private const val LATN_NUM = "tnum, lnum"

  val wordmark = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    color = RedesignColors.goldBase,
  )
  val statusBar = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Medium,
    fontSize = 13.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textMuted,
  )
  val h1 = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Bold,
    fontSize = 22.sp,
    color = RedesignColors.textPrimary,
  )
  val h1Subtitle = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 10.sp,
    color = RedesignColors.textMuted2,
  )
  val heroPrayerName = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Bold,
    fontSize = 57.sp,
    lineHeight = (57f * 1.12f).sp,
    color = RedesignColors.textPrimary,
  )
  val nextAzanEyebrow = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    letterSpacing = 2.sp,
    color = RedesignColors.goldDim,
  )
  val heroRemaining = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Bold,
    fontSize = 15.sp,
    lineHeight = (15f * 1.26f).sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.goldBright,
  )
  val heroTimeAndDate = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 11.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textMuted,
  )
  val railTime = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Medium,
    fontSize = 15.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textBody,
  )
  val railName = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    color = RedesignColors.textMuted,
  )
  val railSectionTitle = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    color = RedesignColors.textMuted,
  )
  val rowTitle = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = (13f * 1.2f).sp,
    color = RedesignColors.textBody,
  )
  val rowSubtitle = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 9.sp,
    color = RedesignColors.textMuted2,
  )
  val rowTrailing = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 9.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textFaint,
  )
  val tab = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
  )
  val settingsGroup = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Medium,
    fontSize = 9.sp,
    letterSpacing = 1.3.sp,
    color = RedesignColors.goldDim,
  )
  val settingsRowTitle = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    color = RedesignColors.textSecondary,
  )
  val settingsRowValue = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 9.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textMuted,
  )
  val readerTitle = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    color = RedesignColors.textPrimary,
  )
  val readerSurahBanner = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Bold,
    fontSize = 13.sp,
    color = RedesignColors.goldSoft,
  )
  val basmala = TextStyle(
    fontFamily = RedesignFonts.NotoNaskh,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    color = RedesignColors.textBasmala,
    textAlign = TextAlign.Center,
  )
  val mushafBody = TextStyle(
    fontFamily = RedesignFonts.NotoNaskh,
    fontWeight = FontWeight.Normal,
    fontSize = 15.sp,
    lineHeight = 2.02.em,
    color = RedesignColors.textMushaf,
    textAlign = TextAlign.Justify,
  )
  val ayahBadgeNumber = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.SemiBold,
    fontSize = 8.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.goldSoft,
  )
  val dhikrText = TextStyle(
    fontFamily = RedesignFonts.NotoNaskh,
    fontWeight = FontWeight.Normal,
    fontSize = 19.sp,
    lineHeight = 1.95.em,
    color = RedesignColors.textDhikr,
  )
  val dhikrCounter = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Bold,
    fontSize = 45.sp,
    lineHeight = 1.0.em,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textPrimary,
  )
  val qiblaDegree = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.Bold,
    fontSize = 35.sp,
    lineHeight = 1.0.em,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.goldReadout,
  )
  val qiblaDirection = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    color = RedesignColors.goldSoft,
  )
  val chip = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 9.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textDock,
  )
  val bottomLocationTitle = TextStyle(
    fontFamily = RedesignFonts.Cairo,
    fontWeight = FontWeight.SemiBold,
    fontSize = 11.sp,
    color = RedesignColors.textBody,
  )
  val bottomNavLabel = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
  )
  val versionFooter = TextStyle(
    fontFamily = RedesignFonts.Tajawal,
    fontWeight = FontWeight.Normal,
    fontSize = 9.sp,
    fontFeatureSettings = LATN_NUM,
    color = RedesignColors.textFaintest,
  )
}

object RedesignDimens {
  val screenPadHorizontal = 24.dp
  val screenPadTop = 22.dp
  val statusBarHeight = 15.dp
  val iconTextGap = 4.dp
  val headerTopGap = 17.dp
  val cardRadius = 9.dp
  val readerOuterRadius = 9.dp
  val readerInnerRadius = 6.dp
  val iconBoxRadius = 8.dp
  val pillRadius = 999.dp
  val hairline = 1.dp

  // Exact spacing steps: 2, 3, 4, 5, 6, 7, 9, 10, 11, 13, 15, 17, 22, 23, 28
  val sp2 = 2.dp
  val sp3 = 3.dp
  val sp4 = 4.dp
  val sp5 = 5.dp
  val sp6 = 6.dp
  val sp7 = 7.dp
  val sp9 = 9.dp
  val sp10 = 10.dp
  val sp11 = 11.dp
  val sp13 = 13.dp
  val sp15 = 15.dp
  val sp17 = 17.dp
  val sp22 = 22.dp
  val sp23 = 23.dp
  val sp28 = 28.dp
}

object RedesignShapes {
  val card = RoundedCornerShape(RedesignDimens.cardRadius)
  val readerOuter = RoundedCornerShape(RedesignDimens.readerOuterRadius)
  val readerInner = RoundedCornerShape(RedesignDimens.readerInnerRadius)
  val iconBox = RoundedCornerShape(RedesignDimens.iconBoxRadius)
  val pill = RoundedCornerShape(RedesignDimens.pillRadius)

  /**
   * Exact 8-sided octagon clip-path:
   * polygon(29% 0, 71% 0, 100% 29%, 100% 71%, 71% 100%, 29% 100%, 0 71%, 0 29%)
   */
  val surahOctagon = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    moveTo(0.29f * w, 0f)
    lineTo(0.71f * w, 0f)
    lineTo(w, 0.29f * h)
    lineTo(w, 0.71f * h)
    lineTo(0.71f * w, h)
    lineTo(0.29f * w, h)
    lineTo(0f, 0.71f * h)
    lineTo(0f, 0.29f * h)
    close()
  }
}

/**
 * Arabic plural helper for ayah counts (Section 7.1):
 * "7 آيات" for 3..10, "286 آية" for >10 (and "آية واحدة" / "آيتان" for 1/2).
 */
fun formatArabicAyahCount(count: Int): String = when {
  count == 1 -> "آية واحدة"
  count == 2 -> "آيتان"
  count in 3..10 -> "$count آيات"
  else -> "$count آية"
}

/**
 * Ensures a Surah title has exactly one leading "سورة " prefix,
 * handling both plain "سورة " and diacriticized "سُورَةُ ".
 */
fun ensureSingleSurahPrefix(rawName: String): String {
  val trimmed = rawName.trim()
  val stripped = trimmed.replace(Regex("[\u064B-\u065F\u0670]"), "")
  return if (stripped.startsWith("سورة ") || stripped == "سورة") {
    trimmed
  } else {
    "سورة $trimmed"
  }
}
