package com.hybridz.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.hybridz.app.MainActivity
import com.hybridz.app.audio.AudioEffects
import com.hybridz.app.audio.HybridzAudioEngine

class HybridzAudioService : Service() {

    private val engine = HybridzAudioEngine()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(101, buildNotification("HYBRIDZ FX Active"))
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
            }
            else -> {
                engine.effects = AudioEffects(
                    voiceGain400 = intent?.getFloatExtra(EXTRA_GAIN, 100f) ?: 100f,
                    vocalBoost = intent?.getFloatExtra(EXTRA_VOCAL, 0f) ?: 0f,
                    bassBoost = intent?.getFloatExtra(EXTRA_BASS, 0f) ?: 0f,
                    echoMix = intent?.getFloatExtra(EXTRA_ECHO, 0f) ?: 0f
                )
                engine.startMonitoring()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        engine.stop()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "HYBRIDZ Audio FX",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("HYBRIDZ")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "hybridz_fx_channel"
        const val ACTION_START = "com.hybridz.app.START_FX"
        const val ACTION_UPDATE_FX = "com.hybridz.app.UPDATE_FX"
        const val ACTION_STOP = "com.hybridz.app.STOP_FX"

        const val EXTRA_GAIN = "extra_gain"
        const val EXTRA_VOCAL = "extra_vocal"
        const val EXTRA_BASS = "extra_bass"
        const val EXTRA_ECHO = "extra_echo"
    }
}
