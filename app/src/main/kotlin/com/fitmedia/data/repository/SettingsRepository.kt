package com.fitmedia.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.fitmedia.data.model.AppSettings
import com.fitmedia.data.model.OutputFormat
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {
    private object Keys {
        val DEFAULT_TARGET_MB = floatPreferencesKey("default_target_mb")
        val PREFERRED_FORMAT = stringPreferencesKey("preferred_format")
        val AUTO_CLEANUP_ENABLED = booleanPreferencesKey("auto_cleanup_enabled")
        val AUTO_CLEANUP_HOURS = intPreferencesKey("auto_cleanup_hours")
    }

    val settings: Flow<AppSettings> = dataStore.data.map { prefs ->
        AppSettings(
            defaultTargetMb = prefs[Keys.DEFAULT_TARGET_MB] ?: 20f,
            preferredFormat = prefs[Keys.PREFERRED_FORMAT]?.let {
                try { OutputFormat.valueOf(it) } catch (_: Exception) { OutputFormat.MP3 }
            } ?: OutputFormat.MP3,
            autoCleanupEnabled = prefs[Keys.AUTO_CLEANUP_ENABLED] ?: true,
            autoCleanupHours = prefs[Keys.AUTO_CLEANUP_HOURS] ?: 24
        )
    }

    suspend fun getDefaultTargetMb(): Float {
        var result = 20f
        dataStore.data.collect { prefs ->
            result = prefs[Keys.DEFAULT_TARGET_MB] ?: 20f
        }
        return result
    }
}
