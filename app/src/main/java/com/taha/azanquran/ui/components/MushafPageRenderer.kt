package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.audio.QuranPlaybackState
import com.taha.azanquran.domain.model.MushafPageData
import com.taha.azanquran.domain.model.MushafReadingTheme
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.quran.BundledQuranStore
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranSpecialData
import com.taha.azanquran.domain.quran.TajweedHighlighter
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.localization.QuranPlusStrings
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily

internal data class MushafPalette(
  val paperBg: Color,
  val innerTint: Color,
  val inkColor: Color,
  val goldAccent: Color,
  val emeraldAccent: Color,
  val highlightBg: Color,
  val barSurface: Color,
  val swatchColor: Color,
)

internal fun paletteFor(theme: MushafReadingTheme): MushafPalette = when (theme) {
  MushafReadingTheme.CLASSIC_CREAM -> MushafPalette(
    paperBg = Color(0xFFFDFCF9),
    innerTint = Color(0xFFF6F9F6),
    inkColor = Color(0xFF141210),
    goldAccent = Color(0xFF237A42),
    emeraldAccent = Color(0xFF1B5E32),
    highlightBg = Color(0x3B237A42),
    barSurface = Color(0xF7FDFCF9),
    swatchColor = Color(0xFFFDFCF9),
  )
  MushafReadingTheme.WARM_SEPIA -> MushafPalette(
    paperBg = Color(0xFFF3E7D3),
    innerTint = Color(0xFFEAD9BE),
    inkColor = Color(0xFF1C1917),
    goldAccent = Color(0xFFB45309),
    emeraldAccent = Color(0xFF92400E),
    highlightBg = Color(0x3BD97706),
    barSurface = Color(0xF5EFE1CA),
    swatchColor = Color(0xFFF3E7D3),
  )
  MushafReadingTheme.DARK_NIGHT -> MushafPalette(
    paperBg = Color(0xFF0D0D0D),
    innerTint = Color(0xFF141414),
    inkColor = Color(0xFFF5EFE6),
    goldAccent = Color(0xFFF59E0B),
    emeraldAccent = Color(0xFFFCD34D),
    highlightBg = Color(0x3DF59E0B),
    barSurface = Color(0xF5141414),
    swatchColor = Color(0xFF0D0D0D),
  )
}

