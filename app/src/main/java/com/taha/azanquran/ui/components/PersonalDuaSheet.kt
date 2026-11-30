package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.data.local.PersonalDuaCategory
import com.taha.azanquran.data.local.PersonalDuaStore
import com.taha.azanquran.domain.model.AppLanguage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalDuaSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val duas by remember { PersonalDuaStore.observeDuas(context) }.collectAsStateWithLifecycle()
  var selectedFilter by remember { mutableStateOf<PersonalDuaCategory?>(null) }
  var titleDraft by remember { mutableStateOf("") }
  var bodyDraft by remember { mutableStateOf("") }
  var newCategory by remember { mutableStateOf(PersonalDuaCategory.GENERAL) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  val visibleDuas = remember(duas, selectedFilter) {
    if (selectedFilter == null) duas else duas.filter { it.category == selectedFilter }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("personal_dua_sheet"),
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
          imageVector = Icons.Default.VolunteerActivism,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(26.dp),
        )
        Column {
          Text(
            text = if (isAr) "أدعيتي الخاصة" else "Personal Dua Journal",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
          )
          Text(
            text = if (isAr) "احفظ أدعيتك للأهل والرزق وتابع استجابتها" else "Keep your heartfelt Duas organized & private on-device",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Highlighted Accepted Dua Times Banner
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = if (isAr) {
            "أوقات إجابة الدعاء: الثلث الأخير من الليل • بين الأذان والإقامة • في السجود • آخر ساعة من يوم الجمعة • عند الإفطار"
          } else {
            "Blessed times for Dua: Last third of night • Between Adhan & Iqamah • In Sujood • Final hour of Friday • At Iftar"
          },
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSecondaryContainer,
          modifier = Modifier.padding(12.dp),
        )
      }

      // Add New Dua Form
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = titleDraft,
            onValueChange = { titleDraft = it },
            singleLine = true,
            label = { Text(if (isAr) "عنوان الدعاء (اختياري)" else "Title (optional)") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("personal_dua_title_input"),
          )
          OutlinedTextField(
            value = bodyDraft,
            onValueChange = { bodyDraft = it },
            minLines = 2,
            maxLines = 3,
            label = { Text(if (isAr) "اكتب دعاءك هنا..." else "Write your Dua...") },
            modifier = Modifier
              .fillMaxWidth()
              .testTag("personal_dua_body_input"),
          )
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            PersonalDuaCategory.entries.forEach { cat ->
              FilterChip(
                selected = newCategory == cat,
                onClick = { newCategory = cat },
                label = { Text(if (isAr) cat.titleAr else cat.titleEn) },
              )
            }
          }
          Button(
            onClick = {
              if (bodyDraft.isNotBlank()) {
                PersonalDuaStore.addOrUpdateDua(
                  context = context,
                  title = titleDraft.ifBlank { if (isAr) newCategory.titleAr else newCategory.titleEn },
                  body = bodyDraft,
                  category = newCategory,
                )
                titleDraft = ""
                bodyDraft = ""
              }
            },
            enabled = bodyDraft.isNotBlank(),
            modifier = Modifier
              .fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("personal_dua_add_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isAr) "حفظ الدعاء" else "Save Dua")
          }
        }
      }

      // Filter Row
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilterChip(
          selected = selectedFilter == null,
          onClick = { selectedFilter = null },
          label = { Text(if (isAr) "الكل (${duas.size})" else "All (${duas.size})") },
        )
        PersonalDuaCategory.entries.forEach { cat ->
          FilterChip(
            selected = selectedFilter == cat,
            onClick = { selectedFilter = if (selectedFilter == cat) null else cat },
            label = { Text(if (isAr) cat.titleAr else cat.titleEn) },
          )
        }
      }

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .height(240.dp)
          .testTag("personal_dua_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (visibleDuas.isEmpty()) {
          item {
            Text(
              text = if (isAr) "لم تضف أدعية خاصة بعد — اكتب أول دعاء لك بالأعلى." else "No personal Duas saved yet — add your first Dua above.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(vertical = 18.dp),
            )
          }
        } else {
          items(visibleDuas, key = { it.id }) { dua ->
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = if (dua.isAnswered) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                } else {
                  MaterialTheme.colorScheme.surfaceContainer
                }
              ),
              border = if (dua.isAnswered) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
              modifier = Modifier
                .fillMaxWidth()
                .testTag("personal_dua_card_${dua.id}"),
            ) {
              Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = dua.title,
                      style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                      text = buildString {
                        append(if (isAr) dua.category.titleAr else dua.category.titleEn)
                        if (dua.isAnswered) {
                          append(if (isAr) " • الحمد لله استُجيب" else " • Answered Alhamdulillah")
                        }
                      },
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.primary,
                    )
                  }
                  Row {
                    IconButton(
                      onClick = { PersonalDuaStore.toggleAnswered(context, dua.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        imageVector = if (dua.isAnswered) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (isAr) "تحديد كمُستجاب" else "Mark answered",
                        tint = if (dua.isAnswered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    IconButton(
                      onClick = { PersonalDuaStore.deleteDua(context, dua.id) },
                      modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                      Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = if (isAr) "حذف الدعاء" else "Delete Dua",
                        tint = MaterialTheme.colorScheme.error,
                      )
                    }
                  }
                }
                Text(
                  text = dua.body,
                  style = MaterialTheme.typography.bodyMedium,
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
