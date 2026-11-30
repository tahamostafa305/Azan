package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.domain.model.QuranBookmark
import com.taha.azanquran.domain.quran.QuranCatalog
import com.taha.azanquran.localization.AppStrings
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CurrentReadingPosition(
  val surahNumber: Int,
  val surahEnglishName: String,
  val surahArabicName: String,
  val ayahNumber: Int,
  val pageNumber: Int,
  val arabicSnippet: String,
  val isBookmarked: Boolean,
)

data class QuranBookmarksCopy(
  val sheetTitle: String,
  val currentPositionTitle: String,
  val savePositionButton: String,
  val positionSavedButton: String,
  val savedLocationsHeader: (Int) -> String,
  val emptyStateTitle: String,
  val emptyStateBody: String,
  val ayahWord: String,
  val deleteBookmarkDesc: String,
  val openBookmarksDesc: String,
  val saveCurrentPositionDesc: String,
) {
  companion object {
    fun forLanguage(language: AppLanguage): QuranBookmarksCopy = when (language) {
      AppLanguage.AR -> QuranBookmarksCopy(
        sheetTitle = "العلامات المرجعية",
        currentPositionTitle = "موضع القراءة الحالي",
        savePositionButton = "حفظ الموضع",
        positionSavedButton = "محفوظ",
        savedLocationsHeader = { n -> "المواضع المحفوظة ($n)" },
        emptyStateTitle = "لا توجد علامات مرجعية بعد",
        emptyStateBody = "احفظ موضع قراءتك الحالي (السورة والآية) للرجوع إليه فوراً في أي وقت.",
        ayahWord = "آية",
        deleteBookmarkDesc = "حذف العلامة المرجعية",
        openBookmarksDesc = "عرض العلامات المرجعية المحفوظة",
        saveCurrentPositionDesc = "حفظ موضع القراءة الحالي",
      )
      AppLanguage.UR -> QuranBookmarksCopy(
        sheetTitle = "بک مارکس",
        currentPositionTitle = "موجودہ تلاوت کا مقام",
        savePositionButton = "مقام محفوظ کریں",
        positionSavedButton = "محفوظ",
        savedLocationsHeader = { n -> "محفوظ مقامات ($n)" },
        emptyStateTitle = "ابھی کوئی بک مارک نہیں",
        emptyStateBody = "کسی بھی وقت فوری رسائی کے لیے اپنی موجودہ سورت اور آیت محفوظ کریں۔",
        ayahWord = "آیت",
        deleteBookmarkDesc = "بک مارک حذف کریں",
        openBookmarksDesc = "محفوظ بک مارکس دیکھیں",
        saveCurrentPositionDesc = "موجودہ مقام محفوظ کریں",
      )
      AppLanguage.TR -> QuranBookmarksCopy(
        sheetTitle = "Yer İmleri",
        currentPositionTitle = "Mevcut Okuma Konumu",
        savePositionButton = "Konumu Kaydet",
        positionSavedButton = "Kaydedildi",
        savedLocationsHeader = { n -> "Kayıtlı Konumlar ($n)" },
        emptyStateTitle = "Henüz kayıtlı yer imi yok",
        emptyStateBody = "Hızlı erişim için mevcut Sure ve Ayet konumunuzu kaydedin.",
        ayahWord = "Ayet",
        deleteBookmarkDesc = "Yer imini sil",
        openBookmarksDesc = "Kayıtlı yer imlerini aç",
        saveCurrentPositionDesc = "Mevcut okuma konumunu kaydet",
      )
      AppLanguage.ID -> QuranBookmarksCopy(
        sheetTitle = "Penanda Bacaan",
        currentPositionTitle = "Posisi Bacaan Saat Ini",
        savePositionButton = "Simpan Posisi",
        positionSavedButton = "Tersimpan",
        savedLocationsHeader = { n -> "Lokasi Tersimpan ($n)" },
        emptyStateTitle = "Belum ada penanda tersimpan",
        emptyStateBody = "Simpan posisi Surah dan Ayat Anda saat ini untuk akses cepat kapan saja.",
        ayahWord = "Ayat",
        deleteBookmarkDesc = "Hapus penanda",
        openBookmarksDesc = "Buka daftar penanda",
        saveCurrentPositionDesc = "Simpan posisi bacaan saat ini",
      )
      AppLanguage.FR -> QuranBookmarksCopy(
        sheetTitle = "Signets de Lecture",
        currentPositionTitle = "Position de Lecture Actuelle",
        savePositionButton = "Enregistrer",
        positionSavedButton = "Enregistré",
        savedLocationsHeader = { n -> "Emplacements enregistrés ($n)" },
        emptyStateTitle = "Aucun signet enregistré",
        emptyStateBody = "Enregistrez votre Sourate et Verset actuels pour y revenir rapidement.",
        ayahWord = "Verset",
        deleteBookmarkDesc = "Supprimer le signet",
        openBookmarksDesc = "Ouvrir les signets enregistrés",
        saveCurrentPositionDesc = "Enregistrer la position actuelle",
      )
      AppLanguage.MS -> QuranBookmarksCopy(
        sheetTitle = "Penanda Bacaan Al-Quran",
        currentPositionTitle = "Kedudukan Bacaan Semasa",
        savePositionButton = "Simpan Kedudukan",
        positionSavedButton = "Disimpan",
        savedLocationsHeader = { n -> "Lokasi Disimpan ($n)" },
        emptyStateTitle = "Tiada Penanda Disimpan Lagi",
        emptyStateBody = "Simpan kedudukan Surah dan Ayat semasa anda untuk akses pantas pada bila-bila masa.",
        ayahWord = "Ayat",
        deleteBookmarkDesc = "Padam penanda",
        openBookmarksDesc = "Lihat penanda disimpan",
        saveCurrentPositionDesc = "Simpan kedudukan bacaan semasa",
      )
      AppLanguage.BN -> QuranBookmarksCopy(
        sheetTitle = "কুরআন বুকমার্ক",
        currentPositionTitle = "বর্তমান তিলাওয়াতের অবস্থান",
        savePositionButton = "অবস্থান সংরক্ষণ",
        positionSavedButton = "সংরক্ষিত",
        savedLocationsHeader = { n -> "সংরক্ষিত অবস্থান ($n)" },
        emptyStateTitle = "এখনো কোনো বুকমার্ক নেই",
        emptyStateBody = "যেকোনো সময় দ্রুত ফিরে যেতে আপনার বর্তমান সূরা ও আয়াত সংরক্ষণ করুন।",
        ayahWord = "আয়াত",
        deleteBookmarkDesc = "বুকমার্ক মুছুন",
        openBookmarksDesc = "সংরক্ষিত বুকমার্ক দেখুন",
        saveCurrentPositionDesc = "বর্তমান অবস্থান সংরক্ষণ করুন",
      )
      AppLanguage.DE -> QuranBookmarksCopy(
        sheetTitle = "Koran-Lesezeichen",
        currentPositionTitle = "Aktuelle Leseposition",
        savePositionButton = "Position speichern",
        positionSavedButton = "Gespeichert",
        savedLocationsHeader = { n -> "Gespeicherte Stellen ($n)" },
        emptyStateTitle = "Noch keine Lesezeichen",
        emptyStateBody = "Speichern Sie Ihre aktuelle Sure und Ayah für schnellen Zugriff jederzeit.",
        ayahWord = "Ayah",
        deleteBookmarkDesc = "Lesezeichen löschen",
        openBookmarksDesc = "Gespeicherte Lesezeichen anzeigen",
        saveCurrentPositionDesc = "Aktuelle Leseposition speichern",
      )
      AppLanguage.ES -> QuranBookmarksCopy(
        sheetTitle = "Marcadores del Corán",
        currentPositionTitle = "Posición de Lectura Actual",
        savePositionButton = "Guardar Posición",
        positionSavedButton = "Guardado",
        savedLocationsHeader = { n -> "Ubicaciones Guardadas ($n)" },
        emptyStateTitle = "Aún no hay marcadores",
        emptyStateBody = "Guarda tu Sura y Aleya actual para acceder rápidamente en cualquier momento.",
        ayahWord = "Aleya",
        deleteBookmarkDesc = "Eliminar marcador",
        openBookmarksDesc = "Ver marcadores guardados",
        saveCurrentPositionDesc = "Guardar posición actual",
      )
      AppLanguage.EN -> QuranBookmarksCopy(
        sheetTitle = "Quran Bookmarks",
        currentPositionTitle = "Current Reading Position",
        savePositionButton = "Save Position",
        positionSavedButton = "Saved",
        savedLocationsHeader = { n -> "Saved Locations ($n)" },
        emptyStateTitle = "No Saved Locations Yet",
        emptyStateBody = "Save your current Surah and Ayah reading position for quick one-tap access anytime.",
        ayahWord = "Ayah",
        deleteBookmarkDesc = "Delete bookmark",
        openBookmarksDesc = "View saved bookmarks",
        saveCurrentPositionDesc = "Save current reading position",
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranBookmarksModalSheet(
  bookmarks: List<QuranBookmark>,
  currentPosition: CurrentReadingPosition?,
  language: AppLanguage,
  onSaveCurrentPosition: () -> Unit,
  onSelectBookmark: (QuranBookmark) -> Unit,
  onDeleteBookmark: (QuranBookmark) -> Unit,
  onDismiss: () -> Unit,
) {
  val strings = LocalAppStrings.current
  val copy = remember(language) { QuranBookmarksCopy.forLanguage(language) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("quran_bookmarks_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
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
            imageVector = Icons.Default.Bookmark,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
          )
          Text(
            text = copy.sheetTitle,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
        }
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = "${bookmarks.size}",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier
              .padding(horizontal = 10.dp, vertical = 4.dp)
              .testTag("quran_bookmarks_sheet_count"),
          )
        }
      }

      if (currentPosition != null) {
        CurrentReadingPositionBookmarkCard(
          position = currentPosition,
          copy = copy,
          strings = strings,
          onToggleSave = onSaveCurrentPosition,
        )
      }

      Text(
        text = copy.savedLocationsHeader(bookmarks.size),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )

      if (bookmarks.isEmpty()) {
        QuranBookmarksEmptyState(copy = copy)
      } else {
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 400.dp)
            .testTag("quran_bookmarks_sheet_list"),
          contentPadding = PaddingValues(bottom = 8.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(bookmarks, key = { "${it.surahNumber}_${it.ayahNumber}" }) { bm ->
            QuranBookmarkLocationCard(
              bookmark = bm,
              copy = copy,
              strings = strings,
              onOpen = {
                onSelectBookmark(bm)
                onDismiss()
              },
              onDelete = { onDeleteBookmark(bm) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CurrentReadingPositionBookmarkCard(
  position: CurrentReadingPosition,
  copy: QuranBookmarksCopy,
  strings: AppStrings,
  onToggleSave: () -> Unit,
) {
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("bookmarks_current_position_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
    ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Text(
          text = copy.currentPositionTitle,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
        )
        Text(
          text = "${position.surahNumber}. ${position.surahEnglishName} • ${copy.ayahWord} ${position.ayahNumber}",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${strings.mushafPageLabel} ${position.pageNumber} • ${position.surahArabicName}",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (position.isBookmarked) {
        FilledTonalButton(
          onClick = onToggleSave,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("bookmarks_sheet_save_current_btn"),
        ) {
          Icon(Icons.Default.BookmarkAdded, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.positionSavedButton)
        }
      } else {
        Button(
          onClick = onToggleSave,
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag("bookmarks_sheet_save_current_btn"),
        ) {
          Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(copy.savePositionButton)
        }
      }
    }
  }
}

@Composable
fun QuranBookmarkLocationCard(
  bookmark: QuranBookmark,
  copy: QuranBookmarksCopy,
  strings: AppStrings,
  onOpen: () -> Unit,
  onDelete: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val surahMeta = remember(bookmark.surahNumber) {
    QuranCatalog.surahByNumber(bookmark.surahNumber)
  }
  val formattedDate = remember(bookmark.savedAtMillis) {
    runCatching {
      SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(bookmark.savedAtMillis))
    }.getOrDefault("")
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .minimumInteractiveComponentSize()
      .clickable(onClick = onOpen)
      .testTag("saved_bookmark_item_${bookmark.surahNumber}_${bookmark.ayahNumber}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.size(40.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Default.Bookmark,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(20.dp),
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          val arabicSuffix = surahMeta?.arabicName?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
          Text(
            text = "${bookmark.surahNumber}. ${bookmark.surahName}$arabicSuffix",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = "${copy.ayahWord} ${bookmark.ayahNumber}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              )
            }
            if (bookmark.pageNumber > 0) {
              Text(
                text = "${strings.mushafPageLabel} ${bookmark.pageNumber}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (formattedDate.isNotBlank()) {
              Text(
                text = "• $formattedDate",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        if (onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("delete_bookmark_${bookmark.surahNumber}_${bookmark.ayahNumber}"),
          ) {
            Icon(
              imageVector = Icons.Default.DeleteOutline,
              contentDescription = copy.deleteBookmarkDesc,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      if (bookmark.arabicSnippet.isNotBlank()) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
          Text(
            text = bookmark.arabicSnippet,
            fontFamily = ScheherazadeNewFontFamily,
            fontSize = 18.sp,
            lineHeight = 30.sp,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Right,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }
    }
  }
}

@Composable
fun QuranBookmarksEmptyState(
  copy: QuranBookmarksCopy,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("quran_bookmarks_empty_state"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Outlined.BookmarkBorder,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
        modifier = Modifier.size(40.dp),
      )
      Text(
        text = copy.emptyStateTitle,
        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
        textAlign = TextAlign.Center,
      )
      Text(
        text = copy.emptyStateBody,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}
