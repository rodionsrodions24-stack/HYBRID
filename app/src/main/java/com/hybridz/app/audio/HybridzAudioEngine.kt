
package com.hybridz.app.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow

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
        isRunning.set(true)

        workerThread = Thread {
            val sampleRate = 44100
            val channelIn = AudioFormat.CHANNEL_IN_MONO
            val channelOut = AudioFormat.CHANNEL_OUT_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT

            val minInBuffer = AudioRecord.getMinBufferSize(
                sampleRate, channelIn, audioFormat
            )
            val minOutBuffer = AudioTrack.getMinBufferSize(
                sampleRate, channelOut, audioFormat
            )

            if (minInBuffer <= 0 || minOutBuffer <= 0) {
                isRunning.set(false)
                return@Thread
            }

            val delaySamples = (sampleRate * 0.16f).toInt()
            val delayBuffer = FloatArray(delaySamples)
            var delayIndex = 0
            var lowState = 0f
            var prevInput = 0f
            var highState = 0f

            val bassAlpha =
                (2.0 * PI * 170f / sampleRate).toFloat()
                    .coerceIn(0.001f, 0.5f)

            val vocalAlpha =
                (2.0 * PI * 1350f / sampleRate).toFloat()
                    .coerceIn(0.001f, 0.5f)

            while (isRunning.get()) {
                val recorder = try {
                    AudioRecord(
                        MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                        sampleRate,
                        channelIn,
                        audioFormat,
                        minInBuffer * 2
                    )
                } catch (_: Exception) {
                    null
                }

                val track = try {
                    AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(
                                    AudioAttributes.USAGE_VOICE_COMMUNICATION
                                )
                                .setContentType(
                                    AudioAttributes.CONTENT_TYPE_SPEECH
                                )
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
                } catch (_: Exception) {
                    null
                }

                if (
                    recorder == null ||
                    recorder.state != AudioRecord.STATE_INITIALIZED ||
                    track == null ||
                    track.state != AudioTrack.STATE_INITIALIZED
                ) {
                    recorder?.release()
                    track?.release()
                    try { Thread.sleep(350) } catch (_: Exception) {}
                    continue
                }

                audioRecord = recorder
                audioTrack = track

                try {
                    recorder.startRecording()
                    track.play()
                } catch (_: Exception) {
                    releaseCurrent()
                    try { Thread.sleep(350) } catch (_: Exception) {}
                    continue
                }

                val buffer = ShortArray(minInBuffer)

                while (isRunning.get()) {
                    val read = try {
                        recorder.read(buffer, 0, buffer.size)
                    } catch (_: Exception) {
                        -1
                    }

                    if (read <= 0) break

                    val current = effects

                    val gainDb =
                        current.voiceGain400.coerceIn(0f, 1000f).toDouble()

                    val gain = 10.0.pow(gainDb / 20.0)

                    val bassAmt =
                        (current.bassBoost / 100f).coerceIn(0f, 1f) * 1.9f

                    val vocalAmt =
                        (current.vocalBoost / 100f).coerceIn(0f, 1f) * 1.6f

                    val echoAmt =
                        (current.echoMix / 100f).coerceIn(0f, 1f) * 0.55f

                    for (i in 0 until read) {
                        val sample = buffer[i].toFloat()

                        lowState += bassAlpha * (sample - lowState)

                        val hp = sample - prevInput +
                            (1f - vocalAlpha) * highState

                        prevInput = sample
                        highState = hp

                        val eqSample =
                            sample + (lowState * bassAmt) +
                            (hp * vocalAmt)

                        val delayed = delayBuffer[delayIndex]

                        val wetSample = eqSample + (delayed * echoAmt)

                        delayBuffer[delayIndex] =
                            (eqSample + delayed * 0.30f)
                                .coerceIn(-32768f, 32767f)

                        delayIndex = (delayIndex + 1) % delaySamples

                        val rawDrive =
                            (wetSample.toDouble() * gain) / 32768.0

                        val drive =
                            if (rawDrive.isFinite()) rawDrive else 1.0

                        val limited =
                            (drive / (1.0 + abs(drive)))
                                .coerceIn(-1.0, 1.0)

                        buffer[i] =
                            (limited * 32767.0).toInt().toShort()
                    }

                    try {
                        track.write(buffer, 0, read)
                    } catch (_: Exception) {
                        break
                    }
                }

                releaseCurrent()
            }
        }.apply {
            isDaemon = true
            start()
        }
    }

    private fun releaseCurrent() {
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioRecord?.release() } catch (_: Exception) {}
        audioRecord = null

        try { audioTrack?.stop() } catch (_: Exception) {}
        try { audioTrack?.release() } catch (_: Exception) {}
        audioTrack = null
    }

    fun stop() {
        isRunning.set(false)
        try { workerThread?.join(300) } catch (_: Exception) {}
        workerThread = null
        releaseCurrent()
    }
}
