
package com.hybridz.app.audio

import android.media.AudioRecord
import android.media.AudioTrack
import java.util.concurrent.atomic.AtomicBoolean

data class AudioEffects(
    val voiceGain400: Float = 100f,
    val vocalBoost: Float = 0f,
    val bassBoost: Float = 0f,
    val echoMix: Float = 0f
)

class HybridzAudioEngine {

    var effects: AudioEffects = AudioEffects()

    private val isRunning = AtomicBoolean(false)

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var workerThread: Thread? = null

    // Hilo-safe mode:
    // Do not capture or play audio while Hilo owns the microphone.
    fun startMonitoring() {
        isRunning.set(false)
        releaseCurrent()
    }

    private fun releaseCurrent() {
        try {
            audioRecord?.stop()
        } catch (_: Exception) {}

        try {
            audioRecord?.release()
        } catch (_: Exception) {}

        audioRecord = null

        try {
            audioTrack?.stop()
        } catch (_: Exception) {}

        try {
            audioTrack?.release()
        } catch (_: Exception) {}

        audioTrack = null
    }

    fun stop() {
        isRunning.set(false)

        try {
            workerThread?.join(300)
        } catch (_: Exception) {}

        workerThread = null
        releaseCurrent()
    }
}
