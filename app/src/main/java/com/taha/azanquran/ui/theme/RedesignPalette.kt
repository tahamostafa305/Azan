package com.taha.azanquran.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.ThemePalette

/**
 * Dynamic, theme-aware palette for Taha Azan's Redesign UI (`ui-redesign-v1`).
 * Preserves the exact default dark navy/gold tokens when the user keeps the default
 * `TAHA_NAVY` dark theme, while seamlessly adapting to Light/Dark mode, all 9 built-in
 * [ThemePalette]s, and Material You dynamic colors.
 */
@Immutable
data class RedesignPalette(
  val isDark: Boolean,
  val bgBase: Color,
  val bgMid: Color,
  val bgDeep: Color,
  val bgScrimTarget: Color,
  val surfaceCard: Color,
  val surfaceIcon: Color,
  val borderHairline: Color,
  val borderStrong: Color,
  val borderField: Color,
  val borderChip: Color,
  val goldBase: Color,
  val goldBright: Color,
  val goldSoft: Color,
  val goldDim: Color,
  val goldDeco: Color,
  val goldReadout: Color,
  val goldText: Color,
  val textPrimary: Color,
  val textBody: Color,
  val textMushaf: Color,
  val textBasmala: Color,
  val textDhikr: Color,
  val textSecondary: Color,
  val textMuted: Color,
  val textMuted2: Color,
  val textFaint: Color,
  val textFaintest: Color,
  val textDock: Color,
  val textRailPast: Color,
  val heroTextShadow: Color,
  val progressDotHalo: Color,
  val qiblaReadoutGlow: Color,
  val ringTrack: Color,
  val dhikrTrack: Color,
  val resumeCardBorder: Color,
  val resumeCardTop: Color,
  val resumeCardBottom: Color,
  val readerOuterBorder: Color,
  val readerInnerBorder: Color,
  val readerFillTop: Color,
  val readerFillBottom: Color,
  val surahBadgeBg: Color,
  val ayahBadgeBorder: Color,
  val bottomBarBgTop: Color,
  val switchOffBg: Color,
  val switchOnBg: Color,
  val sheetContainer: Color,
  val sheetSurfaceLow: Color,
  val sheetSurfaceHigh: Color,
  val dangerContainer: Color,
  val dangerContent: Color,
  val dangerBorder: Color,
) {
  val backgroundBrush: Brush
    get() = Brush.verticalGradient(
      0.0f to bgBase,
      0.62f to bgMid,
      1.0f to bgDeep,
    )
}

val DefaultDarkRedesignPalette = RedesignPalette(
  isDark = true,
  bgBase = RedesignColors.bgBase,
  bgMid = RedesignColors.bgMid,
  bgDeep = RedesignColors.bgDeep,
  bgScrimTarget = RedesignColors.bgScrimTarget,
  surfaceCard = RedesignColors.surfaceCard,
  surfaceIcon = RedesignColors.surfaceIcon,
  borderHairline = RedesignColors.borderHairline,
  borderStrong = RedesignColors.borderStrong,
  borderField = RedesignColors.borderField,
  borderChip = RedesignColors.borderChip,
  goldBase = RedesignColors.goldBase,
  goldBright = RedesignColors.goldBright,
  goldSoft = RedesignColors.goldSoft,
  goldDim = RedesignColors.goldDim,
  goldDeco = RedesignColors.goldDeco,
  goldReadout = RedesignColors.goldReadout,
  goldText = RedesignColors.goldText,
  textPrimary = RedesignColors.textPrimary,
  textBody = RedesignColors.textBody,
  textMushaf = RedesignColors.textMushaf,
  textBasmala = RedesignColors.textBasmala,
  textDhikr = RedesignColors.textDhikr,
  textSecondary = RedesignColors.textSecondary,
  textMuted = RedesignColors.textMuted,
  textMuted2 = RedesignColors.textMuted2,
  textFaint = RedesignColors.textFaint,
  textFaintest = RedesignColors.textFaintest,
  textDock = RedesignColors.textDock,
  textRailPast = RedesignColors.textRailPast,
  heroTextShadow = RedesignColors.heroTextShadow,
  progressDotHalo = RedesignColors.progressDotHalo,
  qiblaReadoutGlow = RedesignColors.qiblaReadoutGlow,
  ringTrack = RedesignColors.ringTrack,
  dhikrTrack = RedesignColors.dhikrTrack,
  resumeCardBorder = RedesignColors.resumeCardBorder,
  resumeCardTop = RedesignColors.resumeCardTop,
  resumeCardBottom = RedesignColors.resumeCardBottom,
  readerOuterBorder = RedesignColors.readerOuterBorder,
  readerInnerBorder = RedesignColors.readerInnerBorder,
  readerFillTop = RedesignColors.readerFillTop,
  readerFillBottom = RedesignColors.readerFillBottom,
  surahBadgeBg = RedesignColors.surahBadgeBg,
  ayahBadgeBorder = RedesignColors.ayahBadgeBorder,
  bottomBarBgTop = RedesignColors.bottomBarBgTop,
  switchOffBg = RedesignColors.switchOffBg,
  switchOnBg = RedesignColors.switchOnBg,
  sheetContainer = Color(0xFF0D111A),
  sheetSurfaceLow = Color(0xFF090C14),
  sheetSurfaceHigh = Color(0xFF141B29),
  dangerContainer = Color(0x33B91C1C),
  dangerContent = Color(0xFFFCA5A5),
  dangerBorder = Color(0x66EF4444),
)

