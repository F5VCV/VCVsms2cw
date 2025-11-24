package com.f5vcv.vcvsms2cw

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private const val DATASTORE_NAME = "vcvsms2cw_prefs"

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = DATASTORE_NAME)

object UserPreferences {
    // Public string keys (single source of truth for Preference XML / fragments / DataStore bridge)
    const val KEY_MORSE_ENABLED = "morse_enabled"
    const val KEY_INCLUDE_SENDER = "include_sender"
    const val KEY_WPM = "wpm"
    const val KEY_TONE_FREQUENCY = "tone_frequency"
    const val KEY_PLAYBACK_DELAY_MS = "playback_delay_ms"

    // Internal PreferenceKey objects
    private val MORSE_ENABLED = booleanPreferencesKey(KEY_MORSE_ENABLED)
    private val INCLUDE_SENDER = booleanPreferencesKey(KEY_INCLUDE_SENDER)
    private val WPM = intPreferencesKey(KEY_WPM)
    private val TONE_FREQ = intPreferencesKey(KEY_TONE_FREQUENCY)
    private val PLAYBACK_DELAY_MS = longPreferencesKey(KEY_PLAYBACK_DELAY_MS)

    // Defaults
    private fun defaultWpm() = 20
    private fun defaultToneFrequency() = 600
    private fun defaultPlaybackDelayMs() = 2000L

    // Accessors returning Flows
    fun getMorseEnabled(context: Context): Flow<Boolean> {
        return context.dataStore.data.map { prefs ->
            prefs[MORSE_ENABLED] ?: false
        }
    }

    fun getIncludeSender(context: Context): Flow<Boolean> {
        return context.dataStore.data.map { prefs ->
            prefs[INCLUDE_SENDER] ?: false
        }
    }

    fun getWpm(context: Context): Flow<Int> {
        return context.dataStore.data.map { prefs ->
            prefs[WPM] ?: defaultWpm()
        }
    }

    fun getToneFrequency(context: Context): Flow<Int> {
        return context.dataStore.data.map { prefs ->
            prefs[TONE_FREQ] ?: defaultToneFrequency()
        }
    }

    fun getPlaybackDelayMs(context: Context): Flow<Long> {
        return context.dataStore.data.map { prefs ->
            prefs[PLAYBACK_DELAY_MS] ?: defaultPlaybackDelayMs()
        }
    }

    // Mutators
    suspend fun setPlaybackDelayMs(context: Context, valueMs: Long) {
        context.dataStore.edit { prefs ->
            prefs[PLAYBACK_DELAY_MS] = valueMs
        }
    }

    suspend fun setMorseEnabled(context: Context, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[MORSE_ENABLED] = enabled
        }
    }

    suspend fun setIncludeSender(context: Context, include: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[INCLUDE_SENDER] = include
        }
    }

    suspend fun setWpm(context: Context, wpm: Int) {
        context.dataStore.edit { prefs ->
            prefs[WPM] = wpm
        }
    }

    suspend fun setToneFrequency(context: Context, freq: Int) {
        context.dataStore.edit { prefs ->
            prefs[TONE_FREQ] = freq
        }
    }
}
