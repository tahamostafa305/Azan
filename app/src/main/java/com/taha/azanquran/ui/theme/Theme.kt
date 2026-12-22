package com.taha.azanquran.ui.theme

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.taha.azanquran.domain.model.PrayerName
import com.taha.azanquran.domain.model.ThemeMode
import com.taha.azanquran.domain.model.ThemePalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull

@Immutable
data class TahaPaletteAccents(
  val heroGradient: List<Color>,
  val cardGradient: List<Color>,
  val mapBackdropGradient: List<Color>,
  val archSkyGradient: List<Color>,
  val prayerRowBg: Color,
  val prayerRowActiveBg: Color,
  val navBarBg: Color,
  val goldAccent: Color,
  val brandPillBg: Color,
  val brandPillBorder: Color,
  val brandPillText: Color,
  val previewPrimary: Color,
  val previewSecondary: Color,
  val previewAccent: Color,
)

private val TahaNavyDarkScheme = darkColorScheme(
  primary = DarkSkyPrimary,
  onPrimary = DarkSkyOnPrimary,
  primaryContainer = DarkSkyContainer,
  onPrimaryContainer = DarkSkyOnContainer,
  secondary = DarkGoldSecondary,
  onSecondary = DarkGoldOnSecondary,
  secondaryContainer = DarkGoldContainer,
  onSecondaryContainer = DarkGoldOnContainer,
  tertiary = DarkCreamTertiary,
  onTertiary = DarkCreamOnTertiary,
  tertiaryContainer = DarkCreamContainer,
  onTertiaryContainer = DarkCreamOnContainer,
  background = DarkMidnightBackground,
  onBackground = DarkMidnightOnBackground,
  surface = DarkMidnightSurface,
  onSurface = DarkMidnightOnBackground,
  surfaceVariant = DarkMidnightSurfaceVariant,
  onSurfaceVariant = DarkMidnightOnSurfaceVariant,
  surfaceContainerLow = DarkMidnightSurface,
  surfaceContainer = DarkMidnightSurfaceHigh,
  surfaceContainerHigh = DarkMidnightSurfaceVariant,
  outline = DarkOutline,
  outlineVariant = DarkOutlineVariant,
  error = ErrorRedDark,
)

private val TahaNavyLightScheme = lightColorScheme(
  primary = LightNavyPrimary,
  onPrimary = LightNavyOnPrimary,
  primaryContainer = LightNavyPrimaryContainer,
  onPrimaryContainer = LightNavyOnPrimaryContainer,
  secondary = LightGoldSecondary,
  onSecondary = LightGoldOnSecondary,
  secondaryContainer = LightGoldSecondaryContainer,
  onSecondaryContainer = LightGoldOnSecondaryContainer,
  tertiary = LightSkyTertiary,
  onTertiary = LightSkyOnTertiary,
  tertiaryContainer = LightSkyTertiaryContainer,
  onTertiaryContainer = LightSkyOnTertiaryContainer,
  background = CreamBackground,
  onBackground = CreamOnBackground,
  surface = CreamSurface,
  onSurface = CreamOnBackground,
  surfaceVariant = CreamSurfaceVariant,
  onSurfaceVariant = CreamOnSurfaceVariant,
  surfaceContainerLow = CreamSurface,
  surfaceContainer = CreamSurfaceContainer,
  surfaceContainerHigh = CreamSurfaceVariant,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
  error = ErrorRedLight,
)

private val TurquoiseDarkScheme = darkColorScheme(
  primary = TurqDarkPrimary,
  onPrimary = TurqDarkOnPrimary,
  primaryContainer = TurqDarkPrimaryContainer,
  onPrimaryContainer = TurqDarkOnPrimaryContainer,
  secondary = TurqDarkSecondary,
  onSecondary = TurqDarkOnSecondary,
  secondaryContainer = TurqDarkSecondaryContainer,
  onSecondaryContainer = TurqDarkOnSecondaryContainer,
  tertiary = DarkCreamTertiary,
  onTertiary = DarkCreamOnTertiary,
  tertiaryContainer = TurqDarkSurfaceVariant,
  onTertiaryContainer = TurqDarkOnBackground,
  background = TurqDarkBackground,
  onBackground = TurqDarkOnBackground,
  surface = TurqDarkSurface,
  onSurface = TurqDarkOnBackground,
  surfaceVariant = TurqDarkSurfaceVariant,
  onSurfaceVariant = TurqDarkOnSurfaceVariant,
  surfaceContainerLow = TurqDarkSurface,
  surfaceContainer = TurqDarkSurfaceHigh,
  surfaceContainerHigh = TurqDarkSurfaceVariant,
  outline = TurqDarkOutline,
  outlineVariant = TurqDarkOutlineVariant,
  error = ErrorRedDark,
)

