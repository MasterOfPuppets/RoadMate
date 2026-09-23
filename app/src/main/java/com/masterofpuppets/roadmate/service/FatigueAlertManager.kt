package com.masterofpuppets.roadmate.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.core.app.NotificationCompat
import com.masterofpuppets.roadmate.MainActivity
import com.masterofpuppets.roadmate.R
import com.masterofpuppets.roadmate.core.Constants
import java.util.Locale

class FatigueAlertManager(
    private val context: Context
) : TextToSpeech.OnInitListener {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager =
            context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        vibratorManager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private var tts: TextToSpeech? = null
    private var isTtsReady = false

    var isAlertActive: Boolean = false
        private set

    init {
        createNotificationChannel()
        try {
            tts = TextToSpeech(context.applicationContext, this)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TextToSpeech", e)
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w(TAG, "US English is not supported for TTS, falling back to default")
                tts?.setLanguage(Locale.getDefault())
            }
            isTtsReady = true
        } else {
            Log.e(TAG, "TextToSpeech initialization failed with status: $status")
            isTtsReady = false
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                Constants.NOTIFICATION_CHANNEL_FATIGUE_ALERT,
                context.getString(R.string.notification_channel_fatigue_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_fatigue_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500, 200, 500)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun triggerAlert(
        continuousDrivingSeconds: Long,
        isVoiceEnabled: Boolean = true
    ) {
        isAlertActive = true

        val hours = (continuousDrivingSeconds / 3600).toInt()
        val displayHours = if (hours > 0) hours else 2
        val message = context.getString(R.string.fatigue_alert_message, displayHours)

        val mainIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_CONTENT,
            mainIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val restIntent = Intent(context, DrivingTrackingService::class.java).apply {
            action = Constants.ACTION_FORCE_REST
        }
        val restPendingIntent = PendingIntent.getService(
            context,
            REQUEST_CODE_REST,
            restIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, DrivingTrackingService::class.java).apply {
            action = Constants.ACTION_SNOOZE_FATIGUE_ALERT
        }
        val snoozePendingIntent = PendingIntent.getService(
            context,
            REQUEST_CODE_SNOOZE,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, DrivingTrackingService::class.java).apply {
            action = Constants.ACTION_DISMISS_FATIGUE_ALERT
        }
        val dismissPendingIntent = PendingIntent.getService(
            context,
            REQUEST_CODE_DISMISS,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, Constants.NOTIFICATION_CHANNEL_FATIGUE_ALERT)
            .setSmallIcon(R.drawable.placeholder)
            .setContentTitle(context.getString(R.string.fatigue_alert_critical_title))
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(R.drawable.placeholder, context.getString(R.string.action_force_rest), restPendingIntent)
            .addAction(R.drawable.placeholder, context.getString(R.string.action_snooze), snoozePendingIntent)
            .addAction(R.drawable.placeholder, context.getString(R.string.action_dismiss), dismissPendingIntent)
            .setVibrate(longArrayOf(0, 500, 200, 500, 200, 500))
            .build()

        notificationManager.notify(Constants.NOTIFICATION_ID_FATIGUE_ALERT, notification)

        // Vibration
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 500, 200, 500, 200, 500),
                        -1
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), -1)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error executing vibration alert", e)
        }

        // Voice Alert (TTS)
        if (isVoiceEnabled && isTtsReady) {
            try {
                val voicePrompt = context.getString(R.string.fatigue_voice_alert_prompt)
                tts?.speak(voicePrompt, TextToSpeech.QUEUE_FLUSH, null, TTS_UTTERANCE_ID)
            } catch (e: Exception) {
                Log.e(TAG, "Error playing TTS voice alert", e)
            }
        }
    }

    fun dismissAlert() {
        isAlertActive = false
        try {
            notificationManager.cancel(Constants.NOTIFICATION_ID_FATIGUE_ALERT)
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling fatigue notification", e)
        }
        try {
            vibrator?.cancel()
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling vibration", e)
        }
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping TTS", e)
        }
    }

    fun snoozeAlert(snoozeMinutes: Int = Constants.DEFAULT_SNOOZE_MINUTES) {
        Log.d(TAG, "Fatigue alert snoozed for $snoozeMinutes minutes")
        dismissAlert()
    }

    fun shutdown() {
        dismissAlert()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            Log.e(TAG, "Error shutting down TTS", e)
        }
        tts = null
        isTtsReady = false
    }

    companion object {
        private const val TAG = "FatigueAlertManager"
        private const val TTS_UTTERANCE_ID = "ROAD_MATE_FATIGUE_ALERT_TTS"
        private const val REQUEST_CODE_CONTENT = 2001
        private const val REQUEST_CODE_REST = 2002
        private const val REQUEST_CODE_SNOOZE = 2003
        private const val REQUEST_CODE_DISMISS = 2004
    }
}
