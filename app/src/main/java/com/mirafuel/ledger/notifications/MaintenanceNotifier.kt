package com.mirafuel.ledger.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.mirafuel.ledger.MiraFuelApp
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.maintenance.engine.ServiceStatus
import com.mirafuel.ledger.maintenance.engine.VehicleHealthReport
import com.mirafuel.ledger.ui.MainActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts at most one maintenance notification after a trip, and only when something
 * changed for the worse (a component newly at WATCH/WARNING, a new projection inside
 * 1,500 km, or a service falling due) — no nagging after every drive.
 */
@Singleton
class MaintenanceNotifier @Inject constructor(@ApplicationContext private val context: Context) {

    private val prefs = context.getSharedPreferences("mira_notified", Context.MODE_PRIVATE)

    fun notifyIfChanged(report: VehicleHealthReport, services: List<ServiceStatus>) {
        val current = report.components
            .filter { it.status == HealthStatus.WARNING || it.status == HealthStatus.WATCH }
            .associate { it.component.name to it.status.name }
        val dueServices = services.filter { it.status == HealthStatus.WARNING || it.status == HealthStatus.WATCH }
            .map { it.item.name }.toSet()

        val previous = decode(prefs.getString(KEY_COMPONENTS, null))
        val prevServices = prefs.getStringSet(KEY_SERVICES, emptySet()).orEmpty()

        val worsened = current.filter { (k, v) ->
            val before = previous[k]
            before == null || (before == HealthStatus.WATCH.name && v == HealthStatus.WARNING.name)
        }
        val newDue = dueServices - prevServices

        prefs.edit()
            .putString(KEY_COMPONENTS, current.entries.joinToString(",") { "${it.key}=${it.value}" })
            .putStringSet(KEY_SERVICES, dueServices)
            .apply()

        if (worsened.isEmpty() && newDue.isEmpty()) return

        val lines = mutableListOf<String>()
        report.components.filter { it.component.name in worsened.keys }.forEach {
            lines.add("${it.component.displayName}: ${it.headline}")
        }
        services.filter { it.item.name in newDue }.forEach {
            lines.add("${it.item.displayName} ${if (it.isOverdue) "is overdue" else "is due soon"}")
        }
        val anyWarning = worsened.values.any { it == HealthStatus.WARNING.name } || services.any { it.item.name in newDue && it.isOverdue }
        post(
            title = if (anyWarning) "Mira needs attention" else "Maintenance heads-up",
            lines = lines
        )
    }

    @SuppressLint("MissingPermission")
    private fun post(title: String, lines: List<String>) {
        val nm = NotificationManagerCompat.from(context)
        if (!nm.areNotificationsEnabled()) return
        val intent = PendingIntent.getActivity(
            context, 1,
            Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_TAB, MainActivity.TAB_HEALTH),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val style = NotificationCompat.InboxStyle()
        lines.take(5).forEach { style.addLine(it) }
        val n = NotificationCompat.Builder(context, MiraFuelApp.CHANNEL_MAINTENANCE)
            .setSmallIcon(com.mirafuel.ledger.R.drawable.ic_stat_mira)
            .setContentTitle(title)
            .setContentText(lines.firstOrNull() ?: "")
            .setStyle(style)
            .setContentIntent(intent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        try {
            nm.notify(NOTIFICATION_ID, n)
        } catch (_: SecurityException) {
        }
    }

    private fun decode(s: String?): Map<String, String> =
        s.orEmpty().split(",").mapNotNull { p -> p.split("=").takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()

    companion object {
        const val NOTIFICATION_ID = 2001
        private const val KEY_COMPONENTS = "components"
        private const val KEY_SERVICES = "services"
    }
}
