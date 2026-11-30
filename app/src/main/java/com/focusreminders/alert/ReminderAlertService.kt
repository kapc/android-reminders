package com.focusreminders.alert

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.focusreminders.R
import com.focusreminders.alert.ReminderNotifications.ensureChannel
import com.focusreminders.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlertService : Service() {
    private var mediaPlayer: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var reminderId: Long = -1
    private var reminderTitle: String = ""
    private var alertSoundUri: String? = null

    private val stopRunnable = Runnable { stopAlert() }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_DISMISS) {
            stopAlert()
            return START_NOT_STICKY
        }

        reminderId = intent?.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L) ?: -1
        reminderTitle = intent?.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TITLE).orEmpty()
        alertSoundUri = intent?.getStringExtra(ReminderScheduler.EXTRA_ALERT_SOUND_URI)
        if (reminderId < 0) {
            stopSelf()
            return START_NOT_STICKY
        }

        acquireWakeLock()
        ensureChannel(this)
        val notification = buildForegroundNotification()
        startForeground(NOTIFICATION_ID, notification)

        startVibration()
        startAlarmSound(alertSoundUri)
        CoroutineScope(Dispatchers.IO).launch {
            val fromDb = AppDatabase.get(this@ReminderAlertService)
                .reminderDao()
                .getById(reminderId)
                ?.alertSoundUri
            if (fromDb != alertSoundUri) {
                alertSoundUri = fromDb
                handler.post { restartAlarmSound(fromDb) }
            }
        }
        launchFullScreen()

        handler.postDelayed(stopRunnable, ALERT_DURATION_MS)
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacks(stopRunnable)
        releasePlayers()
        releaseWakeLock()
        NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID)
        super.onDestroy()
    }

    private fun buildForegroundNotification(): Notification {
        val fullScreen = PendingIntent.getActivity(
            this,
            reminderId.toInt(),
            ReminderAlertActivity.intent(this, reminderId, reminderTitle),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val dismiss = PendingIntent.getService(
            this,
            (reminderId + 1000).toInt(),
            Intent(this, ReminderAlertService::class.java).setAction(ACTION_DISMISS).apply {
                putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, ReminderNotifications.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.alert_notification_title))
            .setContentText(reminderTitle)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText(reminderTitle)
                    .setBigContentTitle(getString(R.string.alert_notification_title)),
            )
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .addAction(0, getString(R.string.dismiss), dismiss)
            .build()
    }

    private fun launchFullScreen() {
        val activityIntent = ReminderAlertActivity.intent(this, reminderId, reminderTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(activityIntent)
    }

    private fun startAlarmSound(storedUri: String?) {
        val alarmUri = AlertSounds.playbackUri(this, storedUri)
        mediaPlayer = buildPlayer(alarmUri)
    }

    private fun restartAlarmSound(storedUri: String?) {
        mediaPlayer?.run {
            stop()
            release()
        }
        mediaPlayer = null
        startAlarmSound(storedUri)
    }

    private fun buildPlayer(alarmUri: Uri): MediaPlayer =
        MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            setDataSource(this@ReminderAlertService, alarmUri)
            isLooping = true
            setVolume(1f, 1f)
            prepare()
            start()
        }

    private fun startVibration() {
        val pattern = longArrayOf(0, 600, 200, 600, 200, 600)
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, 0)
        }
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "FocusReminders:AlertWakeLock",
        ).apply { acquire(ALERT_DURATION_MS + 5_000L) }
    }

    private fun releaseWakeLock() {
        wakeLock?.let {
            if (it.isHeld) it.release()
        }
        wakeLock = null
    }

    private fun releasePlayers() {
        mediaPlayer?.run {
            stop()
            release()
        }
        mediaPlayer = null
        stopVibration()
    }

    private fun stopVibration() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.cancel()
    }

    private fun stopAlert() {
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        private const val NOTIFICATION_ID = 9001
        private const val ALERT_DURATION_MS = 30_000L
        const val ACTION_DISMISS = "com.focusreminders.DISMISS_ALERT"

        fun dismiss(context: Context, reminderId: Long) {
            val intent = Intent(context, ReminderAlertService::class.java).apply {
                action = ACTION_DISMISS
                putExtra(ReminderScheduler.EXTRA_REMINDER_ID, reminderId)
            }
            context.startService(intent)
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        }
    }
}