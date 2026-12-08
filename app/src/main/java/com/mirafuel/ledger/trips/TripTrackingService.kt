package com.mirafuel.ledger.trips

import android.app.Notification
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
import com.mirafuel.ledger.gps.GpsTracker
import com.mirafuel.ledger.sensors.SensorRepository
import com.mirafuel.ledger.ui.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class TripTrackingService : LifecycleService() {

    @Inject lateinit var tripManager: TripManager
    @Inject lateinit var sensorRepository: SensorRepository
    @Inject lateinit var gpsTracker: GpsTracker

    private var pollingJob: Job? = null
    private var gpsJob: Job? = null
    private var latestGpsSpeedKmh: Double = 0.0
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_STOP -> {
                stopTracking()
                stopSelf()
                return START_NOT_STICKY
            }
            else -> {
                startForegroundNotification()
                acquireWakeLock()
                startLoops()
            }
        }
        return START_STICKY
    }

    private fun startForegroundNotification() {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification: Notification = NotificationCompat.Builder(this, MiraFuelApp.CHANNEL_TRIP_TRACKING)
            .setContentTitle("Mira Fuel Ledger")
            .setContentText("Recording OBD-II & GPS journey telemetry")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()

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

    private fun startLoops() {
        if (gpsJob == null) {
            gpsJob = lifecycleScope.launch {
                gpsTracker.locationUpdates(intervalMs = 2000L).collect { point ->
                    latestGpsSpeedKmh = point.speedMps * 3.6
                    tripManager.onGpsPoint(point)
                }
            }
        }

        if (pollingJob == null) {
            pollingJob = lifecycleScope.launch {
                tripManager.recoverActiveTripIfAny()
                while (isActive) {
                    val state = tripManager.activeState.value
                    val snap = sensorRepository.pollOnce(tripId = state.tripId)
                    if (state.isRecording && !state.isPaused) {
                        tripManager.onSensorSnapshot(snap, latestGpsSpeedKmh)
                    }
                    delay(1000L)
                }
            }
        }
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
        pollingJob = null
        gpsJob = null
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
