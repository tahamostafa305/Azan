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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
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
import com.taha.azanquran.domain.dhikr.HadithLibraryCatalog
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.ui.theme.AmiriFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HadithLibrarySheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  var searchQuery by remember { mutableStateOf("") }
  val hadiths = remember(searchQuery) { HadithLibraryCatalog.search(searchQuery) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.MenuBook,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
        Column {
          Text(
            text = if (isAr) "الأربعون النووية" else "40 Nawawi Hadith Library",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = if (isAr) "٤٠ حديثاً جامعاً مع الفوائد العملية • متاح بدون إنترنت" else "40 Foundational Hadiths with reflections • Offline ready",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        singleLine = true,
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        placeholder = {
          Text(if (isAr) "ابحث برقم الحديث أو الكلمة..." else "Search by number, topic, or narrator...")
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("hadith_search_input"),
      )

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
        items(hadiths, key = { it.number }, contentType = { "hadith_card" }) { hadith ->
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
                      val text = "${hadith.titleAr} (#${hadith.number})\n${hadith.arabicText}\n\n${if (isAr) hadith.benefitAr else hadith.englishSummary}\n— ${if (isAr) hadith.sourceAr else hadith.sourceEn}\n\nطه • Taha"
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

      Spacer(Modifier.height(14.dp))
    }
  }
}