@Composable
internal fun AuthenticMushafPageSurface(
  pageData: MushafPageData,
  arabicFontSizeSp: Float,
  paperBg: Color,
  innerTint: Color,
  inkColor: Color,
  goldAccent: Color,
  emeraldAccent: Color,
  highlightBg: Color,
  playbackState: QuranPlaybackState,
  highlightedSearchAyah: Pair<Int, Int>?,
  plusCopy: QuranPlusStrings,
  tafsirHint: String,
  tajweedHighlightEnabled: Boolean = false,
  isDarkPaper: Boolean = false,
  hifzHideMode: Boolean = false,
  hifzMaskMode: com.taha.azanquran.data.local.HifzMaskMode = com.taha.azanquran.data.local.HifzMaskMode.FULL_AYAH,
  revealedHifzAyahKeys: Set<String> = emptySet(),
  revealedWordCountsByAyahKey: Map<String, Int> = emptyMap(),
  voiceMatchedAyahKeys: Set<String> = emptySet(),
  onToggleHifzRevealAyah: (String) -> Unit = {},
  onTapPage: () -> Unit,
  onSelectAyah: (QuranSurahMeta, QuranAyah) -> Unit,
  onOpenDuaaKhatm: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val scrollState = rememberScrollState()
  val hizbNum = ((pageData.hizbQuarter - 1) / 4) + 1
  val hizbQuarterMod = (pageData.hizbQuarter - 1) % 4
  val hizbPrefix = when (hizbQuarterMod) {
    1 -> "¼ "
    2 -> "½ "
    3 -> "¾ "
    else -> ""
  }

  val hasSurahNasEnd = remember(pageData) {
    pageData.sections.any { section ->
      section.meta.number == 114 && section.ayahs.any { it.numberInSurah == 6 }
    }
  }

  LaunchedEffect(highlightedSearchAyah, pageData.pageNumber) {
    val target = highlightedSearchAyah ?: return@LaunchedEffect
    val idx = pageData.sections.indexOfFirst { sec ->
      sec.meta.number == target.first && sec.ayahs.any { it.numberInSurah == target.second }
    }
    if (idx > 0 && scrollState.maxValue > 0) {
      val frac = idx.toFloat() / pageData.sections.size.coerceAtLeast(1)
      scrollState.animateScrollTo((scrollState.maxValue * frac).toInt())
    }
  }

  LaunchedEffect(
    playbackState.surahNumber,
    playbackState.currentAyahNumber,
    playbackState.isPlaying,
    pageData.pageNumber,
  ) {
    val playingSurah = playbackState.surahNumber ?: return@LaunchedEffect
    if (!playbackState.isPlaying || scrollState.maxValue <= 0) return@LaunchedEffect
    val totalAyahsOnPage = pageData.sections.sumOf { it.ayahs.size }.coerceAtLeast(1)
    var runningIndex = 0
    var targetOffset = -1
    for (sec in pageData.sections) {
      if (sec.meta.number == playingSurah) {
        val localIdx = sec.ayahs.indexOfFirst { it.numberInSurah == playbackState.currentAyahNumber }
        if (localIdx >= 0) {
          targetOffset = runningIndex + localIdx
          break
        }
      }
      runningIndex += sec.ayahs.size
    }
    if (targetOffset >= 0) {
      val frac = (targetOffset.toFloat() / totalAyahsOnPage.toFloat()).coerceIn(0f, 1f)
      scrollState.animateScrollTo((scrollState.maxValue * frac).toInt())
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(paperBg)
      .padding(horizontal = 10.dp, vertical = 6.dp)
      .pointerInput(onTapPage) {
        detectTapGestures(onTap = { onTapPage() })
      }
      .semantics {
        onClick {
          onTapPage()
          true
        }
      }
      .testTag("mushaf_fs_page_${pageData.pageNumber}"),
  ) {
    // Delicate Thin Amber Geometric Mushaf Frame
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = paperBg,
      border = BorderStroke(1.dp, if (isDarkPaper) Color(0xFF2D2418) else goldAccent.copy(alpha = 0.55f)),
      shadowElevation = 2.dp,
      modifier = Modifier.fillMaxSize(),
    ) {
      val pageInnerBrush = remember(paperBg, innerTint) {
        Brush.verticalGradient(listOf(paperBg, innerTint.copy(alpha = 0.40f), paperBg))
      }
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(6.dp)
          .border(0.85.dp, goldAccent.copy(alpha = 0.48f), RoundedCornerShape(15.dp))
          .background(
            pageInnerBrush,
            RoundedCornerShape(15.dp),
          ),
      ) {
        // Subtle Islamic Corner Rosette & Diamond Medallions
        Spacer(
          modifier = Modifier
            .matchParentSize()
            .drawWithCache {
              val stroke = Stroke(width = 1.2.dp.toPx())
              val outerR = 6.5.dp.toPx()
              val innerR = 2.8.dp.toPx()
              val inset = 10.dp.toPx()
              val goldRing = goldAccent.copy(alpha = 0.52f)
              val emeraldDot = emeraldAccent.copy(alpha = 0.58f)
              val corners = listOf(
                Offset(inset, inset),
                Offset(size.width - inset, inset),
                Offset(inset, size.height - inset),
                Offset(size.width - inset, size.height - inset),
              )
              onDrawBehind {
                corners.forEach { center ->
                  drawCircle(goldRing, outerR, center, style = stroke)
                  drawCircle(emeraldDot, innerR, center)
                }
              }
            },
        )

        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
          // Running Top Header: Surah Arabic Name | Hizb | Juz
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("mushaf_fs_page_header_${pageData.pageNumber}"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = pageData.primarySurah.arabicName,
              fontFamily = AmiriFontFamily,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = goldAccent,
            )
            Text(
              text = "${hizbPrefix}${strings.hizbLabel} ${QuranCatalog.toArabicIndicDigits(hizbNum)}",
              fontFamily = AmiriFontFamily,
              fontSize = 13.sp,
              fontWeight = FontWeight.Medium,
              color = inkColor.copy(alpha = 0.72f),
            )
            Text(
              text = "${strings.mushafJuzLabel} ${QuranCatalog.toArabicIndicDigits(pageData.juzNumber)}",
              fontFamily = AmiriFontFamily,
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = emeraldAccent,
            )
          }

          Spacer(Modifier.height(6.dp))
          HorizontalDivider(color = goldAccent.copy(alpha = 0.42f), thickness = 1.dp)
          Spacer(Modifier.height(12.dp))

          // Render every Surah section appearing on this page
          pageData.sections.forEachIndexed { sectionIndex, section ->
            if (section.startsOnThisPage) {
              if (sectionIndex > 0) {
                Spacer(Modifier.height(14.dp))
              }
              val revAr = if (section.meta.revelationType.equals("Medinan", ignoreCase = true)) {
                "مَدَنِيَّة"
              } else {
                "مَكِّيَّة"
              }
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .background(
                    Brush.horizontalGradient(
                      listOf(
                        emeraldAccent.copy(alpha = 0.14f),
                        goldAccent.copy(alpha = 0.22f),
                        emeraldAccent.copy(alpha = 0.14f),
                      )
                    ),
                    RoundedCornerShape(12.dp),
                  )
                  .border(1.3.dp, goldAccent.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                  .padding(horizontal = 14.dp, vertical = 9.dp)
                  .testTag("mushaf_fs_surah_banner_${section.meta.number}"),
                contentAlignment = Alignment.Center,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = revAr,
                    fontFamily = AmiriFontFamily,
                    fontSize = 13.sp,
                    color = emeraldAccent,
                  )
                  Text(
                    text = section.meta.arabicName,
                    fontFamily = ScheherazadeNewFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkColor,
                  )
                  Text(
                    text = "${QuranCatalog.toArabicIndicDigits(section.meta.ayahCount)} آية",
                    fontFamily = AmiriFontFamily,
                    fontSize = 13.sp,
                    color = emeraldAccent,
                  )
                }
              }

              if (BundledQuranStore.shouldDisplayOpeningBasmalah(section.meta.number)) {
                Spacer(Modifier.height(10.dp))
                Text(
                  text = BundledQuranStore.CANONICAL_BASMALAH_UTHMANI,
                  fontFamily = ScheherazadeNewFontFamily,
                  fontSize = (arabicFontSizeSp * 0.92f).sp,
                  fontWeight = FontWeight.SemiBold,
                  textAlign = TextAlign.Center,
                  color = emeraldAccent,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mushaf_fs_bismillah_${section.meta.number}"),
                )
              }
              Spacer(Modifier.height(10.dp))
            }

            val isPlayingSurah = playbackState.surahNumber == section.meta.number
            // Memoize Tajweed-colored ayahs separately from rapidly changing playback, font size,
            // search highlight, and Hifz reveal states (backed by TajweedHighlighter's LruCache).
            val cachedTajweedAyahs = remember(
              section,
              inkColor,
              isDarkPaper,
              tajweedHighlightEnabled,
            ) {
              if (!tajweedHighlightEnabled) {
                emptyMap()
              } else {
                section.ayahs.associate { ayah ->
                  ayah.numberInSurah to TajweedHighlighter.formatAnnotatedAyah(
                    text = ayah.arabicText,
                    defaultColor = inkColor,
                    isDarkSurface = isDarkPaper,
                  )
                }
              }
            }
            val sectionText = remember(
              section,
              playbackState.currentAyahNumber,
              isPlayingSurah,
              highlightedSearchAyah,
              inkColor,
              goldAccent,
              arabicFontSizeSp,
              cachedTajweedAyahs,
              hifzHideMode,
              hifzMaskMode,
              revealedHifzAyahKeys,
              revealedWordCountsByAyahKey,
              voiceMatchedAyahKeys,
            ) {
              buildAnnotatedString {
                section.ayahs.forEachIndexed { idx, ayah ->
                  val isActiveAudio = isPlayingSurah && playbackState.currentAyahNumber == ayah.numberInSurah
                  val isSearchTarget = highlightedSearchAyah == (section.meta.number to ayah.numberInSurah)
                  val hasSajdah = QuranSpecialData.isSajdahAyah(section.meta.number, ayah.numberInSurah)
                  val hifzKey = "${section.meta.number}_${ayah.numberInSurah}"
                  val isVoiceMatched = hifzKey in voiceMatchedAyahKeys
                  val isMaskedForHifz = hifzHideMode &&
                    hifzMaskMode != com.taha.azanquran.data.local.HifzMaskMode.OFF &&
                    hifzKey !in revealedHifzAyahKeys &&
                    !isActiveAudio &&
                    !isVoiceMatched
                  pushStringAnnotation(tag = "AYAH", annotation = "${ayah.numberInSurah}")
                  if (isMaskedForHifz) {
                    if (hifzMaskMode == com.taha.azanquran.data.local.HifzMaskMode.PROGRESSIVE_WORDS) {
                      val extraRevealed = revealedWordCountsByAyahKey[hifzKey] ?: 0
                      val revealedSet = (0..extraRevealed).toSet()
                      val tokens = com.taha.azanquran.data.local.HifzSpacedRepetition.tokenizeForSelfTest(
                        arabicText = ayah.arabicText,
                        maskMode = hifzMaskMode,
                        revealedIndices = revealedSet,
                        isFullAyahRevealed = false,
                      )
                      tokens.forEachIndexed { wIdx, token ->
                        if (token.isRevealed) {
                          withStyle(SpanStyle(color = inkColor)) {
                            append(token.word)
                          }
                        } else {
                          withStyle(
                            SpanStyle(
                              color = Color.Transparent,
                              background = goldAccent.copy(alpha = 0.24f),
                            )
                          ) {
                            append(token.word)
                          }
                        }
                        if (wIdx < tokens.lastIndex) append(" ")
                      }
                    } else {
                      withStyle(
                        SpanStyle(
                          color = Color.Transparent,
                          background = goldAccent.copy(alpha = 0.24f),
                        )
                      ) {
                        append(ayah.arabicText)
                      }
                    }
                  } else if (isActiveAudio || isSearchTarget || isVoiceMatched) {
                    withStyle(
                      SpanStyle(
                        color = emeraldAccent,
                        background = if (isVoiceMatched && !isActiveAudio) emeraldAccent.copy(alpha = 0.18f) else highlightBg,
                        fontWeight = FontWeight.Bold,
                      )
                    ) {
                      append(ayah.arabicText)
                    }
                  } else if (cachedTajweedAyahs.isNotEmpty()) {
                    append(
                      cachedTajweedAyahs[ayah.numberInSurah]
                        ?: TajweedHighlighter.formatAnnotatedAyah(
                          text = ayah.arabicText,
                          defaultColor = inkColor,
                          isDarkSurface = isDarkPaper,
                        )
                    )
                  } else {
                    withStyle(SpanStyle(color = inkColor)) {
                      append(ayah.arabicText)
                    }
                  }
                  if (hasSajdah) {
                    withStyle(
                      SpanStyle(
                        color = goldAccent,
                        fontWeight = FontWeight.Bold,
                      )
                    ) {
                      append(" [${plusCopy.sajdahBadgeLabel}]")
                    }
                  }
                  append(" ")
                  withStyle(
                    SpanStyle(
                      color = goldAccent,
                      fontFamily = AmiriFontFamily,
                      fontSize = (arabicFontSizeSp * 0.85f).sp,
                      fontWeight = FontWeight.Bold,
                    )
                  ) {
                    append("﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾")
                  }
                  pop()
                  if (idx < section.ayahs.lastIndex) {
                    append(" ")
                  }
                }
              }
            }

            var textLayoutResult by remember(section) { mutableStateOf<TextLayoutResult?>(null) }

            Text(
              text = sectionText,
              fontFamily = ScheherazadeNewFontFamily,
              fontSize = arabicFontSizeSp.sp,
              lineHeight = (arabicFontSizeSp * 1.9f).sp,
              textAlign = TextAlign.Justify,
              onTextLayout = { textLayoutResult = it },
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp)
                .pointerInput(section, sectionText, hifzHideMode, onTapPage, onSelectAyah, onToggleHifzRevealAyah) {
                  detectTapGestures(
                    onTap = { pos ->
                      if (hifzHideMode) {
                        val charIdx = textLayoutResult?.getOffsetForPosition(pos)
                        val ayahNum = if (charIdx != null) {
                          sectionText.getStringAnnotations("AYAH", charIdx, charIdx)
                            .firstOrNull()
                            ?.item
                            ?.toIntOrNull()
                        } else null
                        if (ayahNum != null) {
                          onToggleHifzRevealAyah("${section.meta.number}_$ayahNum")
                        } else {
                          onTapPage()
                        }
                      } else {
                        onTapPage()
                      }
                    },
                    onLongPress = { pos ->
                      val charIdx = textLayoutResult?.getOffsetForPosition(pos)
                      val ayahNum = if (charIdx != null) {
                        sectionText.getStringAnnotations("AYAH", charIdx, charIdx)
                          .firstOrNull()
                          ?.item
                          ?.toIntOrNull()
                      } else null
                      val targetAyah = section.ayahs.firstOrNull { it.numberInSurah == ayahNum }
                        ?: section.ayahs.firstOrNull()
                      if (targetAyah != null) {
                        onSelectAyah(section.meta, targetAyah)
                      }
                    },
                  )
                }
                .testTag("mushaf_fs_section_text_${section.meta.number}"),
            )
          }

          if (hasSurahNasEnd) {
            Spacer(Modifier.height(14.dp))
            FilledTonalButton(
              onClick = onOpenDuaaKhatm,
              modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("mushaf_end_khatm_duaa_button"),
            ) {
              Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text(plusCopy.openDuaaKhatmLabel, fontWeight = FontWeight.Bold)
            }
          }

          Spacer(Modifier.height(10.dp))
          Text(
            text = tafsirHint,
            style = MaterialTheme.typography.labelSmall,
            color = inkColor.copy(alpha = 0.58f),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(Modifier.height(10.dp))
          HorizontalDivider(color = goldAccent.copy(alpha = 0.35f), thickness = 1.dp)
          Spacer(Modifier.height(8.dp))

          // Bottom Ornamental Page Number Medallion
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = goldAccent.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.65f)),
            ) {
              Text(
                text = "۞ ${QuranCatalog.toArabicIndicDigits(pageData.pageNumber)} ۞",
                fontFamily = AmiriFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = goldAccent,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
              )
            }
          }
          Spacer(Modifier.height(4.dp))
        }
      }
    }
  }
}
