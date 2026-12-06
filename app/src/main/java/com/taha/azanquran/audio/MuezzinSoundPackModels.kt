package com.taha.azanquran.audio

data class MuezzinSoundPackEntry(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val muezzinNameAr: String,
  val muezzinNameEn: String,
  val fileUrl: String,
  val sizeBytes: Long,
  val sha256: String,
  val isShortClip: Boolean = false,
  val bundledRawResName: String? = null,
)

data class MuezzinSoundPackManifest(
  val version: Int,
  val packs: List<MuezzinSoundPackEntry>,
)

data class DownloadedSoundPack(
  val id: String,
  val nameAr: String,
  val nameEn: String,
  val muezzinNameAr: String,
  val filePath: String,
  val sizeBytes: Long,
  val sha256: String,
  val isShortClip: Boolean,
)
