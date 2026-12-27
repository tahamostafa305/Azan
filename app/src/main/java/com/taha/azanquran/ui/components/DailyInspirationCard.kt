package com.taha.azanquran.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.taha.azanquran.domain.dhikr.DailyInspirationCatalog
import com.taha.azanquran.domain.dhikr.InspirationType
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.notifications.IslamicGreetingCardHelper
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dashboard card showing today's authentic Quranic Ayah or Prophetic Hadith
 * with next-entry cycling, live Obsidian & Gold Mihrab PNG card preview, save & sharing.
 */
@Composable
fun DailyInspirationCard(
  language: AppLanguage,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR
  val baseIndex = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
  var offset by remember { mutableIntStateOf(0) }
  val item = remember(baseIndex, offset) {
    DailyInspirationCatalog.byIndex(baseIndex + offset)
  }
  val isAyah = item.type == InspirationType.AYAH

  val scope = rememberCoroutineScope()
  var previewFile by remember { mutableStateOf<File?>(null) }
  var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var isRenderingCard by remember { mutableStateOf(false) }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("daily_inspiration_card"),
    shape = RoundedCornerShape(22.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoAwesome,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = when {
                isAyah && isAr -> "آية اليوم"
                isAyah -> "Daily Ayah"
                isAr -> "حديث اليوم"
                else -> "Daily Hadith"
              },
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
        IconButton(
          onClick = { offset += 1 },
          modifier = Modifier.testTag("daily_inspiration_next_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = if (isAr) "التالي" else "Next inspiration",
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Text(
        text = item.arabicText,
        style = MaterialTheme.typography.titleMedium.copy(lineHeight = 30.sp),
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 4.dp)
          .testTag("daily_inspiration_arabic_text"),
      )

      if (!isAr) {
        Text(
          text = "\"${item.englishText}\"",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Text(
        text = if (isAr) item.sourceAr else item.sourceEn,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          enabled = !isRenderingCard,
          onClick = {
            if (isRenderingCard) return@FilledTonalButton
            isRenderingCard = true
            scope.launch {
              val renderResult = withContext(Dispatchers.IO) {
                runCatching {
                  val renderedFile = IslamicGreetingCardHelper.renderDailyInspirationPng(context, item, isAr)
                  val decoded = BitmapFactory.decodeFile(renderedFile.absolutePath)
                  renderedFile to decoded
                }
              }
              isRenderingCard = false
              renderResult.onSuccess { (renderedFile, decoded) ->
                if (decoded != null) {
                  previewFile = renderedFile
                  previewBitmap = decoded
                } else {
                  val shared = IslamicGreetingCardHelper.shareExistingPngFile(context, renderedFile, isAr)
                  if (!shared) {
                    Toast.makeText(
                      context,
                      if (isAr) "تعذّرت مشاركة بطاقة الصورة" else "Unable to share image card",
                      Toast.LENGTH_SHORT,
                    ).show()
                  }
                }
              }.onFailure {
                Toast.makeText(
                  context,
                  if (isAr) "تعذّر إنشاء بطاقة الصورة" else "Unable to create image card",
                  Toast.LENGTH_SHORT,
                ).show()
              }
            }
          },
          modifier = Modifier.weight(1f).testTag("daily_inspiration_share_png"),
        ) {
          if (isRenderingCard) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
            )
          } else {
            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(17.dp))
          }
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "بطاقة صورة" else "Share Card")
        }
        OutlinedButton(
          onClick = {
            IslamicGreetingCardHelper.shareDailyInspirationText(context, item, isAr)
          },
          modifier = Modifier.weight(1f).testTag("daily_inspiration_share_text"),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(17.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isAr) "مشاركة النص" else "Share Text")
        }
      }
    }
  }

  val activeFile = previewFile
  val activeBitmap = previewBitmap
  if (activeFile != null && activeBitmap != null) {
    Dialog(
      onDismissRequest = {
        previewBitmap = null
        previewFile = null
      },
      properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .testTag("daily_inspiration_preview_dialog"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        tonalElevation = 8.dp,
      ) {
        Column(
          modifier = Modifier.padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = if (isAr) "معاينة بطاقة اليوم" else "Daily Card Preview",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
              onClick = {
                previewBitmap = null
                previewFile = null
              },
              modifier = Modifier.testTag("daily_inspiration_preview_close"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = if (isAr) "إغلاق" else "Close",
              )
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .aspectRatio(1f)
              .clip(RoundedCornerShape(20.dp))
              .background(MaterialTheme.colorScheme.background),
          ) {
            Image(
              bitmap = activeBitmap.asImageBitmap(),
              contentDescription = if (isAr) "بطاقة آية اليوم" else "Daily Ayah card preview",
              contentScale = ContentScale.Fit,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = {
                val ok = IslamicGreetingCardHelper.shareExistingPngFile(context, activeFile, isAr)
                if (!ok) {
                  Toast.makeText(
                    context,
                    if (isAr) "تعذّرت مشاركة البطاقة" else "Unable to share card",
                    Toast.LENGTH_SHORT,
                  ).show()
                }
              },
              modifier = Modifier.weight(1f).testTag("daily_inspiration_preview_share"),
            ) {
              Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "مشاركة" else "Share")
            }
            FilledTonalButton(
              onClick = {
                val saved = IslamicGreetingCardHelper.savePngToGallery(context, activeFile)
                Toast.makeText(
                  context,
                  if (saved) {
                    if (isAr) "تم حفظ البطاقة في المعرض" else "Card saved to gallery"
                  } else {
                    if (isAr) "تعذّر حفظ البطاقة" else "Unable to save card"
                  },
                  Toast.LENGTH_SHORT,
                ).show()
              },
              modifier = Modifier.weight(1f).testTag("daily_inspiration_preview_save"),
            ) {
              Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text(if (isAr) "حفظ بالمعرض" else "Save")
            }
          }
        }
      }
    }
  }
}
