package com.taha.azanquran.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.quran.MadinaAyahBoundsRepository
import com.taha.azanquran.domain.quran.MadinaAyahLineRect

/**
 * Pure state model controlling the Hifz blur/mask overlay directly over 15-line Madina Mushaf pages.
 */
data class MushafHifzOverlayState(
  val enabled: Boolean = false,
  val revealedAyahKeys: Set<String> = emptySet(),
) {
  /** Returns the canonical key `"surah:ayah"` for a Quranic Ayah. */
  fun ayahKey(surahNumber: Int, ayahNumber: Int): String =
    Companion.ayahKey(surahNumber, ayahNumber)

  /** Returns `true` when Hifz overlay is enabled and the given Ayah has not been revealed. */
  fun isAyahMasked(surahNumber: Int, ayahNumber: Int): Boolean {
    if (!enabled) return false
    return Companion.ayahKey(surahNumber, ayahNumber) !in revealedAyahKeys
  }

  /** Toggles reveal state for the given Ayah without mutating this instance. */
  fun toggleReveal(surahNumber: Int, ayahNumber: Int): MushafHifzOverlayState {
    val key = Companion.ayahKey(surahNumber, ayahNumber)
    val nextKeys = if (key in revealedAyahKeys) {
      revealedAyahKeys - key
    } else {
      revealedAyahKeys + key
    }
    return copy(revealedAyahKeys = nextKeys)
  }

  /** Reveals all Ayahs matching [keys] while preserving any previously revealed Ayahs. */
  fun revealAll(keys: Collection<String>): MushafHifzOverlayState =
    copy(revealedAyahKeys = revealedAyahKeys + keys)

  /** Hides all revealed Ayahs so every Ayah on the page becomes masked again. */
  fun hideAll(): MushafHifzOverlayState =
    copy(revealedAyahKeys = emptySet())

  companion object {
    /** Builds the canonical key `"surah:ayah"` for a Quranic Ayah. */
    fun ayahKey(surahNumber: Int, ayahNumber: Int): String = "$surahNumber:$ayahNumber"
  }
}

internal data class HifzMaskColors(
  val fill: Color,
  val border: Color,
)

internal fun hifzMaskColorsFor(theme: MushafReadingTheme): HifzMaskColors = when (theme) {
  MushafReadingTheme.CLASSIC_CREAM -> HifzMaskColors(
    fill = Color(0xFFEAE5D8).copy(alpha = 0.93f),
    border = Color(0xFF237A42).copy(alpha = 0.45f),
  )

  MushafReadingTheme.WARM_SEPIA -> HifzMaskColors(
    fill = Color(0xFFE2D3B8).copy(alpha = 0.93f),
    border = Color(0xFF3F734B).copy(alpha = 0.45f),
  )

  MushafReadingTheme.DARK_NIGHT -> HifzMaskColors(
    fill = Color(0xFF1E2622).copy(alpha = 0.93f),
    border = Color(0xFF4CA873).copy(alpha = 0.50f),
  )
}

/**
 * Renders translucent rounded Hifz masks directly over unrevealed Ayah line rects from
 * [MadinaAyahBoundsRepository] aligned to the fitted Madina Mushaf page image, with
 * tap-to-reveal support that preserves outer page drags, double-taps, and long-presses.
 */
