package com.f5vcv.vcvsms2cw

import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.delay

class SmsNotificationListener : NotificationListenerService() {
    private val TAG = "SmsNotificationListener"

    // Messaging packages to monitor; extend or make configurable
    private val smsPackages = setOf(
        "com.google.android.apps.messaging",
        "com.android.messaging",
        "com.samsung.android.messaging",
        "com.microsoft.messaging",
        "com.oneplus.mms"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        try {
            // Synchronous canonical check (DataStore). If you prefer migration from SharedPreferences,
            // run that once at app startup; runtime path here reads only DataStore.
            if (!isMorseEnabledSync(applicationContext)) {
                Log.d(TAG, "Morse playback disabled by user; skipping notification handling")
                return
            }


            // Diagnostic logging for every posted notification
            Log.d(TAG, "NOTIF posted pkg=${sbn.packageName} key=${sbn.key} id=${sbn.id} tag=${sbn.tag} channel=${sbn.notification.channelId}")
            val extras = sbn.notification.extras
            val extrasTitle = extras.getString("android.title") ?: ""
            val extrasText = (extras.getCharSequence("android.text") ?: "").toString()
            Log.d(TAG, "  title=$extrasTitle text=$extrasText")

            val pkg = sbn.packageName ?: return

            // Optionally restrict to known messaging packages
            if (pkg !in smsPackages) {
                Log.d(TAG, "  skipping pkg not in smsPackages")
                return
            }

            // Ignore notifications without text
            if (extrasText.isBlank()) {
                Log.d(TAG, "  notification text blank; skipping")
                return
            }

            // Read user-configured delay synchronously (fallback default 2000 ms)
            val delayMs = try {
                runBlocking { UserPreferences.getPlaybackDelayMs(applicationContext).first() }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to read playback delay, using default: ${t.message}")
                2000L
            }

            Log.d(TAG, "  scheduling Morse playback after ${delayMs}ms")

            // Schedule playback after the delay on background coroutine
            CoroutineScope(Dispatchers.Default).launch {
                try {
                    if (delayMs > 0) delay(delayMs)

                    // Prefer the message saved by SmsReceiver to avoid race conditions
                    val saved = RecentSmsStore.takeRecent()
                    if (saved != null) {
                        Log.d(TAG, "  Playing saved SMS sender='${saved.sender}' body='${saved.body}' after delay")
                        playSavedMessageAsMorse(applicationContext, saved.sender, saved.body)
                    } else {
                        Log.d(TAG, "  No saved SMS; falling back to notification extras after delay")
                        playNotificationTextAsMorse(applicationContext, extrasTitle, extrasText)
                    }
                } catch (t: Throwable) {
                    Log.w(TAG, "Playback scheduling error: ${t.message}")
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "onNotificationPosted error: ${t.message}")
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Optional: stop playback when original notification is removed (not implemented)
    }

    // Synchronous DataStore read helper. Returns false on any error.
    private fun isMorseEnabledSync(context: Context): Boolean {
        return try {
            val value = runBlocking { UserPreferences.getMorseEnabled(context).first() }
            Log.d(TAG, "isMorseEnabledSync: DataStore value=$value")
            value
        } catch (t: Throwable) {
            Log.w(TAG, "isMorseEnabledSync failed: ${t.message}")
            false
        }
    }

    private suspend fun playSavedMessageAsMorse(context: Context, sender: String, body: String) {
        try {
            val includeSender = try { UserPreferences.getIncludeSender(context).first() } catch (e: Throwable) { true }
            val playSender: String? = if (includeSender) {
                try { ContactUtils.lookupDisplayName(context, sender) ?: sender } catch (e: Throwable) { sender }
            } else {
                null
            }

            val morseText = if (playSender.isNullOrBlank()) {
                MorseEncoder.encode(body)
            } else {
                MorseEncoder.encode(playSender) + " / " + MorseEncoder.encode(body)
            }

            val wpm = try { UserPreferences.getWpm(context).first() } catch (e: Throwable) { 20 }
            val freq = try { UserPreferences.getToneFrequency(context).first() } catch (e: Throwable) { 600 }

            try {
                MorsePlayer.playMorse(morseText, wpm = wpm, frequency = freq)
                Log.d(TAG, "  Played saved SMS as Morse")
            } catch (e: Throwable) {
                Log.w(TAG, "  Error playing saved SMS Morse: ${e.message}")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "playSavedMessageAsMorse error: ${t.message}")
        }
    }

    private suspend fun playNotificationTextAsMorse(context: Context, title: String, text: String) {
        try {
            val includeSender = try { UserPreferences.getIncludeSender(context).first() } catch (e: Throwable) { true }
            val senderText = if (includeSender) title else null

            val morseText = if (senderText.isNullOrBlank()) {
                MorseEncoder.encode(text)
            } else {
                MorseEncoder.encode(senderText) + " / " + MorseEncoder.encode(text)
            }

            val wpm = try { UserPreferences.getWpm(context).first() } catch (e: Throwable) { 20 }
            val freq = try { UserPreferences.getToneFrequency(context).first() } catch (e: Throwable) { 600 }

            try {
                MorsePlayer.playMorse(morseText, wpm = wpm, frequency = freq)
                Log.d(TAG, "  Played notification text as Morse")
            } catch (e: Throwable) {
                Log.w(TAG, "  Error playing notification Morse: ${e.message}")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "playNotificationTextAsMorse error: ${t.message}")
        }
    }
}
