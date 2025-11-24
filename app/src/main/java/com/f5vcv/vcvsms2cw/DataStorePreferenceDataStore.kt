package com.f5vcv.vcvsms2cw

import android.content.Context
import androidx.preference.PreferenceDataStore
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first

class DataStorePreferenceDataStore(private val context: Context) : PreferenceDataStore() {

    override fun putBoolean(key: String?, value: Boolean) {
        if (key == null) return
        runBlocking {
            when (key) {
                UserPreferences.KEY_MORSE_ENABLED -> UserPreferences.setMorseEnabled(context, value)
                UserPreferences.KEY_INCLUDE_SENDER -> UserPreferences.setIncludeSender(context, value)
                else -> { }
            }
        }
    }

    override fun getBoolean(key: String?, defValue: Boolean): Boolean {
        if (key == null) return defValue
        return runBlocking {
            when (key) {
                UserPreferences.KEY_MORSE_ENABLED -> UserPreferences.getMorseEnabled(context).first()
                UserPreferences.KEY_INCLUDE_SENDER -> UserPreferences.getIncludeSender(context).first()
                else -> defValue
            }
        }
    }

    override fun putInt(key: String?, value: Int) {
        if (key == null) return
        runBlocking {
            when (key) {
                UserPreferences.KEY_WPM -> UserPreferences.setWpm(context, value)
                UserPreferences.KEY_TONE_FREQUENCY -> UserPreferences.setToneFrequency(context, value)
                UserPreferences.KEY_PLAYBACK_DELAY_MS -> UserPreferences.setPlaybackDelayMs(context, value.toLong())
                else -> { }
            }
        }
    }

    override fun getInt(key: String?, defValue: Int): Int {
        if (key == null) return defValue
        return runBlocking {
            when (key) {
                UserPreferences.KEY_WPM -> UserPreferences.getWpm(context).first()
                UserPreferences.KEY_TONE_FREQUENCY -> UserPreferences.getToneFrequency(context).first()
                UserPreferences.KEY_PLAYBACK_DELAY_MS -> UserPreferences.getPlaybackDelayMs(context).first().toInt()
                else -> defValue
            }
        }
    }

    override fun putLong(key: String?, value: Long) {
        if (key == null) return
        runBlocking {
            when (key) {
                UserPreferences.KEY_PLAYBACK_DELAY_MS -> UserPreferences.setPlaybackDelayMs(context, value)
                else -> { }
            }
        }
    }

    override fun getLong(key: String?, defValue: Long): Long {
        if (key == null) return defValue
        return runBlocking {
            when (key) {
                UserPreferences.KEY_PLAYBACK_DELAY_MS -> UserPreferences.getPlaybackDelayMs(context).first()
                else -> defValue
            }
        }
    }

    override fun putString(key: String?, value: String?) {
        if (key == null) return
        runBlocking {
            when (key) {
                else -> { }
            }
        }
    }

    override fun getString(key: String?, defValue: String?): String? {
        if (key == null) return defValue
        return runBlocking { defValue }
    }
}
