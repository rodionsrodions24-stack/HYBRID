
package com.hybridz.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.hybridz.app.audio.AudioEffects
import com.hybridz.app.audio.HybridzAudioEngine

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val engine = try {
            HybridzAudioEngine()
        } catch (_: Exception) {
            null
        }

        setContent {
            var isMicOn by remember { mutableStateOf(false) }
            var gain by remember { mutableFloatStateOf(100f) }
            var statusText by remember { mutableStateOf("Ready") }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) {
                    try {
                        engine?.effects = AudioEffects(voiceGain400 = gain)
                        engine?.startMonitoring()
                        isMicOn = true
                        statusText = "Mic ON (${gain.toInt()}%)"
                    } catch (e: Exception) {
                        statusText = "Audio error: ${e.message}"
                    }
                } else {
                    statusText = "Mic permission denied"
                }
            }

            Surface(
                modifier = Modifier.fillMaxSize()
                    .background(Color(0xFF0D0F14)),
                color = Color(0xFF0D0F14)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "HYBRIDZ",
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(statusText, color = Color(0xFFB0B8C8))
                    Spacer(Modifier.height(24.dp))

                    Text("Gain: ${gain.toInt()}%", color = Color.White)

                    Slider(
                        value = gain,
                        onValueChange = {
                            gain = it
                            engine?.effects = engine?.effects?.copy(
                                voiceGain400 = it
                            ) ?: AudioEffects(voiceGain400 = it)
                        },
                        valueRange = 0f..400f
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (isMicOn) {
                                engine?.stop()
                                isMicOn = false
                                statusText = "Mic OFF"
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasPerm) {
                                    engine?.effects = AudioEffects(
                                        voiceGain400 = gain
                                    )
                                    engine?.startMonitoring()
                                    isMicOn = true
                                    statusText = "Mic ON (${gain.toInt()}%)"
                                } else {
                                    permissionLauncher.launch(
                                        Manifest.permission.RECORD_AUDIO
                                    )
                                }
                            }
                        }
                    ) {
                        Text(if (isMicOn) "Stop Mic" else "Start Mic")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
