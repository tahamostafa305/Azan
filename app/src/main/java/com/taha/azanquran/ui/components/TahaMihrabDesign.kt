package com.taha.azanquran.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.R
import com.taha.azanquran.domain.model.ThemePalette
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.ui.theme.LocalActiveThemePalette
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors
import kotlinx.coroutines.delay

/**
 * Full-screen OLED Obsidian Black & Warm Amber Sunset branded splash overlay layered subtly over
 * the minimalist Islamic Mihrab sunset illustration.
 */
@Composable
fun TahaBrandSplashOverlay(
  visible: Boolean,
  onFinished: () -> Unit,
) {
  val palette = LocalTahaPaletteColors.current

  LaunchedEffect(visible) {
    if (visible) {
      delay(950L)
      onFinished()
    }
  }

  AnimatedVisibility(
    visible = visible,
    exit = fadeOut(animationSpec = tween(durationMillis = 360)),
  ) {
    val infiniteTransition = rememberInfiniteTransition(label = "tahaSplashSpin")
    val sweepAngle by infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1200, easing = LinearEasing),
        repeatMode = RepeatMode.Restart,
      ),
      label = "tahaSplashRotation",
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(Color(0xFF050505))
        .testTag("taha_splash_overlay"),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_mihrab_dawn_wallpaper),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        alpha = 0.42f,
        modifier = Modifier.fillMaxSize(),
      )

      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors = listOf(
                Color(0xD9050505),
                Color(0x88241205),
                Color(0xEB050505),
              )
            )
          )
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.padding(32.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(32.dp),
          color = Color(0xFF0E0F11),
          shadowElevation = 18.dp,
          border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.linearGradient(
              colors = listOf(Color(0xFFFCD34D), Color(0xFFF59E0B), Color(0xFFB45309))
            ),
          ),
          modifier = Modifier.size(136.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.ic_taha_launcher_fg),
            contentDescription = "طه أذان",
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .fillMaxSize()
              .clip(RoundedCornerShape(30.dp)),
          )
        }

        Spacer(Modifier.height(22.dp))

        Text(
          text = "طه أذان",
          fontFamily = AmiriFontFamily,
          fontSize = 38.sp,
          fontWeight = FontWeight.Bold,
          color = Color(0xFFFCD34D),
          textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(44.dp))

        Canvas(modifier = Modifier.size(38.dp)) {
          val stroke = 3.5.dp.toPx()
          drawArc(
            color = palette.goldAccent.copy(alpha = 0.22f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = Offset(stroke, stroke),
            size = Size(size.width - stroke * 2, size.height - stroke * 2),
          )
          drawArc(
            brush = Brush.sweepGradient(
              colors = listOf(
                Color.Transparent,
                Color(0xFFF59E0B),
                Color(0xFFFCD34D),
              )
            ),
            startAngle = sweepAngle,
            sweepAngle = 250f,
            useCenter = false,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
            topLeft = Offset(stroke, stroke),
            size = Size(size.width - stroke * 2, size.height - stroke * 2),
          )
        }
      }
    }
  }
}

/**
 * Modern Luxury Islamic Minimalist Mihrab Arch header with translucent emerald gradient sky
 * corners, subtle geometric arabesque motif, and metallic brushed gold arch border.
 */
@Composable
fun TahaMihrabArchHeader(
  modifier: Modifier = Modifier,
  skyGradient: List<Color>? = null,
  content: @Composable () -> Unit,
) {
  val palette = LocalTahaPaletteColors.current
  val surfaceBg = MaterialTheme.colorScheme.background

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)),
  ) {
    Spacer(
      modifier = Modifier
        .matchParentSize()
        .drawWithCache {
          val w = size.width
          val h = size.height
          val sky = skyGradient ?: palette.archSkyGradient
          val skyBrush = Brush.verticalGradient(colors = sky)
          val archPath = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.70f)
            cubicTo(
              w * 0.06f, h * 0.34f,
              w * 0.34f, h * 0.26f,
              w * 0.50f, h * 0.04f,
            )
            cubicTo(
              w * 0.66f, h * 0.26f,
              w * 0.94f, h * 0.34f,
              w, h * 0.70f,
            )
            lineTo(w, h)
            close()
          }
          val borderPath = Path().apply {
            moveTo(0f, h * 0.70f)
            cubicTo(
              w * 0.06f, h * 0.34f,
              w * 0.34f, h * 0.26f,
              w * 0.50f, h * 0.04f,
            )
            cubicTo(
              w * 0.66f, h * 0.26f,
              w * 0.94f, h * 0.34f,
              w, h * 0.70f,
            )
          }
          val borderBrush = Brush.horizontalGradient(
            colors = listOf(
              Color(0xFF92400E),
              Color(0xFFF59E0B),
              Color(0xFFFCD34D),
              Color(0xFFF59E0B),
              Color(0xFF92400E),
            )
          )
          val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
          onDrawBehind {
            drawRect(brush = skyBrush, size = Size(w, h))
            drawPath(path = archPath, color = surfaceBg)
            drawPath(path = borderPath, brush = borderBrush, style = stroke)
          }
        },
    )

    // Subtle arabesque corner geometry inside the top emerald spandrels
    Image(
      painter = painterResource(id = R.drawable.bg_arabesque_pattern),
      contentDescription = null,
      alpha = 0.32f,
      modifier = Modifier
        .align(Alignment.TopStart)
        .size(64.dp),
    )
    Image(
      painter = painterResource(id = R.drawable.bg_arabesque_pattern),
      contentDescription = null,
      alpha = 0.32f,
      modifier = Modifier
        .align(Alignment.TopEnd)
        .size(64.dp),
    )

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(top = 12.dp, bottom = 6.dp, start = 14.dp, end = 14.dp),
    ) {
      content()
    }
  }
}