fun resolveRedesignPalette(
  colorScheme: ColorScheme,
  accents: TahaPaletteAccents,
  palette: ThemePalette,
  isDark: Boolean,
  isDynamicColor: Boolean,
): RedesignPalette = when {
  isDark && !isDynamicColor && palette == ThemePalette.TAHA_NAVY -> DefaultDarkRedesignPalette
  isDark -> resolveDarkRedesignPalette(colorScheme, accents, isDynamicColor)
  else -> resolveLightRedesignPalette(colorScheme, accents, isDynamicColor)
}

private fun resolveDarkRedesignPalette(
  colorScheme: ColorScheme,
  accents: TahaPaletteAccents,
  isDynamicColor: Boolean,
): RedesignPalette {
  val accentBase = if (isDynamicColor) colorScheme.primary else accents.goldAccent
  val accentBright = lerp(accentBase, Color.White, 0.25f)
  val accentSoft = lerp(accentBase, Color.White, 0.16f)
  val accentDim = lerp(accentBase, colorScheme.background, 0.22f)
  val accentDeco = lerp(accentBase, Color.White, 0.12f)
  val accentReadout = lerp(accentBase, Color.White, 0.40f)
  val accentText = lerp(accentBase, Color.White, 0.28f)
  val bgBase = colorScheme.background
  val bgMid = lerp(bgBase, Color.Black, 0.22f)
  val bgDeep = lerp(bgBase, Color.Black, 0.42f)
  val primaryText = colorScheme.onBackground
  val secondaryText = lerp(primaryText, bgBase, 0.12f)
  val mutedText = colorScheme.onSurfaceVariant
  val mutedText2 = lerp(mutedText, bgBase, 0.14f)
  val faintText = lerp(mutedText, bgBase, 0.26f)
  val faintestText = lerp(mutedText, bgBase, 0.36f)
  return RedesignPalette(
      isDark = true,
      bgBase = bgBase,
      bgMid = bgMid,
      bgDeep = bgDeep,
      bgScrimTarget = lerp(bgBase, bgMid, 0.5f),
      surfaceCard = colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
      surfaceIcon = colorScheme.onSurface.copy(alpha = 0.07f),
      borderHairline = colorScheme.onSurface.copy(alpha = 0.09f),
      borderStrong = colorScheme.onSurface.copy(alpha = 0.13f),
      borderField = colorScheme.onSurface.copy(alpha = 0.11f),
      borderChip = colorScheme.onSurface.copy(alpha = 0.15f),
      goldBase = accentBase,
      goldBright = accentBright,
      goldSoft = accentSoft,
      goldDim = accentDim,
      goldDeco = accentDeco,
      goldReadout = accentReadout,
      goldText = accentText,
      textPrimary = primaryText,
      textBody = secondaryText,
      textMushaf = secondaryText,
      textBasmala = lerp(secondaryText, accentSoft, 0.20f),
      textDhikr = secondaryText,
      textSecondary = secondaryText,
      textMuted = mutedText,
      textMuted2 = mutedText2,
      textFaint = faintText,
      textFaintest = faintestText,
      textDock = lerp(mutedText, primaryText, 0.15f),
      textRailPast = secondaryText.copy(alpha = 0.42f),
      heroTextShadow = Color.Black.copy(alpha = 0.78f),
      progressDotHalo = accentBase.copy(alpha = 0.18f),
      qiblaReadoutGlow = accentBright.copy(alpha = 0.22f),
      ringTrack = colorScheme.onSurface.copy(alpha = 0.12f),
      dhikrTrack = colorScheme.onSurface.copy(alpha = 0.11f),
      resumeCardBorder = accentBase.copy(alpha = 0.28f),
      resumeCardTop = accentBase.copy(alpha = 0.10f),
      resumeCardBottom = accentBase.copy(alpha = 0.03f),
      readerOuterBorder = accentBase.copy(alpha = 0.34f),
      readerInnerBorder = accentBase.copy(alpha = 0.16f),
      readerFillTop = accentBase.copy(alpha = 0.06f),
      readerFillBottom = colorScheme.onSurface.copy(alpha = 0.015f),
      surahBadgeBg = accentBase.copy(alpha = 0.14f),
      ayahBadgeBorder = accentBase.copy(alpha = 0.55f),
      bottomBarBgTop = colorScheme.onSurface.copy(alpha = 0.04f),
      switchOffBg = colorScheme.onSurface.copy(alpha = 0.12f),
      switchOnBg = accentBase.copy(alpha = 0.34f),
      sheetContainer = lerp(bgBase, Color.White, 0.045f),
      sheetSurfaceLow = lerp(bgBase, Color.White, 0.025f),
      sheetSurfaceHigh = lerp(bgBase, Color.White, 0.08f),
      dangerContainer = Color(0x33B91C1C),
      dangerContent = Color(0xFFFCA5A5),
    dangerBorder = Color(0x66EF4444),
  )
}

