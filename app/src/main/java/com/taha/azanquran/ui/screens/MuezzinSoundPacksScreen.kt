package com.taha.azanquran.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taha.azanquran.audio.DownloadedSoundPack
import com.taha.azanquran.audio.MuezzinSoundPackEntry
import com.taha.azanquran.audio.MuezzinSoundPackManager
import com.taha.azanquran.domain.model.AdhanSound
import com.taha.azanquran.domain.model.AppLanguage
import com.taha.azanquran.localization.LocalAppStrings
import com.taha.azanquran.notifications.AzanNotificationHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MuezzinSoundPacksScreen(
  language: AppLanguage,
  onBack: () -> Unit,
  onNotifyStatus: (String) -> Unit = {},
) {
  val context = LocalContext.current
  val strings = LocalAppStrings.current
  val scope = rememberCoroutineScope()
  val isAr = language == AppLanguage.AR || language == AppLanguage.UR

  var isLoadingManifest by remember { mutableStateOf(false) }
  var manifestLoadFailed by remember { mutableStateOf(false) }
  var manifestPacks by remember { mutableStateOf<List<MuezzinSoundPackEntry>>(emptyList()) }
  var downloadedPacks by remember { mutableStateOf(MuezzinSoundPackManager.listDownloadedPacks(context)) }
  val downloadProgressMap = remember { mutableStateMapOf<String, Float>() }

  var playingBundledSound by remember { mutableStateOf<AdhanSound?>(null) }
  var playingDownloadedId by remember { mutableStateOf<String?>(null) }

  fun refreshDownloaded() {
    downloadedPacks = MuezzinSoundPackManager.listDownloadedPacks(context)
  }

  fun loadManifest() {
    scope.launch {
      isLoadingManifest = true
      manifestLoadFailed = false
      val result = MuezzinSoundPackManager.fetchManifest(context)
      isLoadingManifest = false
      result.onSuccess { manifest ->
        manifestPacks = manifest.packs
        manifestLoadFailed = false
      }.onFailure {
        manifestLoadFailed = true
      }
      refreshDownloaded()
    }
  }

  LaunchedEffect(Unit) {
    loadManifest()
  }

  DisposableEffect(Unit) {
    onDispose {
      AzanNotificationHelper.stopPreview()
    }
  }

  val downloadedById = remember(downloadedPacks) {
    downloadedPacks.associateBy { it.id }
  }

  Scaffold(
    modifier = Modifier.testTag("muezzin_sound_packs_screen"),
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = if (isAr) "أصوات المؤذنين" else "Muezzin Sound Packs",
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = {
              AzanNotificationHelper.stopPreview()
              onBack()
            },
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("muezzin_packs_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = if (isAr) "رجوع" else "Back",
            )
          }
        },
        actions = {
          IconButton(
            onClick = { loadManifest() },
            enabled = !isLoadingManifest,
            modifier = Modifier
              .minimumInteractiveComponentSize()
              .testTag("muezzin_packs_refresh_button"),
          ) {
            if (isLoadingManifest) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = if (isAr) "تحديث القائمة" else "Refresh list",
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 680.dp)
          .fillMaxSize()
          .testTag("muezzin_packs_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        // Section 1: Bundled Sounds (always 100% offline)
        item(key = "header_bundled") {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.GraphicEq,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
              )
              Text(
                text = if (isAr) "الأصوات المدمجة (تعمل بدون إنترنت)" else "Bundled Sounds (100% Offline)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = if (isAr) {
                "متوفرة دائماً داخل التطبيق دون الحاجة لاتصال بالإنترنت."
              } else {
                "Always available offline inside the app."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        items(
          items = AdhanSound.entries,
          key = { "bundled_${it.key}" },
        ) { sound ->
          val isPlaying = playingBundledSound == sound
          val isShortClip = sound == AdhanSound.TWO_TAKBEERS || sound == AdhanSound.SOFT_TAKBIR
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("bundled_sound_card_${sound.key.lowercase()}"),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = strings.soundLabel(sound),
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  SoundTypeBadge(isShortClip = isShortClip, isAr = isAr)
                  Text(
                    text = strings.soundMetaLabel(sound),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              Spacer(Modifier.width(8.dp))
              FilledTonalButton(
                onClick = {
                  if (isPlaying) {
                    AzanNotificationHelper.stopPreview()
                    playingBundledSound = null
                  } else {
                    playingDownloadedId = null
                    playingBundledSound = sound
                    AzanNotificationHelper.previewSound(
                      context = context,
                      sound = sound,
                      volumePercent = 100,
                    ) {
                      if (playingBundledSound == sound) {
                        playingBundledSound = null
                      }
                    }
                  }
                },
                modifier = Modifier.testTag("bundled_preview_${sound.key.lowercase()}"),
              ) {
                Icon(
                  imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  text = if (isPlaying) strings.stopSound else strings.previewSound,
                  maxLines = 1,
                )
              }
            }
          }
        }

        // Section 2: Downloadable Packs
        item(key = "header_downloadable") {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Spacer(Modifier.height(6.dp))
            HorizontalDivider()
            Spacer(Modifier.height(4.dp))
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
                  imageVector = Icons.Default.CloudDownload,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = if (isAr) "حزم الأصوات القابلة للتنزيل" else "Downloadable Sound Packs",
                  style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              OutlinedButton(
                onClick = { loadManifest() },
                enabled = !isLoadingManifest,
                modifier = Modifier.testTag("muezzin_packs_section_refresh_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isAr) "تحديث" else "Refresh")
              }
            }
            Text(
              text = if (isAr) {
                "يتم التحقق من سلامة كل ملف عبر بصمة SHA-256 قبل حفظه، وتظهر الأصوات المحمّلة تلقائياً في خيارات كل صلاة."
              } else {
                "Every pack is verified with SHA-256 before saving. Downloaded packs automatically appear in each prayer's sound picker."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (isLoadingManifest && manifestPacks.isEmpty()) {
          item(key = "manifest_loading") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                Text(
                  text = if (isAr) "جاري تحميل قائمة أصوات المؤذنين..." else "Loading muezzin sound pack catalog...",
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        }

        if (manifestLoadFailed) {
          item(key = "manifest_offline_notice") {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
              ),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("muezzin_packs_offline_banner"),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.CloudOff,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSecondaryContainer,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isAr) {
                      "تعذر الوصول إلى حزم الأصوات عبر الإنترنت"
                    } else {
                      "Downloadable catalog is currently unreachable"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                  Text(
                    text = if (isAr) {
                      "جميع الأصوات المدمجة والمحمّلة مسبقاً تعمل بشكل طبيعي بدون إنترنت."
                    } else {
                      "All bundled and previously downloaded sounds continue working 100% offline."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                  )
                }
              }
            }
          }
        }

        // If offline and user already has downloaded packs not in manifestPacks, show them
        val extraOfflineDownloaded = downloadedPacks.filter { dl ->
          manifestPacks.none { it.id == dl.id }
        }
        if (extraOfflineDownloaded.isNotEmpty()) {
          items(
            items = extraOfflineDownloaded,
            key = { "offline_dl_${it.id}" },
          ) { pack ->
            DownloadedOnlyPackCard(
              pack = pack,
              isAr = isAr,
              isPlaying = playingDownloadedId == pack.id,
              onTogglePreview = {
                if (playingDownloadedId == pack.id) {
                  AzanNotificationHelper.stopPreview()
                  playingDownloadedId = null
                } else {
                  playingBundledSound = null
                  playingDownloadedId = pack.id
                  AzanNotificationHelper.previewCustomUri(
                    context = context,
                    uriString = MuezzinSoundPackManager.fileUriFor(pack),
                    volumePercent = 100,
                  ) {
                    if (playingDownloadedId == pack.id) {
                      playingDownloadedId = null
                    }
                  }
                }
              },
              onDelete = {
                if (playingDownloadedId == pack.id) {
                  AzanNotificationHelper.stopPreview()
                  playingDownloadedId = null
                }
                MuezzinSoundPackManager.deletePack(context, pack.id)
                refreshDownloaded()
                onNotifyStatus(
                  if (isAr) "تم حذف الصوت: ${pack.nameAr}" else "Deleted pack: ${pack.nameEn}",
                )
              },
            )
          }
        }

        items(
          items = manifestPacks,
          key = { "manifest_${it.id}" },
        ) { entry ->
          val downloaded = downloadedById[entry.id]
          val progress = downloadProgressMap[entry.id]
          val isPlaying = playingDownloadedId == entry.id

          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("downloadable_pack_card_${entry.id}"),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
              ) {
                Column(
                  modifier = Modifier.weight(1f),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = if (isAr) entry.nameAr else entry.nameEn,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = if (isAr) entry.muezzinNameAr else entry.muezzinNameEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                if (downloaded != null) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = if (isAr) "تم التنزيل" else "Downloaded",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                SoundTypeBadge(isShortClip = entry.isShortClip, isAr = isAr)
                Text(
                  text = MuezzinSoundPackManager.formatFileSize(entry.sizeBytes, isArabic = isAr),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!entry.bundledRawResName.isNullOrBlank()) {
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                  ) {
                    Text(
                      text = if (isAr) "مدمج أيضاً" else "Also bundled",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
              }

              if (progress != null) {
                LinearProgressIndicator(
                  progress = { progress.coerceIn(0f, 1f) },
                  modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pack_download_progress_${entry.id}"),
                )
              }

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                if (downloaded == null) {
                  FilledTonalButton(
                    onClick = {
                      if (downloadProgressMap.containsKey(entry.id)) return@FilledTonalButton
                      downloadProgressMap[entry.id] = 0f
                      scope.launch {
                        val res = MuezzinSoundPackManager.downloadAndVerifyPack(
                          context = context,
                          entry = entry,
                          onProgress = { pct -> downloadProgressMap[entry.id] = pct },
                        )
                        downloadProgressMap.remove(entry.id)
                        res.onSuccess {
                          refreshDownloaded()
                          onNotifyStatus(
                            if (isAr) {
                              "تم تنزيل الصوت والتحقق منه: ${entry.nameAr}"
                            } else {
                              "Downloaded & verified: ${entry.nameEn}"
                            },
                          )
                        }.onFailure {
                          onNotifyStatus(
                            if (isAr) {
                              "فشل تنزيل أو التحقق من الصوت: ${entry.nameAr}"
                            } else {
                              "Download or SHA-256 verification failed: ${entry.nameEn}"
                            },
                          )
                        }
                      }
                    },
                    enabled = progress == null,
                    modifier = Modifier
                      .weight(1f)
                      .testTag("pack_download_button_${entry.id}"),
                  ) {
                    Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = if (progress != null) {
                        if (isAr) "جاري التنزيل..." else "Downloading..."
                      } else {
                        if (isAr) "تنزيل" else "Download"
                      },
                    )
                  }
                } else {
                  FilledTonalButton(
                    onClick = {
                      if (isPlaying) {
                        AzanNotificationHelper.stopPreview()
                        playingDownloadedId = null
                      } else {
                        playingBundledSound = null
                        playingDownloadedId = entry.id
                        AzanNotificationHelper.previewCustomUri(
                          context = context,
                          uriString = MuezzinSoundPackManager.fileUriFor(downloaded),
                          volumePercent = 100,
                        ) {
                          if (playingDownloadedId == entry.id) {
                            playingDownloadedId = null
                          }
                        }
                      }
                    },
                    modifier = Modifier
                      .weight(1f)
                      .testTag("pack_preview_button_${entry.id}"),
                  ) {
                    Icon(
                      imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPlaying) strings.stopSound else strings.previewSound)
                  }
                  OutlinedButton(
                    onClick = {
                      if (playingDownloadedId == entry.id) {
                        AzanNotificationHelper.stopPreview()
                        playingDownloadedId = null
                      }
                      MuezzinSoundPackManager.deletePack(context, entry.id)
                      refreshDownloaded()
                      onNotifyStatus(
                        if (isAr) "تم حذف الصوت: ${entry.nameAr}" else "Deleted pack: ${entry.nameEn}",
                      )
                    },
                    modifier = Modifier.testTag("pack_delete_button_${entry.id}"),
                  ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAr) "حذف" else "Delete")
                  }
                }
              }
            }
          }
        }

        item(key = "bottom_spacer") {
          Spacer(Modifier.height(24.dp))
        }
      }
    }
  }
}

