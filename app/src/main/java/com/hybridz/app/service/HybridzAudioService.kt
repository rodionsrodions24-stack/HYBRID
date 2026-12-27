package com.hybridz.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.hybridz.app.audio.AudioEffects
import com.hybridz.app.audio.HybridzAudioEngine

class HybridzAudioService : Service() {

    private val engine = HybridzAudioEngine()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                engine.stop()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE_FX -> {
                engine.effects = AudioEffects(
                    voiceGain400 = intent.getFloatExtra(EXTRA_GAIN, 100f),
                    vocalBoost = intent.getFloatExtra(EXTRA_VOCAL, 0f),
                    bassBoost = intent.getFloatExtra(EXTRA_BASS, 0f),
                    echoMix = intent.getFloatExtra(EXTRA_ECHO, 0f)
                )
                return START_STICKY
            }
            else -> {
                engine.effects = AudioEffects(
                    voiceGain400 = intent?.getFloatExtra(EXTRA_GAIN, 100f) ?: 100f,
                    vocalBoost = intent?.getFloatExtra(EXTRA_VOCAL, 0f) ?: 0f,
                    bassBoost = intent?.getFloatExtra(EXTRA_BASS, 0f) ?: 0f,
                    echoMix = intent?.getFloatExtra(EXTRA_ECHO, 0f) ?: 0f
                )

                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                engine.startMonitoring()
                return START_STICKY
            }
        }
    }

    override fun onDestroy() {
        engine.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("HYBRIDZ FX Active")
            .setContentText("Background audio engine running")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "HYBRIDZ Audio Engine",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "hybridz_audio_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.hybridz.app.action.START"
        const val ACTION_UPDATE_FX = "com.hybridz.app.action.UPDATE_FX"
        const val ACTION_STOP = "com.hybridz.app.action.STOP"

        const val EXTRA_GAIN = "extra_gain"
        const val EXTRA_VOCAL = "extra_vocal"
        const val EXTRA_BASS = "extra_bass"
        const val EXTRA_ECHO = "extra_echo"
    }
}