private val TurquoiseLightScheme = lightColorScheme(
  primary = TurqLightPrimary,
  onPrimary = TurqLightOnPrimary,
  primaryContainer = TurqLightPrimaryContainer,
  onPrimaryContainer = TurqLightOnPrimaryContainer,
  secondary = TurqLightSecondary,
  onSecondary = TurqLightOnSecondary,
  secondaryContainer = TurqLightSecondaryContainer,
  onSecondaryContainer = TurqLightOnSecondaryContainer,
  tertiary = TurqLightTertiary,
  onTertiary = Color.White,
  tertiaryContainer = TurqLightTertiaryContainer,
  onTertiaryContainer = TurqLightOnTertiaryContainer,
  background = TurqLightBackground,
  onBackground = TurqLightOnBackground,
  surface = TurqLightSurface,
  onSurface = TurqLightOnBackground,
  surfaceVariant = TurqLightSurfaceVariant,
  onSurfaceVariant = TurqLightOnSurfaceVariant,
  surfaceContainerLow = TurqLightSurface,
  surfaceContainer = TurqLightSurfaceContainer,
  surfaceContainerHigh = TurqLightSurfaceVariant,
  outline = TurqLightOutline,
  outlineVariant = TurqLightOutlineVariant,
  error = ErrorRedLight,
)

private val MakkahAmoledDarkScheme = darkColorScheme(
  primary = MakkahAmoledPrimary,
  onPrimary = MakkahAmoledOnPrimary,
  primaryContainer = MakkahAmoledPrimaryContainer,
  onPrimaryContainer = MakkahAmoledOnPrimaryContainer,
  secondary = MakkahAmoledSecondary,
  onSecondary = MakkahAmoledOnSecondary,
  secondaryContainer = MakkahAmoledSecondaryContainer,
  onSecondaryContainer = MakkahAmoledOnSecondaryContainer,
  tertiary = TahaSoftCream,
  onTertiary = MakkahAmoledOnPrimary,
  tertiaryContainer = MakkahAmoledSurfaceVariant,
  onTertiaryContainer = MakkahAmoledOnBackground,
  background = MakkahAmoledBackground,
  onBackground = MakkahAmoledOnBackground,
  surface = MakkahAmoledSurface,
  onSurface = MakkahAmoledOnBackground,
  surfaceVariant = MakkahAmoledSurfaceVariant,
  onSurfaceVariant = MakkahAmoledOnSurfaceVariant,
  surfaceContainerLow = MakkahAmoledSurface,
  surfaceContainer = MakkahAmoledSurfaceHigh,
  surfaceContainerHigh = MakkahAmoledSurfaceVariant,
  outline = MakkahAmoledOutline,
  outlineVariant = MakkahAmoledOutlineVariant,
  error = ErrorRedDark,
)

private val MakkahLightScheme = lightColorScheme(
  primary = MakkahLightPrimary,
  onPrimary = MakkahLightOnPrimary,
  primaryContainer = MakkahLightPrimaryContainer,
  onPrimaryContainer = MakkahLightOnPrimaryContainer,
  secondary = MakkahLightSecondary,
  onSecondary = MakkahLightOnSecondary,
  secondaryContainer = MakkahLightSecondaryContainer,
  onSecondaryContainer = MakkahLightOnSecondaryContainer,
  tertiary = MakkahLightTertiary,
  onTertiary = Color.White,
  tertiaryContainer = MakkahLightTertiaryContainer,
  onTertiaryContainer = MakkahLightOnTertiaryContainer,
  background = MakkahLightBackground,
  onBackground = MakkahLightOnBackground,
  surface = MakkahLightSurface,
  onSurface = MakkahLightOnBackground,
  surfaceVariant = MakkahLightSurfaceVariant,
  onSurfaceVariant = MakkahLightOnSurfaceVariant,
  surfaceContainerLow = MakkahLightSurface,
  surfaceContainer = MakkahLightSurfaceContainer,
  surfaceContainerHigh = MakkahLightSurfaceVariant,
  outline = MakkahLightOutline,
  outlineVariant = MakkahLightOutlineVariant,
  error = ErrorRedLight,
)

