package com.taha.azanquran.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.quran.MadinaAyahBoundsRepository
import com.taha.azanquran.domain.quran.MadinaAyahLineRect
import com.taha.azanquran.domain.quran.MadinaMushafPageCache
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.AmiriFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.withTimeoutOrNull

private sealed interface MadinaPageLoadState {
  data object Loading : MadinaPageLoadState
  data class Ready(val bitmap: Bitmap) : MadinaPageLoadState
  data object Unavailable : MadinaPageLoadState
}

internal data class MadinaFrameColors(
  val paperBg: Color,
  val inkColor: Color,
  val headerInkColor: Color,
  val borderOuterGreen: Color,
  val borderBandGreen: Color,
  val borderVineAccent: Color,
  val floralPetalColor: Color,
  val floralCenterColor: Color,
  val reciteHighlightFill: Color,
  val reciteHighlightBorder: Color,
  val searchHighlightFill: Color,
  val searchHighlightBorder: Color,
)

internal fun madinaFrameColorsFor(theme: MushafReadingTheme): MadinaFrameColors = when (theme) {
  MushafReadingTheme.CLASSIC_CREAM -> MadinaFrameColors(
    paperBg = Color(0xFFFDFCF9),
    inkColor = Color(0xFF141210),
    headerInkColor = Color(0xFF1A1815),
    borderOuterGreen = Color(0xFF1B5E32),
    borderBandGreen = Color(0xFF237A42),
    borderVineAccent = Color(0xFF6CC083),
    floralPetalColor = Color(0xFFEC84B2),
    floralCenterColor = Color(0xFFFCE7F1),
    reciteHighlightFill = Color(0x3B237A42),
    reciteHighlightBorder = Color(0x991B5E32),
    searchHighlightFill = Color(0x36D97706),
    searchHighlightBorder = Color(0x99B45309),
  )

  MushafReadingTheme.WARM_SEPIA -> MadinaFrameColors(
    paperBg = Color(0xFFF4E9D4),
    inkColor = Color(0xFF23170B),
    headerInkColor = Color(0xFF332110),
    borderOuterGreen = Color(0xFF2F5D3A),
    borderBandGreen = Color(0xFF3F734B),
    borderVineAccent = Color(0xFF8FB58E),
    floralPetalColor = Color(0xFFD98A88),
    floralCenterColor = Color(0xFFF7E4DC),
    reciteHighlightFill = Color(0x3DB45309),
    reciteHighlightBorder = Color(0x9992400E),
    searchHighlightFill = Color(0x382F5D3A),
    searchHighlightBorder = Color(0x992F5D3A),
  )

  MushafReadingTheme.DARK_NIGHT -> MadinaFrameColors(
    paperBg = Color(0xFF0D0D0D),
    inkColor = Color(0xFFF5EFE6),
    headerInkColor = Color(0xFFE8DFCE),
    borderOuterGreen = Color(0xFF2A7A4B),
    borderBandGreen = Color(0xFF1C5234),
    borderVineAccent = Color(0xFF4CA873),
    floralPetalColor = Color(0xFFD48CA8),
    floralCenterColor = Color(0xFFF5D78E),
    reciteHighlightFill = Color(0x47F59E0B),
    reciteHighlightBorder = Color(0xB3FCD34D),
    searchHighlightFill = Color(0x3D2E9B5E),
    searchHighlightBorder = Color(0x994CC782),
  )
}

/**
 * Renders an authentic 15-line King Fahd Complex Madina Mushaf page (100% offline bundled)
 * featuring:
 * - Authentic calligraphic Arabic Juz ordinal (top-right) & Surah name (top-left) above the frame
 * - Ornate emerald-green & rose-floral Madina Mushaf border matching the printed Madina edition
 * - Real-time synchronized Ayah text highlighting drawn cleanly BEHIND the transparent calligraphy ink
 * - Arabic-Indic page number footer centered below the border
 * - Single-tap controls toggle, double-tap zoom (`1f <-> 1.75f`), pinch/pan when zoomed, and
 *   long-press on any Ayah to inspect Tafsir / start recitation from that exact Ayah.
 */
