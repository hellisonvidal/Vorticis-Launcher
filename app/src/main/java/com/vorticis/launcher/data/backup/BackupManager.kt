package com.vorticis.launcher.data.backup

import android.content.Context
import android.net.Uri
import com.vorticis.launcher.data.db.AppOverrideEntity
import com.vorticis.launcher.data.db.FolderEntity
import com.vorticis.launcher.data.db.LauncherDao
import com.vorticis.launcher.data.prefs.LauncherPreferencesRepository
import com.vorticis.launcher.model.LauncherPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class VorticisBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
    val preferences: LauncherPreferences = LauncherPreferences(),
    val folders: List<FolderEntity> = emptyList(),
    val appOverrides: List<AppOverrideEntity> = emptyList()
)

class BackupManager(
    private val context: Context,
    private val dao: LauncherDao,
    private val prefsRepo: LauncherPreferencesRepository
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun createBackupJson(): String = withContext(Dispatchers.IO) {
        val payload = VorticisBackupPayload(
            preferences = prefsRepo.getSnapshot(),
            folders = dao.getAllFolders(),
            appOverrides = dao.getAllAppOverrides()
        )
        json.encodeToString(payload)
    }

    suspend fun restoreFromBackupJson(rawJson: String): Result<VorticisBackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = json.decodeFromString<VorticisBackupPayload>(rawJson)
                prefsRepo.replaceAll(payload.preferences)
                dao.replaceBackupData(
                    folders = payload.folders,
                    overrides = payload.appOverrides
                )
                payload
            }
        }

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = createBackupJson()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(content.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Não foi possível abrir o arquivo de destino para escrita.")
        }
    }

    suspend fun importFromUri(uri: Uri): Result<VorticisBackupPayload> =
        withContext(Dispatchers.IO) {
            runCatching {
                val content = context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("Não foi possível ler o arquivo de backup selecionado.")
                restoreFromBackupJson(content).getOrThrow()
            }
        }
}
