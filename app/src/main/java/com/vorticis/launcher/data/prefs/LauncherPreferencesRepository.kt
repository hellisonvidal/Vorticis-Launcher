package com.vorticis.launcher.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vorticis.launcher.model.LauncherPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "vorticis_launcher_prefs"
)

class LauncherPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val prefsJsonKey = stringPreferencesKey("launcher_preferences_json")

    val preferencesFlow: Flow<LauncherPreferences> = context.launcherDataStore.data.map { prefs ->
        val raw = prefs[prefsJsonKey]
        if (raw.isNullOrBlank()) {
            LauncherPreferences()
        } else {
            runCatching { json.decodeFromString<LauncherPreferences>(raw) }
                .getOrElse { LauncherPreferences() }
        }
    }

    suspend fun getSnapshot(): LauncherPreferences = preferencesFlow.first()

    suspend fun update(transform: (LauncherPreferences) -> LauncherPreferences) {
        context.launcherDataStore.edit { mutablePrefs ->
            val currentRaw = mutablePrefs[prefsJsonKey]
            val current = if (currentRaw.isNullOrBlank()) {
                LauncherPreferences()
            } else {
                runCatching { json.decodeFromString<LauncherPreferences>(currentRaw) }
                    .getOrElse { LauncherPreferences() }
            }
            val updated = transform(current)
            mutablePrefs[prefsJsonKey] = json.encodeToString(updated)
        }
    }

    suspend fun replaceAll(newPreferences: LauncherPreferences) {
        context.launcherDataStore.edit { mutablePrefs ->
            mutablePrefs[prefsJsonKey] = json.encodeToString(newPreferences)
        }
    }
}