private val EmeraldDarkScheme = darkColorScheme(
  primary = EmeraldDarkPrimary,
  onPrimary = EmeraldDarkOnPrimary,
  primaryContainer = EmeraldDarkPrimaryContainer,
  onPrimaryContainer = EmeraldDarkOnPrimaryContainer,
  secondary = EmeraldDarkSecondary,
  onSecondary = EmeraldDarkOnSecondary,
  secondaryContainer = EmeraldDarkSecondaryContainer,
  onSecondaryContainer = EmeraldDarkOnSecondaryContainer,
  tertiary = DarkCreamTertiary,
  onTertiary = DarkCreamOnTertiary,
  tertiaryContainer = EmeraldDarkSurfaceVariant,
  onTertiaryContainer = EmeraldDarkOnBackground,
  background = EmeraldDarkBackground,
  onBackground = EmeraldDarkOnBackground,
  surface = EmeraldDarkSurface,
  onSurface = EmeraldDarkOnBackground,
  surfaceVariant = EmeraldDarkSurfaceVariant,
  onSurfaceVariant = EmeraldDarkOnSurfaceVariant,
  surfaceContainerLow = EmeraldDarkSurface,
  surfaceContainer = EmeraldDarkSurfaceHigh,
  surfaceContainerHigh = EmeraldDarkSurfaceVariant,
  outline = EmeraldDarkOutline,
  outlineVariant = EmeraldDarkOutlineVariant,
  error = ErrorRedDark,
)

private val EmeraldLightScheme = lightColorScheme(
  primary = EmeraldLightPrimary,
  onPrimary = EmeraldLightOnPrimary,
  primaryContainer = EmeraldLightPrimaryContainer,
  onPrimaryContainer = EmeraldLightOnPrimaryContainer,
  secondary = EmeraldLightSecondary,
  onSecondary = EmeraldLightOnSecondary,
  secondaryContainer = EmeraldLightSecondaryContainer,
  onSecondaryContainer = EmeraldLightOnSecondaryContainer,
  tertiary = EmeraldLightTertiary,
  onTertiary = Color.White,
  tertiaryContainer = EmeraldLightTertiaryContainer,
  onTertiaryContainer = EmeraldLightOnTertiaryContainer,
  background = EmeraldLightBackground,
  onBackground = EmeraldLightOnBackground,
  surface = EmeraldLightSurface,
  onSurface = EmeraldLightOnBackground,
  surfaceVariant = EmeraldLightSurfaceVariant,
  onSurfaceVariant = EmeraldLightOnSurfaceVariant,
  surfaceContainerLow = EmeraldLightSurface,
  surfaceContainer = EmeraldLightSurfaceContainer,
  surfaceContainerHigh = EmeraldLightSurfaceVariant,
  outline = EmeraldLightOutline,
  outlineVariant = EmeraldLightOutlineVariant,
  error = ErrorRedLight,
)

private val FajrDuskDarkScheme = darkColorScheme(
  primary = FajrDarkPrimary,
  onPrimary = FajrDarkOnPrimary,
  primaryContainer = FajrDarkPrimaryContainer,
  onPrimaryContainer = FajrDarkOnPrimaryContainer,
  secondary = FajrDarkSecondary,
  onSecondary = FajrDarkOnSecondary,
  secondaryContainer = FajrDarkSecondaryContainer,
  onSecondaryContainer = FajrDarkOnSecondaryContainer,
  tertiary = TahaSkyBlue,
  onTertiary = DarkSkyOnPrimary,
  tertiaryContainer = FajrDarkSurfaceVariant,
  onTertiaryContainer = FajrDarkOnBackground,
  background = FajrDarkBackground,
  onBackground = FajrDarkOnBackground,
  surface = FajrDarkSurface,
  onSurface = FajrDarkOnBackground,
  surfaceVariant = FajrDarkSurfaceVariant,
  onSurfaceVariant = FajrDarkOnSurfaceVariant,
  surfaceContainerLow = FajrDarkSurface,
  surfaceContainer = FajrDarkSurfaceHigh,
  surfaceContainerHigh = FajrDarkSurfaceVariant,
  outline = FajrDarkOutline,
  outlineVariant = FajrDarkOutlineVariant,
  error = ErrorRedDark,
)

