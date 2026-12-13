package com.mirafuel.ledger.settings

import android.content.Context
import android.content.SharedPreferences
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import com.mirafuel.ledger.maintenance.engine.ServiceInterval
import com.mirafuel.ledger.maintenance.engine.ServiceItem
import com.mirafuel.ledger.maintenance.engine.ServiceSchedule
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class Settings(
    val friendName: String = "Friend",
    val tankCapacityL: Double = 30.0,
    val autoEndDelaySec: Long = 300L,
    val rawRetentionDays: Int = 45,
    val keepScreenOn: Boolean = true,
    val autoConnect: Boolean = true,
    val maintenanceAlerts: Boolean = true,
    val odometerBaseKm: Double? = null,
    val odometerBaseMs: Long = 0L,
    val lastAdapterMac: String? = null,
    val lastAdapterName: String? = null,
    val lastAdapterTransport: BluetoothTransportType? = null,
    val serviceOverrides: Map<ServiceItem, ServiceInterval> = emptyMap(),
    val onboardingDone: Boolean = false
)

/**
 * Small preference store. SharedPreferences keeps the build free of extra dependencies;
 * every change is pushed to a StateFlow so Compose screens update instantly.
 */
@Singleton
class AppSettings @Inject constructor(@ApplicationContext context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("mira_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<Settings> = _state.asStateFlow()

    val current: Settings get() = _state.value

    private fun read(): Settings = Settings(
        friendName = prefs.getString(K_FRIEND, null) ?: "Friend",
        tankCapacityL = prefs.getFloat(K_TANK, 30f).toDouble(),
        autoEndDelaySec = prefs.getLong(K_AUTOEND, 300L),
        rawRetentionDays = prefs.getInt(K_RETENTION, 45),
        keepScreenOn = prefs.getBoolean(K_SCREEN, true),
        autoConnect = prefs.getBoolean(K_AUTOCONNECT, true),
        maintenanceAlerts = prefs.getBoolean(K_ALERTS, true),
        odometerBaseKm = if (prefs.contains(K_ODO)) prefs.getFloat(K_ODO, 0f).toDouble() else null,
        odometerBaseMs = prefs.getLong(K_ODO_MS, 0L),
        lastAdapterMac = prefs.getString(K_MAC, null),
        lastAdapterName = prefs.getString(K_NAME, null),
        lastAdapterTransport = prefs.getString(K_TRANSPORT, null)?.let { runCatching { BluetoothTransportType.valueOf(it) }.getOrNull() },
        serviceOverrides = ServiceSchedule.decodeOverrides(prefs.getString(K_SERVICE, null)),
        onboardingDone = prefs.getBoolean(K_ONBOARD, false)
    )

    fun update(block: (Settings) -> Settings) {
        val n = block(_state.value)
        prefs.edit().apply {
            putString(K_FRIEND, n.friendName)
            putFloat(K_TANK, n.tankCapacityL.toFloat())
            putLong(K_AUTOEND, n.autoEndDelaySec)
            putInt(K_RETENTION, n.rawRetentionDays)
            putBoolean(K_SCREEN, n.keepScreenOn)
            putBoolean(K_AUTOCONNECT, n.autoConnect)
            putBoolean(K_ALERTS, n.maintenanceAlerts)
            if (n.odometerBaseKm != null) putFloat(K_ODO, n.odometerBaseKm.toFloat()) else remove(K_ODO)
            putLong(K_ODO_MS, n.odometerBaseMs)
            if (n.lastAdapterMac != null) putString(K_MAC, n.lastAdapterMac) else remove(K_MAC)
            if (n.lastAdapterName != null) putString(K_NAME, n.lastAdapterName) else remove(K_NAME)
            if (n.lastAdapterTransport != null) putString(K_TRANSPORT, n.lastAdapterTransport.name) else remove(K_TRANSPORT)
            putString(K_SERVICE, ServiceSchedule.encodeOverrides(n.serviceOverrides))
            putBoolean(K_ONBOARD, n.onboardingDone)
        }.apply()
        _state.value = n
    }

    /** Records an odometer reading; future trips are added on top of it. */
    fun setOdometer(km: Double, atMs: Long = System.currentTimeMillis()) =
        update { it.copy(odometerBaseKm = km, odometerBaseMs = atMs) }

    private companion object {
        const val K_FRIEND = "friend_name"
        const val K_TANK = "tank_l"
        const val K_AUTOEND = "auto_end_s"
        const val K_RETENTION = "raw_retention_days"
        const val K_SCREEN = "keep_screen_on"
        const val K_AUTOCONNECT = "auto_connect"
        const val K_ALERTS = "maint_alerts"
        const val K_ODO = "odo_base_km"
        const val K_ODO_MS = "odo_base_ms"
        const val K_MAC = "last_mac"
        const val K_NAME = "last_name"
        const val K_TRANSPORT = "last_transport"
        const val K_SERVICE = "service_overrides"
        const val K_ONBOARD = "onboarding_done"
    }
}
