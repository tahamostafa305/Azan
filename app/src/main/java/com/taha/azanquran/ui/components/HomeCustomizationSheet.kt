package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.taha.azanquran.domain.model.HomeCardId
import com.taha.azanquran.domain.model.HomeDisplayMode
import com.taha.azanquran.domain.model.HomeLayoutConfig

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeCustomizationBottomSheet(
  config: HomeLayoutConfig,
  isArabic: Boolean,
  onConfigChange: (HomeLayoutConfig) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    HomeCustomizationSheetContent(
      config = config,
      isArabic = isArabic,
      onConfigChange = onConfigChange,
      onDismiss = onDismiss,
    )
  }
}

@Composable
fun HomeCustomizationSheetContent(
  config: HomeLayoutConfig,
  isArabic: Boolean,
  onConfigChange: (HomeLayoutConfig) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val normalized = remember(config) { config.normalized() }
  val latestConfig by rememberUpdatedState(normalized)
  val latestOnConfigChange by rememberUpdatedState(onConfigChange)
  val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

  var draggedCardId by remember { mutableStateOf<HomeCardId?>(null) }
  var dragOffsetY by remember { mutableFloatStateOf(0f) }
  var itemHeightPx by remember { mutableFloatStateOf(160f) }

  CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
    Column(
      modifier = modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 20.dp)
        .verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isArabic) "تخصيص الشاشة الرئيسية" else "Customize Home Screen",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (isArabic) {
              "اختر وضع العرض ورتّب البطاقات كما تفضّل"
            } else {
              "Choose display mode and reorder or hide optional cards"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = if (isArabic) "إغلاق" else "Close",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Mode Toggle (Simple vs Full)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        DisplayModeOptionCard(
          selected = normalized.mode == HomeDisplayMode.SIMPLE,
          title = if (isArabic) "مبسّط" else "Simple",
          subtitle = if (isArabic) {
            "مواقيت الصلاة والعد التنازلي فقط"
          } else {
            "Prayer times & countdown only"
          },
          onClick = {
            if (normalized.mode != HomeDisplayMode.SIMPLE) {
              onConfigChange(normalized.copy(mode = HomeDisplayMode.SIMPLE))
            }
          },
          modifier = Modifier.weight(1f),
        )
        DisplayModeOptionCard(
          selected = normalized.mode == HomeDisplayMode.FULL,
          title = if (isArabic) "كامل" else "Full",
          subtitle = if (isArabic) {
            "جميع البطاقات مع إمكانية الإخفاء والترتيب"
          } else {
            "All cards with hide & reorder"
          },
          onClick = {
            if (normalized.mode != HomeDisplayMode.FULL) {
              onConfigChange(normalized.copy(mode = HomeDisplayMode.FULL))
            }
          },
          modifier = Modifier.weight(1f),
        )
      }

      // Mandatory items explanatory note
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (isArabic) {
              "حتى لو تم إخفاء جميع البطاقات، تبقى مواقيت الصلاة والعد التنازلي ظاهرة دائماً."
            } else {
              "Even if all cards are hidden, Prayer Times and the Hero Countdown always remain visible."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }

      if (normalized.mode == HomeDisplayMode.FULL) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
          text = if (isArabic) {
            "البطاقات الاختيارية (اسحب المقبض للترتيب)"
          } else {
            "Optional Cards (Drag handle to reorder)"
          },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.primary,
        )

        val orderedCards = normalized.cardOrder
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          orderedCards.forEachIndexed { index, cardId ->
            val isVisible = cardId !in normalized.hiddenCards
            val isDragging = draggedCardId == cardId

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .zIndex(if (isDragging) 1f else 0f)
                .graphicsLayer {
                  translationY = if (isDragging) dragOffsetY else 0f
                  scaleX = if (isDragging) 1.02f else 1f
                  scaleY = if (isDragging) 1.02f else 1f
                }
                .onSizeChanged { size ->
                  if (size.height > 0) {
                    itemHeightPx = size.height.toFloat()
                  }
                },
              shape = RoundedCornerShape(14.dp),
              color = if (isDragging) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
              } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
              },
              border = if (isDragging) {
                BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
              } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
              },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                // Drag handle
                Icon(
                  imageVector = Icons.Default.DragHandle,
                  contentDescription = if (isArabic) "اسحب للترتيب" else "Drag to reorder",
                  tint = if (isDragging) {
                    MaterialTheme.colorScheme.primary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier
                    .size(28.dp)
                    .pointerInput(orderedCards) {
                      detectDragGestures(
                        onDragStart = {
                          draggedCardId = cardId
                          dragOffsetY = 0f
                        },
                        onDragEnd = {
                          draggedCardId = null
                          dragOffsetY = 0f
                        },
                        onDragCancel = {
                          draggedCardId = null
                          dragOffsetY = 0f
                        },
                        onDrag = { change, dragAmount ->
                          change.consume()
                          dragOffsetY += dragAmount.y
                          val threshold = (itemHeightPx * 0.65f).coerceAtLeast(48f)
                          val currentOrder = latestConfig.cardOrder
                          val currentIndex = currentOrder.indexOf(cardId)
                          if (currentIndex != -1) {
                            if (dragOffsetY > threshold && currentIndex < currentOrder.lastIndex) {
                              latestOnConfigChange(latestConfig.moveCard(currentIndex, currentIndex + 1))
                              dragOffsetY -= itemHeightPx
                            } else if (dragOffsetY < -threshold && currentIndex > 0) {
                              latestOnConfigChange(latestConfig.moveCard(currentIndex, currentIndex - 1))
                              dragOffsetY += itemHeightPx
                            }
                          }
                        },
                      )
                    },
                )

                Spacer(modifier = Modifier.width(6.dp))

                // Accessible Up/Down buttons
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                  IconButton(
                    onClick = { onConfigChange(normalized.moveCard(index, index - 1)) },
                    enabled = index > 0,
                    modifier = Modifier.size(24.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.KeyboardArrowUp,
                      contentDescription = if (isArabic) "تحريك للأعلى" else "Move up",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  IconButton(
                    onClick = { onConfigChange(normalized.moveCard(index, index + 1)) },
                    enabled = index < orderedCards.lastIndex,
                    modifier = Modifier.size(24.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Default.KeyboardArrowDown,
                      contentDescription = if (isArabic) "تحريك للأسفل" else "Move down",
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                  text = homeCardDisplayTitle(cardId, isArabic),
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                  color = if (isVisible) {
                    MaterialTheme.colorScheme.onSurface
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.weight(1f),
                )

                Switch(
                  checked = isVisible,
                  onCheckedChange = {
                    onConfigChange(normalized.toggleCard(cardId))
                  },
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))

        OutlinedButton(
          onClick = { onConfigChange(HomeLayoutConfig()) },
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (isArabic) "استعادة الافتراضي" else "Reset Default",
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun DisplayModeOptionCard(
  selected: Boolean,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = if (selected) {
      MaterialTheme.colorScheme.primaryContainer
    } else {
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    },
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.outlineVariant
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = if (selected) {
          MaterialTheme.colorScheme.onPrimaryContainer
        } else {
          MaterialTheme.colorScheme.onSurface
        },
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = if (selected) {
          MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
        } else {
          MaterialTheme.colorScheme.onSurfaceVariant
        },
      )
    }
  }
}

internal fun homeCardDisplayTitle(cardId: HomeCardId, isArabic: Boolean): String = when (cardId) {
  HomeCardId.RAMADAN_HEADER -> if (isArabic) "بطاقة رمضان والإمساكية" else "Ramadan Header"
  HomeCardId.MOSQUE_QUIET_MODE -> if (isArabic) "الوضع الصامت للمسجد" else "Mosque Quiet Mode"
  HomeCardId.TODAY_HIJRI -> if (isArabic) "التاريخ الهجري اليوم" else "Today's Hijri Date"
  HomeCardId.DAILY_INSPIRATION -> if (isArabic) "إلهام اليوم (آية وحديث)" else "Daily Inspiration"
  HomeCardId.NIGHT_MILESTONES -> if (isArabic) "مواقيت الليل والضحى" else "Night & Sunnah Milestones"
  HomeCardId.PRIMARY_MOSQUE_IQAMAH -> if (isArabic) "إقامة المسجد المفضّل" else "Primary Mosque Iqamah"
  HomeCardId.FASTING_TRACKER -> if (isArabic) "متابعة الصيام" else "Fasting Tracker"
  HomeCardId.ISLAMIC_EVENTS -> if (isArabic) "المناسبات الإسلامية" else "Islamic Events"
}
