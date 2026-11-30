package com.taha.azanquran.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.data.cloud.GroupKhatmahRoom
import com.taha.azanquran.data.cloud.KhatmahJuzSlot
import com.taha.azanquran.data.cloud.KhatmahJuzState
import com.taha.azanquran.localization.GroupKhatmahCopy

@Composable
internal fun ActiveGroupKhatmahRoomCard(
  room: GroupKhatmahRoom,
  currentUid: String,
  copy: GroupKhatmahCopy,
  onCopyCode: () -> Unit,
  onShareInvite: () -> Unit,
  onRequestDelete: () -> Unit,
  onTapJuzSlot: (KhatmahJuzSlot) -> Unit,
) {
  val slots = remember(room.juzStatuses) { room.parsedSlots() }
  val isOwner = room.ownerId == currentUid
  val progressFraction = (room.completedCount / 30f).coerceIn(0f, 1f)

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("group_khatmah_active_room_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = room.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${room.roomCode} • ${copy.membersLabel(room.memberUids.size)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
          )
        }
        Row {
          IconButton(
            onClick = onCopyCode,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("group_khatmah_copy_code_btn"),
          ) {
            Icon(Icons.Default.ContentCopy, contentDescription = copy.copyCodeDesc)
          }
          IconButton(
            onClick = onShareInvite,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("group_khatmah_share_invite_btn"),
          ) {
            Icon(Icons.Default.Share, contentDescription = copy.shareInviteDesc)
          }
          if (isOwner) {
            IconButton(
              onClick = onRequestDelete,
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("group_khatmah_delete_room_btn"),
            ) {
              Icon(
                Icons.Default.DeleteOutline,
                contentDescription = copy.deleteRoomDesc,
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      LinearProgressIndicator(
        progress = { progressFraction },
        modifier = Modifier
          .fillMaxWidth()
          .height(8.dp)
          .clip(RoundedCornerShape(4.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = copy.progressLabel(room.completedCount),
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = copy.tapToClaimHint,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = Modifier
          .fillMaxWidth()
          .height(310.dp)
          .testTag("group_khatmah_juz_grid"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        items(slots, key = { it.juzNumber }) { slot ->
          val isMine = slot.uid == currentUid
          val bgColor = when (slot.status) {
            KhatmahJuzState.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
            KhatmahJuzState.CLAIMED -> if (isMine) {
              MaterialTheme.colorScheme.secondaryContainer
            } else {
              MaterialTheme.colorScheme.surfaceContainerHighest
            }
            KhatmahJuzState.AVAILABLE -> MaterialTheme.colorScheme.surface
          }
          val borderColor = when (slot.status) {
            KhatmahJuzState.COMPLETED -> MaterialTheme.colorScheme.primary
            KhatmahJuzState.CLAIMED -> if (isMine) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
            KhatmahJuzState.AVAILABLE -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
          }
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(12.dp))
              .clickable { onTapJuzSlot(slot) }
              .testTag("group_khatmah_juz_${slot.juzNumber}"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 3.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
              ) {
                Text(
                  text = "${slot.juzNumber}",
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = when (slot.status) {
                    KhatmahJuzState.COMPLETED -> MaterialTheme.colorScheme.primary
                    KhatmahJuzState.CLAIMED -> if (isMine) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface
                    KhatmahJuzState.AVAILABLE -> MaterialTheme.colorScheme.onSurface
                  },
                )
                if (slot.status == KhatmahJuzState.COMPLETED) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = copy.completedLabel,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                  )
                }
              }
              Text(
                text = when (slot.status) {
                  KhatmahJuzState.AVAILABLE -> copy.availableLabel
                  KhatmahJuzState.CLAIMED, KhatmahJuzState.COMPLETED -> slot.name.substringBefore(' ').ifBlank { copy.claimedLabel }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
internal fun GroupKhatmahDialogs(
  copy: GroupKhatmahCopy,
  actionSlot: KhatmahJuzSlot?,
  showDeleteDialog: Boolean,
  onDismissAction: () -> Unit,
  onMarkDone: (KhatmahJuzSlot) -> Unit,
  onRelease: (KhatmahJuzSlot) -> Unit,
  onDismissDelete: () -> Unit,
  onConfirmDelete: () -> Unit,
) {
  if (actionSlot != null) {
    AlertDialog(
      onDismissRequest = onDismissAction,
      title = { Text("${copy.juzWord} ${actionSlot.juzNumber}") },
      text = {
        Text(
          text = if (actionSlot.name.isNotBlank()) "${copy.claimedLabel}: ${actionSlot.name}" else copy.tapToClaimHint,
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        if (actionSlot.status != KhatmahJuzState.COMPLETED) {
          Button(
            onClick = { onMarkDone(actionSlot) },
            modifier = Modifier.testTag("group_khatmah_mark_done_btn"),
          ) {
            Text(copy.markDoneAction)
          }
        }
      },
      dismissButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TextButton(
            onClick = { onRelease(actionSlot) },
            modifier = Modifier.testTag("group_khatmah_release_btn"),
          ) {
            Text(copy.releaseAction)
          }
          TextButton(onClick = onDismissAction) {
            Text(copy.cancel)
          }
        }
      },
    )
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = onDismissDelete,
      title = { Text(copy.deleteConfirmTitle) },
      text = { Text(copy.deleteConfirmBody) },
      confirmButton = {
        Button(
          onClick = onConfirmDelete,
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("group_khatmah_confirm_delete_btn"),
        ) {
          Text(copy.deleteConfirmYes)
        }
      },
      dismissButton = {
        TextButton(onClick = onDismissDelete) {
          Text(copy.cancel)
        }
      },
    )
  }
}