private val FajrDuskLightScheme = lightColorScheme(
  primary = FajrLightPrimary,
  onPrimary = FajrLightOnPrimary,
  primaryContainer = FajrLightPrimaryContainer,
  onPrimaryContainer = FajrLightOnPrimaryContainer,
  secondary = FajrLightSecondary,
  onSecondary = FajrLightOnSecondary,
  secondaryContainer = FajrLightSecondaryContainer,
  onSecondaryContainer = FajrLightOnSecondaryContainer,
  tertiary = FajrLightTertiary,
  onTertiary = Color.White,
  tertiaryContainer = FajrLightTertiaryContainer,
  onTertiaryContainer = FajrLightOnTertiaryContainer,
  background = FajrLightBackground,
  onBackground = FajrLightOnBackground,
  surface = FajrLightSurface,
  onSurface = FajrLightOnBackground,
  surfaceVariant = FajrLightSurfaceVariant,
  onSurfaceVariant = FajrLightOnSurfaceVariant,
  surfaceContainerLow = FajrLightSurface,
  surfaceContainer = FajrLightSurfaceContainer,
  surfaceContainerHigh = FajrLightSurfaceVariant,
  outline = FajrLightOutline,
  outlineVariant = FajrLightOutlineVariant,
  error = ErrorRedLight,
)

private val NurAlFajrDarkScheme = darkColorScheme(
  primary = NurAlFajrDarkPrimary,
  onPrimary = NurAlFajrDarkOnPrimary,
  primaryContainer = NurAlFajrDarkPrimaryContainer,
  onPrimaryContainer = NurAlFajrDarkOnPrimaryContainer,
  secondary = NurAlFajrDarkSecondary,
  onSecondary = NurAlFajrDarkOnSecondary,
  secondaryContainer = NurAlFajrDarkSecondaryContainer,
  onSecondaryContainer = NurAlFajrDarkOnSecondaryContainer,
  tertiary = NurAlFajrDarkTertiary,
  onTertiary = NurAlFajrDarkOnTertiary,
  tertiaryContainer = NurAlFajrDarkTertiaryContainer,
  onTertiaryContainer = NurAlFajrDarkOnTertiaryContainer,
  background = NurAlFajrDarkBackground,
  onBackground = NurAlFajrDarkOnBackground,
  surface = NurAlFajrDarkSurface,
  onSurface = NurAlFajrDarkOnBackground,
  surfaceVariant = NurAlFajrDarkSurfaceVariant,
  onSurfaceVariant = NurAlFajrDarkOnSurfaceVariant,
  surfaceContainerLow = NurAlFajrDarkSurface,
  surfaceContainer = NurAlFajrDarkSurfaceHigh,
  surfaceContainerHigh = NurAlFajrDarkSurfaceVariant,
  outline = NurAlFajrDarkOutline,
  outlineVariant = NurAlFajrDarkOutlineVariant,
  error = ErrorRedDark,
)

private val NurAlFajrLightScheme = lightColorScheme(
  primary = NurAlFajrLightPrimary,
  onPrimary = NurAlFajrLightOnPrimary,
  primaryContainer = NurAlFajrLightPrimaryContainer,
  onPrimaryContainer = NurAlFajrLightOnPrimaryContainer,
  secondary = NurAlFajrLightSecondary,
  onSecondary = NurAlFajrLightOnSecondary,
  secondaryContainer = NurAlFajrLightSecondaryContainer,
  onSecondaryContainer = NurAlFajrLightOnSecondaryContainer,
  tertiary = NurAlFajrLightTertiary,
  onTertiary = NurAlFajrLightOnTertiary,
  tertiaryContainer = NurAlFajrLightTertiaryContainer,
  onTertiaryContainer = NurAlFajrLightOnTertiaryContainer,
  background = NurAlFajrLightBackground,
  onBackground = NurAlFajrLightOnBackground,
  surface = NurAlFajrLightSurface,
  onSurface = NurAlFajrLightOnBackground,
  surfaceVariant = NurAlFajrLightSurfaceVariant,
  onSurfaceVariant = NurAlFajrLightOnSurfaceVariant,
  surfaceContainerLow = NurAlFajrLightSurface,
  surfaceContainer = NurAlFajrLightSurfaceContainer,
  surfaceContainerHigh = NurAlFajrLightSurfaceVariant,
  outline = NurAlFajrLightOutline,
  outlineVariant = NurAlFajrLightOutlineVariant,
  error = ErrorRedLight,
)

