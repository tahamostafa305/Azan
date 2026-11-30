package com.taha.azanquran.wear.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.wear.compose.material.Colors
import androidx.wear.compose.material.MaterialTheme

/**
 * Royal Obsidian & Warm Amber Sunset OLED palette tailored for Wear OS round & square displays.
 */
object TahaWearColors {
  val OledBlack = Color(0xFF000000)
  val ObsidianSurface = Color(0xFF141418)
  val ObsidianElevated = Color(0xFF1D1B22)
  val AmberPrimary = Color(0xFFF59E0B)
  val SoftGold = Color(0xFFFCD34D)
  val AmberBorder = Color(0x59F59E0B)
  val EmeraldAligned = Color(0xFF34D399)
  val AlertCrimson = Color(0xFFEF4444)
  val WarmCream = Color(0xFFF8FAFC)
  val MutedSand = Color(0xFFB6C0CF)
}

private val TahaWearColorPalette = Colors(
  primary = TahaWearColors.AmberPrimary,
  primaryVariant = TahaWearColors.SoftGold,
  secondary = TahaWearColors.EmeraldAligned,
  secondaryVariant = Color(0xFF10B981),
  error = TahaWearColors.AlertCrimson,
  onPrimary = Color(0xFF1A0F00),
  onSecondary = Color(0xFF042F22),
  onError = Color.White,
  background = TahaWearColors.OledBlack,
  onBackground = TahaWearColors.WarmCream,
  surface = TahaWearColors.ObsidianSurface,
  onSurface = TahaWearColors.WarmCream,
  onSurfaceVariant = TahaWearColors.MutedSand,
)

@Composable
fun TahaWearTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colors = TahaWearColorPalette,
    content = content,
  )
}
