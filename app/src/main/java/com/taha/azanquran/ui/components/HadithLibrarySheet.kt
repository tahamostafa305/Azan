package com.taha.azanquran.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.domain.dhikr.HadithCollection
import com.taha.azanquran.domain.dhikr.HadithLibraryCatalog
import com.taha.azanquran.domain.dhikr.HadithLibraryEntry
import com.taha.azanquran.domain.dhikr.HadithLoadResult
import com.taha.azanquran.domain.dhikr.OnlineHadithRepository
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.ui.theme.AmiriFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithLibrarySheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var selectedCollection by remember { mutableStateOf(HadithCollection.FORTY_NAWAWI) }
  var searchQuery by remember { mutableStateOf("") }
  var retryNonce by remember { mutableIntStateOf(0) }
  var isLoadingOnline by remember { mutableStateOf(false) }
  var downloadedBytes by remember { mutableLongStateOf(0L) }
  var totalBytes by remember { mutableLongStateOf(-1L) }
  var onlineResult by remember { mutableStateOf<HadithLoadResult?>(null) }
  var isRiyadCachedOffline by remember {
    mutableStateOf(OnlineHadithRepository.isCachedOffline(context, HadithCollection.RIYAD_AS_SALIHIN))
  }

  val visibleCollections = remember { OnlineHadithRepository.visibleCollections() }
  val fortyNawawiHadiths = remember(searchQuery) { HadithLibraryCatalog.search(searchQuery) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  LaunchedEffect(selectedCollection, retryNonce) {
    if (selectedCollection == HadithCollection.FORTY_NAWAWI) {
      isLoadingOnline = false
      downloadedBytes = 0L
      totalBytes = -1L
      return@LaunchedEffect
    }
    isLoadingOnline = true
    downloadedBytes = 0L
    totalBytes = -1L
    val mainScope = this
    val result = OnlineHadithRepository.loadCollection(
      context = context,
      collection = selectedCollection,
      allowNetwork = true,
      onProgress = { downloaded, total ->
        mainScope.launch(Dispatchers.Main.immediate) {
          downloadedBytes = downloaded
          totalBytes = total
        }
      },
    )
    onlineResult = result
    isLoadingOnline = false
    if (selectedCollection == HadithCollection.RIYAD_AS_SALIHIN) {
      isRiyadCachedOffline = OnlineHadithRepository.isCachedOffline(context, HadithCollection.RIYAD_AS_SALIHIN)
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("hadith_library_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = when (selectedCollection) {
              HadithCollection.FORTY_NAWAWI -> if (isAr) "الأربعون النووية" else "40 Nawawi Hadith Library"
              else -> if (isAr) selectedCollection.titleAr else selectedCollection.titleEn
            },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = when (selectedCollection) {
              HadithCollection.FORTY_NAWAWI -> if (isAr) {
                "٤٠ حديثاً جامعاً مع الفوائد العملية • متاح بدون إنترنت"
              } else {
                "40 Foundational Hadiths with reflections • Offline ready"
              }
              else -> if (isAr) selectedCollection.attributionAr else selectedCollection.attributionEn
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (selectedCollection == HadithCollection.RIYAD_AS_SALIHIN && isRiyadCachedOffline) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.CloudDone,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = if (isAr) "متاح أوفلاين" else "Available offline",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        visibleCollections.forEach { collection ->
          val isSelected = selectedCollection == collection
          FilterChip(
            selected = isSelected,
            onClick = {
              if (selectedCollection != collection) {
                selectedCollection = collection
              }
            },
            label = {
              Text(
                text = if (isAr) collection.titleAr else collection.titleEn,
                style = MaterialTheme.typography.labelLarge,
              )
            },
            modifier = Modifier.testTag("hadith_collection_chip_${collection.id}"),
          )
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        placeholder = {
          Text(
            if (isAr) {
              "ابحث برقم الحديث أو الباب أو الكلمة..."
            } else {
              "Search by number, chapter, topic, or narrator..."
            },
          )
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hadith_search_input"),
      )

      when (selectedCollection) {
        HadithCollection.FORTY_NAWAWI -> {
          val hadithListState = rememberLazyListState()
          val isScrolled by remember(hadithListState) {
            derivedStateOf {
              hadithListState.firstVisibleItemIndex > 0 || hadithListState.firstVisibleItemScrollOffset > 0
            }
          }
          if (isScrolled) {
            HorizontalDivider(
              thickness = 0.8.dp,
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
            )
          }

          LazyColumn(
            state = hadithListState,
            modifier = Modifier
              .fillMaxWidth()
              .height(450.dp)
              .testTag("hadith_library_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(fortyNawawiHadiths, key = { it.number }, contentType = { "hadith_card" }) { hadith ->
              Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("hadith_card_${hadith.number}"),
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
                      Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(30.dp),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Text(
                            text = "${hadith.number}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                          )
                        }
                      }
                      Column {
                        Text(
                          text = if (isAr) hadith.titleAr else hadith.titleEn,
                          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                          text = if (isAr) "${hadith.narratorAr} • ${hadith.sourceAr}" else "${hadith.narratorEn} • ${hadith.sourceEn}",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                    Row {
                      IconButton(
                        onClick = {
                          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                          val text = "${hadith.arabicText}\n\n${if (isAr) hadith.benefitAr else hadith.englishSummary}\n— ${if (isAr) hadith.sourceAr else hadith.sourceEn}"
                          cm?.setPrimaryClip(ClipData.newPlainText("Hadith", text))
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(
                          imageVector = Icons.Default.ContentCopy,
                          contentDescription = if (isAr) "نسخ الحديث" else "Copy Hadith",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                      IconButton(
                        onClick = {
                          val text = "${hadith.titleAr} (#${hadith.number})\n${hadith.arabicText}\n\n${if (isAr) hadith.benefitAr else hadith.englishSummary}\n— ${if (isAr) hadith.sourceAr else hadith.sourceEn}\n\n${if (isAr) "طه أذان" else "Taha Azan"}"
                          val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                          }
                          runCatching {
                            context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة الحديث" else "Share Hadith"))
                          }
                        },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                      ) {
                        Icon(
                          imageVector = Icons.Default.Share,
                          contentDescription = if (isAr) "مشاركة الحديث" else "Share Hadith",
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }

                  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                      text = hadith.arabicText,
                      fontFamily = AmiriFontFamily,
                      fontSize = 18.sp,
                      lineHeight = 30.sp,
                      textAlign = TextAlign.Right,
                      modifier = Modifier.fillMaxWidth(),
                    )
                  }

                  if (!isAr) {
                    Text(
                      text = hadith.englishSummary,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text(
                      text = if (isAr) "فائدة: ${hadith.benefitAr}" else "Reflection: ${hadith.benefitEn}",
                      style = MaterialTheme.typography.labelMedium,
                      color = MaterialTheme.colorScheme.onSecondaryContainer,
                      modifier = Modifier.padding(10.dp),
                    )
                  }
                }
              }
            }
          }
        }

        else -> {
          OnlineHadithCollectionBody(
            collection = selectedCollection,
            isAr = isAr,
            isLoading = isLoadingOnline,
            downloadedBytes = downloadedBytes,
            totalBytes = totalBytes,
            loadResult = onlineResult,
            searchQuery = searchQuery,
            onRetry = { retryNonce++ },
          )
        }
      }

      Spacer(Modifier.height(14.dp))
    }
  }
}

@Composable
private fun OnlineHadithCollectionBody(
  collection: HadithCollection,
  isAr: Boolean,
  isLoading: Boolean,
  downloadedBytes: Long,
  totalBytes: Long,
  loadResult: HadithLoadResult?,
  searchQuery: String,
  onRetry: () -> Unit,
) {
  val context = LocalContext.current

  if (isLoading) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(450.dp),
      contentAlignment = Alignment.Center,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
      ) {
        Text(
          text = if (isAr) {
            "جاري تحميل ${collection.titleAr}..."
          } else {
            "Loading ${collection.titleEn}..."
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
        )
        if (totalBytes > 0L) {
          LinearProgressIndicator(
            progress = { (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) },
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          )
        } else {
          LinearProgressIndicator(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp),
          )
        }
        Text(
          text = if (downloadedBytes > 0L || totalBytes > 0L) {
            OnlineHadithRepository.formatByteProgress(downloadedBytes, totalBytes)
          } else {
            if (isAr) "جاري الاتصال..." else "Connecting..."
          },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.testTag("hadith_download_progress"),
        )
      }
    }
    return
  }

  when (loadResult) {
    null -> Unit

    HadithLoadResult.SourceUnavailable -> {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(450.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = if (isAr) {
            OnlineHadithRepository.SOURCE_UNAVAILABLE_MESSAGE_AR
          } else {
            OnlineHadithRepository.SOURCE_UNAVAILABLE_MESSAGE_EN
          },
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.padding(horizontal = 24.dp),
        )
      }
    }

    is HadithLoadResult.LoadError -> {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(450.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
          modifier = Modifier.padding(horizontal = 24.dp),
        ) {
          Icon(
            imageVector = Icons.Default.CloudOff,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(36.dp),
          )
          Text(
            text = if (isAr) {
              "تعذر تحميل ${collection.titleAr}. تأكد من الاتصال بالإنترنت ثم أعد المحاولة."
            } else {
              "Could not load ${collection.titleEn}. Check your internet connection and try again."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )
          Button(
            onClick = onRetry,
            modifier = Modifier.testTag("hadith_retry_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.size(6.dp))
            Text(if (isAr) "إعادة المحاولة" else "Retry")
          }
        }
      }
    }

    is HadithLoadResult.Success -> {
      val filtered = remember(loadResult.items, searchQuery) {
        OnlineHadithRepository.searchEntries(loadResult.items, searchQuery)
      }
      val listState = rememberLazyListState()
      val isScrolled by remember(listState) {
        derivedStateOf {
          listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (isAr) {
            "عرض ${filtered.size} من ${loadResult.items.size} حديث"
          } else {
            "Showing ${filtered.size} of ${loadResult.items.size} hadiths"
          },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      if (isScrolled) {
        HorizontalDivider(
          thickness = 0.8.dp,
          color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        )
      }

      if (filtered.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(420.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = if (isAr) "لا توجد نتائج مطابقة للبحث" else "No matching hadiths found",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      } else {
        LazyColumn(
          state = listState,
          modifier = Modifier
            .fillMaxWidth()
            .height(420.dp)
            .testTag("hadith_library_list"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(filtered, key = { it.id }, contentType = { "online_hadith_card" }) { entry ->
            OnlineHadithCard(
              entry = entry,
              isAr = isAr,
              context = context,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnlineHadithCard(
  entry: HadithLibraryEntry,
  isAr: Boolean,
  context: Context,
) {
  val chapterTitle = if (isAr) {
    entry.chapterAr.ifBlank { entry.chapterEn }
  } else {
    entry.chapterEn.ifBlank { entry.chapterAr }
  }

  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("hadith_card_${entry.numberInBook}"),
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
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(34.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "${entry.numberInBook}",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
          Column {
            if (chapterTitle.isNotBlank()) {
              Text(
                text = chapterTitle,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              )
            }
            Text(
              text = if (isAr) entry.attributionAr else entry.attributionEn,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        Row {
          IconButton(
            onClick = {
              val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
              val text = buildString {
                if (chapterTitle.isNotBlank()) {
                  append(chapterTitle)
                  append(" (#${entry.numberInBook})\n")
                }
                append(entry.arabicText)
                if (!isAr && entry.englishText.isNotBlank()) {
                  append("\n\n")
                  if (entry.narratorEn.isNotBlank()) {
                    append(entry.narratorEn)
                    append("\n")
                  }
                  append(entry.englishText)
                }
                append("\n— ")
                append(if (isAr) entry.attributionAr else entry.attributionEn)
              }
              cm?.setPrimaryClip(ClipData.newPlainText("Hadith", text))
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = if (isAr) "نسخ الحديث" else "Copy Hadith",
              modifier = Modifier.size(18.dp),
            )
          }
          IconButton(
            onClick = {
              val text = buildString {
                if (chapterTitle.isNotBlank()) {
                  append(chapterTitle)
                  append(" (#${entry.numberInBook})\n")
                }
                append(entry.arabicText)
                if (!isAr && entry.englishText.isNotBlank()) {
                  append("\n\n")
                  if (entry.narratorEn.isNotBlank()) {
                    append(entry.narratorEn)
                    append("\n")
                  }
                  append(entry.englishText)
                }
                append("\n— ")
                append(if (isAr) entry.attributionAr else entry.attributionEn)
                append("\n\n" + if (isAr) "طه أذان" else "Taha Azan")
              }
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
              }
              runCatching {
                context.startActivity(Intent.createChooser(intent, if (isAr) "مشاركة الحديث" else "Share Hadith"))
              }
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = if (isAr) "مشاركة الحديث" else "Share Hadith",
              modifier = Modifier.size(18.dp),
            )
          }
        }
      }

      CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
          text = entry.arabicText,
          fontFamily = AmiriFontFamily,
          fontSize = 18.sp,
          lineHeight = 30.sp,
          textAlign = TextAlign.Right,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      if (!isAr && (entry.narratorEn.isNotBlank() || entry.englishText.isNotBlank())) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          if (entry.narratorEn.isNotBlank()) {
            Text(
              text = entry.narratorEn,
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.primary,
            )
          }
          if (entry.englishText.isNotBlank()) {
            Text(
              text = entry.englishText,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