fun colorSchemeFor(palette: ThemePalette, darkTheme: Boolean): ColorScheme = when (palette) {
  ThemePalette.TAHA_NAVY -> if (darkTheme) TahaNavyDarkScheme else TahaNavyLightScheme
  ThemePalette.TURQUOISE_PEARL -> if (darkTheme) TurquoiseDarkScheme else TurquoiseLightScheme
  ThemePalette.MAKKAH_AMOLED -> if (darkTheme) MakkahAmoledDarkScheme else MakkahLightScheme
  ThemePalette.ANDALUSIAN_EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLightScheme
  ThemePalette.FAJR_DUSK -> if (darkTheme) FajrDuskDarkScheme else FajrDuskLightScheme
  ThemePalette.NUR_ALFAJR -> if (darkTheme) NurAlFajrDarkScheme else NurAlFajrLightScheme
}

fun paletteAccentsFor(palette: ThemePalette): TahaPaletteAccents = when (palette) {
  ThemePalette.TAHA_NAVY -> TahaPaletteAccents(
    heroGradient = listOf(Color(0xFF080706), Color(0xFF2F1805), Color(0xFF92400E), Color(0xFFD97706)),
    cardGradient = listOf(Color(0xFF141414), Color(0xFF231609), Color(0xFF3D2108)),
    mapBackdropGradient = listOf(Color(0xFF1A120A), Color(0xFF050505)),
    archSkyGradient = listOf(Color(0xFF0A0806), Color(0xFF3A1D06), Color(0xFFB45309)),
    prayerRowBg = Color(0xFF141414),
    prayerRowActiveBg = Color(0xFF2E1B07),
    navBarBg = Color(0xFF11100E),
    goldAccent = Color(0xFFF59E0B),
    brandPillBg = Color(0x2EF59E0B),
    brandPillBorder = Color(0xAAFCD34D),
    brandPillText = Color(0xFFFEF3C7),
    previewPrimary = Color(0xFF050505),
    previewSecondary = Color(0xFFF59E0B),
    previewAccent = Color(0xFFFCD34D),
  )
  ThemePalette.TURQUOISE_PEARL -> TahaPaletteAccents(
    heroGradient = listOf(Color(0xFF062C33), Color(0xFF0A4B54), Color(0xFF0E6873)),
    cardGradient = listOf(Color(0xFF004B53), Color(0xFF006D77), Color(0xFF148C96)),
    mapBackdropGradient = listOf(Color(0xFF0D4D54), Color(0xFF051C21)),
    archSkyGradient = listOf(Color(0xFF0A5C66), Color(0xFF2B8894), Color(0xFF5BB2BC)),
    prayerRowBg = Color(0xFF0B3C44),
    prayerRowActiveBg = Color(0xFF12545E),
    navBarBg = Color(0xFF082E35),
    goldAccent = Color(0xFFE5BE73),
    brandPillBg = Color(0x335CE1E6),
    brandPillBorder = Color(0x885CE1E6),
    brandPillText = Color(0xFFD5FAFB),
    previewPrimary = Color(0xFF006D77),
    previewSecondary = Color(0xFF5CE1E6),
    previewAccent = Color(0xFFE5BE73),
  )
  ThemePalette.MAKKAH_AMOLED -> TahaPaletteAccents(
    heroGradient = listOf(Color(0xFF08080A), Color(0xFF171511), Color(0xFF272115)),
    cardGradient = listOf(Color(0xFF111113), Color(0xFF211E17), Color(0xFF362C16)),
    mapBackdropGradient = listOf(Color(0xFF231F18), Color(0xFF050506)),
    archSkyGradient = listOf(Color(0xFF1F1C15), Color(0xFF383123), Color(0xFF544933)),
    prayerRowBg = Color(0xFF151517),
    prayerRowActiveBg = Color(0xFF242016),
    navBarBg = Color(0xFF0D0D0F),
    goldAccent = Color(0xFFE8C163),
    brandPillBg = Color(0x33E8C163),
    brandPillBorder = Color(0x99E8C163),
    brandPillText = Color(0xFFFCE7B2),
    previewPrimary = Color(0xFF141416),
    previewSecondary = Color(0xFFE8C163),
    previewAccent = Color(0xFFFAF8F3),
  )
  ThemePalette.ANDALUSIAN_EMERALD -> TahaPaletteAccents(
    heroGradient = listOf(Color(0xFF08271E), Color(0xFF0D4435), Color(0xFF135F4A)),
    cardGradient = listOf(Color(0xFF093B2E), Color(0xFF0D5C47), Color(0xFF167B5F)),
    mapBackdropGradient = listOf(Color(0xFF0F4C3A), Color(0xFF061A14)),
    archSkyGradient = listOf(Color(0xFF0F5340), Color(0xFF257A61), Color(0xFF4A9E84)),
    prayerRowBg = Color(0xFF0C382C),
    prayerRowActiveBg = Color(0xFF134F3E),
    navBarBg = Color(0xFF082920),
    goldAccent = Color(0xFFE4BE6B),
    brandPillBg = Color(0x33E4BE6B),
    brandPillBorder = Color(0x88E4BE6B),
    brandPillText = Color(0xFFF7E5B8),
    previewPrimary = Color(0xFF0D5C47),
    previewSecondary = Color(0xFFE4BE6B),
    previewAccent = Color(0xFF66D9B3),
  )
  ThemePalette.FAJR_DUSK -> TahaPaletteAccents(
    heroGradient = listOf(Color(0xFF1A113C), Color(0xFF2C1E63), Color(0xFF422F8A)),
    cardGradient = listOf(Color(0xFF231651), Color(0xFF3B2C7A), Color(0xFF553F9E)),
    mapBackdropGradient = listOf(Color(0xFF302268), Color(0xFF0E0B1E)),
    archSkyGradient = listOf(Color(0xFF342470), Color(0xFF56449C), Color(0xFF7B6BBF)),
    prayerRowBg = Color(0xFF23184E),
    prayerRowActiveBg = Color(0xFF33246E),
    navBarBg = Color(0xFF171036),
    goldAccent = Color(0xFFF0BE74),
    brandPillBg = Color(0x33F0BE74),
    brandPillBorder = Color(0x88F0BE74),
    brandPillText = Color(0xFFFCE6C0),
    previewPrimary = Color(0xFF3B2C7A),
    previewSecondary = Color(0xFFF0BE74),
    previewAccent = Color(0xFFBBA8FF),
  )
  ThemePalette.NUR_ALFAJR -> TahaPaletteAccents(
    heroGradient = listOf(Color(0xFF0E1A26), Color(0xFF16283D), Color(0xFF1E3A56)),
    cardGradient = listOf(Color(0xFF16283D), Color(0xFF1C3348), Color(0xFF24405A)),
    mapBackdropGradient = listOf(Color(0xFF16283D), Color(0xFF0E1A26)),
    archSkyGradient = listOf(Color(0xFF16283D), Color(0xFF1E3A56), Color(0xFF2A4A69)),
    prayerRowBg = Color(0xFF13212F),
    prayerRowActiveBg = Color(0xFF1E3348),
    navBarBg = Color(0xFF0B1520),
    goldAccent = Color(0xFFF2C879),
    brandPillBg = Color(0x33F2C879),
    brandPillBorder = Color(0x99F2C879),
    brandPillText = Color(0xFFF7E3BE),
    previewPrimary = Color(0xFF16283D),
    previewSecondary = Color(0xFFF2C879),
    previewAccent = Color(0xFFF7F3EA),
  )
}