@Composable
internal fun MadinaMushafPageView(
  pageData: MushafPageData,
  readingTheme: MushafReadingTheme,
  paperBg: Color,
  inkColor: Color,
  goldAccent: Color,
  emeraldAccent: Color,
  onTapPage: () -> Unit,
  offlineFallback: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  playbackState: QuranPlaybackState = QuranPlaybackState(),
  highlightedSearchAyah: Pair<Int, Int>? = null,
  onSelectAyah: ((QuranSurahMeta, QuranAyah) -> Unit)? = null,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val pageNumber = pageData.pageNumber

  val loadState by produceState<MadinaPageLoadState>(
    initialValue = MadinaMushafPageCache.getCachedInMemory(pageNumber)
      ?.let { MadinaPageLoadState.Ready(it) }
      ?: MadinaPageLoadState.Loading,
    key1 = pageNumber,
  ) {
    if (value !is MadinaPageLoadState.Ready) {
      val bmp = MadinaMushafPageCache.loadPageBitmap(context.applicationContext, pageNumber)
      value = if (bmp != null && !bmp.isRecycled) {
        MadinaPageLoadState.Ready(bmp)
      } else {
        MadinaPageLoadState.Unavailable
      }
    }
  }

  val pageBounds by produceState<List<MadinaAyahLineRect>>(
    initialValue = MadinaAyahBoundsRepository.getCachedPageBounds(pageNumber).orEmpty(),
    key1 = pageNumber,
  ) {
    if (value.isEmpty()) {
      value = MadinaAyahBoundsRepository.loadPageBounds(context.applicationContext, pageNumber)
    }
  }

  LaunchedEffect(pageNumber) {
    MadinaMushafPageCache.prefetchAdjacentPages(context.applicationContext, pageNumber)
  }

  when (val state = loadState) {
    is MadinaPageLoadState.Unavailable -> {
      offlineFallback()
      return
    }

    is MadinaPageLoadState.Loading -> {
      Box(
        modifier = modifier
          .fillMaxSize()
          .testTag("madina_page_loading_$pageNumber"),
      ) {
        offlineFallback()
      }
      return
    }

    is MadinaPageLoadState.Ready -> {
      val frameColors = remember(readingTheme) { madinaFrameColorsFor(readingTheme) }
      var targetScale by remember(pageNumber) { mutableFloatStateOf(1f) }
      var panOffset by remember(pageNumber) { mutableStateOf(Offset.Zero) }
      var viewportSize by remember(pageNumber) { mutableStateOf(IntSize.Zero) }
      val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        label = "madina_page_zoom",
      )
      val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        val nextScale = (targetScale * zoomChange).coerceIn(1f, 2.5f)
        targetScale = nextScale
        panOffset = if (nextScale <= 1.02f) {
          Offset.Zero
        } else {
          Offset(
            x = (panOffset.x + panChange.x).coerceIn(-420f, 420f),
            y = (panOffset.y + panChange.y).coerceIn(-620f, 620f),
          )
        }
      }

      val activeRecitedAyah = remember(playbackState.surahNumber, playbackState.currentAyahNumber) {
        val s = playbackState.surahNumber
        val a = playbackState.currentAyahNumber
        if (s != null && a > 0) s to a else null
      }
      val isRecitationActivelyPlaying = playbackState.isPlaying || playbackState.isBuffering

      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
          modifier = modifier
            .fillMaxSize()
            .background(frameColors.paperBg)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .semantics {
              onClick {
                onTapPage()
                true
              }
            }
            .testTag("mushaf_fs_page_$pageNumber"),
        ) {
          // Authentic King Fahd Madina Header ABOVE the ornate border:
          // Right (RTL start): Juz Ordinal (الجُزْءُ الأَوَّلُ) | Left (RTL end): Surah Name (سُورَةُ البَقَرَةِ)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 2.dp)
              .testTag("mushaf_fs_page_header_$pageNumber"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = MadinaAyahBoundsRepository.arabicJuzOrdinalName(pageData.juzNumber),
              fontFamily = AmiriFontFamily,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = frameColors.headerInkColor,
            )
            Text(
              text = pageData.primarySurah.arabicName,
              fontFamily = AmiriFontFamily,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = frameColors.headerInkColor,
              modifier = Modifier.testTag("mushaf_fs_surah_banner_${pageData.primarySurah.number}"),
            )
          }

          // Ornate Green & Rose-Floral King Fahd Madina Border wrapping the 15-line page
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .weight(1f)
              .madinaOrnateFrame(frameColors)
              .padding(14.dp)
              .clipToBounds()
              .onSizeChanged { viewportSize = it }
              .testTag("madina_mushaf_page_$pageNumber")
              .then(
                if (targetScale > 1.02f) {
                  Modifier.transformable(state = transformableState)
                } else {
                  Modifier
                }
              )
              .pointerInput(pageNumber, onTapPage, pageBounds, onSelectAyah) {
                var lastTapTimeMs = 0L
                var lastTapOffset = Offset.Zero
                awaitEachGesture {
                  val down = awaitFirstDown(requireUnconsumed = false)
                  val upOrTimeout = withTimeoutOrNull(420L) {
                    waitForUpOrCancellation()
                  }
                  if (upOrTimeout == null) {
                    // Long-press on an Ayah directly on the Madina Mushaf page
                    if (onSelectAyah != null && pageBounds.isNotEmpty() && viewportSize.width > 0 && viewportSize.height > 0) {
                      val norm = mapTouchToNormalizedBitmapPoint(
                        touchOffset = down.position,
                        viewportWidth = viewportSize.width.toFloat(),
                        viewportHeight = viewportSize.height.toFloat(),
                        bitmapWidth = state.bitmap.width.toFloat(),
                        bitmapHeight = state.bitmap.height.toFloat(),
                        scale = targetScale,
                        panOffset = panOffset,
                      )
                      if (norm != null) {
                        val hit = MadinaAyahBoundsRepository.findAyahAtNormalizedPoint(
                          pageRects = pageBounds,
                          normX = norm.x,
                          normY = norm.y,
                        )
                        if (hit != null) {
                          val (hitSurah, hitAyah) = hit
                          val matchedSection = pageData.sections.firstOrNull { it.meta.number == hitSurah }
                          val matchedAyah = matchedSection?.ayahs?.firstOrNull { it.numberInSurah == hitAyah }
                          if (matchedSection != null && matchedAyah != null) {
                            onSelectAyah(matchedSection.meta, matchedAyah)
                          }
                        }
                      }
                    }
                    // Consume until release so long-press doesn't also toggle controls
                    waitForUpOrCancellation()
                    return@awaitEachGesture
                  }

                  val moveDx = upOrTimeout.position.x - down.position.x
                  val moveDy = upOrTimeout.position.y - down.position.y
                  if (moveDx * moveDx + moveDy * moveDy > 900f) return@awaitEachGesture

                  val nowMs = upOrTimeout.uptimeMillis
                  val dt = nowMs - lastTapTimeMs
                  val distSq = (upOrTimeout.position.x - lastTapOffset.x) * (upOrTimeout.position.x - lastTapOffset.x) +
                    (upOrTimeout.position.y - lastTapOffset.y) * (upOrTimeout.position.y - lastTapOffset.y)
                  if (lastTapTimeMs > 0L && dt in 1L..250L && distSq <= 14_400f) {
                    // Double-tap toggles zoom and reverts the first tap's bar toggle
                    lastTapTimeMs = 0L
                    onTapPage()
                    if (targetScale > 1.1f) {
                      targetScale = 1f
                      panOffset = Offset.Zero
                    } else {
                      targetScale = 1.75f
                      panOffset = Offset.Zero
                    }
                  } else {
                    lastTapTimeMs = nowMs
                    lastTapOffset = upOrTimeout.position
                    onTapPage()
                  }
                }
              },
            contentAlignment = Alignment.Center,
          ) {
            MadinaMushafBitmapWithHighlights(
              bitmap = state.bitmap,
              pageBounds = pageBounds,
              frameColors = frameColors,
              activeRecitedAyah = activeRecitedAyah,
              isRecitationPlaying = isRecitationActivelyPlaying,
              highlightedSearchAyah = highlightedSearchAyah,
              contentDescription = "${pageData.primarySurah.arabicName} — ${strings.mushafPageLabel} $pageNumber",
              modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                  scaleX = animatedScale
                  scaleY = animatedScale
                  translationX = panOffset.x
                  translationY = panOffset.y
                },
            )
          }

          // Authentic centered Arabic-Indic Page Number Footer BELOW the ornate border
          Spacer(Modifier.height(2.dp))
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 2.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = QuranCatalog.toArabicIndicDigits(pageNumber),
              fontFamily = AmiriFontFamily,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = frameColors.headerInkColor,
            )
          }
        }
      }
    }
  }
}