private fun resolveLightRedesignPalette(
  colorScheme: ColorScheme,
  accents: TahaPaletteAccents,
  isDynamicColor: Boolean,
): RedesignPalette {
  // Light Mode: crisp warm parchment/ivory surfaces with high-contrast dark ink (>= 4.5:1).
  val accentBase = if (isDynamicColor) colorScheme.primary else accents.goldAccent
  val accentBright = lerp(accentBase, Color.Black, 0.18f)
  val accentSoft = lerp(accentBase, Color.Black, 0.08f)
  val accentDim = lerp(accentBase, Color(0xFF4B5563), 0.20f)
  val accentDeco = accentBright
  val accentReadout = lerp(accentBase, Color.Black, 0.28f)
  val accentText = lerp(accentBase, Color.Black, 0.24f)
  val bgBase = colorScheme.background
  val bgMid = lerp(bgBase, colorScheme.surfaceVariant, 0.28f)
  val bgDeep = lerp(bgBase, colorScheme.surfaceVariant, 0.45f)
  val primaryText = Color(0xFF141821)
  val bodyText = Color(0xFF1E2430)
  val mutedText = Color(0xFF4C5566)
  val mutedText2 = Color(0xFF5A6375)
  val faintText = Color(0xFF636D80)
  val lightAccent = lerp(colorScheme.primary, Color(0xFF1F2937), 0.12f)
  val lightGold = lerp(accentBase, Color(0xFF6B4E16), 0.42f)

  return RedesignPalette(
    isDark = false,
    bgBase = bgBase,
    bgMid = bgMid,
    bgDeep = bgDeep,
    bgScrimTarget = bgBase,
    surfaceCard = Color.White.copy(alpha = 0.88f),
    surfaceIcon = lightAccent.copy(alpha = 0.09f),
    borderHairline = primaryText.copy(alpha = 0.10f),
    borderStrong = primaryText.copy(alpha = 0.16f),
    borderField = primaryText.copy(alpha = 0.14f),
    borderChip = primaryText.copy(alpha = 0.16f),
    goldBase = lightGold,
    goldBright = lightGold,
    goldSoft = lerp(lightGold, primaryText, 0.15f),
    goldDim = lerp(lightGold, mutedText, 0.25f),
    goldDeco = lightGold,
    goldReadout = lerp(lightGold, Color.Black, 0.18f),
    goldText = lerp(lightGold, Color.Black, 0.15f),
    textPrimary = primaryText,
    textBody = bodyText,
    textMushaf = bodyText,
    textBasmala = lerp(bodyText, lightGold, 0.25f),
    textDhikr = bodyText,
    textSecondary = bodyText,
    textMuted = mutedText,
    textMuted2 = mutedText2,
    textFaint = faintText,
    textFaintest = faintText,
    textDock = mutedText,
    textRailPast = bodyText.copy(alpha = 0.46f),
    heroTextShadow = Color.Transparent,
    progressDotHalo = lightGold.copy(alpha = 0.20f),
    qiblaReadoutGlow = lightGold.copy(alpha = 0.16f),
    ringTrack = primaryText.copy(alpha = 0.12f),
    dhikrTrack = primaryText.copy(alpha = 0.12f),
    resumeCardBorder = lightGold.copy(alpha = 0.34f),
    resumeCardTop = lightGold.copy(alpha = 0.10f),
    resumeCardBottom = Color.White.copy(alpha = 0.82f),
    readerOuterBorder = lightGold.copy(alpha = 0.42f),
    readerInnerBorder = lightGold.copy(alpha = 0.22f),
    readerFillTop = Color.White.copy(alpha = 0.90f),
    readerFillBottom = Color.White.copy(alpha = 0.78f),
    surahBadgeBg = lightGold.copy(alpha = 0.14f),
    ayahBadgeBorder = lightGold.copy(alpha = 0.55f),
    bottomBarBgTop = Color.White.copy(alpha = 0.85f),
    switchOffBg = primaryText.copy(alpha = 0.14f),
    switchOnBg = lightGold.copy(alpha = 0.30f),
    sheetContainer = Color(0xFFFAF8F4),
    sheetSurfaceLow = Color(0xFFF3EFE8),
    sheetSurfaceHigh = Color(0xFFEBE5DA),
    dangerContainer = Color(0xFFFEE2E2),
    dangerContent = Color(0xFF991B1B),
    dangerBorder = Color(0xFFF87171),
  )
}

