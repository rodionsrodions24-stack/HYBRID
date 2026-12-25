package com.hybridz.app.audio

import android.annotation.SuppressLint
import android.media.*
import kotlinx.coroutines.*
import kotlin.math.tanh

data class AudioEffectsState(
    val voiceGain400: Float = 220f, // 0f..400f (%)
    val vocalBoost: Float = 0.65f,  // 0f..1f
    val bassBoost: Float = 0.55f,   // 0f..1f
    val echoMix: Float = 0.35f      // 0f..1f
)

class HybridzAudioEngine {
    private val sampleRate = 44100
    private val bufferSize = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT
    ).coerceAtLeast(2048)

    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var job: Job? = null

    @Volatile
    var effects = AudioEffectsState()

    @Volatile
    var isMicOn = false

    private val delaySamples = (sampleRate * 0.22).toInt()
    private val echoBuffer = FloatArray(delaySamples)
    private var echoIndex = 0

    private var lowPassState = 0f
    private var prevSample = 0f

    @SuppressLint("MissingPermission")
    fun startMonitoring() {
        if (job?.isActive == true) return

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            bufferSize
        )

        audioTrack = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufferSize)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioRecord?.startRecording()
        audioTrack?.play()
        isMicOn = true

        job = CoroutineScope(Dispatchers.IO).launch {
            val buffer = ShortArray(bufferSize / 2)
            while (isActive && isMicOn) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    processDsp(buffer, read)
                    audioTrack?.write(buffer, 0, read)
                }
            }
        }
    }

    private fun processDsp(samples: ShortArray, count: Int) {
        val fx = effects
        val gain = fx.voiceGain400 / 100f
        val bassAlpha = 0.08f
        val echoFeedback = 0.35f

        for (i in 0 until count) {
            val x = samples[i] / 32768f

            lowPassState += bassAlpha * (x - lowPassState)
            val bassComponent = lowPassState * (fx.bassBoost * 1.4f)

            val vocalComponent = (x - prevSample) * (fx.vocalBoost * 0.9f)
            prevSample = x

            val processed = x + bassComponent + vocalComponent

            val delayed = echoBuffer[echoIndex]
            val withEcho = processed + delayed * fx.echoMix
            echoBuffer[echoIndex] = processed + delayed * echoFeedback
            echoIndex = (echoIndex + 1) % delaySamples

            val boosted = tanh((withEcho * gain).toDouble()).toFloat()
            samples[i] = (boosted.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
        }
    }

    fun stop() {
        isMicOn = false
        job?.cancel()
        audioRecord?.stop()
        audioRecord?.release()
        audioTrack?.stop()
        audioTrack?.release()
        audioRecord = null
        audioTrack = null
    }
}
