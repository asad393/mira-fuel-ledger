package com.mirafuel.ledger.trips

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.mirafuel.ledger.MiraFuelApp
import com.mirafuel.ledger.R
import com.mirafuel.ledger.bluetooth.ObdConnectionManager
import com.mirafuel.ledger.gps.GpsTracker
import com.mirafuel.ledger.sensors.SensorRepository
import com.mirafuel.ledger.ui.MainActivity
import com.mirafuel.ledger.ui.Fmt
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TripTrackingService : LifecycleService() {

    @Inject lateinit var tripManager: TripManager
    @Inject lateinit var sensorRepository: SensorRepository
    @Inject lateinit var gpsTracker: GpsTracker
    @Inject lateinit var connectionManager: ObdConnectionManager

    private var pollingJob: Job? = null
    private var gpsJob: Job? = null
    private var reconnectJob: Job? = null
    private var latestGpsSpeedKmh: Double = 0.0
    private var wakeLock: PowerManager.WakeLock? = null
    private var lastNotificationUpdateMs = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_END_TRIP -> {
                lifecycleScope.launch {
                    tripManager.endTrip("Ended from notification")
                    stopTracking()
                    stopSelf()
                }
                return START_NOT_STICKY
            }
            else -> {
                startForegroundNotification(buildNotification("Starting trip…"))
                acquireWakeLock()
                startLoops()
            }
        }
        return START_STICKY
    }

    private fun buildNotification(text: String): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val endTrip = PendingIntent.getService(
            this, 2, Intent(this, TripTrackingService::class.java).setAction(ACTION_END_TRIP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, MiraFuelApp.CHANNEL_TRIP_TRACKING)
            .setContentTitle("Recording trip")
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_stat_mira)
            .setContentIntent(openApp)
            .addAction(0, "End trip", endTrip)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .build()
    }

    private fun startForegroundNotification(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateNotification(state: ActiveTripState) {
        val now = System.currentTimeMillis()
        if (now - lastNotificationUpdateMs < 5_000L) return
        lastNotificationUpdateMs = now
        val text = buildString {
            append(Fmt.km(state.distanceKm)).append(" · ")
            append(Fmt.litres(state.fuelConsumedLitres)).append(" · ")
            append(Fmt.rs(state.costPkr))
            if (state.engineState == EngineOperationalState.ECO_IDLE_AUTO_STOP) append(" · Eco Idle")
            if (state.isPaused) append(" · paused")
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        try {
            nm.notify(NOTIFICATION_ID, buildNotification(text))
        } catch (_: SecurityException) {
        }
    }

    private fun startLoops() {
        if (gpsJob == null) {
            gpsJob = lifecycleScope.launch {
                try {
                    gpsTracker.locationUpdates(intervalMs = 2000L)
                        .catch { /* location permission revoked or unavailable: OBD speed is the fallback */ }
                        .collect { point ->
                            latestGpsSpeedKmh = point.speedMps * 3.6
                            tripManager.onGpsPoint(point)
                        }
                } catch (_: SecurityException) {
                }
            }
        }

        if (pollingJob == null) {
            pollingJob = lifecycleScope.launch {
                tripManager.recoverActiveTripIfAny()
                var wasRecording = tripManager.activeState.value.isRecording
                while (isActive) {
                    val loopStart = System.currentTimeMillis()
                    val state = tripManager.activeState.value
                    maybeReconnect()
                    val snap = sensorRepository.pollOnce(tripId = state.tripId)
                    if (state.isRecording && !state.isPaused) {
                        tripManager.onSensorSnapshot(snap, latestGpsSpeedKmh)
                    }
                    val after = tripManager.activeState.value
                    if (after.isRecording) {
                        updateNotification(after)
                    } else if (wasRecording) {
                        // Trip auto-ended (parked / engine off): stop draining the battery.
                        stopTracking()
                        stopSelf()
                        break
                    }
                    wasRecording = after.isRecording
                    // Keep a steady ~1 Hz cycle regardless of how long the ELM327 took.
                    val elapsed = System.currentTimeMillis() - loopStart
                    delay((1000L - elapsed).coerceAtLeast(150L))
                }
            }
        }
    }

    /** Silent auto-reconnect to the last adapter without blocking the poll loop. */
    private fun maybeReconnect() {
        if (reconnectJob?.isActive == true) return
        reconnectJob = lifecycleScope.launch { connectionManager.ensureConnected() }
    }

    private fun acquireWakeLock() {
        if (wakeLock == null) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MiraFuelLedger::TripWakeLock").apply {
                acquire(4 * 60 * 60 * 1000L) // 4h safety cap
            }
        }
    }

    private fun stopTracking() {
        pollingJob?.cancel()
        gpsJob?.cancel()
        reconnectJob?.cancel()
        pollingJob = null
        gpsJob = null
        reconnectJob = null
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {}
        wakeLock = null
    }

    override fun onDestroy() {
        stopTracking()
        super.onDestroy()
    }

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.mirafuel.ledger.action.START_TRACKING"
        const val ACTION_STOP = "com.mirafuel.ledger.action.STOP_TRACKING"
        const val ACTION_END_TRIP = "com.mirafuel.ledger.action.END_TRIP"

        fun startService(context: Context) {
            val intent = Intent(context, TripTrackingService::class.java).apply { action = ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, TripTrackingService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }
    }
}