@Composable
private fun DownloadedOnlyPackCard(
  pack: DownloadedSoundPack,
  isAr: Boolean,
  isPlaying: Boolean,
  onTogglePreview: () -> Unit,
  onDelete: () -> Unit,
) {
  val strings = LocalAppStrings.current
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("downloaded_pack_card_${pack.id}"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = if (isAr) pack.nameAr else pack.nameEn,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        SoundTypeBadge(isShortClip = pack.isShortClip, isAr = isAr)
        Text(
          text = MuezzinSoundPackManager.formatFileSize(pack.sizeBytes, isArabic = isAr),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilledTonalButton(
          onClick = onTogglePreview,
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (isPlaying) strings.stopSound else strings.previewSound)
        }
        OutlinedButton(onClick = onDelete) {
          Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (isAr) "حذف" else "Delete")
        }
      }
    }
  }
}

@Composable
private fun SoundTypeBadge(
  isShortClip: Boolean,
  isAr: Boolean,
) {
  val containerColor = if (isShortClip) {
    MaterialTheme.colorScheme.tertiaryContainer
  } else {
    MaterialTheme.colorScheme.primaryContainer
  }
  val contentColor = if (isShortClip) {
    MaterialTheme.colorScheme.onTertiaryContainer
  } else {
    MaterialTheme.colorScheme.onPrimaryContainer
  }
  Surface(
    shape = RoundedCornerShape(50),
    color = containerColor,
  ) {
    Text(
      text = if (isShortClip) {
        if (isAr) "مقطع قصير" else "Short Clip"
      } else {
        if (isAr) "أذان كامل" else "Full Azan"
      },
      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
      color = contentColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
    )
  }
}
