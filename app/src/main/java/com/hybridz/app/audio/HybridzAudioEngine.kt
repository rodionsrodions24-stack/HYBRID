import kotlin.math.pow

// ...

val current = effects
// current.voiceGain400-നെ 0f..100f dB range ആയി കണക്കാക്കുന്നു
val gainDb = current.voiceGain400.coerceIn(0f, 100f)
val gain = 10.0.pow(gainDb / 20.0).toFloat()
val bassAmt = (current.bassBoost / 100f).coerceIn(0f, 1f) * 1.9f
val vocalAmt = (current.vocalBoost / 100f).coerceIn(0f, 1f) * 1.6f
val echoAmt = (current.echoMix / 100f).coerceIn(0f, 1f) * 0.55f

for (i in 0 until read) {
    val sample = buffer[i].toFloat()
    lowState += bassAlpha * (sample - lowState)
    val hp = sample - prevInput + (1f - vocalAlpha) * highState
    prevInput = sample
    highState = hp

    val eqSample = sample + (lowState * bassAmt) + (hp * vocalAmt)
    val delayed = delayBuffer[delayIndex]
    val wetSample = eqSample + (delayed * echoAmt)
    delayBuffer[delayIndex] = (eqSample + delayed * 0.30f).coerceIn(-32768f, 32767f)
    delayIndex = (delayIndex + 1) % delaySamples

    val drive = (wetSample * gain) / 32768f
    val limited = (drive / (1f + abs(drive))).coerceIn(-1f, 1f)
    buffer[i] = (limited * 32767f).toInt().toShort()
}
