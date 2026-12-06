package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.data.local.AyahNotesStore
import kotlinx.coroutines.launch
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranAyah
import com.taha.azanquran.domain.model.QuranSurahMeta
import com.taha.azanquran.domain.quran.OnlineTafsirRepository
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.domain.quran.QuranWordEntry
import com.taha.azanquran.domain.quran.QuranWordLexicon
import com.taha.azanquran.domain.quran.TafsirBook
import com.taha.azanquran.domain.quran.TafsirErrorReason
import com.taha.azanquran.domain.quran.TafsirLanguage
import com.taha.azanquran.domain.quran.TafsirLoadResult
import com.taha.azanquran.domain.quran.TafsirOrigin
import com.taha.azanquran.domain.quran.VerifiedTafsirEntry
import com.taha.azanquran.localization.EnhancementScreenCopy
import com.taha.azanquran.ui.theme.AmiriFontFamily
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily

internal sealed class TafsirSheetUiState {
  data object Loading : TafsirSheetUiState()
  data class Available(val entry: VerifiedTafsirEntry) : TafsirSheetUiState()
  data class OfflineUnavailable(val book: TafsirBook) : TafsirSheetUiState()
  data class LoadError(val book: TafsirBook, val reason: TafsirErrorReason) : TafsirSheetUiState()
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun AyahTafsirBottomSheet(
  surahMeta: QuranSurahMeta,
  ayah: QuranAyah,
  isBookmarked: Boolean,
  copy: EnhancementScreenCopy,
  language: AppLanguage,
  onCopyAyah: () -> Unit,
  onShareAyah: (tafsirTitle: String?, tafsirText: String?) -> Unit,
  onShareAyahImage: () -> Unit,
  onToggleBookmark: () -> Unit,
  onNoteSaved: (String) -> Unit,
  onDismiss: () -> Unit,
  onPlayFromAyah: (() -> Unit)? = null,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val availableTafsirLanguages = remember { OnlineTafsirRepository.availableLanguages() }
  var selectedTafsirLanguage by remember(surahMeta.number, ayah.numberInSurah) {
    mutableStateOf(TafsirLanguage.AR)
  }
  var selectedBook by remember(surahMeta.number, ayah.numberInSurah) {
    mutableStateOf(TafsirBook.MUYASSAR)
  }
  val booksForSelectedLanguage = remember(selectedTafsirLanguage) {
    OnlineTafsirRepository.booksForLanguage(selectedTafsirLanguage)
  }
  var retryTrigger by remember(surahMeta.number, ayah.numberInSurah) {
    mutableIntStateOf(0)
  }
  var uiState by remember(surahMeta.number, ayah.numberInSurah) {
    mutableStateOf<TafsirSheetUiState>(TafsirSheetUiState.Loading)
  }

  LaunchedEffect(surahMeta.number, ayah.numberInSurah, selectedBook, retryTrigger) {
    uiState = TafsirSheetUiState.Loading
    val result = OnlineTafsirRepository.fetchTafsir(
      context = context,
      surahNumber = surahMeta.number,
      ayahNumber = ayah.numberInSurah,
      book = selectedBook,
    )
    uiState = when (result) {
      is TafsirLoadResult.Success -> TafsirSheetUiState.Available(result.entry)
      is TafsirLoadResult.OfflineUnavailable -> TafsirSheetUiState.OfflineUnavailable(result.book)
      is TafsirLoadResult.NetworkError -> TafsirSheetUiState.LoadError(result.book, result.reason)
    }
  }

  var noteDraft by remember(surahMeta.number, ayah.numberInSurah) {
    mutableStateOf(AyahNotesStore.getNote(context, surahMeta.number, ayah.numberInSurah))
  }

  var showCardDesigner by remember(surahMeta.number, ayah.numberInSurah) { mutableStateOf(false) }
  val knownWords = remember(ayah.arabicText, surahMeta.number, ayah.numberInSurah) {
    QuranWordLexicon.extractKnownWords(ayah.arabicText, surahMeta.number, ayah.numberInSurah)
  }
  var selectedWordEntry by remember(surahMeta.number, ayah.numberInSurah) {
    mutableStateOf<QuranWordEntry?>(null)
  }
  val asbabEntry = remember(surahMeta.number, ayah.numberInSurah) {
    QuranWordLexicon.asbabAlNuzulFor(surahMeta.number, ayah.numberInSurah)
  }
  var asbabExpanded by remember(surahMeta.number, ayah.numberInSurah) { mutableStateOf(false) }

  val availableEntry = (uiState as? TafsirSheetUiState.Available)?.entry
  val headerSubtitle = if (availableEntry != null) {
    val verifiedTitle = if (isAr) availableEntry.book.titleAr else availableEntry.book.titleEn
    "$verifiedTitle • ${availableEntry.surahNumber}:${availableEntry.ayahNumber}"
  } else {
    "${if (isAr) "التفسير" else "Tafsir"} • ${surahMeta.number}:${ayah.numberInSurah}"
  }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("mushaf_tafsir_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = if (isAr) "التفسير" else "Tafsir",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
          )
          Column {
            Text(
              text = "${surahMeta.arabicName} • ${surahMeta.englishName}",
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = headerSubtitle,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("tafsir_sheet_header_source"),
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer,
        ) {
          Text(
            text = "﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾",
            fontFamily = AmiriFontFamily,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
          )
        }
      }

      // Ayah Arabic Uthmani Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Text(
            text = "${ayah.arabicText} ﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾",
            fontFamily = ScheherazadeNewFontFamily,
            fontSize = 24.sp,
            lineHeight = 42.sp,
            textAlign = TextAlign.Right,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp)
              .testTag("tafsir_sheet_ayah_text"),
          )
        }
      }

      if (onPlayFromAyah != null) {
        Button(
          onClick = {
            onPlayFromAyah()
            onDismiss()
          },
          modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("tafsir_sheet_play_ayah_button"),
        ) {
          Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(
            text = if (isAr) "تشغيل التلاوة من هذه الآية مع التحديد" else "Play Recitation from This Ayah",
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      // Compact Tafsir Language Picker (verified languages only)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        availableTafsirLanguages.forEach { lang ->
          FilterChip(
            selected = selectedTafsirLanguage == lang,
            onClick = {
              if (selectedTafsirLanguage != lang) {
                selectedTafsirLanguage = lang
                OnlineTafsirRepository.booksForLanguage(lang).firstOrNull()?.let { firstBook ->
                  selectedBook = firstBook
                }
              }
            },
            label = { Text(lang.labelNative) },
            modifier = Modifier.testTag("tafsir_lang_chip_${lang.code}"),
          )
        }
      }

      // Tafsir Book Switcher for selected language
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        booksForSelectedLanguage.forEach { book ->
          FilterChip(
            selected = selectedBook == book,
            onClick = { selectedBook = book },
            label = { Text(if (isAr) book.titleAr else book.titleEn) },
            modifier = Modifier.testTag("tafsir_book_chip_${book.editionId}"),
          )
        }
      }

      // Verified Tafsir Card (Strict provenance — never displays generated or misattributed text)
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          when (val state = uiState) {
            is TafsirSheetUiState.Loading -> {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("tafsir_sheet_loading"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(
                  text = if (isAr) {
                    "جارٍ تحميل التفسير من المصدر المعتمد..."
                  } else {
                    "Loading Tafsir from verified source..."
                  },
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            is TafsirSheetUiState.Available -> {
              val entry = state.entry
              val verifiedBookTitle = if (isAr) entry.book.titleAr else entry.book.titleEn
              val originLabel = when (entry.origin) {
                TafsirOrigin.VERIFIED_LOCAL_BUNDLE,
                TafsirOrigin.VERIFIED_DISK_CACHE -> if (isAr) "محفوظ محليًا" else "Saved offline"
                TafsirOrigin.VERIFIED_ONLINE_API -> if (isAr) "مصدر معتمد" else "Verified source"
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "$verifiedBookTitle (${entry.surahNumber}:${entry.ayahNumber})",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("tafsir_sheet_verified_title"),
                )
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                ) {
                  Text(
                    text = originLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }

              val textDirection = if (entry.book.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
              CompositionLocalProvider(LocalLayoutDirection provides textDirection) {
                Text(
                  text = entry.text,
                  fontFamily = if (entry.book.isRtl) AmiriFontFamily else null,
                  fontSize = if (entry.book.isRtl) 17.sp else 15.sp,
                  lineHeight = if (entry.book.isRtl) 29.sp else 23.sp,
                  textAlign = if (entry.book.isRtl) TextAlign.Right else TextAlign.Left,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tafsir_sheet_explanation"),
                )
              }

              val isCachedOffline = remember(entry.book, entry.surahNumber, entry.ayahNumber, entry.origin) {
                entry.origin == TafsirOrigin.VERIFIED_LOCAL_BUNDLE ||
                  entry.origin == TafsirOrigin.VERIFIED_DISK_CACHE ||
                  OnlineTafsirRepository.isCachedOffline(
                    context = context,
                    book = entry.book,
                    surahNumber = entry.surahNumber,
                    ayahNumber = entry.ayahNumber,
                  )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (isAr) entry.attributionAr else entry.attributionEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("tafsir_sheet_attribution"),
                )
                if (isCachedOffline) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    modifier = Modifier.testTag("tafsir_offline_badge"),
                  ) {
                    Text(
                      text = if (isAr) "متاح أوفلاين" else "Available offline",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                  }
                }
              }
            }

            is TafsirSheetUiState.OfflineUnavailable -> {
              Text(
                text = if (isAr) "التفسير" else "Tafsir",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.CloudOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = if (isAr) {
                    OnlineTafsirRepository.OFFLINE_UNAVAILABLE_MESSAGE_AR
                  } else {
                    OnlineTafsirRepository.OFFLINE_UNAVAILABLE_MESSAGE_EN
                  },
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("tafsir_sheet_offline_message"),
                )
              }
              OutlinedButton(
                onClick = { retryTrigger++ },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("tafsir_retry_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "إعادة المحاولة" else "Retry")
              }
            }

            is TafsirSheetUiState.LoadError -> {
              Text(
                text = if (isAr) "التفسير" else "Tafsir",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ErrorOutline,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(20.dp),
                )
                val message = when (state.reason) {
                  TafsirErrorReason.INVALID_OR_MISMATCHED_RESPONSE -> if (isAr) {
                    "تعذّر التحقق من مطابقة نص التفسير لهذه الآية. يرجى إعادة المحاولة."
                  } else {
                    "Could not verify that the returned Tafsir matches this Ayah. Please try again."
                  }
                  TafsirErrorReason.NETWORK_FAILURE,
                  TafsirErrorReason.HTTP_ERROR -> if (isAr) {
                    "تعذّر تحميل التفسير حاليًا. يرجى التحقق من الاتصال بالإنترنت ثم إعادة المحاولة."
                  } else {
                    "Unable to load Tafsir right now. Please check your internet connection and retry."
                  }
                }
                Text(
                  text = message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  modifier = Modifier
                    .weight(1f)
                    .testTag("tafsir_sheet_error_message"),
                )
              }
              FilledTonalButton(
                onClick = { retryTrigger++ },
                modifier = Modifier
                  .minimumInteractiveComponentSize()
                  .testTag("tafsir_retry_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isAr) "إعادة المحاولة" else "Retry")
              }
            }
          }
        }
      }

      // Offline Word-by-Word Gharib Meanings
      if (knownWords.isNotEmpty()) {
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tafsir_word_lexicon_card"),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Translate,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (isAr) "معاني الكلمات (أوفلاين)" else "Word Meanings (Offline)",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
              FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                knownWords.forEach { (displayWord, entry) ->
                  val isSelected = selectedWordEntry == entry
                  FilterChip(
                    selected = isSelected,
                    onClick = {
                      selectedWordEntry = if (isSelected) null else entry
                    },
                    label = {
                      Text(
                        text = displayWord,
                        fontFamily = AmiriFontFamily,
                        fontSize = 16.sp,
                      )
                    },
                    modifier = Modifier.testTag("tafsir_word_chip_${entry.wordAr}"),
                  )
                }
              }
            }
            selectedWordEntry?.let { entry ->
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("tafsir_word_detail_card"),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = entry.wordAr,
                      fontFamily = AmiriFontFamily,
                      fontSize = 18.sp,
                      fontWeight = FontWeight.Bold,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = if (isAr) "الجذر: ${entry.rootAr}" else "Root: ${entry.rootAr}",
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.secondary,
                    )
                  }
                  Text(
                    text = entry.meaningAr,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (!isAr) {
                    Text(
                      text = entry.meaningEn,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Offline Asbab al-Nuzul (Occasion of Revelation) Expandable Card
      if (asbabEntry != null) {
        Card(
          onClick = { asbabExpanded = !asbabExpanded },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tafsir_asbab_nuzul_card"),
          shape = RoundedCornerShape(18.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f)),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        ) {
          Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Default.HistoryEdu,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(18.dp),
                )
                Column {
                  val cardHeading = when (asbabEntry.kind) {
                    com.taha.azanquran.domain.quran.AsbabEntryKind.VIRTUE_OR_CONTEXT ->
                      if (isAr) "فضل الآية / السياق" else "Ayah Virtue / Context"
                    com.taha.azanquran.domain.quran.AsbabEntryKind.ASBAB_AL_NUZUL ->
                      if (isAr) "أسباب النزول" else "Occasion of Revelation"
                  }
                  Text(
                    text = cardHeading,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.tertiary,
                  )
                  Text(
                    text = if (isAr) asbabEntry.titleAr else asbabEntry.titleEn,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Icon(
                imageVector = if (asbabExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = if (asbabExpanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.tertiary,
              )
            }
            if (asbabExpanded) {
              Text(
                text = if (isAr) asbabEntry.narrativeAr else asbabEntry.narrativeEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("tafsir_asbab_nuzul_body"),
              )
              Text(
                text = if (isAr) "المصدر: ${asbabEntry.sourceAr}" else "Source: ${asbabEntry.sourceEn}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = if (isAr) {
                  "ملخّص للتعريف، وبعض الروايات ضعيفة الإسناد؛ راجع كتب التفسير وأسباب النزول"
                } else {
                  "Summary for overview; some narrations have weak chains. Please consult Tafsir & Asbab al-Nuzul books."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("tafsir_asbab_nuzul_disclaimer"),
              )
              TextButton(
                onClick = {
                  val subject = android.net.Uri.encode("الإبلاغ عن خطأ في أسباب النزول (${surahMeta.number}:${ayah.numberInSurah})")
                  val body = android.net.Uri.encode("السورة: ${surahMeta.arabicName} (${surahMeta.number}) - الآية: ${ayah.numberInSurah}\nالملاحظة:\n")
                  val mailIntent = android.content.Intent(
                    android.content.Intent.ACTION_SENDTO,
                    android.net.Uri.parse("mailto:tahamostafa305@gmail.com?subject=$subject&body=$body"),
                  ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                  runCatching { context.startActivity(mailIntent) }
                },
                modifier = Modifier.testTag("tafsir_asbab_report_error_button"),
              ) {
                Text(
                  text = if (isAr) "الإبلاغ عن خطأ" else "Report an error",
                  style = MaterialTheme.typography.labelMedium,
                )
              }
            }
          }
        }
      }

      // Personal Ayah Reflection / Note Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.EditNote,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = if (isAr) "تدبّري وملاحظتي على الآية" else "Personal Ayah Reflection Note",
              style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          OutlinedTextField(
            value = noteDraft,
            onValueChange = { noteDraft = it },
            placeholder = {
              Text(
                if (isAr) "اكتب خاطرة أو فائدة من هذه الآية..." else "Write a reflection or benefit from this Ayah..."
              )
            },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("tafsir_personal_note_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (noteDraft.isNotBlank()) {
              TextButton(
                onClick = {
                  noteDraft = ""
                  AyahNotesStore.deleteNote(context, surahMeta.number, ayah.numberInSurah)
                  onNoteSaved(if (isAr) "تم حذف الملاحظة" else "Note cleared")
                },
                modifier = Modifier.testTag("tafsir_clear_note_button"),
              ) {
                Text(if (isAr) "مسح" else "Clear")
              }
            }
            FilledTonalButton(
              onClick = {
                AyahNotesStore.saveNote(context, surahMeta.number, ayah.numberInSurah, noteDraft)
                onNoteSaved(if (isAr) "تم حفظ تدبّرك على الآية" else "Ayah reflection saved")
              },
              modifier = Modifier.testTag("tafsir_save_note_button"),
            ) {
              Text(if (isAr) "حفظ الملاحظة" else "Save Note")
            }
          }
        }
      }

      // Actions: Copy, Share Text, Share Image Card, Bookmark
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onCopyAyah,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("tafsir_copy_button"),
        ) {
          Icon(Icons.Default.ContentCopy, contentDescription = copy.copyAyahLabel, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(copy.copyAyahLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        FilledTonalButton(
          onClick = {
            if (availableEntry != null) {
              val verifiedTitle = if (isAr) availableEntry.book.titleAr else availableEntry.book.titleEn
              onShareAyah(verifiedTitle, availableEntry.text)
            } else {
              onShareAyah(null, null)
            }
          },
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("tafsir_share_button"),
        ) {
          Icon(Icons.Default.Share, contentDescription = copy.shareAyahLabel, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(copy.shareAyahLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = { showCardDesigner = true },
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("tafsir_export_card_button"),
        ) {
          Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            text = if (isAr) "تصدير كبطاقة" else "Export as Card",
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Button(
          onClick = onToggleBookmark,
          modifier = Modifier
            .weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("tafsir_bookmark_button"),
        ) {
          Icon(
            imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
            contentDescription = copy.bookmarkAyahLabel,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (isBookmarked) copy.bookmarkedAyahLabel else copy.bookmarkAyahLabel,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Spacer(Modifier.height(16.dp))
    }
  }

  if (showCardDesigner) {
    ShareCardDesignerSheet(
      content = com.taha.azanquran.notifications.ShareCardContent(
        arabicText = "${ayah.arabicText} ﴿${QuranCatalog.toArabicIndicDigits(ayah.numberInSurah)}﴾",
        translationText = ayah.translationText.takeIf { it.isNotBlank() } ?: availableEntry?.text,
        referenceLabel = "${surahMeta.arabicName} • ${surahMeta.englishName} (${surahMeta.number}:${ayah.numberInSurah})",
        badgeTitle = if (isAr) "آية كريمة" else "Holy Quran",
      ),
      language = language,
      onDismiss = { showCardDesigner = false },
    )
  }
}

@Composable
internal fun FilledPlayPill(
  isPlaying: Boolean,
  label: String,
  emeraldAccent: Color,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = Color(0xFFF59E0B),
    border = BorderStroke(1.dp, Color(0xFFFCD34D).copy(alpha = 0.85f)),
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .testTag("mushaf_fs_play_button"),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(
        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
        contentDescription = label,
        tint = Color(0xFF1A0F00),
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = Color(0xFF1A0F00),
      )
    }
  }
}
