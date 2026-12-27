package com.taha.azanquran.ui.screens.redesign

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.ui.components.RedesignBottomBar
import com.taha.azanquran.ui.components.RedesignCircleBackButton
import com.taha.azanquran.ui.components.RedesignDockTab
import com.taha.azanquran.ui.theme.RedesignColors
import com.taha.azanquran.ui.theme.RedesignDimens
import com.taha.azanquran.ui.theme.RedesignShapes
import com.taha.azanquran.ui.theme.RedesignType
import com.taha.azanquran.ui.theme.ensureSingleSurahPrefix
import com.taha.azanquran.ui.theme.formatArabicAyahCount

@Immutable
data class RedesignAyahDisplay(
  val number: Int,
  val text: String,
)

@Immutable
data class RedesignMushafReaderUiState(
  val surahNameAr: String,
  val surahNumber: Int,
  val isMakki: Boolean,
  val ayahCount: Int,
  val juz: Int,
  val pageNumber: Int,
  val ayahs: List<RedesignAyahDisplay>,
)

@Composable
fun RedesignMushafReaderScreen(
  state: RedesignMushafReaderUiState,
  onBack: () -> Unit,
  onSelectDockTab: (RedesignDockTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    Column(
      modifier = modifier
        .fillMaxSize()
        .background(RedesignColors.backgroundBrush),
    ) {
      Column(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .statusBarsPadding()
          .padding(
            horizontal = RedesignDimens.screenPadHorizontal,
            vertical = RedesignDimens.screenPadTop,
          ),
      ) {
        ReaderTopRow(
          surahNameAr = state.surahNameAr,
          juz = state.juz,
          onBack = onBack,
        )
        Spacer(Modifier.height(12.dp))
        MushafDoubleFrame(
          state = state,
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth(),
        )
        ReaderPageFooter(
          ayahs = state.ayahs,
          pageNumber = state.pageNumber,
        )
      }
      RedesignBottomBar(
        activeTab = RedesignDockTab.QURAN,
        onSelectTab = onSelectDockTab,
      )
    }
  }
}

@Composable
private fun ReaderTopRow(
  surahNameAr: String,
  juz: Int,
  onBack: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(RedesignDimens.sp28),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    RedesignCircleBackButton(onClick = onBack)
    Spacer(Modifier.width(RedesignDimens.sp9))
    Text(
      text = ensureSingleSurahPrefix(surahNameAr),
      style = RedesignType.readerTitle,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    Spacer(Modifier.weight(1f))
    Text(
      text = "الجزء $juz",
      style = RedesignType.rowTrailing,
      maxLines = 1,
    )
  }
}

@Composable
private fun MushafDoubleFrame(
  state: RedesignMushafReaderUiState,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RedesignShapes.readerOuter)
      .background(
        Brush.verticalGradient(
          0f to RedesignColors.readerFillTop,
          1f to RedesignColors.readerFillBottom,
        ),
      )
      .border(
        width = RedesignDimens.hairline,
        color = RedesignColors.readerOuterBorder,
        shape = RedesignShapes.readerOuter,
      )
      .padding(RedesignDimens.sp3),
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(RedesignShapes.readerInner)
        .border(
          width = RedesignDimens.hairline,
          color = RedesignColors.readerInnerBorder,
          shape = RedesignShapes.readerInner,
        )
        .padding(
          horizontal = RedesignDimens.sp13,
          vertical = RedesignDimens.sp15,
        ),
    ) {
      MushafScrollableBody(state = state)
    }
  }
}

private const val MUSHAF_BLOCK_SIZE = 6

