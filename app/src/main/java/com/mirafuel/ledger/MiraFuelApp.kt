package com.mirafuel.ledger

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class MiraFuelApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_TRIP_TRACKING,
                getString(R.string.notification_channel_trip),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_trip_desc)
                setShowBadge(false)
            }
            val alerts = NotificationChannel(
                CHANNEL_MAINTENANCE,
                "Maintenance alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Predictive-maintenance warnings and service reminders after a trip"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
            manager?.createNotificationChannel(alerts)
        }
    }

    companion object {
        const val CHANNEL_TRIP_TRACKING = "trip_tracking_channel"
        const val CHANNEL_MAINTENANCE = "maintenance_alerts"
    }
}