/**
 * Reusable authentic Madina Mushaf card surface (used in inline Surah Mushaf view) displaying
 * the ornate green-and-rose King Fahd border, authentic Juz/Surah header, transparent 15-line
 * Madina page bitmap, and live synchronized recitation Ayah highlights.
 */
@Composable
internal fun MadinaMushafInlinePage(
  pageNumber: Int,
  juzNumber: Int,
  surahArabicName: String,
  readingTheme: MushafReadingTheme,
  playbackState: QuranPlaybackState,
  modifier: Modifier = Modifier,
  highlightedSearchAyah: Pair<Int, Int>? = null,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val frameColors = remember(readingTheme) { madinaFrameColorsFor(readingTheme) }

  val bitmap by produceState<Bitmap?>(
    initialValue = MadinaMushafPageCache.getCachedInMemory(pageNumber),
    key1 = pageNumber,
  ) {
    if (value == null || value?.isRecycled == true) {
      value = MadinaMushafPageCache.loadPageBitmap(context.applicationContext, pageNumber)
    }
  }

  val pageBounds by produceState<List<MadinaAyahLineRect>>(
    initialValue = MadinaAyahBoundsRepository.getCachedPageBounds(pageNumber).orEmpty(),
    key1 = pageNumber,
  ) {
    if (value.isEmpty()) {
      value = MadinaAyahBoundsRepository.loadPageBounds(context.applicationContext, pageNumber)
    }
  }

  LaunchedEffect(pageNumber) {
    MadinaMushafPageCache.prefetchAdjacentPages(context.applicationContext, pageNumber)
  }

  val activeRecitedAyah = remember(playbackState.surahNumber, playbackState.currentAyahNumber) {
    val s = playbackState.surahNumber
    val a = playbackState.currentAyahNumber
    if (s != null && a > 0) s to a else null
  }
  val isRecitationActivelyPlaying = playbackState.isPlaying || playbackState.isBuffering

  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .background(frameColors.paperBg)
        .padding(horizontal = 8.dp, vertical = 8.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = MadinaAyahBoundsRepository.arabicJuzOrdinalName(juzNumber),
          fontFamily = AmiriFontFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = frameColors.headerInkColor,
        )
        Text(
          text = surahArabicName,
          fontFamily = AmiriFontFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = frameColors.headerInkColor,
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .aspectRatio(1024f / 1656f)
          .madinaOrnateFrame(frameColors)
          .padding(14.dp),
        contentAlignment = Alignment.Center,
      ) {
        val readyBmp = bitmap
        if (readyBmp != null && !readyBmp.isRecycled) {
          MadinaMushafBitmapWithHighlights(
            bitmap = readyBmp,
            pageBounds = pageBounds,
            frameColors = frameColors,
            activeRecitedAyah = activeRecitedAyah,
            isRecitationPlaying = isRecitationActivelyPlaying,
            highlightedSearchAyah = highlightedSearchAyah,
            contentDescription = "$surahArabicName — ${strings.mushafPageLabel} $pageNumber",
            modifier = Modifier.fillMaxSize(),
          )
        }
      }

      Spacer(Modifier.height(4.dp))
      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = QuranCatalog.toArabicIndicDigits(pageNumber),
          fontFamily = AmiriFontFamily,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
          color = frameColors.headerInkColor,
        )
      }
    }
  }
}