@Composable
fun MushafHifzPageOverlayLayer(
  pageBounds: List<MadinaAyahLineRect>,
  bitmapWidth: Int,
  bitmapHeight: Int,
  hifzOverlayState: MushafHifzOverlayState,
  readingTheme: MushafReadingTheme,
  modifier: Modifier = Modifier,
  onToggleAyah: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null,
  refWidth: Float = MadinaAyahBoundsRepository.referenceWidth(),
  refHeight: Float = MadinaAyahBoundsRepository.referenceHeight(),
) {
  if (!hifzOverlayState.enabled || pageBounds.isEmpty()) return

  val maskColors = remember(readingTheme) { hifzMaskColorsFor(readingTheme) }
  val safeRefW = refWidth.coerceAtLeast(1f)
  val safeRefH = refHeight.coerceAtLeast(1f)

  val maskedRects = remember(pageBounds, hifzOverlayState) {
    pageBounds.filter { rect ->
      hifzOverlayState.isAyahMasked(rect.surahNumber, rect.ayahNumber)
    }
  }

  val tapModifier = if (onToggleAyah != null) {
    Modifier.pointerInput(pageBounds, bitmapWidth, bitmapHeight, safeRefW, safeRefH, onToggleAyah) {
      awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = true)
        val fit = computeFitRect(
          canvasWidth = size.width.toFloat(),
          canvasHeight = size.height.toFloat(),
          bitmapWidth = bitmapWidth.toFloat(),
          bitmapHeight = bitmapHeight.toFloat(),
        )
        if (fit.width <= 0f || fit.height <= 0f) return@awaitEachGesture

        val normX = (down.position.x - fit.left) / fit.width
        val normY = (down.position.y - fit.top) / fit.height
        if (normX !in 0f..1f || normY !in 0f..1f) return@awaitEachGesture

        val hit = MadinaAyahBoundsRepository.findAyahAtNormalizedPoint(
          pageRects = pageBounds,
          normX = normX,
          normY = normY,
          refWidth = safeRefW,
          refHeight = safeRefH,
        ) ?: return@awaitEachGesture

        // Only intercept quick single taps within touchSlop so long-press Tafsir & pan/zoom work.
        val touchSlop = viewConfiguration.touchSlop
        val longPressTimeout = viewConfiguration.longPressTimeoutMillis
        val upChange = withTimeoutOrNull(longPressTimeout) {
          while (true) {
            val event = awaitPointerEvent(PointerEventPass.Main)
            val change = event.changes.firstOrNull { it.id == down.id }
              ?: return@withTimeoutOrNull null
            if (change.isConsumed) return@withTimeoutOrNull null
            if ((change.position - down.position).getDistance() > touchSlop) {
              return@withTimeoutOrNull null
            }
            if (change.changedToUp()) {
              return@withTimeoutOrNull change
            }
          }
          @Suppress("UNREACHABLE_CODE")
          null
        }
        if (upChange != null) {
          upChange.consume()
          onToggleAyah(hit.first, hit.second)
        }
      }
    }
  } else {
    Modifier
  }

  Box(
    modifier = modifier
      .testTag("madina_hifz_overlay_layer")
      .then(tapModifier),
  ) {
    if (maskedRects.isNotEmpty()) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .testTag("madina_hifz_overlay_canvas"),
      ) {
        val fit = computeFitRect(
          canvasWidth = size.width,
          canvasHeight = size.height,
          bitmapWidth = bitmapWidth.toFloat(),
          bitmapHeight = bitmapHeight.toFloat(),
        )
        val sx = fit.width / safeRefW
        val sy = fit.height / safeRefH
        val padX = 4.dp.toPx()
        val padY = 2.dp.toPx()
        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        val borderStroke = Stroke(width = 1.dp.toPx())

        for (rect in maskedRects) {
          val left = (fit.left + rect.minX * sx - padX).coerceAtLeast(fit.left)
          val top = (fit.top + rect.minY * sy - padY).coerceAtLeast(fit.top)
          val right = (fit.left + rect.maxX * sx + padX).coerceAtMost(fit.left + fit.width)
          val bottom = (fit.top + rect.maxY * sy + padY).coerceAtMost(fit.top + fit.height)
          val w = (right - left).coerceAtLeast(1f)
          val h = (bottom - top).coerceAtLeast(1f)
          drawRoundRect(
            color = maskColors.fill,
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = corner,
          )
          drawRoundRect(
            color = maskColors.border,
            topLeft = Offset(left, top),
            size = Size(w, h),
            cornerRadius = corner,
            style = borderStroke,
          )
        }
      }
    }
  }
}
