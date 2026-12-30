
package com.hybridz.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var isMicOn by remember { mutableStateOf(false) }
            var gain by remember { mutableFloatStateOf(100f) }
            var statusText by remember { mutableStateOf("Ready") }

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0D0F14)),
                color = Color(0xFF0D0F14)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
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
                        },
                        valueRange = 0f..400f
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            isMicOn = !isMicOn
                            statusText = if (isMicOn) {
                                "Hilo-safe mode ON — FX routing unavailable"
                            } else {
                                "Hilo-safe mode OFF"
                            }
                        }
                    ) {
                        Text(if (isMicOn) "Turn OFF" else "Hilo-safe mode ON")
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
