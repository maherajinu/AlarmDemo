package com.example.clockapp.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.clockapp.ClockApp
import com.example.clockapp.ClockMainActivity
import com.example.clockapp.R
import com.example.clockapp.data.repository.ClockRepository
import com.example.clockapp.scheduler.ClockScheduler
import com.example.clockapp.ui.ring.ClockRingActivity
import com.example.clockapp.util.ClockConstants
import com.example.clockapp.util.ClockTimeUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ClockForegroundService : Service() {

    companion object {
        private const val TAG = "ClockForegroundService"
        private const val AUTO_DISMISS_DELAY_MS = 10 * 60 * 1000L
    }

    @Inject
    lateinit var clockScheduler: ClockScheduler

    @Inject
    lateinit var clockRepository: ClockRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())

    private var currentAlarmId: Long = -1
    private var currentAlarmTitle: String = ""
    private var currentSnoozeMinutes: Int = 10
    private var isVibrationEnabled: Boolean = true

    private val autoDismissRunnable = Runnable {
        Log.d(TAG, "Alarm auto-dismiss timeout reached after 10 minutes")
        handleDismiss()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        acquireWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        when (intent.action) {
            ClockConstants.ACTION_ALARM_SNOOZE -> {
                handleSnooze()
                return START_NOT_STICKY
            }
            ClockConstants.ACTION_ALARM_DISMISS -> {
                handleDismiss()
                return START_NOT_STICKY
            }
            else -> {
                val alarmId = intent.getLongExtra(ClockConstants.EXTRA_ALARM_ID, -1L)
                val title = intent.getStringExtra(ClockConstants.EXTRA_ALARM_TITLE) ?: ""
                val hour = intent.getIntExtra(ClockConstants.EXTRA_ALARM_HOUR, 0)
                val minute = intent.getIntExtra(ClockConstants.EXTRA_ALARM_MINUTE, 0)
                val isSnooze = intent.getBooleanExtra(ClockConstants.EXTRA_IS_SNOOZE, false)
                val snoozeMinutes = intent.getIntExtra(ClockConstants.EXTRA_SNOOZE_MINUTES, 10)
                val isVibrate = intent.getBooleanExtra(ClockConstants.EXTRA_IS_VIBRATE, true)

                currentAlarmId = alarmId
                currentAlarmTitle = title
                currentSnoozeMinutes = snoozeMinutes
                isVibrationEnabled = isVibrate

                val notification = buildForegroundNotification(
                    alarmId = alarmId,
                    title = title,
                    hour = hour,
                    minute = minute,
                    isSnooze = isSnooze,
                    snoozeMinutes = snoozeMinutes,
                    isVibrate = isVibrate
                )

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        ClockConstants.ALARM_NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(ClockConstants.ALARM_NOTIFICATION_ID, notification)
                }

                startAudio()
                if (isVibrationEnabled) {
                    startVibration()
                }

                launchRingActivity(alarmId, title, hour, minute, isSnooze, snoozeMinutes, isVibrate)

                handler.removeCallbacks(autoDismissRunnable)
                handler.postDelayed(autoDismissRunnable, AUTO_DISMISS_DELAY_MS)
            }
        }

        return START_STICKY
    }

    private fun launchRingActivity(
        alarmId: Long,
        title: String,
        hour: Int,
        minute: Int,
        isSnooze: Boolean,
        snoozeMinutes: Int,
        isVibrate: Boolean
    ) {
        try {
            val ringIntent = Intent(this, ClockRingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
                putExtra(ClockConstants.EXTRA_ALARM_ID, alarmId)
                putExtra(ClockConstants.EXTRA_ALARM_TITLE, title)
                putExtra(ClockConstants.EXTRA_ALARM_HOUR, hour)
                putExtra(ClockConstants.EXTRA_ALARM_MINUTE, minute)
                putExtra(ClockConstants.EXTRA_IS_SNOOZE, isSnooze)
                putExtra(ClockConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                putExtra(ClockConstants.EXTRA_IS_VIBRATE, isVibrate)
            }
            startActivity(ringIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Could not start ClockRingActivity directly", e)
        }
    }

    private fun buildForegroundNotification(
        alarmId: Long,
        title: String,
        hour: Int,
        minute: Int,
        isSnooze: Boolean,
        snoozeMinutes: Int,
        isVibrate: Boolean
    ): Notification {
        val timeString = ClockTimeUtils.formatTime(hour, minute)
        val displayTitle = if (title.isNotBlank()) title else getString(R.string.str_clock_ringing)
        val contentText = if (isSnooze) {
            getString(R.string.str_clock_snoozed_desc, snoozeMinutes)
        } else {
            timeString
        }

        val fullScreenIntent = Intent(this, ClockRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ClockConstants.EXTRA_ALARM_ID, alarmId)
            putExtra(ClockConstants.EXTRA_ALARM_TITLE, title)
            putExtra(ClockConstants.EXTRA_ALARM_HOUR, hour)
            putExtra(ClockConstants.EXTRA_ALARM_MINUTE, minute)
            putExtra(ClockConstants.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(ClockConstants.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(ClockConstants.EXTRA_IS_VIBRATE, isVibrate)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarmId.toInt(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, ClockForegroundService::class.java).apply {
            action = ClockConstants.ACTION_ALARM_SNOOZE
        }
        val snoozePendingIntent = PendingIntent.getService(
            this,
            1,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, ClockForegroundService::class.java).apply {
            action = ClockConstants.ACTION_ALARM_DISMISS
        }
        val dismissPendingIntent = PendingIntent.getService(
            this,
            2,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, ClockApp.CLOCK_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.res_ic_alarm)
            .setContentTitle(displayTitle)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(R.drawable.res_ic_snooze, getString(R.string.str_clock_snooze), snoozePendingIntent)
            .addAction(R.drawable.res_ic_stop, getString(R.string.str_clock_stop), dismissPendingIntent)
            .build()
    }

    private fun handleSnooze() {
        Log.d(TAG, "Handling snooze for alarm $currentAlarmId")
        clockScheduler.scheduleSnooze(
            alarmId = currentAlarmId,
            title = currentAlarmTitle,
            snoozeMinutes = currentSnoozeMinutes,
            isVibrate = isVibrationEnabled
        )
        sendBroadcast(Intent(ClockConstants.ACTION_ALARM_DISMISS).setPackage(packageName))
        stopServiceInternal()
    }

    private fun handleDismiss() {
        Log.d(TAG, "Handling dismiss for alarm $currentAlarmId")
        val alarmId = currentAlarmId
        serviceScope.launch {
            if (alarmId > 0) {
                val alarm = clockRepository.getAlarmById(alarmId)
                if (alarm != null) {
                    if (alarm.repeatDays.isNotEmpty()) {
                        clockScheduler.scheduleAlarm(alarm)
                    } else {
                        clockRepository.setAlarmEnabled(alarmId, false)
                    }
                }
            }
        }
        sendBroadcast(Intent(ClockConstants.ACTION_ALARM_DISMISS).setPackage(packageName))
        stopServiceInternal()
    }

    private fun startAudio() {
        try {
            var alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            if (alertUri == null) {
                alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }
            if (alertUri == null) {
                alertUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            }

            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(this@ClockForegroundService, alertUri)
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                isLooping = true
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start media player", e)
        }
    }

    private fun startVibration() {
        try {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }

            val pattern = longArrayOf(0, 800, 500, 800, 500)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(pattern, 0)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start vibration", e)
        }
    }

    private fun acquireWakeLock() {
        try {
            val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
            wakeLock = powerManager?.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK,
                "ClockApp::AlarmWakeLock"
            )?.apply {
                acquire(AUTO_DISMISS_DELAY_MS)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to acquire wake lock", e)
        }
    }

    private fun releaseResources() {
        handler.removeCallbacks(autoDismissRunnable)
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing media player", e)
        }

        try {
            vibrator?.cancel()
            vibrator = null
        } catch (e: Exception) {
            Log.e(TAG, "Error cancelling vibration", e)
        }

        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
            wakeLock = null
        } catch (e: Exception) {
            Log.e(TAG, "Error releasing wake lock", e)
        }
    }

    private fun stopServiceInternal() {
        releaseResources()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        releaseResources()
        serviceScope.cancel()
    }
}
