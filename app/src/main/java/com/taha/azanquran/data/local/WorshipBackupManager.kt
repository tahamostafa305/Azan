package com.taha.azanquran.data.local

import android.content.Context
import android.net.Uri

/**
 * Compatibility facade delegating all backup/restore calls to [BackupRepository] (the single
 * [UnifiedBackupGateway] implementation) so local JSON, ZIP archives, and cloud sync share
 * one unified pipeline and mutual-exclusion lock without data conflicts.
 */
object WorshipBackupManager {

  fun gateway(context: Context): UnifiedBackupGateway = BackupRepository(context)

  suspend fun exportToJsonString(context: Context): String =
    BackupRepository(context).exportToJsonString()

  suspend fun exportToUri(context: Context, uri: Uri): Result<Unit> =
    BackupRepository(context).exportToJsonUri(uri)

  suspend fun importFromJsonString(context: Context, jsonText: String): Result<BackupRestoreSummary> =
    BackupRepository(context).importFromJsonString(jsonText)

  suspend fun importFromUri(context: Context, uri: Uri): Result<BackupRestoreSummary> =
    BackupRepository(context).importFromUri(uri)
}
