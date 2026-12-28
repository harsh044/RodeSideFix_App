package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "roadside_fix_prefs")

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System"),
    LIGHT("light", "Light"),
    DARK("dark", "Night Shift");

    companion object {
        fun fromKey(value: String?): ThemeMode =
            entries.firstOrNull { it.key == value } ?: LIGHT
    }
}

class SessionPreferences(private val context: Context) {

    companion object {
        const val DEFAULT_BASE_URL = "https://road-side-fix.vercel.app/"
        private val KEY_ACCESS_TOKEN = stringPreferencesKey("access_token")
        private val KEY_REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        private val KEY_BASE_URL = stringPreferencesKey("api_base_url")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_LAST_LAT = doublePreferencesKey("last_lat")
        private val KEY_LAST_LNG = doublePreferencesKey("last_lng")

        fun normalizeBaseUrl(raw: String): String {
            var trimmed = raw.trim()
            if (trimmed.isEmpty()) return DEFAULT_BASE_URL
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                trimmed = "https://$trimmed"
            }
            if (!trimmed.endsWith("/")) {
                trimmed = "$trimmed/"
            }
            return trimmed
        }
    }

    val accessTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_ACCESS_TOKEN] }
    val refreshTokenFlow: Flow<String?> = context.dataStore.data.map { it[KEY_REFRESH_TOKEN] }
    val baseUrlFlow: Flow<String> = context.dataStore.data.map {
        normalizeBaseUrl(it[KEY_BASE_URL] ?: DEFAULT_BASE_URL)
    }
    //val themeModeFlow: Flow<ThemeMode> = context.dataStore.data.map {
    //    ThemeMode.fromKey(it[KEY_THEME_MODE])
    //}
    val lastCoordinatesFlow: Flow<Pair<Double, Double>?> = context.dataStore.data.map { prefs ->
        val lat = prefs[KEY_LAST_LAT]
        val lng = prefs[KEY_LAST_LNG]
        if (lat != null && lng != null) lat to lng else null
    }

    suspend fun getAccessToken(): String? = accessTokenFlow.first()
    suspend fun getRefreshToken(): String? = refreshTokenFlow.first()
    suspend fun getBaseUrl(): String = baseUrlFlow.first()

    suspend fun saveTokens(accessToken: String, refreshToken: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ACCESS_TOKEN] = accessToken
            prefs[KEY_REFRESH_TOKEN] = refreshToken
        }
    }

    suspend fun clearTokens() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_ACCESS_TOKEN)
            prefs.remove(KEY_REFRESH_TOKEN)
        }
    }

    suspend fun saveBaseUrl(url: String) {
        val normalized = normalizeBaseUrl(url)
        context.dataStore.edit { prefs ->
            prefs[KEY_BASE_URL] = normalized
        }
    }

//    suspend fun saveThemeMode(mode: ThemeMode) {
//        context.dataStore.edit { prefs ->
//            prefs[KEY_THEME_MODE] = mode.key
//        }
//    }

    suspend fun saveLastCoordinates(lat: Double, lng: Double) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_LAT] = lat
            prefs[KEY_LAST_LNG] = lng
        }
    }
}
