package com.taha.azanquran.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taha.azanquran.data.cloud.GoogleAuthManager
import com.taha.azanquran.data.cloud.GoogleSignInResult
import com.taha.azanquran.data.cloud.GroupKhatmahRepository
import com.taha.azanquran.data.cloud.JuzActionType
import com.taha.azanquran.data.cloud.KhatmahJuzSlot
import com.taha.azanquran.data.cloud.KhatmahJuzState
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.GroupKhatmahCopy
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupKhatmahModalSheet(
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val copy = remember(language) { GroupKhatmahCopy.forLanguage(language) }
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val snackbarHostState = remember { SnackbarHostState() }

  val authFlow = remember(context) { GoogleAuthManager.observeAuthState(context) }
  val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = GoogleAuthManager.currentUser(context))
  val uid = currentUser?.uid.orEmpty()

  val roomsFlow = remember(uid, context) {
    if (uid.isBlank()) {
      flowOf(emptyList())
    } else {
      GroupKhatmahRepository.observeJoinedRooms(context, uid).catch {
        emit(emptyList())
      }
    }
  }
  val joinedRooms by roomsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

  var selectedRoomCode by remember { mutableStateOf<String?>(null) }
  LaunchedEffect(joinedRooms) {
    if (selectedRoomCode == null || joinedRooms.none { it.roomCode == selectedRoomCode }) {
      selectedRoomCode = joinedRooms.firstOrNull()?.roomCode
    }
  }

  val activeRoom = remember(joinedRooms, selectedRoomCode) {
    joinedRooms.firstOrNull { it.roomCode == selectedRoomCode } ?: joinedRooms.firstOrNull()
  }

  var roomTitleInput by remember { mutableStateOf("") }
  var joinCodeInput by remember { mutableStateOf("") }
  var isBusy by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }
  var selectedSlotForAction by remember { mutableStateOf<KhatmahJuzSlot?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    modifier = Modifier.testTag("group_khatmah_sheet"),
  ) {
    Box(modifier = Modifier.fillMaxWidth()) {
      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 640.dp)
          .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item(key = "header") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primaryContainer,
              modifier = Modifier.size(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = Icons.Default.Groups,
                  contentDescription = copy.title,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = copy.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
              )
              Text(
                text = copy.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        if (currentUser == null) {
          item(key = "auth_gate") {
            Card(
              shape = RoundedCornerShape(20.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
              ) {
                Text(
                  text = copy.signInPromptTitle,
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  textAlign = TextAlign.Center,
                )
                Text(
                  text = copy.signInPromptBody,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = {
                    if (isBusy) return@Button
                    isBusy = true
                    scope.launch {
                      when (val res = GoogleAuthManager.signInWithGoogle(context)) {
                        is GoogleSignInResult.Success -> Unit
                        is GoogleSignInResult.Cancelled -> Unit
                        is GoogleSignInResult.Error -> snackbarHostState.showSnackbar(res.message)
                      }
                      isBusy = false
                    }
                  },
                  enabled = !isBusy,
                  modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("group_khatmah_google_signin_button"),
                ) {
                  if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(Icons.AutoMirrored.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                  }
                  Spacer(Modifier.width(8.dp))
                  Text(copy.signInButton)
                }
              }
            }
          }
        } else {
          item(key = "create_join_card") {
            Card(
              shape = RoundedCornerShape(18.dp),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            ) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = copy.createRoomTitle,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = roomTitleInput,
                    onValueChange = { roomTitleInput = it.take(80) },
                    label = { Text(copy.roomNameLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .weight(1f)
                      .testTag("group_khatmah_create_title_input"),
                  )
                  Button(
                    onClick = {
                      if (isBusy) return@Button
                      isBusy = true
                      scope.launch {
                        val res = GroupKhatmahRepository.createRoom(context, roomTitleInput)
                        res.onSuccess { created ->
                          roomTitleInput = ""
                          selectedRoomCode = created.roomCode
                        }.onFailure { err ->
                          snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed to create room")
                        }
                        isBusy = false
                      }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("group_khatmah_create_button"),
                  ) {
                    Icon(Icons.Default.Add, contentDescription = copy.createButton, modifier = Modifier.size(18.dp))
                  }
                }

                Text(
                  text = copy.joinRoomLabel,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.secondary,
                )
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  OutlinedTextField(
                    value = joinCodeInput,
                    onValueChange = { joinCodeInput = GroupKhatmahRepository.normalizeRoomCode(it) },
                    label = { Text(copy.roomCodeHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                      .weight(1f)
                      .testTag("group_khatmah_join_code_input"),
                  )
                  FilledTonalButton(
                    onClick = {
                      if (isBusy) return@FilledTonalButton
                      isBusy = true
                      scope.launch {
                        val res = GroupKhatmahRepository.joinRoomByCode(context, joinCodeInput)
                        res.onSuccess { joined ->
                          joinCodeInput = ""
                          selectedRoomCode = joined.roomCode
                        }.onFailure { err ->
                          snackbarHostState.showSnackbar(err.localizedMessage ?: "Room not found")
                        }
                        isBusy = false
                      }
                    },
                    enabled = !isBusy && GroupKhatmahRepository.isValidRoomCode(joinCodeInput),
                    modifier = Modifier
                      .minimumInteractiveComponentSize()
                      .testTag("group_khatmah_join_button"),
                  ) {
                    Text(copy.joinButton)
                  }
                }
              }
            }
          }

          if (joinedRooms.isNotEmpty()) {
            item(key = "rooms_selector") {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = copy.yourRoomsLabel,
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  joinedRooms.forEach { room ->
                    FilterChip(
                      selected = activeRoom?.roomCode == room.roomCode,
                      onClick = { selectedRoomCode = room.roomCode },
                      label = {
                        Text(
                          text = "${room.title} (${room.completedCount}/30)",
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      },
                      modifier = Modifier.testTag("group_khatmah_room_chip_${room.roomCode}"),
                    )
                  }
                }
              }
            }
          } else {
            item(key = "empty_rooms") {
              Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
              ) {
                Text(
                  text = copy.noRoomsHint,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                )
              }
            }
          }

          if (activeRoom != null) {
            item(key = "active_room_${activeRoom.roomCode}") {
              ActiveGroupKhatmahRoomCard(
                room = activeRoom,
                currentUid = uid,
                copy = copy,
                onCopyCode = {
                  val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                  cb?.setPrimaryClip(ClipData.newPlainText("Khatmah Room Code", activeRoom.roomCode))
                  scope.launch { snackbarHostState.showSnackbar(copy.codeCopiedMsg) }
                },
                onShareInvite = {
                  val msg = copy.inviteShareTemplate(activeRoom.title, activeRoom.roomCode, activeRoom.completedCount)
                  val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, msg)
                  }
                  context.startActivity(Intent.createChooser(intent, copy.shareInviteDesc))
                },
                onRequestDelete = { showDeleteDialog = true },
                onTapJuzSlot = { slot ->
                  when (slot.status) {
                    KhatmahJuzState.AVAILABLE -> {
                      scope.launch {
                        GroupKhatmahRepository.updateJuzSlot(
                          context = context,
                          roomCode = activeRoom.roomCode,
                          juzNumber = slot.juzNumber,
                          action = JuzActionType.CLAIM,
                        ).onFailure { err ->
                          snackbarHostState.showSnackbar(err.localizedMessage ?: "Error updating Juz")
                        }
                      }
                    }
                    KhatmahJuzState.CLAIMED, KhatmahJuzState.COMPLETED -> {
                      if (slot.uid == uid || activeRoom.ownerId == uid) {
                        selectedSlotForAction = slot
                      } else {
                        scope.launch {
                          snackbarHostState.showSnackbar("${copy.juzWord} ${slot.juzNumber}: ${slot.name}")
                        }
                      }
                    }
                  }
                },
              )
            }
          }
        }
      }

      SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter),
      )
    }
  }

  val roomForAction = activeRoom
  if (roomForAction != null) {
    GroupKhatmahDialogs(
      copy = copy,
      actionSlot = selectedSlotForAction,
      showDeleteDialog = showDeleteDialog,
      onDismissAction = { selectedSlotForAction = null },
      onMarkDone = { slot ->
        selectedSlotForAction = null
        scope.launch {
          GroupKhatmahRepository.updateJuzSlot(
            context = context,
            roomCode = roomForAction.roomCode,
            juzNumber = slot.juzNumber,
            action = JuzActionType.COMPLETE,
          ).onFailure { err ->
            snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed")
          }
        }
      },
      onRelease = { slot ->
        selectedSlotForAction = null
        scope.launch {
          GroupKhatmahRepository.updateJuzSlot(
            context = context,
            roomCode = roomForAction.roomCode,
            juzNumber = slot.juzNumber,
            action = JuzActionType.RELEASE,
          ).onFailure { err ->
            snackbarHostState.showSnackbar(err.localizedMessage ?: "Failed")
          }
        }
      },
      onDismissDelete = { showDeleteDialog = false },
      onConfirmDelete = {
        val targetCode = roomForAction.roomCode
        showDeleteDialog = false
        scope.launch {
          GroupKhatmahRepository.deleteRoom(context, targetCode).onFailure { err ->
            snackbarHostState.showSnackbar(err.localizedMessage ?: "Delete failed")
          }
        }
      },
    )
  }
}