val LocalTahaPaletteColors = staticCompositionLocalOf {
  paletteAccentsFor(ThemePalette.TAHA_NAVY)
}

val LocalActiveThemePalette = staticCompositionLocalOf { ThemePalette.TAHA_NAVY }

fun nurAlFajrSkyGradient(prayer: PrayerName?, darkTheme: Boolean): List<Color> =
  if (darkTheme) {
    when (prayer) {
      PrayerName.FAJR -> listOf(Color(0xFF0E1A26), Color(0xFF1B3A5C), Color(0xFF3E5A78), Color(0xFFF2C879))
      PrayerName.SUNRISE -> listOf(Color(0xFF16283D), Color(0xFF2E4E6E), Color(0xFF9A6A4A), Color(0xFFF2C879))
      PrayerName.DHUHR -> listOf(Color(0xFF16283D), Color(0xFF1F4A6E), Color(0xFF2F6F9A), Color(0xFF9FB6C6))
      PrayerName.ASR -> listOf(Color(0xFF16283D), Color(0xFF244A66), Color(0xFF6E6A72), Color(0xFFE8B87A))
      PrayerName.MAGHRIB -> listOf(Color(0xFF141C30), Color(0xFF3A2C48), Color(0xFF7A4232), Color(0xFFE8A26A))
      PrayerName.ISHA -> listOf(Color(0xFF060C14), Color(0xFF0A1420), Color(0xFF14243A), Color(0xFF2A3B52))
      null -> listOf(Color(0xFF0E1A26), Color(0xFF1B3A5C), Color(0xFF3E5A78), Color(0xFFF2C879))
    }
  } else {
    when (prayer) {
      PrayerName.FAJR -> listOf(Color(0xFFDCE9F4), Color(0xFFEFE3C8), Color(0xFFF2C879))
      PrayerName.SUNRISE -> listOf(Color(0xFFFBEAD3), Color(0xFFF7D9A8), Color(0xFFF2C879))
      PrayerName.DHUHR -> listOf(Color(0xFFE9F1F8), Color(0xFFFBF5E6), Color(0xFFF3E3BC))
      PrayerName.ASR -> listOf(Color(0xFFF7EFDF), Color(0xFFF2DDB0), Color(0xFFE9B96F))
      PrayerName.MAGHRIB -> listOf(Color(0xFFF7DCC4), Color(0xFFF0C39B), Color(0xFFE8A26A))
      PrayerName.ISHA -> listOf(Color(0xFFDDE5EE), Color(0xFFC6D2DE), Color(0xFFA9B8C6))
      null -> listOf(Color(0xFFDCE9F4), Color(0xFFEFE3C8), Color(0xFFF2C879))
    }
  }

val NoorShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

private const val DYNAMIC_THEME_PREFS = "taha_dynamic_theme"
private const val KEY_DYNAMIC_COLOR_ENABLED = "dynamic_color_enabled"

private val dynamicColorState = MutableStateFlow<Boolean?>(null)

private fun dynamicThemePrefs(context: Context): SharedPreferences {
  val appCtx = context.applicationContext ?: context
  return appCtx.getSharedPreferences(DYNAMIC_THEME_PREFS, Context.MODE_PRIVATE)
}

fun dynamicColorFlow(context: Context): Flow<Boolean> {
  if (dynamicColorState.value == null) {
    dynamicColorState.value = isDynamicColorEnabled(context)
  }
  return dynamicColorState.filterNotNull()
}

fun isDynamicColorEnabled(context: Context): Boolean =
  dynamicThemePrefs(context).getBoolean(KEY_DYNAMIC_COLOR_ENABLED, false)

fun setDynamicColorEnabled(context: Context, enabled: Boolean) {
  dynamicThemePrefs(context)
    .edit()
    .putBoolean(KEY_DYNAMIC_COLOR_ENABLED, enabled)
    .apply()
  dynamicColorState.value = enabled
}

fun resolveMaterialYouColorScheme(
  context: Context,
  darkTheme: Boolean,
  fallback: ColorScheme,
): ColorScheme {
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    return if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
  }
  return fallback
}

@Composable
fun NoorAzanTheme(
  themeMode: ThemeMode = ThemeMode.DARK,
  themePalette: ThemePalette = ThemePalette.TAHA_NAVY,
  dynamicColor: Boolean? = null,
  content: @Composable () -> Unit,
) {
  val useDark = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
  }
  val view = LocalView.current
  val context = LocalContext.current
  val baseScheme = colorSchemeFor(themePalette, useDark)
  val useDynamicColor = dynamicColor ?: (!view.isInEditMode && isDynamicColorEnabled(context))
  val colorScheme = if (useDynamicColor) {
    resolveMaterialYouColorScheme(
      context = context,
      darkTheme = useDark,
      fallback = baseScheme,
    )
  } else {
    baseScheme
  }
  val accents = paletteAccentsFor(themePalette)

  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !useDark
      controller.isAppearanceLightNavigationBars = !useDark
    }
  }

  CompositionLocalProvider(
    LocalTahaPaletteColors provides accents,
    LocalActiveThemePalette provides themePalette,
  ) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = NoorAzanTypography,
      shapes = NoorShapes,
      content = content,
    )
  }
}
