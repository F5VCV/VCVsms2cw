package com.f5vcv.vcvsms2cw

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.f5vcv.vcvsms2cw.ui.theme.VCVsms2cwTheme
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val TAG = "MainActivity"

    private val requestMultiplePermissions =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val receiveSmsGranted = results[Manifest.permission.RECEIVE_SMS] == true
            val readSmsGranted = results[Manifest.permission.READ_SMS] == true
            val readContactsGranted = results[Manifest.permission.READ_CONTACTS] == true

            Log.d(TAG, "Permission results: RECEIVE_SMS=$receiveSmsGranted READ_SMS=$readSmsGranted READ_CONTACTS=$readContactsGranted")

            if (!readContactsGranted) {
                Log.d(TAG, "READ_CONTACTS not granted; contact lookups will use raw numbers")
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECEIVE_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECEIVE_SMS)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_SMS)
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.READ_CONTACTS)
        }

        if (needed.isNotEmpty()) {
            Log.d(TAG, "Launching permission request for: $needed")
            requestMultiplePermissions.launch(needed.toTypedArray())
        } else {
            Log.d(TAG, "All required permissions already granted")
        }

        // Quick test: set playback delay to 3000 ms (remove this after testing or wire up from Settings)
        lifecycleScope.launch {
            try {
                UserPreferences.setPlaybackDelayMs(this@MainActivity, 1500L)
                Log.d(TAG, "Test: playback delay set to 1500ms")
            } catch (e: Exception) {
                Log.w(TAG, "Failed to set test playback delay: ${e.message}")
            }
        }

        enableEdgeToEdge()
        setContent {
            VCVsms2cwTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainContent(modifier = Modifier.padding(innerPadding), onOpenSettings = {
                        val intent = Intent(this, SettingsActivity::class.java)
                        startActivity(intent)
                    })
                }
            }
        }
    }
}

@Composable
fun MainContent(modifier: Modifier = Modifier, onOpenSettings: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(onClick = onOpenSettings) {
                Text(text = "Settings")
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(text = "App ready. Use Settings to change WPM and tone frequency.")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainPreview() {
    VCVsms2cwTheme {
        MainContent(onOpenSettings = {})
    }
}