@Composable
private fun MushafScrollableBody(
  state: RedesignMushafReaderUiState,
) {
  val ayahBlocks = remember(state.surahNumber, state.ayahs) {
    state.ayahs.chunked(MUSHAF_BLOCK_SIZE)
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item(key = "surah_header_${state.surahNumber}") {
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        SurahBanner(
          surahNameAr = state.surahNameAr,
          isMakki = state.isMakki,
          ayahCount = state.ayahCount,
        )
        if (state.surahNumber != 9) {
          Spacer(Modifier.height(RedesignDimens.sp11))
          Text(
            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            style = RedesignType.basmala,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Spacer(Modifier.height(RedesignDimens.sp11))
      }
    }

    itemsIndexed(
      items = ayahBlocks,
      key = { index, block ->
        val first = block.firstOrNull()?.number ?: index
        val last = block.lastOrNull()?.number ?: index
        "ayah_block_${state.surahNumber}_${index}_${first}_$last"
      },
    ) { _, block ->
      MushafAyahBlock(block = block)
    }
  }
}

@Composable
private fun MushafAyahBlock(block: List<RedesignAyahDisplay>) {
  val annotatedBlock = remember(block) {
    buildAnnotatedString {
      block.forEachIndexed { index, ayah ->
        append(ayah.text)
        append("\u00A0")
        appendInlineContent(
          id = ayahInlineId(ayah.number),
          alternateText = "(${ayah.number})",
        )
        if (index < block.lastIndex) {
          append(" ")
        }
      }
    }
  }

  val inlineContent = remember(block) {
    block.associate { ayah ->
      ayahInlineId(ayah.number) to InlineTextContent(
        placeholder = Placeholder(
          width = 19.sp,
          height = 17.sp,
          placeholderVerticalAlign = PlaceholderVerticalAlign.TextCenter,
        ),
      ) {
        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.Center,
        ) {
          AyahNumberMedallion(number = ayah.number)
        }
      }
    }
  }

  Text(
    text = annotatedBlock,
    inlineContent = inlineContent,
    style = RedesignType.mushafBody.copy(textAlign = TextAlign.Justify),
    modifier = Modifier
      .fillMaxWidth()
      .padding(bottom = RedesignDimens.sp4),
  )
}

@Composable
private fun SurahBanner(
  surahNameAr: String,
  isMakki: Boolean,
  ayahCount: Int,
) {
  val revelationLabel = if (isMakki) "مكية" else "مدنية"
  val metaText = "$revelationLabel • ${formatArabicAyahCount(ayahCount)}"
  val lineGold = RedesignColors.goldBase.copy(alpha = 0.50f)

  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .weight(1f)
        .height(RedesignDimens.hairline)
        .background(
          Brush.horizontalGradient(
            0f to lineGold,
            1f to Color.Transparent,
          ),
        ),
    )
    Spacer(Modifier.width(RedesignDimens.sp10))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = ensureSingleSurahPrefix(surahNameAr),
        style = RedesignType.readerSurahBanner,
        maxLines = 1,
      )
      Spacer(Modifier.height(RedesignDimens.sp2))
      Text(
        text = metaText,
        style = RedesignType.ayahBadgeNumber.copy(
          fontSize = 8.sp,
          color = RedesignColors.textMuted,
        ),
        maxLines = 1,
      )
    }
    Spacer(Modifier.width(RedesignDimens.sp10))
    Box(
      modifier = Modifier
        .weight(1f)
        .height(RedesignDimens.hairline)
        .background(
          Brush.horizontalGradient(
            0f to Color.Transparent,
            1f to lineGold,
          ),
        ),
    )
  }
}

@Composable
private fun AyahNumberMedallion(number: Int) {
  Box(
    modifier = Modifier
      .size(17.dp)
      .clip(CircleShape)
      .border(
        width = RedesignDimens.hairline,
        color = RedesignColors.ayahBadgeBorder,
        shape = CircleShape,
      ),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = number.toString(),
      style = RedesignType.ayahBadgeNumber,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Composable
private fun ReaderPageFooter(
  ayahs: List<RedesignAyahDisplay>,
  pageNumber: Int,
) {
  val firstAyah = ayahs.firstOrNull()?.number ?: 0
  val lastAyah = ayahs.lastOrNull()?.number ?: 0
  val rangeText = if (ayahs.isNotEmpty()) {
    "الآيات $firstAyah إلى $lastAyah"
  } else {
    ""
  }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(top = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = rangeText,
      style = RedesignType.rowTrailing.copy(color = RedesignColors.textFaint),
      maxLines = 1,
    )
    Text(
      text = "صفحة $pageNumber",
      style = RedesignType.rowTrailing.copy(color = RedesignColors.textFaint),
      maxLines = 1,
    )
  }
}

private fun ayahInlineId(number: Int): String = "ayah_$number"
