package com.f5vcv.vcvsms2cw

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.lifecycleScope
import androidx.preference.Preference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.SeekBarPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsFragment : PreferenceFragmentCompat() {

    // Use the canonical key from UserPreferences
    private val KEY_PLAYBACK_DELAY = UserPreferences.KEY_PLAYBACK_DELAY_MS

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        // Attach DataStore-backed PreferenceDataStore BEFORE inflating preferences
        preferenceManager.preferenceDataStore = DataStorePreferenceDataStore(requireContext())

        // Inflate preferences.xml (the Preference framework will now read/write DataStore)
        setPreferencesFromResource(R.xml.preferences, rootKey)

        // Wire the playback delay SeekBarPreference to keep the summary in sync
        val delayPref = findPreference<SeekBarPreference>(KEY_PLAYBACK_DELAY)
        if (delayPref != null) {
            // Initialize UI from DataStore (value restored by Preference framework, but update summary)
            lifecycleScope.launch(Dispatchers.IO) {
                try {
                    val ms = UserPreferences.getPlaybackDelayMs(requireContext()).first()
                    withContext(Dispatchers.Main) {
                        delayPref.value = ms.toInt()
                        delayPref.summary = formatSecondsSummary(ms)
                    }
                } catch (t: Throwable) {
                    Log.w("SettingsFragment", "Failed to load playback delay: ${t.message}", t)
                }
            }

            // Persist changes when user moves slider (Preference framework will write via DataStore bridge,
            // but update the summary here for immediate feedback)
            delayPref.setOnPreferenceChangeListener { pref, newValue ->
                val newMs = (newValue as? Int) ?: return@setOnPreferenceChangeListener false
                lifecycleScope.launch(Dispatchers.IO) {
                    try {
                        // Write to DataStore explicitly as a double-check (bridge already does this)
                        UserPreferences.setPlaybackDelayMs(requireContext(), newMs.toLong())
                        withContext(Dispatchers.Main) {
                            pref.summary = formatSecondsSummary(newMs.toLong())
                        }
                    } catch (t: Throwable) {
                        Log.w("SettingsFragment", "Failed to save playback delay: ${t.message}", t)
                    }
                }
                true
            }
        } else {
            Log.w("SettingsFragment", "Delay preference not found for key=$KEY_PLAYBACK_DELAY")
        }

        // Wire the "Access Notifications" helper preference to open system settings
        findPreference<Preference>("pref_access_notifications")?.setOnPreferenceClickListener {
            val enabled = NotificationManagerCompat.getEnabledListenerPackages(requireContext())
                .contains(requireContext().packageName)
            Log.d("SettingsFragment", "Notification listener enabled: $enabled")

            val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent.resolveActivity(requireContext().packageManager) != null) {
                startActivity(intent)
            } else {
                // Fallback to app details if the specific settings screen is not available
                val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.parse("package:${requireContext().packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(details)
            }
            true
        }
    }

    private fun formatSecondsSummary(ms: Long): String {
        val seconds = ms / 1000.0
        return String.format("%.1f seconds", seconds)
    }
}
