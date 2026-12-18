package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ApiConfig
import com.example.data.model.StaffSession
import com.example.data.model.ThemeModePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.posDataStore: DataStore<Preferences> by preferencesDataStore(name = "ene_pos_session")

class SessionStore(private val context: Context) {

    private object Keys {
        val STAFF_EMAIL = stringPreferencesKey("staff_email")
        val STAFF_STATUS = stringPreferencesKey("staff_status")
        val IS_AUTHENTICATED = booleanPreferencesKey("is_authenticated")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val API_URL_OVERRIDE = stringPreferencesKey("api_url_override")
        val LAST_SYNC_MS = longPreferencesKey("last_sync_ms")
    }

    val sessionFlow: Flow<StaffSession> = context.posDataStore.data.map { prefs ->
        StaffSession(
            email = prefs[Keys.STAFF_EMAIL].orEmpty(),
            status = prefs[Keys.STAFF_STATUS].orEmpty(),
            isAuthenticated = prefs[Keys.IS_AUTHENTICATED] ?: false
        )
    }

    val themeModeFlow: Flow<ThemeModePreference> = context.posDataStore.data.map { prefs ->
        ThemeModePreference.fromKey(prefs[Keys.THEME_MODE])
    }

    val apiUrlFlow: Flow<String> = context.posDataStore.data.map { prefs ->
        prefs[Keys.API_URL_OVERRIDE]?.takeIf { it.isNotBlank() } ?: ApiConfig.API_URL
    }

    val lastSyncFlow: Flow<Long> = context.posDataStore.data.map { prefs ->
        prefs[Keys.LAST_SYNC_MS] ?: 0L
    }

    suspend fun getActiveApiUrl(): String = apiUrlFlow.first()

    suspend fun saveSession(email: String, status: String) {
        context.posDataStore.edit { prefs ->
            prefs[Keys.STAFF_EMAIL] = email
            prefs[Keys.STAFF_STATUS] = status
            prefs[Keys.IS_AUTHENTICATED] = true
        }
    }

    suspend fun lockSession() {
        context.posDataStore.edit { prefs ->
            prefs[Keys.IS_AUTHENTICATED] = false
        }
    }

    suspend fun clearSession() {
        context.posDataStore.edit { prefs ->
            prefs.remove(Keys.STAFF_EMAIL)
            prefs.remove(Keys.STAFF_STATUS)
            prefs[Keys.IS_AUTHENTICATED] = false
        }
    }

    suspend fun setThemeMode(mode: ThemeModePreference) {
        context.posDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setApiUrlOverride(url: String) {
        context.posDataStore.edit { prefs ->
            val trimmed = url.trim()
            if (trimmed.isEmpty() || trimmed == ApiConfig.API_URL) {
                prefs.remove(Keys.API_URL_OVERRIDE)
            } else {
                prefs[Keys.API_URL_OVERRIDE] = trimmed
            }
        }
    }

    suspend fun recordLastSync(epochMs: Long) {
        context.posDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_MS] = epochMs
        }
    }
}
