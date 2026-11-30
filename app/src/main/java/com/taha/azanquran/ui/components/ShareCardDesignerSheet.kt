package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import androidx.core.graphics.toColorInt
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.notifications.ShareCardAspectRatio
import com.taha.azanquran.notifications.ShareCardBackground
import com.taha.azanquran.notifications.ShareCardContent
import com.taha.azanquran.notifications.ShareCardDesignerHelper
import com.taha.azanquran.notifications.ShareCardStyleConfig
import com.taha.azanquran.ui.theme.ScheherazadeNewFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareCardDesignerSheet(
  content: ShareCardContent,
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR

  var selectedBackground by remember { mutableStateOf(ShareCardBackground.EMERALD) }
  var selectedRatio by remember { mutableStateOf(ShareCardAspectRatio.SQUARE_1_1) }
  var fontSizeScale by remember { mutableFloatStateOf(1.0f) }
  var includeTranslation by remember { mutableStateOf(!content.translationText.isNullOrBlank()) }
  var isExporting by remember { mutableStateOf(false) }

  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("share_card_designer_sheet"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Default.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(
          text = if (isAr) "مصمم بطاقة المشاركة" else "Share Card Designer",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }

      // Live card preview
      val previewRatio = if (selectedRatio == ShareCardAspectRatio.SQUARE_1_1) 1f else 0.72f
      val startColor = Color(selectedBackground.startHex.toColorInt())
      val endColor = Color(selectedBackground.endHex.toColorInt())
      val accentColor = Color(selectedBackground.accentHex.toColorInt())
      val primaryTextColor = Color(selectedBackground.primaryTextHex.toColorInt())
      val secondaryTextColor = Color(selectedBackground.secondaryTextHex.toColorInt())

      Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
      ) {
        Surface(
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.6f)),
          modifier = Modifier
            .widthIn(max = if (selectedRatio == ShareCardAspectRatio.SQUARE_1_1) 290.dp else 230.dp)
            .fillMaxWidth()
            .aspectRatio(previewRatio)
            .clip(RoundedCornerShape(20.dp)),
        ) {
          Box(
            modifier = Modifier
              .background(Brush.linearGradient(listOf(startColor, endColor)))
              .padding(18.dp),
          ) {
            Column(
              modifier = Modifier.align(Alignment.Center),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              if (content.badgeTitle.isNotBlank()) {
                Text(
                  text = content.badgeTitle,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = accentColor,
                )
              }
              CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                  text = content.arabicText,
                  fontFamily = ScheherazadeNewFontFamily,
                  fontSize = (20f * fontSizeScale).coerceIn(15f, 28f).sp,
                  lineHeight = (30f * fontSizeScale).coerceIn(22f, 40f).sp,
                  color = primaryTextColor,
                  textAlign = TextAlign.Center,
                  maxLines = 5,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              if (includeTranslation && !content.translationText.isNullOrBlank()) {
                Text(
                  text = content.translationText,
                  style = MaterialTheme.typography.bodySmall,
                  color = secondaryTextColor,
                  textAlign = TextAlign.Center,
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = content.referenceLabel,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
              )
            }
            Text(
              text = ShareCardDesignerHelper.FOOTER_BRANDING,
              style = MaterialTheme.typography.labelSmall,
              color = secondaryTextColor.copy(alpha = 0.8f),
              modifier = Modifier.align(Alignment.BottomCenter),
            )
          }
        }
      }

      // Background selector
      Text(
        text = if (isAr) "الخلفية" else "Background",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ShareCardBackground.entries.forEach { bg ->
          FilterChip(
            selected = selectedBackground == bg,
            onClick = { selectedBackground = bg },
            label = { Text(if (isAr) bg.labelAr else bg.labelEn) },
            modifier = Modifier.testTag("share_card_bg_${bg.key}"),
          )
        }
      }

      // Aspect ratio selector
      Text(
        text = if (isAr) "المقاس" else "Aspect Ratio",
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        ShareCardAspectRatio.entries.forEach { ratio ->
          FilterChip(
            selected = selectedRatio == ratio,
            onClick = { selectedRatio = ratio },
            label = { Text(if (isAr) ratio.labelAr else ratio.labelEn) },
            modifier = Modifier.testTag("share_card_ratio_${ratio.key}"),
          )
        }
      }

      // Font size slider
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = if (isAr) "حجم الخط" else "Font Size",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = "${(fontSizeScale * 100).toInt()}%",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Slider(
        value = fontSizeScale,
        onValueChange = { fontSizeScale = it },
        valueRange = 0.8f..1.35f,
        modifier = Modifier.testTag("share_card_font_slider"),
      )

      // Optional translation switch
      if (!content.translationText.isNullOrBlank()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = if (isAr) "إظهار الترجمة / المعنى" else "Include Translation",
            style = MaterialTheme.typography.bodyMedium,
          )
          Switch(
            checked = includeTranslation,
            onCheckedChange = { includeTranslation = it },
            modifier = Modifier.testTag("share_card_translation_switch"),
          )
        }
      }

      Spacer(Modifier.height(4.dp))

      Button(
        onClick = {
          if (isExporting) return@Button
          isExporting = true
          scope.launch {
            val uri = ShareCardDesignerHelper.renderAndSaveCardUri(
              context = context,
              content = content,
              config = ShareCardStyleConfig(
                background = selectedBackground,
                aspectRatio = selectedRatio,
                fontSizeScale = fontSizeScale,
                includeTranslation = includeTranslation,
              ),
            )
            isExporting = false
            if (uri != null) {
              ShareCardDesignerHelper.shareCardUri(
                context = context,
                uri = uri,
                title = content.referenceLabel.ifBlank { ShareCardDesignerHelper.FOOTER_BRANDING },
              )
            }
          }
        },
        enabled = !isExporting,
        modifier = Modifier
          .fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("share_card_export_button"),
      ) {
        if (isExporting) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          Spacer(Modifier.width(8.dp))
          Text(if (isAr) "جارٍ تجهيز البطاقة…" else "Rendering Card…")
        } else {
          Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(8.dp))
          Text(if (isAr) "تصدير ومشاركة البطاقة" else "Export & Share Card")
        }
      }
    }
  }
}
