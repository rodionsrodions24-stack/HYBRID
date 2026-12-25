package com.hybridz.app.audio

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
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
    private var workerThread: Thread? = null

    fun startMonitoring() {
        if (isRunning.get()) return

        try {
            val sampleRate = 44100
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            if (minBuffer <= 0) return

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelConfig,
                audioFormat,
                minBuffer * 2
            )

            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return
            }

            audioRecord = recorder
            isRunning.set(true)
            recorder.startRecording()

            workerThread = Thread {
                val buffer = ShortArray(minBuffer)
                while (isRunning.get()) {
                    try {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read <= 0) break
                        val gain = (effects.voiceGain400 / 100f).coerceIn(0f, 4f)
                        for (i in 0 until read) {
                            val amplified = (buffer[i] * gain).toInt()
                            buffer[i] = amplified.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        }
                    } catch (_: Exception) {
                        break
                    }
                }
            }.apply {
                isDaemon = true
                start()
            }
        } catch (_: SecurityException) {
            stop()
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        isRunning.set(false)
        try {
            workerThread?.join(200)
        } catch (_: Exception) {
        }
        workerThread = null

        try {
            audioRecord?.stop()
        } catch (_: Exception) {
        }
        try {
            audioRecord?.release()
        } catch (_: Exception) {
        }
        audioRecord = null
    }
}
