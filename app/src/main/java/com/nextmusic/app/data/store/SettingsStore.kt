package com.nextmusic.app.data.store

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.nextmusic.app.domain.model.AudioQuality
import com.nextmusic.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.net.URLDecoder
import java.net.URLEncoder

private val Context.dataStore by preferencesDataStore("next_music_prefs")

class SettingsStore(private val context: android.content.Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val QUALITY = stringPreferencesKey("quality")
        val VOLUME = floatPreferencesKey("volume")
        val SLEEP_MINUTES = intPreferencesKey("sleep_minutes")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_NICK = stringPreferencesKey("user_nick")
        val SHOW_LYRICS = booleanPreferencesKey("show_lyrics")
        val OPENVERSE_SYNC_AT = longPreferencesKey("openverse_sync_at")

        // A set cannot preserve search recency. Keep the old key only for migration.
        val SEARCH_HISTORY_LEGACY = stringSetPreferencesKey("search_history")
        val SEARCH_HISTORY_ORDERED = stringPreferencesKey("search_history_ordered")
    }

    val theme: Flow<ThemeMode> = context.dataStore.data.map {
        runCatching { ThemeMode.valueOf(it[Keys.THEME] ?: "DARK") }.getOrDefault(ThemeMode.DARK)
    }
    val quality: Flow<AudioQuality> = context.dataStore.data.map {
        runCatching { AudioQuality.valueOf(it[Keys.QUALITY] ?: "NORMAL") }.getOrDefault(AudioQuality.NORMAL)
    }
    val volume: Flow<Float> = context.dataStore.data.map { it[Keys.VOLUME] ?: 1f }
    val sleepMinutes: Flow<Int> = context.dataStore.data.map { it[Keys.SLEEP_MINUTES] ?: 30 }
    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDING_DONE] ?: false }
    val userName: Flow<String> = context.dataStore.data.map { it[Keys.USER_NAME] ?: "" }
    val userNick: Flow<String> = context.dataStore.data.map { it[Keys.USER_NICK] ?: "" }
    val showLyrics: Flow<Boolean> = context.dataStore.data.map { it[Keys.SHOW_LYRICS] ?: false }
    val openverseSyncAt: Flow<Long> = context.dataStore.data.map { it[Keys.OPENVERSE_SYNC_AT] ?: 0L }
    val searchHistory: Flow<List<String>> = context.dataStore.data.map { preferences ->
        readHistory(preferences)
    }

    suspend fun setTheme(mode: ThemeMode) = edit { it[Keys.THEME] = mode.name }
    suspend fun setQuality(q: AudioQuality) = edit { it[Keys.QUALITY] = q.name }
    suspend fun setVolume(v: Float) = edit { it[Keys.VOLUME] = v.coerceIn(0f, 1f) }
    suspend fun setSleepMinutes(m: Int) = edit { it[Keys.SLEEP_MINUTES] = m }
    suspend fun setOnboardingDone(v: Boolean) = edit { it[Keys.ONBOARDING_DONE] = v }
    suspend fun setUserName(v: String) = edit { it[Keys.USER_NAME] = v }
    suspend fun setUserNick(v: String) = edit { it[Keys.USER_NICK] = v }
    suspend fun setShowLyrics(v: Boolean) = edit { it[Keys.SHOW_LYRICS] = v }
    suspend fun setOpenverseSyncAt(value: Long) = edit { it[Keys.OPENVERSE_SYNC_AT] = value }

    suspend fun addSearch(query: String) {
        val value = query.trim()
        if (value.isEmpty()) return
        edit { preferences ->
            val updated = (listOf(value) + readHistory(preferences).filterNot {
                it.equals(value, ignoreCase = true)
            }).take(8)
            preferences[Keys.SEARCH_HISTORY_ORDERED] = encodeHistory(updated)
            preferences.remove(Keys.SEARCH_HISTORY_LEGACY)
        }
    }

    suspend fun removeSearch(query: String) = edit { preferences ->
        val updated = readHistory(preferences).filterNot { it == query }
        if (updated.isEmpty()) {
            preferences.remove(Keys.SEARCH_HISTORY_ORDERED)
        } else {
            preferences[Keys.SEARCH_HISTORY_ORDERED] = encodeHistory(updated)
        }
        preferences.remove(Keys.SEARCH_HISTORY_LEGACY)
    }

    private fun readHistory(preferences: Preferences): List<String> {
        val ordered = preferences[Keys.SEARCH_HISTORY_ORDERED]
        if (ordered != null) return decodeHistory(ordered)
        // The original Set had no reliable order; sorting makes the legacy fallback stable.
        return preferences[Keys.SEARCH_HISTORY_LEGACY].orEmpty().sorted()
    }

    private fun encodeHistory(values: List<String>): String = values.joinToString("\n") {
        URLEncoder.encode(it, "UTF-8")
    }

    private fun decodeHistory(value: String): List<String> = value.split('\n')
        .filter { it.isNotEmpty() }
        .map { encoded ->
            runCatching { URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
        }

    private suspend fun edit(op: (MutablePreferences) -> Unit) {
        context.dataStore.edit { preferences -> op(preferences) }
    }
}