/**
 * Ornate royal emerald & brushed gold Mihrab cartouche header for the Quran Surah reader.
 */
@Composable
fun TahaQuranMihrabRibbon(
  surahArabicName: String,
  juzSubtitle: String,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTahaPaletteColors.current
  val surfaceBg = MaterialTheme.colorScheme.background

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(106.dp)
      .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
    contentAlignment = Alignment.Center,
  ) {
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val w = size.width
          val h = size.height
          val skyBrush = Brush.verticalGradient(colors = palette.archSkyGradient)
          val goldArch = Path().apply {
            moveTo(0f, h)
            lineTo(0f, h * 0.68f)
            cubicTo(
              w * 0.08f, h * 0.24f,
              w * 0.35f, h * 0.15f,
              w * 0.50f, h * 0.03f,
            )
            cubicTo(
              w * 0.65f, h * 0.15f,
              w * 0.92f, h * 0.24f,
              w, h * 0.68f,
            )
            lineTo(w, h)
            close()
          }
          val goldBrush = Brush.verticalGradient(
            colors = listOf(
              Color(0xFFFCD34D),
              Color(0xFFF59E0B),
              Color(0xFFD97706),
            )
          )
          val innerCutout = Path().apply {
            moveTo(0f, h)
            lineTo(w * 0.04f, h * 0.88f)
            cubicTo(
              w * 0.16f, h * 0.72f,
              w * 0.32f, h * 0.88f,
              w * 0.50f, h * 0.88f,
            )
            cubicTo(
              w * 0.68f, h * 0.88f,
              w * 0.84f, h * 0.72f,
              w * 0.96f, h * 0.88f,
            )
            lineTo(w, h)
            close()
          }
          onDrawBehind {
            drawRect(brush = skyBrush, size = Size(w, h))
            drawPath(path = goldArch, brush = goldBrush)
            drawPath(path = innerCutout, color = surfaceBg)
          }
        },
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(top = 12.dp, bottom = 10.dp, start = 16.dp, end = 16.dp),
    ) {
      Text(
        text = surahArabicName,
        fontFamily = AmiriFontFamily,
        fontSize = 24.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF1A0F00),
        textAlign = TextAlign.Center,
      )
      Text(
        text = juzSubtitle,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = Color(0xFF3A2004),
        textAlign = TextAlign.Center,
      )
    }
  }
}