val LocalRedesignPalette = compositionLocalOf { DefaultDarkRedesignPalette }
val LocalIsRedesignUi = compositionLocalOf { false }

/**
 * Wraps any modal bottom sheet or dialog so it renders with the live Redesign typography,
 * hairline card shapes, and dynamic palette (respecting Dark/Light, all 9 palettes, and Material You).
 * When [enabled] is false (Classic UI), [content] is rendered untouched.
 */
@Composable
fun RedesignModalTheme(
  enabled: Boolean,
  content: @Composable () -> Unit,
) {
  if (!enabled) {
    CompositionLocalProvider(LocalIsRedesignUi provides false, content = content)
    return
  }
  val palette = LocalRedesignPalette.current
  val modalScheme = remember(palette) {
    if (palette.isDark) {
      darkColorScheme(
        primary = palette.goldBase,
        onPrimary = palette.bgDeep,
        primaryContainer = palette.goldBase.copy(alpha = 0.18f),
        onPrimaryContainer = palette.goldBright,
        secondary = palette.goldSoft,
        onSecondary = palette.bgDeep,
        secondaryContainer = palette.goldBase.copy(alpha = 0.12f),
        onSecondaryContainer = palette.goldText,
        tertiary = palette.goldDim,
        onTertiary = palette.bgDeep,
        background = palette.bgBase,
        onBackground = palette.textPrimary,
        surface = palette.sheetContainer,
        onSurface = palette.textSecondary,
        surfaceVariant = palette.sheetSurfaceHigh,
        onSurfaceVariant = palette.textMuted,
        surfaceContainerLowest = palette.bgDeep,
        surfaceContainerLow = palette.sheetSurfaceLow,
        surfaceContainer = palette.sheetContainer,
        surfaceContainerHigh = palette.sheetSurfaceHigh,
        surfaceContainerHighest = lerp(palette.sheetSurfaceHigh, Color.White, 0.05f),
        outline = palette.borderChip,
        outlineVariant = palette.borderHairline,
        error = Color(0xFFFCA5A5),
        errorContainer = palette.dangerContainer,
        onErrorContainer = palette.dangerContent,
      )
    } else {
      lightColorScheme(
        primary = palette.goldBase,
        onPrimary = Color.White,
        primaryContainer = palette.goldBase.copy(alpha = 0.14f),
        onPrimaryContainer = palette.goldReadout,
        secondary = palette.goldSoft,
        onSecondary = Color.White,
        secondaryContainer = palette.goldBase.copy(alpha = 0.10f),
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.goldDim,
        onTertiary = Color.White,
        background = palette.bgBase,
        onBackground = palette.textPrimary,
        surface = palette.sheetContainer,
        onSurface = palette.textSecondary,
        surfaceVariant = palette.sheetSurfaceHigh,
        onSurfaceVariant = palette.textMuted,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = palette.sheetSurfaceLow,
        surfaceContainer = palette.sheetContainer,
        surfaceContainerHigh = palette.sheetSurfaceHigh,
        surfaceContainerHighest = lerp(palette.sheetSurfaceHigh, palette.textPrimary, 0.05f),
        outline = palette.borderChip,
        outlineVariant = palette.borderHairline,
        error = Color(0xFFB91C1C),
        errorContainer = palette.dangerContainer,
        onErrorContainer = palette.dangerContent,
      )
    }
  }
  val baseTypography: Typography = MaterialTheme.typography
  val redesignTypography = remember(baseTypography, palette) {
    baseTypography.copy(
      headlineSmall = baseTypography.headlineSmall.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
      ),
      titleLarge = baseTypography.titleLarge.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Bold,
        color = palette.textPrimary,
      ),
      titleMedium = baseTypography.titleMedium.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Bold,
        color = palette.goldSoft,
      ),
      titleSmall = baseTypography.titleSmall.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Medium,
        color = palette.textSecondary,
      ),
      bodyLarge = baseTypography.bodyLarge.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Normal,
        color = palette.textPrimary,
      ),
      bodyMedium = baseTypography.bodyMedium.copy(
        fontFamily = RedesignFonts.Tajawal,
        fontWeight = FontWeight.Normal,
        color = palette.textSecondary,
      ),
      bodySmall = baseTypography.bodySmall.copy(
        fontFamily = RedesignFonts.Tajawal,
        color = palette.textMuted,
      ),
      labelLarge = baseTypography.labelLarge.copy(fontFamily = RedesignFonts.Tajawal),
      labelMedium = baseTypography.labelMedium.copy(fontFamily = RedesignFonts.Tajawal),
      labelSmall = baseTypography.labelSmall.copy(fontFamily = RedesignFonts.Tajawal),
    )
  }
  val redesignShapes = remember {
    Shapes(
      extraSmall = RoundedCornerShape(6.dp),
      small = RoundedCornerShape(RedesignDimens.cardRadius),
      medium = RoundedCornerShape(RedesignDimens.cardRadius),
      large = RoundedCornerShape(RedesignDimens.cardRadius),
      extraLarge = RoundedCornerShape(16.dp),
    )
  }
  CompositionLocalProvider(LocalIsRedesignUi provides true) {
    MaterialTheme(
      colorScheme = modalScheme,
      typography = redesignTypography,
      shapes = redesignShapes,
      content = content,
    )
  }
}