/**
 * Renders the glowing per-line Ayah recitation highlight bands BEHIND the transparent-background
 * King Fahd Madina Mushaf calligraphy bitmap so every letter and diacritic remains razor-sharp.
 */
@Composable
internal fun MadinaMushafBitmapWithHighlights(
  bitmap: Bitmap,
  pageBounds: List<MadinaAyahLineRect>,
  frameColors: MadinaFrameColors,
  activeRecitedAyah: Pair<Int, Int>?,
  isRecitationPlaying: Boolean,
  highlightedSearchAyah: Pair<Int, Int>?,
  contentDescription: String,
  modifier: Modifier = Modifier,
) {
  val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
  val inkFilter = remember(frameColors.inkColor) {
    ColorFilter.tint(frameColors.inkColor, BlendMode.SrcIn)
  }

  val recitedRects = remember(pageBounds, activeRecitedAyah) {
    if (activeRecitedAyah == null || pageBounds.isEmpty()) {
      emptyList()
    } else {
      pageBounds.filter {
        it.surahNumber == activeRecitedAyah.first && it.ayahNumber == activeRecitedAyah.second
      }
    }
  }

  val searchRects = remember(pageBounds, highlightedSearchAyah, activeRecitedAyah) {
    if (highlightedSearchAyah == null || highlightedSearchAyah == activeRecitedAyah || pageBounds.isEmpty()) {
      emptyList()
    } else {
      pageBounds.filter {
        it.surahNumber == highlightedSearchAyah.first && it.ayahNumber == highlightedSearchAyah.second
      }
    }
  }

  // Gentle breathing emphasis on the active Ayah while audio recitation is playing
  val pulseAlpha = if (isRecitationPlaying && recitedRects.isNotEmpty()) {
    val transition = rememberInfiniteTransition(label = "madina_ayah_recite_pulse")
    transition.animateFloat(
      initialValue = 0.80f,
      targetValue = 1.0f,
      animationSpec = infiniteRepeatable(
        animation = tween(durationMillis = 1050),
        repeatMode = RepeatMode.Reverse,
      ),
      label = "madina_ayah_pulse_alpha",
    ).value
  } else {
    1f
  }

  val refW = MadinaAyahBoundsRepository.referenceWidth()
  val refH = MadinaAyahBoundsRepository.referenceHeight()

  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    if (recitedRects.isNotEmpty() || searchRects.isNotEmpty()) {
      Canvas(
        modifier = Modifier
          .fillMaxSize()
          .testTag("madina_ayah_highlight_canvas"),
      ) {
        val fit = computeFitRect(
          canvasWidth = size.width,
          canvasHeight = size.height,
          bitmapWidth = bitmap.width.toFloat(),
          bitmapHeight = bitmap.height.toFloat(),
        )
        val sx = fit.width / refW
        val sy = fit.height / refH
        val padX = 4.dp.toPx()
        val padY = 1.5.dp.toPx()
        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        val borderStroke = Stroke(width = 1.2.dp.toPx())

        if (searchRects.isNotEmpty()) {
          for (rect in searchRects) {
            val left = (fit.left + rect.minX * sx - padX).coerceAtLeast(fit.left)
            val top = (fit.top + rect.minY * sy - padY).coerceAtLeast(fit.top)
            val right = (fit.left + rect.maxX * sx + padX).coerceAtMost(fit.left + fit.width)
            val bottom = (fit.top + rect.maxY * sy + padY).coerceAtMost(fit.top + fit.height)
            val w = (right - left).coerceAtLeast(1f)
            val h = (bottom - top).coerceAtLeast(1f)
            drawRoundRect(
              color = frameColors.searchHighlightFill,
              topLeft = Offset(left, top),
              size = Size(w, h),
              cornerRadius = corner,
            )
            drawRoundRect(
              color = frameColors.searchHighlightBorder,
              topLeft = Offset(left, top),
              size = Size(w, h),
              cornerRadius = corner,
              style = borderStroke,
            )
          }
        }

        if (recitedRects.isNotEmpty()) {
          val fillColor = frameColors.reciteHighlightFill.copy(
            alpha = (frameColors.reciteHighlightFill.alpha * pulseAlpha).coerceIn(0f, 1f),
          )
          val strokeColor = frameColors.reciteHighlightBorder.copy(
            alpha = (frameColors.reciteHighlightBorder.alpha * pulseAlpha).coerceIn(0f, 1f),
          )
          for (rect in recitedRects) {
            val left = (fit.left + rect.minX * sx - padX).coerceAtLeast(fit.left)
            val top = (fit.top + rect.minY * sy - padY).coerceAtLeast(fit.top)
            val right = (fit.left + rect.maxX * sx + padX).coerceAtMost(fit.left + fit.width)
            val bottom = (fit.top + rect.maxY * sy + padY).coerceAtMost(fit.top + fit.height)
            val w = (right - left).coerceAtLeast(1f)
            val h = (bottom - top).coerceAtLeast(1f)
            drawRoundRect(
              color = fillColor,
              topLeft = Offset(left, top),
              size = Size(w, h),
              cornerRadius = corner,
            )
            drawRoundRect(
              color = strokeColor,
              topLeft = Offset(left, top),
              size = Size(w, h),
              cornerRadius = corner,
              style = borderStroke,
            )
          }
        }
      }
    }

    Image(
      bitmap = imageBitmap,
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      colorFilter = inkFilter,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

private data class FittedImageRect(
  val left: Float,
  val top: Float,
  val width: Float,
  val height: Float,
)

private fun computeFitRect(
  canvasWidth: Float,
  canvasHeight: Float,
  bitmapWidth: Float,
  bitmapHeight: Float,
): FittedImageRect {
  if (canvasWidth <= 0f || canvasHeight <= 0f || bitmapWidth <= 0f || bitmapHeight <= 0f) {
    return FittedImageRect(0f, 0f, canvasWidth, canvasHeight)
  }
  val scale = min(canvasWidth / bitmapWidth, canvasHeight / bitmapHeight)
  val fittedW = bitmapWidth * scale
  val fittedH = bitmapHeight * scale
  val left = (canvasWidth - fittedW) * 0.5f
  val top = (canvasHeight - fittedH) * 0.5f
  return FittedImageRect(left, top, fittedW, fittedH)
}

internal fun mapTouchToNormalizedBitmapPoint(
  touchOffset: Offset,
  viewportWidth: Float,
  viewportHeight: Float,
  bitmapWidth: Float,
  bitmapHeight: Float,
  scale: Float,
  panOffset: Offset,
): Offset? {
  if (viewportWidth <= 0f || viewportHeight <= 0f || scale <= 0f) return null
  val cx = viewportWidth * 0.5f
  val cy = viewportHeight * 0.5f
  // Undo graphicsLayer centered scale + translation
  val unscaledX = (touchOffset.x - panOffset.x - cx) / scale + cx
  val unscaledY = (touchOffset.y - panOffset.y - cy) / scale + cy
  val fit = computeFitRect(viewportWidth, viewportHeight, bitmapWidth, bitmapHeight)
  if (fit.width <= 0f || fit.height <= 0f) return null
  val normX = (unscaledX - fit.left) / fit.width
  val normY = (unscaledY - fit.top) / fit.height
  if (normX !in 0f..1f || normY !in 0f..1f) return null
  return Offset(normX, normY)
}

/**
 * Draws the iconic King Fahd Madina Mushaf ornate green & rose-floral decorative border:
 * - Outer scalloped/double emerald frame
 * - Vibrant green arabesque band with interlocking diamond vines & soft pink floral rosettes
 * - Four corner rose medallions
 * - Crisp double inner hairline separating the frame from the 15-line Quranic text.
 */
private fun Modifier.madinaOrnateFrame(colors: MadinaFrameColors): Modifier =
  this.drawWithCache {
    val w = size.width
    val h = size.height
    val bandThickness = 9.5.dp.toPx()
    val outerInset = 2.dp.toPx()
    val innerInset = outerInset + bandThickness
    val innerHairlineInset = innerInset + 2.5.dp.toPx()
    val bandMid = outerInset + bandThickness * 0.5f
    val outerStroke = Stroke(width = 1.4.dp.toPx())
    val thinStroke = Stroke(width = 0.85.dp.toPx())
    val vineStroke = Stroke(width = 0.9.dp.toPx())
    val petalRadius = 2.1.dp.toPx()
    val cornerPetalRadius = 2.6.dp.toPx()
    val rosetteSpacing = 22.dp.toPx()

    // Precompute horizontal & vertical floral rosette centers along all 4 border bands
    val topBottomXs = buildList {
      val startX = innerInset + rosetteSpacing * 0.5f
      val endX = w - innerInset - rosetteSpacing * 0.5f
      if (endX > startX) {
        val count = ((endX - startX) / rosetteSpacing).toInt().coerceAtLeast(1)
        val step = (endX - startX) / count
        for (i in 0..count) {
          add(startX + i * step)
        }
      }
    }
    val leftRightYs = buildList {
      val startY = innerInset + rosetteSpacing * 0.5f
      val endY = h - innerInset - rosetteSpacing * 0.5f
      if (endY > startY) {
        val count = ((endY - startY) / rosetteSpacing).toInt().coerceAtLeast(1)
        val step = (endY - startY) / count
        for (i in 0..count) {
          add(startY + i * step)
        }
      }
    }

    // Build delicate diamond lattice vine path along the 4 green border bands
    val vinePath = Path().apply {
      val halfAmp = bandThickness * 0.34f
      val step = 7.dp.toPx()
      // Top band vine
      var x = innerInset
      var up = true
      moveTo(x, bandMid)
      while (x < w - innerInset) {
        val nx = (x + step).coerceAtMost(w - innerInset)
        lineTo((x + nx) * 0.5f, bandMid + if (up) -halfAmp else halfAmp)
        lineTo(nx, bandMid)
        up = !up
        x = nx
      }
      // Bottom band vine
      val botMid = h - bandMid
      x = innerInset
      up = false
      moveTo(x, botMid)
      while (x < w - innerInset) {
        val nx = (x + step).coerceAtMost(w - innerInset)
        lineTo((x + nx) * 0.5f, botMid + if (up) -halfAmp else halfAmp)
        lineTo(nx, botMid)
        up = !up
        x = nx
      }
      // Left band vine
      var y = innerInset
      up = true
      moveTo(bandMid, y)
      while (y < h - innerInset) {
        val ny = (y + step).coerceAtMost(h - innerInset)
        lineTo(bandMid + if (up) -halfAmp else halfAmp, (y + ny) * 0.5f)
        lineTo(bandMid, ny)
        up = !up
        y = ny
      }
      // Right band vine
      val rightMid = w - bandMid
      y = innerInset
      up = false
      moveTo(rightMid, y)
      while (y < h - innerInset) {
        val ny = (y + step).coerceAtMost(h - innerInset)
        lineTo(rightMid + if (up) -halfAmp else halfAmp, (y + ny) * 0.5f)
        lineTo(rightMid, ny)
        up = !up
        y = ny
      }
    }

    val corners = listOf(
      Offset(bandMid, bandMid),
      Offset(w - bandMid, bandMid),
      Offset(bandMid, h - bandMid),
      Offset(w - bandMid, h - bandMid),
    )

    onDrawBehind {
      // 1. Solid emerald green decorative band (4 edges)
      drawRect(
        color = colors.borderBandGreen,
        topLeft = Offset(outerInset, outerInset),
        size = Size((w - outerInset * 2f).coerceAtLeast(0f), (h - outerInset * 2f).coerceAtLeast(0f)),
      )
      // Carve clean paper interior inside the green band
      drawRect(
        color = colors.paperBg,
        topLeft = Offset(innerInset, innerInset),
        size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
      )

      // 2. Interlocking emerald arabesque diamond vine inside the green band
      drawPath(
        path = vinePath,
        color = colors.borderVineAccent.copy(alpha = 0.65f),
        style = vineStroke,
      )

      // 3. Repeating pink floral medallions along top, bottom, left, right bands
      for (rx in topBottomXs) {
        drawFloralRosette(Offset(rx, bandMid), petalRadius, colors.floralPetalColor, colors.floralCenterColor, colors.borderOuterGreen)
        drawFloralRosette(Offset(rx, h - bandMid), petalRadius, colors.floralPetalColor, colors.floralCenterColor, colors.borderOuterGreen)
      }
      for (ry in leftRightYs) {
        drawFloralRosette(Offset(bandMid, ry), petalRadius, colors.floralPetalColor, colors.floralCenterColor, colors.borderOuterGreen)
        drawFloralRosette(Offset(w - bandMid, ry), petalRadius, colors.floralPetalColor, colors.floralCenterColor, colors.borderOuterGreen)
      }

      // 4. Ornate corner rose medallions
      for (c in corners) {
        drawFloralRosette(c, cornerPetalRadius, colors.floralPetalColor, colors.floralCenterColor, colors.borderOuterGreen)
      }

      // 5. Crisp outer and double-inner green hairlines
      drawRect(
        color = colors.borderOuterGreen,
        topLeft = Offset(outerInset, outerInset),
        size = Size((w - outerInset * 2f).coerceAtLeast(0f), (h - outerInset * 2f).coerceAtLeast(0f)),
        style = outerStroke,
      )
      drawRect(
        color = colors.borderOuterGreen,
        topLeft = Offset(innerInset, innerInset),
        size = Size((w - innerInset * 2f).coerceAtLeast(0f), (h - innerInset * 2f).coerceAtLeast(0f)),
        style = outerStroke,
      )
      drawRect(
        color = colors.borderOuterGreen.copy(alpha = 0.65f),
        topLeft = Offset(innerHairlineInset, innerHairlineInset),
        size = Size((w - innerHairlineInset * 2f).coerceAtLeast(0f), (h - innerHairlineInset * 2f).coerceAtLeast(0f)),
        style = thinStroke,
      )
    }
  }

private fun DrawScope.drawFloralRosette(
  center: Offset,
  petalRadius: Float,
  petalColor: Color,
  centerColor: Color,
  outlineColor: Color,
) {
  val orbit = petalRadius * 0.95f
  // Subtle dark green halo behind blossom for crisp contrast against the band
  drawCircle(color = outlineColor.copy(alpha = 0.55f), radius = petalRadius * 2.05f, center = center)
  // 5-petal rose blossom
  for (i in 0 until 5) {
    val angle = (i * 72.0 - 90.0) * PI / 180.0
    val px = center.x + (cos(angle) * orbit).toFloat()
    val py = center.y + (sin(angle) * orbit).toFloat()
    drawCircle(color = petalColor, radius = petalRadius, center = Offset(px, py))
  }
  drawCircle(color = centerColor, radius = petalRadius * 0.72f, center = center)
}

/**
 * Legacy-compatible helper retained for tests/callers expecting a theme-matched [ColorFilter].
 */
internal fun madinaColorFilterFor(theme: MushafReadingTheme): ColorFilter {
  val matrix = when (theme) {
    MushafReadingTheme.DARK_NIGHT -> floatArrayOf(
      -0.91f, 0f, 0f, 0f, 245f,
      0f, -0.89f, 0f, 0f, 239f,
      0f, 0f, -0.85f, 0f, 230f,
      0f, 0f, 0f, 1f, 0f,
    )

    MushafReadingTheme.WARM_SEPIA -> floatArrayOf(
      0.80f, 0f, 0f, 0f, 36f,
      0f, 0.80f, 0f, 0f, 23f,
      0f, 0f, 0.75f, 0f, 11f,
      0f, 0f, 0f, 1f, 0f,
    )

    MushafReadingTheme.CLASSIC_CREAM -> floatArrayOf(
      0.89f, 0f, 0f, 0f, 23f,
      0f, 0.86f, 0f, 0f, 25f,
      0f, 0f, 0.82f, 0f, 21f,
      0f, 0f, 0f, 1f, 0f,
    )
  }
  return ColorFilter.colorMatrix(ColorMatrix(matrix))
}