@Immutable
data class FloatingNavItemData(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

/**
 * Floating Obsidian Capsule Bottom Navigation Bar with thin warm amber border, glowing luminous
 * icons, and explicit system navigation bar inset handling.
 */
@Composable
fun TahaFloatingGlassNavBar(
  items: List<FloatingNavItemData>,
  currentRoute: String,
  onSelectRoute: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalTahaPaletteColors.current
  val isNurAlFajr = LocalActiveThemePalette.current == ThemePalette.NUR_ALFAJR
  val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f

  val glassSurface = if (isNurAlFajr) {
    if (isLightTheme) Color(0xF5F7F3EA) else Color(0xF216283D)
  } else if (isLightTheme) {
    Color(0xF5FFFFFF)
  } else {
    Color(0xF212110F)
  }
  val glassBorder = if (isNurAlFajr) {
    if (isLightTheme) Color(0x66B4893C) else Color(0x66F2C879)
  } else if (isLightTheme) {
    Color(0x66D97706)
  } else {
    Color(0xFF3D2E18)
  }
  val inactiveColor = if (isNurAlFajr) {
    if (isLightTheme) Color(0xFF4E5B69) else Color(0xFFA9B8C6)
  } else if (isLightTheme) {
    Color(0xFF6B6258)
  } else {
    Color(0xFFA8A29E)
  }

  val activePillBrush = remember(isLightTheme, isNurAlFajr, palette.goldAccent) {
    if (isNurAlFajr) {
      if (isLightTheme) {
        Brush.linearGradient(
          colors = listOf(
            Color(0x33F2C879),
            Color(0x22B4893C),
          )
        )
      } else {
        Brush.linearGradient(
          colors = listOf(
            Color(0x3DF2C879),
            Color(0x28E8A26A),
          )
        )
      }
    } else if (isLightTheme) {
      Brush.linearGradient(
        colors = listOf(
          Color(0x28D97706),
          Color(0x3DF59E0B),
        )
      )
    } else {
      Brush.linearGradient(
        colors = listOf(
          Color(0x3DF59E0B),
          Color(0x28B45309),
        )
      )
    }
  }

  val isCompactFiveTabs = items.size >= 5
  val outerHorizontalPadding = if (isCompactFiveTabs) 12.dp else 16.dp
  val rowHorizontalPadding = if (isCompactFiveTabs) 6.dp else 8.dp
  val pillWidth = if (isCompactFiveTabs) 44.dp else 48.dp
  val pillHeight = if (isCompactFiveTabs) 32.dp else 34.dp
  val itemHorizontalPadding = if (isCompactFiveTabs) 2.dp else 4.dp
  val labelFontSize = if (isCompactFiveTabs) 10.5.sp else 11.sp

  Box(
    modifier = modifier
      .fillMaxWidth()
      .navigationBarsPadding()
      .padding(horizontal = outerHorizontalPadding, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(30.dp),
      color = glassSurface,
      shadowElevation = 6.dp,
      tonalElevation = 0.dp,
      border = BorderStroke(1.dp, glassBorder),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("floating_glass_nav_bar"),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = rowHorizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        items.forEach { tab ->
          val selected = currentRoute == tab.route
          val activeAccent = if (isNurAlFajr) {
            if (isLightTheme) Color(0xFF16283D) else Color(0xFFF2C879)
          } else if (isLightTheme) {
            Color(0xFFD97706)
          } else {
            Color(0xFFFCD34D)
          }
          val labelColor = if (selected) activeAccent else inactiveColor

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(22.dp))
              .clickable { onSelectRoute(tab.route) }
              .padding(vertical = 4.dp, horizontal = itemHorizontalPadding)
              .testTag("nav_tab_${tab.route}"),
          ) {
            Box(
              modifier = Modifier
                .size(width = pillWidth, height = pillHeight)
                .clip(CircleShape)
                .then(
                  if (selected) {
                    Modifier
                      .background(activePillBrush)
                      .border(
                        width = 1.1.dp,
                        color = activeAccent.copy(alpha = 0.85f),
                        shape = CircleShape,
                      )
                  } else {
                    Modifier
                  }
                ),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.label,
                tint = if (selected) activeAccent else inactiveColor,
                modifier = Modifier.size(20.dp),
              )
            }
            Spacer(Modifier.height(2.dp))
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = labelFontSize,
              ),
              color = labelColor,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

/**
 * Translucent warm-amber Soundwave pill shown under the hero prayer countdown.
 */
@Composable
fun TahaSoundwaveOnPill(
  enabled: Boolean,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isNurAlFajrLight = LocalActiveThemePalette.current == ThemePalette.NUR_ALFAJR &&
    MaterialTheme.colorScheme.background.luminance() > 0.5f
  val containerColor = if (isNurAlFajrLight) {
    if (enabled) Color(0x33F2C879) else Color(0x1416283D)
  } else {
    if (enabled) Color(0x38F59E0B) else Color.White.copy(alpha = 0.08f)
  }
  val borderColor = if (isNurAlFajrLight) {
    if (enabled) Color(0x88B4893C) else Color(0x4416283D)
  } else {
    if (enabled) Color(0xCCFCD34D) else Color.White.copy(alpha = 0.22f)
  }
  val iconTint = if (isNurAlFajrLight) {
    Color(0xFF16283D)
  } else {
    if (enabled) Color(0xFFFCD34D) else Color(0xFFA8A29E)
  }
  val labelColor = if (isNurAlFajrLight) {
    Color(0xFF16283D)
  } else {
    if (enabled) Color(0xFFFAF7F2) else Color(0xFFA8A29E)
  }

  Surface(
    shape = RoundedCornerShape(50),
    color = containerColor,
    border = BorderStroke(
      width = 1.dp,
      color = borderColor,
    ),
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (enabled) Icons.Default.GraphicEq else Icons.Default.NotificationsOff,
        contentDescription = label,
        tint = iconTint,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = labelColor,
      )
    }
  }
}

fun localizedCardinalDirection(degrees: Double, isAr: Boolean): String {
  val norm = ((degrees % 360.0) + 360.0) % 360.0
  return when {
    norm < 22.5 || norm >= 337.5 -> if (isAr) "شمال" else "North"
    norm < 67.5 -> if (isAr) "شمال شرق" else "Northeast"
    norm < 112.5 -> if (isAr) "شرق" else "East"
    norm < 157.5 -> if (isAr) "جنوب شرق" else "Southeast"
    norm < 202.5 -> if (isAr) "جنوب" else "South"
    norm < 247.5 -> if (isAr) "جنوب غرب" else "Southwest"
    norm < 292.5 -> if (isAr) "غرب" else "West"
    else -> if (isAr) "شمال غرب" else "Northwest"
  }
}
