package com.hybridz.app

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hybridz.app.audio.HybridzAudioEngine
import com.hybridz.app.model.Seat
import com.hybridz.app.model.VoiceRoom
import com.hybridz.app.model.sampleRooms

class MainActivity : ComponentActivity() {
    private val audioEngine = HybridzAudioEngine()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HYBRIDZApp(audioEngine)
        }
    }

    override fun onDestroy() {
        audioEngine.stop()
        super.onDestroy()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HYBRIDZApp(engine: HybridzAudioEngine) {
    val bgDark = Color(0xFF0B0D14)
    val cardDark = Color(0xFF151926)
    val accentCyan = Color(0xFF00E5FF)
    val accentPink = Color(0xFFFF2E93)

    var activeRoom by remember { mutableStateOf<VoiceRoom?>(null) }
    var micEnabled by remember { mutableStateOf(false) }
    var showMixer by remember { mutableStateOf(false) }
    var effects by remember { mutableStateOf(engine.effects) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            engine.startMonitoring()
            micEnabled = true
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accentCyan,
            secondary = accentPink,
            background = bgDark,
            surface = cardDark
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = bgDark
        ) {
            if (activeRoom == null) {
                LobbyScreen(
                    rooms = sampleRooms,
                    onJoinRoom = { room -> activeRoom = room }
                )
            } else {
                val room = activeRoom!!
                val seats = remember {
                    List(8) { idx ->
                        when (idx) {
                            0 -> Seat(0, room.hostName, isHost = true, isSpeaking = true)
                            1 -> Seat(1, "Me", isSpeaking = false)
                            else -> Seat(idx, null)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = room.title,
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${room.listenerCount} listening • ${effects.voiceGain400.toInt()}% Gain",
                                color = accentCyan,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = {
                            engine.stop()
                            micEnabled = false
                            activeRoom = null
                        }) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Leave", tint = accentPink)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(4),
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(seats) { seat ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (seat.userName != null) {
                                                Brush.linearGradient(listOf(accentCyan, accentPink))
                                            } else {
                                                Brush.linearGradient(listOf(cardDark, cardDark))
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (seat.userName != null) Icons.Default.Person else Icons.Default.Add,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = seat.userName ?: "Seat ${seat.index + 1}",
                                    color = Color.LightGray,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(cardDark)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                if (!micEnabled) {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    engine.stop()
                                    micEnabled = false
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (micEnabled) Icons.Default.Mic else Icons.Default.MicOff,
                                contentDescription = "Mic",
                                tint = if (micEnabled) accentCyan else Color.Gray
                            )
                        }

                        Button(
                            onClick = { showMixer = true },
                            colors = ButtonDefaults.buttonColors(containerColor = accentPink)
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("400% FX")
                        }
                    }
                }

                if (showMixer) {
                    ModalBottomSheet(
                        onDismissRequest = { showMixer = false },
                        containerColor = cardDark
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "HYBRIDZ Audio Mixer (400% Gain)",
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )

                            EffectSlider(
                                label = "Voice Gain (400% Max)",
                                valueText = "${effects.voiceGain400.toInt()}%",
                                value = effects.voiceGain400,
                                range = 0f..400f,
                                onChange = {
                                    effects = effects.copy(voiceGain400 = it)
                                    engine.effects = effects
                                }
                            )

                            EffectSlider(
                                label = "Vocal Clarity",
                                valueText = "${(effects.vocalBoost * 100).toInt()}%",
                                value = effects.vocalBoost,
                                range = 0f..1f,
                                onChange = {
                                    effects = effects.copy(vocalBoost = it)
                                    engine.effects = effects
                                }
                            )

                            EffectSlider(
                                label = "Bass Boost",
                                valueText = "${(effects.bassBoost * 100).toInt()}%",
                                value = effects.bassBoost,
                                range = 0f..1f,
                                onChange = {
                                    effects = effects.copy(bassBoost = it)
                                    engine.effects = effects
                                }
                            )

                            EffectSlider(
                                label = "Echo Mix",
                                valueText = "${(effects.echoMix * 100).toInt()}%",
                                value = effects.echoMix,
                                range = 0f..1f,
                                onChange = {
                                    effects = effects.copy(echoMix = it)
                                    engine.effects = effects
                                }
                            )

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EffectSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            Text(valueText, color = Color(0xFF00E5FF), style = MaterialTheme.typography.bodyMedium)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun LobbyScreen(
    rooms: List<VoiceRoom>,
    onJoinRoom: (VoiceRoom) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "HYBRIDZ",
            color = Color(0xFF00E5FF),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Live Voice Rooms • 400% DSP Engine",
            color = Color.Gray,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(rooms) { room ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJoinRoom(room) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151926)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(room.title, color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                "${room.hostName} • ${room.tag}",
                                color = Color.LightGray,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        AssistChip(
                            onClick = { onJoinRoom(room) },
                            label = { Text("${room.listenerCount}") }
                        )
                    }
                }
            }
        }
    }
}
