package com.hybridz.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI

data class AudioEffects(
    val voiceGain400: Float = 100f,
    val vocalBoost: Float = 0f, // 0f..100f
    val bassBoost: Float = 0f,  // 0f..100f
    val echoMix: Float = 0f     // 0f..100f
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

                // ~180ms echo delay buffer
                val delaySamples = (sampleRate * 0.18f).toInt().coerceAtLeast(1)
                val delayBuffer = FloatArray(delaySamples)
                var delayIndex = 0

                // Simple one-pole filters for Bass & Vocal presence
                var lowState = 0f
                var prevInput = 0f
                var highState = 0f

                val bassCutoff = 180f
                val bassAlpha = (2.0 * PI * bassCutoff / sampleRate).toFloat().coerceIn(0.001f, 0.5f)

                val vocalCutoff = 1200f
                val vocalAlpha = (2.0 * PI * vocalCutoff / sampleRate).toFloat().coerceIn(0.001f, 0.5f)

                while (isRunning.get()) {
                    try {
                        val read = recorder.read(buffer, 0, buffer.size)
                        if (read <= 0) break

                        val current = effects
                        val gain = (current.voiceGain400 / 100f).coerceIn(0f, 4f)
                        val bassAmt = (current.bassBoost / 100f).coerceIn(0f, 1f) * 1.8f
                        val vocalAmt = (current.vocalBoost / 100f).coerceIn(0f, 1f) * 1.5f
                        val echoAmt = (current.echoMix / 100f).coerceIn(0f, 1f) * 0.65f
                        val feedback = 0.35f

                        for (i in 0 until read) {
                            val sample = buffer[i].toFloat()

                            // Bass (low-pass)
                            lowState += bassAlpha * (sample - lowState)

                            // Vocal clarity (high-pass tilt)
                            val hp = sample - prevInput + (1f - vocalAlpha) * highState
                            prevInput = sample
                            highState = hp

                            val eqSample = sample + (lowState * bassAmt) + (hp * vocalAmt)

                            // Echo (circular delay)
                            val delayed = delayBuffer[delayIndex]
                            val wetSample = eqSample + (delayed * echoAmt)
                            delayBuffer[delayIndex] = (eqSample + delayed * feedback)
                                .coerceIn(-32768f, 32767f)
                            delayIndex = (delayIndex + 1) % delaySamples

                            val out = (wetSample * gain)
                                .coerceIn(Short.MIN_VALUE.toFloat(), Short.MAX_VALUE.toFloat())
                                .toInt()
                                .toShort()
                            buffer[i] = out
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
