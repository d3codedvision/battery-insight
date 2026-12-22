package app.batteryinsight.telemetry

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import app.batteryinsight.BatteryInsightApp
import app.batteryinsight.R
import app.batteryinsight.data.PluggedType
import app.batteryinsight.data.ScreenState
import app.batteryinsight.data.SessionType
import app.batteryinsight.estimate.RuntimeEstimator
import app.batteryinsight.session.SessionBoundary
import app.batteryinsight.session.SessionDetector
import app.batteryinsight.session.SessionKind
import app.batteryinsight.session.recoverSessions
import app.batteryinsight.ui.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Foreground service that turns raw battery/screen broadcasts into persisted [app.batteryinsight.data.BatterySample]
 * rows and, via [SessionDetector], into [app.batteryinsight.data.Session] rows. Not required for live display
 * (see [batteryReadingFlow]) — only for history and session-based estimates to exist.
 */
class MonitoringService : LifecycleService() {
    private val app get() = application as BatteryInsightApp
    private lateinit var reader: BatteryReader
    private val detector = SessionDetector()
    private val prefs by lazy { getSharedPreferences("monitoring", MODE_PRIVATE) }
    private var receiverRegistered = false

    private var activeSessionId: Long? = null
    private var activeSessionType: SessionType? = null
    private var chargeCounterBaselineMicroAh: Int? = null
    private var alarmNotifiedThisSession = false

