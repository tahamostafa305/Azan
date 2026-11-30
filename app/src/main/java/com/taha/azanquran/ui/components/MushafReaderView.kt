package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranSurahContent
import com.taha.azanquran.domain.quran.MadinaAyahBoundsRepository
import com.taha.azanquran.domain.quran.MadinaAyahLineRect
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.ui.theme.LocalTahaPaletteColors

data class MushafPageSlice(
  val pageNumber: Int,
  val juzNumber: Int,
  val ayahs: List<QuranAyah>,
)

/**
 * Renders an authentic 100% offline 15-line King Fahd Complex Madina Mushaf page card
 * (with ornate green & rose floral border, Juz/Surah calligraphic header, Arabic-Indic page footer,
 * real-time synchronized recitation Ayah highlighting, and tap-on-Ayah playback).
 */
@Composable
fun MushafPageCard(
  surah: QuranSurahContent,
  pageSlice: MushafPageSlice,
  showSurahBanner: Boolean,
  arabicFontSizeSp: Float,
  isParchmentPaper: Boolean,
  playbackState: QuranPlaybackState,
  bookmarkedAyahs: Set<Int>,
  onPlayPageFirstAyah: (Int) -> Unit,
  onBookmarkPageFirstAyah: (QuranAyah) -> Unit,
  tajweedHighlightEnabled: Boolean = false,
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val readingTheme = if (isParchmentPaper) MushafReadingTheme.CLASSIC_CREAM else MushafReadingTheme.DARK_NIGHT
  val frameColors = remember(readingTheme) { madinaFrameColorsFor(readingTheme) }
  val emeraldAccent = if (isParchmentPaper) Color(0xFF1B6B3A) else Color(0xFFFCD34D)
  val goldAccent = if (isParchmentPaper) Color(0xFF237A42) else Color(0xFFF59E0B)

  val pageBounds by produceState<List<MadinaAyahLineRect>>(
    initialValue = MadinaAyahBoundsRepository.getCachedPageBounds(pageSlice.pageNumber).orEmpty(),
    key1 = pageSlice.pageNumber,
  ) {
    if (value.isEmpty()) {
      value = MadinaAyahBoundsRepository.loadPageBounds(context.applicationContext, pageSlice.pageNumber)
    }
  }

  val firstAyah = pageSlice.ayahs.firstOrNull()
  val firstGlobalIdx = remember(surah.ayahs, firstAyah?.numberInSurah) {
    if (firstAyah != null) {
      surah.ayahs.indexOfFirst { it.numberInSurah == firstAyah.numberInSurah }.coerceAtLeast(0)
    } else {
      0
    }
  }
  val isPageBookmarked = firstAyah != null && firstAyah.numberInSurah in bookmarkedAyahs
  var pageAreaSize by remember(pageSlice.pageNumber) { mutableStateOf(IntSize.Zero) }

  Surface(
    shape = RoundedCornerShape(18.dp),
    color = frameColors.paperBg,
    shadowElevation = 2.dp,
    border = BorderStroke(
      width = 1.dp,
      color = if (isParchmentPaper) frameColors.borderOuterGreen.copy(alpha = 0.35f) else Color(0xFF264532),
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("mushaf_page_${pageSlice.pageNumber}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      // Authentic 100% offline Madina Mushaf Page with ornate green floral border & live recitation highlight
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .onSizeChanged { pageAreaSize = it }
          .pointerInput(pageSlice.pageNumber, pageBounds, surah.ayahs) {
            detectTapGestures { pos ->
              if (pageBounds.isNotEmpty() && pageAreaSize.width > 0 && pageAreaSize.height > 0) {
                val insetPx = 22.dp.toPx()
                val headerPx = 30.dp.toPx()
                val footerPx = 28.dp.toPx()
                val innerW = (pageAreaSize.width - insetPx * 2f).coerceAtLeast(1f)
                val innerH = (pageAreaSize.height - headerPx - footerPx).coerceAtLeast(1f)
                val norm = mapTouchToNormalizedBitmapPoint(
                  touchOffset = Offset(pos.x - insetPx, pos.y - headerPx),
                  viewportWidth = innerW,
                  viewportHeight = innerH,
                  bitmapWidth = MadinaAyahBoundsRepository.referenceWidth(),
                  bitmapHeight = MadinaAyahBoundsRepository.referenceHeight(),
                  scale = 1f,
                  panOffset = Offset.Zero,
                )
                if (norm != null) {
                  val hit = MadinaAyahBoundsRepository.findAyahAtNormalizedPoint(
                    pageRects = pageBounds,
                    normX = norm.x,
                    normY = norm.y,
                  )
                  if (hit != null && hit.first == surah.meta.number) {
                    val idx = surah.ayahs.indexOfFirst { it.numberInSurah == hit.second }
                    if (idx >= 0) {
                      onPlayPageFirstAyah(idx)
                      return@detectTapGestures
                    }
                  }
                }
              }
            }
          },
      ) {
        MadinaMushafInlinePage(
          pageNumber = pageSlice.pageNumber,
          juzNumber = pageSlice.juzNumber,
          surahArabicName = surah.meta.arabicName,
          readingTheme = readingTheme,
          playbackState = playbackState,
        )
      }

      HorizontalDivider(
        color = frameColors.borderOuterGreen.copy(alpha = 0.22f),
        thickness = 0.8.dp,
        modifier = Modifier.padding(horizontal = 12.dp),
      )

      // Compact Page Quick Actions (Play Page + Bookmark)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = { onPlayPageFirstAyah(firstGlobalIdx) },
          border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.55f)),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = emeraldAccent),
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(strings.playSurah, style = MaterialTheme.typography.labelMedium)
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = emeraldAccent.copy(alpha = 0.12f),
          border = BorderStroke(1.dp, emeraldAccent.copy(alpha = 0.4f)),
        ) {
          Text(
            text = "${strings.mushafPageLabel} ${QuranCatalog.toArabicIndicDigits(pageSlice.pageNumber)}",
            fontFamily = AmiriFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = emeraldAccent,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }

        if (firstAyah != null) {
          OutlinedButton(
            onClick = { onBookmarkPageFirstAyah(firstAyah) },
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f)),
            colors = ButtonDefaults.outlinedButtonColors(
              contentColor = if (isPageBookmarked) goldAccent else frameColors.inkColor.copy(alpha = 0.78f),
            ),
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(Icons.Default.Bookmark, contentDescription = strings.bookmarksLabel, modifier = Modifier.size(16.dp))
          }
        }
      }
    }
  }
}

