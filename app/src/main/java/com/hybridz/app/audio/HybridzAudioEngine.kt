val current = effects
val gainDb = current.voiceGain400.coerceIn(0f, 1000f).toDouble()
val gain = 10.0.pow(gainDb / 20.0)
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

    val rawDrive = (wetSample.toDouble() * gain) / 32768.0
    val drive = if (rawDrive.isFinite()) rawDrive else 1.0
    val limited = (drive / (1.0 + kotlin.math.abs(drive))).coerceIn(-1.0, 1.0)
    buffer[i] = (limited * 32767.0).toInt().toShort()
}