    private var screenState: ScreenState = ScreenState.UNKNOWN
    private var screenStateSinceElapsed: Long = SystemClock.elapsedRealtime()
    private var screenOnAccumMs: Long = 0
    private var screenOffAccumMs: Long = 0

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_BATTERY_CHANGED -> onBatteryChanged(intent)
                Intent.ACTION_SCREEN_ON -> onScreenChanged(ScreenState.ON)
                Intent.ACTION_SCREEN_OFF -> onScreenChanged(ScreenState.OFF)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        reader = BatteryReader(this)
        createNotificationChannels()
        startForeground(NOTIFICATION_ID_MONITORING, buildMonitoringNotification())
        // Recover first: registering delivers the current battery state at once, which would
        // otherwise open a second session beside the one left over from the last run.
        lifecycleScope.launch {
            recover()
            ContextCompat.registerReceiver(
                this@MonitoringService,
                receiver,
                IntentFilter().apply {
                    addAction(Intent.ACTION_BATTERY_CHANGED)
                    addAction(Intent.ACTION_SCREEN_ON)
                    addAction(Intent.ACTION_SCREEN_OFF)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }
    }

    private suspend fun recover() {
        val battery = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        val plugged = reader.read(battery, screenState).pluggedType != PluggedType.NONE
        val (session, samples) = recoverSessions(app.repository, plugged, System.currentTimeMillis(), SystemClock.elapsedRealtime())
            ?: return
        detector.resume(plugged)
        activeSessionId = session.id
        activeSessionType = session.type
        // Without the saved baseline the session still continues, it just reports no charge amount.
        chargeCounterBaselineMicroAh = prefs.getInt(BASELINE_MICRO_AH, 0)
            .takeIf { prefs.getLong(BASELINE_SESSION_ID, -1) == session.id && prefs.contains(BASELINE_MICRO_AH) }
        screenOnAccumMs = RuntimeEstimator.screenTimeMillis(samples, ScreenState.ON)
        screenOffAccumMs = RuntimeEstimator.screenTimeMillis(samples, ScreenState.OFF)
        screenStateSinceElapsed = SystemClock.elapsedRealtime()
    }

    override fun onDestroy() {
        if (receiverRegistered) unregisterReceiver(receiver)
        super.onDestroy()
    }

    private fun onScreenChanged(newState: ScreenState) {
        accumulateScreenTime(SystemClock.elapsedRealtime())
        screenState = newState
    }

    private fun accumulateScreenTime(nowElapsed: Long) {
        val delta = nowElapsed - screenStateSinceElapsed
        if (delta > 0) {
            when (screenState) {
                ScreenState.ON -> screenOnAccumMs += delta
                ScreenState.OFF -> screenOffAccumMs += delta
                ScreenState.UNKNOWN -> Unit
            }
        }
        screenStateSinceElapsed = nowElapsed
    }

    private fun onBatteryChanged(intent: Intent) {
        val sample = reader.read(intent, screenState)
        lifecycleScope.launch {
            when (val boundary = detector.onSample(sample.elapsedRealtimeMillis, sample.levelPercent, sample.pluggedType != PluggedType.NONE)) {
                is SessionBoundary.Started -> openSession(boundary.kind, sample)
                is SessionBoundary.Transitioned -> {
                    closeSession(sample)
                    openSession(boundary.startedKind, sample)
                }
                null -> Unit
            }
            // After the boundary handling, so a new session owns its first sample and can be resumed.
            app.repository.recordSample(sample.copy(sessionId = activeSessionId))

            maybeNotifyAlarm(sample.levelPercent, sample.pluggedType != PluggedType.NONE)
        }
    }

    private suspend fun openSession(kind: SessionKind, sample: app.batteryinsight.data.BatterySample) {
        val type = if (kind == SessionKind.CHARGING) SessionType.CHARGING else SessionType.DISCHARGING
        activeSessionType = type
        activeSessionId = app.repository.startSession(type, sample.timestampMillis, sample.levelPercent)
        chargeCounterBaselineMicroAh = reader.chargeCounterMicroAh()
        prefs.edit {
            putLong(BASELINE_SESSION_ID, activeSessionId!!)
            chargeCounterBaselineMicroAh?.let { putInt(BASELINE_MICRO_AH, it) } ?: remove(BASELINE_MICRO_AH)
        }
        alarmNotifiedThisSession = false
        screenOnAccumMs = 0
        screenOffAccumMs = 0
        screenStateSinceElapsed = sample.elapsedRealtimeMillis
    }

    private suspend fun closeSession(sample: app.batteryinsight.data.BatterySample) {
        val id = activeSessionId ?: return
        val type = activeSessionType ?: return
        accumulateScreenTime(sample.elapsedRealtimeMillis)
        val baseline = chargeCounterBaselineMicroAh
        val current = reader.chargeCounterMicroAh()
        val deltaMah = if (baseline != null && current != null) (current - baseline) / 1000.0 else null
        val chargeAdded = if (type == SessionType.CHARGING) deltaMah?.let { if (it > 0) it else null } else null
        val chargeRemoved = if (type == SessionType.DISCHARGING) deltaMah?.let { if (it < 0) -it else null } else null

        // Session start level is read back from the DAO's active-session row by the caller in a full
        // implementation; here we only have the end level, so the estimator runs in the repository using
        // whatever start level was recorded when the session opened.
        app.repository.endSession(
            id = id,
            type = type,
            endTimeMillis = sample.timestampMillis,
            startLevel = app.repository.activeSession().first()?.startLevel ?: sample.levelPercent,
            endLevel = sample.levelPercent,
            chargeAddedMah = chargeAdded,
            chargeRemovedMah = chargeRemoved,
            screenOnMs = screenOnAccumMs,
            screenOffMs = screenOffAccumMs,
            designCapacityMah = app.settingsRepository.settings.first().designCapacityMah,
        )
        activeSessionId = null
        activeSessionType = null
    }

    private suspend fun maybeNotifyAlarm(levelPercent: Int, plugged: Boolean) {
        if (!plugged) {
            alarmNotifiedThisSession = false
            return
        }
        if (alarmNotifiedThisSession) return
        val settings = app.settingsRepository.settings.first()
        if (!settings.chargeAlarmEnabled) return
        if (levelPercent < settings.targetPercent) return
        alarmNotifiedThisSession = true
        postAlarmNotification(settings.targetPercent)
    }

    private fun postAlarmNotification(targetPercent: Int) {
        val manager = getSystemService(NotificationManager::class.java)
        val contentIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(this, CHANNEL_ALARM)
            .setSmallIcon(R.drawable.ic_notifications_active)
            .setColor(0xFF2E7D32.toInt())
            .setContentTitle(getString(R.string.charge_target_reached_title))
            .setContentText(getString(R.string.monitoring_notification_text))
            .setContentIntent(contentIntent)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID_ALARM, notification)
    }

    private fun buildMonitoringNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_MONITORING)
            .setSmallIcon(R.drawable.ic_bolt)
            .setColor(0xFF00695C.toInt())
            .setContentTitle(getString(R.string.monitoring_notification_title))
            .setContentText(getString(R.string.monitoring_notification_text))
            .setOngoing(true)
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_MONITORING, getString(R.string.notification_channel_monitoring), NotificationManager.IMPORTANCE_MIN),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ALARM, getString(R.string.notification_channel_alarm), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    companion object {
        private const val BASELINE_SESSION_ID = "baseline_session_id"
        private const val BASELINE_MICRO_AH = "baseline_micro_ah"
        private const val CHANNEL_MONITORING = "monitoring"
        private const val CHANNEL_ALARM = "charge_alarm"
        private const val NOTIFICATION_ID_MONITORING = 1
        private const val NOTIFICATION_ID_ALARM = 2

        fun start(context: Context) {
            ContextCompat.startForegroundService(context, Intent(context, MonitoringService::class.java))
        }
    }
}