@Composable
fun MushafSurahFooterNav(
  surahNumber: Int,
  onPreviousSurah: () -> Unit,
  onNextSurah: () -> Unit,
  onSaveBookmark: (() -> Unit)? = null,
  isSaved: Boolean = false,
  isArabic: Boolean = false,
) {
  val strings = LocalAppStrings.current
  val palette = LocalTahaPaletteColors.current

  Surface(
    shape = RoundedCornerShape(22.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
    border = BorderStroke(1.dp, palette.goldAccent.copy(alpha = 0.35f)),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 6.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextButton(
        onClick = onPreviousSurah,
        enabled = surahNumber > 1,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("mushaf_prev_surah_button"),
      ) {
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null)
        Spacer(Modifier.width(2.dp))
        Text(strings.prevSurahLabel, maxLines = 1)
      }

      if (onSaveBookmark != null) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
              Brush.horizontalGradient(
                colors = listOf(
                  Color(0xFFD97706),
                  palette.goldAccent,
                  Color(0xFFFCD34D),
                )
              )
            )
            .clickable(onClick = onSaveBookmark)
            .minimumInteractiveComponentSize()
            .padding(horizontal = 24.dp, vertical = 10.dp)
            .testTag("mushaf_footer_save_button"),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = when {
              isArabic && isSaved -> "تم الحفظ ✓"
              isArabic -> "حفظ"
              isSaved -> "Saved ✓"
              else -> "Save"
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = Color(0xFF1A0F00),
            maxLines = 1,
          )
        }
      }

      TextButton(
        onClick = onNextSurah,
        enabled = surahNumber < 114,
        modifier = Modifier
          .minimumInteractiveComponentSize()
          .testTag("mushaf_next_surah_button"),
      ) {
        Text(strings.nextSurahLabel, maxLines = 1)
        Spacer(Modifier.width(2.dp))
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
      }
    }
  }
}
