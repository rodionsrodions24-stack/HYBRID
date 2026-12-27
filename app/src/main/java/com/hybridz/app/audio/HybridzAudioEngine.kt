package com.hybridz.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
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
    private var audioTrack: AudioTrack? = null
    private var workerThread: Thread? = null

    fun startMonitoring() {
        if (isRunning.get()) return

        try {
            val sampleRate = 44100
            val channelIn = AudioFormat.CHANNEL_IN_MONO
            val channelOut = AudioFormat.CHANNEL_OUT_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT

            val minInBuffer = AudioRecord.getMinBufferSize(sampleRate, channelIn, audioFormat)
            val minOutBuffer = AudioTrack.getMinBufferSize(sampleRate, channelOut, audioFormat)
            if (minInBuffer <= 0 || minOutBuffer <= 0) return

            val recorder = AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                channelIn,
                audioFormat,
                minInBuffer * 2
            )
            if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder.release()
                return
            }

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(audioFormat)
                        .setSampleRate(sampleRate)
                        .setChannelMask(channelOut)
                        .build()
                )
                .setBufferSizeInBytes(minOutBuffer * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                recorder.release()
                return
            }

            audioRecord = recorder
            audioTrack = track
            isRunning.set(true)

            recorder.startRecording()
            track.play()

            workerThread = Thread {
                val buffer = ShortArray(minInBuffer)
                while (isRunning.get()) {
                    try {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read <= 0) break
                        val gain = (effects.voiceGain400 / 100f).coerceIn(0f, 4f)
                        for (i in 0 until read) {
                            val amplified = (buffer[i] * gain).toInt()
                            buffer[i] = amplified
                                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                .toShort()
                        }
                        track.write(buffer, 0, read)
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

        try {
            audioTrack?.stop()
        } catch (_: Exception) {
        }
        try {
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }
}
