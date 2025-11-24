package com.f5vcv.vcvsms2cw

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.telephony.SmsMessage
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class SmsReceiver : BroadcastReceiver() {
    private val TAG = "SmsReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        try {
            val bundle = intent.extras ?: run {
                Log.d(TAG, "No extras in intent")
                return
            }

            val pdusArray = bundle.getParcelableArray("pdus") as? Array<*>
            val pdus = pdusArray ?: bundle.get("pdus") as? Array<*>
            val format = bundle.getString("format")

            if (pdus == null || pdus.isEmpty()) {
                Log.d(TAG, "No PDUs found")
                return
            }

            val messages = mutableListOf<SmsMessage>()
            for (pdu in pdus) {
                val bytes = pdu as? ByteArray ?: continue
                val msg = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    SmsMessage.createFromPdu(bytes, format)
                } else {
                    @Suppress("DEPRECATION")
                    SmsMessage.createFromPdu(bytes)
                }
                if (msg != null) messages.add(msg)
            }

            if (messages.isEmpty()) {
                Log.d(TAG, "No SMS messages parsed")
                return
            }

            val senderNumber = messages.first().originatingAddress ?: ""
            val messageBody = messages.joinToString(separator = "") { it.messageBody ?: "" }

            Log.d(TAG, "Parsed SMS from='$senderNumber' body='$messageBody'")

            // Use canonical DataStore value only
            val morseEnabled = isMorseEnabledSync(context)

            if (morseEnabled) {
                RecentSmsStore.save(senderNumber, messageBody)
                Log.d(TAG, "Morse enabled: saved SMS to RecentSmsStore and returning (no immediate play)")
                return
            }

            if (senderNumber.isBlank()) {
                Log.d(TAG, "Empty sender number; playing message body only")
                playUsingStoredSettings(context, messageBody, sender = null)
                return
            }

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val includeSender = try { UserPreferences.getIncludeSender(context).first() } catch (e: Throwable) { true }

                    if (!includeSender) {
                        playUsingStoredSettings(context, messageBody, sender = null)
                        return@launch
                    }

                    val display = try {
                        ContactUtils.lookupDisplayName(context, senderNumber) ?: senderNumber
                    } catch (e: Exception) {
                        Log.w(TAG, "Lookup exception, falling back to raw sender", e)
                        senderNumber
                    }

                    val finalDisplay = if (display.isBlank()) senderNumber else display
                    val morse = MorseEncoder.encode(finalDisplay) + " / " + MorseEncoder.encode(messageBody)

                    Log.d(TAG, "Morse to play: $morse")

                    val wpm = try { UserPreferences.getWpm(context).first() } catch (e: Throwable) { 20 }
                    val freq = try { UserPreferences.getToneFrequency(context).first() } catch (e: Throwable) { 600 }
                    withContext(Dispatchers.Default) {
                        try {
                            MorsePlayer.playMorse(morse, wpm = wpm, frequency = freq)
                        } catch (e: Exception) {
                            Log.w(TAG, "Error playing morse", e)
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "onReceive coroutine exception", e)
                    playUsingStoredSettings(context, messageBody, sender = null)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "onReceive exception", e)
        }
    }

    private fun playUsingStoredSettings(context: Context, messageBody: String, sender: String?) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val morseEnabled = try { UserPreferences.getMorseEnabled(context).first() } catch (e: Throwable) { false }
                if (!morseEnabled) {
                    Log.d(TAG, "Morse playback disabled by preference (fallback)")
                    return@launch
                }
                val wpm = try { UserPreferences.getWpm(context).first() } catch (e: Throwable) { 20 }
                val freq = try { UserPreferences.getToneFrequency(context).first() } catch (e: Throwable) { 600 }

                val morse = if (sender.isNullOrBlank()) {
                    MorseEncoder.encode(messageBody)
                } else {
                    MorseEncoder.encode(sender) + " / " + MorseEncoder.encode(messageBody)
                }

                try {
                    MorsePlayer.playMorse(morse, wpm = wpm, frequency = freq)
                } catch (e: Exception) {
                    Log.w(TAG, "Error playing morse (fallback)", e)
                }
            } catch (e: Exception) {
                Log.w(TAG, "playUsingStoredSettings exception", e)
                try {
                    val morse = if (sender.isNullOrBlank()) {
                        MorseEncoder.encode(messageBody)
                    } else {
                        MorseEncoder.encode(sender) + " / " + MorseEncoder.encode(messageBody)
                    }
                    MorsePlayer.playMorse(morse, wpm = 20, frequency = 800)
                } catch (ex: Exception) {
                    Log.w(TAG, "Final fallback play error", ex)
                }
            }
        }
    }

    // Local helper: synchronous DataStore read for morse_enabled
    private fun isMorseEnabledSync(context: Context): Boolean {
        return try {
            runBlocking { UserPreferences.getMorseEnabled(context).first() }
        } catch (t: Throwable) {
            Log.w(TAG, "isMorseEnabledSync failed: ${t.message}")
            false
        }
    }
}
