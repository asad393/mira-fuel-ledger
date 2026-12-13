package com.mirafuel.ledger.maintenance.engine

import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import kotlin.math.max
import kotlin.math.min

/**
 * Default maintenance schedule for a 2014 Daihatsu Mira e:S (KF-VE, CVT, Eco Idle)
 * under "severe" conditions (Karachi heat, dust, stop-go traffic). All intervals are
 * editable in Garage → Service.
 */
enum class ServiceItem(
    val displayName: String,
    val defaultKm: Int?,
    val defaultMonths: Int?,
    val note: String,
    /** Completing this job resets the learned baseline of these components. */
    val resets: Set<Component> = emptySet()
) {
    ENGINE_OIL("Engine oil", 5_000, 6, "0W-20 / 5W-30, ~2.7 L with filter"),
    OIL_FILTER("Oil filter", 10_000, 12, "Every second oil change"),
    AIR_FILTER("Air filter", 15_000, 12, "Inspect at every oil change in dusty weather", setOf(Component.AIR_INTAKE)),
    THROTTLE_BODY_CLEAN("Throttle body clean", 20_000, 24, "Followed by an idle relearn", setOf(Component.THROTTLE_BODY)),
    SPARK_PLUGS("Spark plugs", 30_000, 36, "3 plugs; check gap and electrode wear", setOf(Component.IGNITION)),
    CVT_FLUID("CVT fluid", 40_000, 48, "Daihatsu genuine CVTF only"),
    COOLANT("Coolant", 40_000, 24, "Long-life coolant", setOf(Component.COOLING)),
    BRAKE_FLUID("Brake fluid", null, 24, "DOT 3/4, hygroscopic — time based"),
    BATTERY("12V battery", null, 30, "Stop-start (Eco Idle) rated battery", setOf(Component.BATTERY)),
    CABIN_FILTER("A/C cabin filter", 10_000, 12, "Improves A/C airflow"),
    TYRE_ROTATION("Tyre rotation & pressure", 10_000, 6, "Mira e:S: 260 kPa front / 240 kPa rear"),
    BRAKE_INSPECTION("Brake pads / shoes check", 20_000, 12, "Front pads, rear shoes");

    companion object {
        fun fromKey(key: String): ServiceItem? = entries.firstOrNull { it.name == key }
    }
}

data class ServiceInterval(val km: Int?, val months: Int?)

data class ServiceStatus(
    val item: ServiceItem,
    val interval: ServiceInterval,
    val lastDoneMs: Long?,
    val lastDoneKm: Double?,
    val dueAtKm: Double?,
    val dueAtMs: Long?,
    val remainingKm: Double?,
    val remainingDays: Double?,
    /** 0 = just done, 1 = due now, > 1 overdue. Null when never recorded. */
    val usedFraction: Double?,
    val status: HealthStatus
) {
    val isOverdue: Boolean get() = (usedFraction ?: 0.0) >= 1.0
    val neverRecorded: Boolean get() = lastDoneMs == null
}

object ServiceSchedule {

    const val DUE_SOON_FRACTION = 0.85

    fun evaluate(
        records: List<ServiceRecordEntity>,
        currentOdometerKm: Double?,
        nowMs: Long,
        overrides: Map<ServiceItem, ServiceInterval> = emptyMap(),
        kmPerDay: Double? = null
    ): List<ServiceStatus> {
        return ServiceItem.entries.map { item ->
            val interval = overrides[item] ?: ServiceInterval(item.defaultKm, item.defaultMonths)
            val last = records.filter { it.itemKey == item.name }.maxByOrNull { it.timestampMs }
            evaluateOne(item, interval, last, currentOdometerKm, nowMs, kmPerDay)
        }.sortedWith(compareByDescending<ServiceStatus> { it.usedFraction ?: -1.0 })
    }

    fun evaluateOne(
        item: ServiceItem,
        interval: ServiceInterval,
        last: ServiceRecordEntity?,
        currentOdometerKm: Double?,
        nowMs: Long,
        kmPerDay: Double?
    ): ServiceStatus {
        if (last == null) {
            return ServiceStatus(item, interval, null, null, null, null, null, null, null, HealthStatus.INSUFFICIENT_DATA)
        }
        val dueKm = if (interval.km != null && last.odometerKm != null) last.odometerKm + interval.km else null
        val dueMs = interval.months?.let { last.timestampMs + it * 30.44 * 86_400_000L }?.toLong()

        val remKm = if (dueKm != null && currentOdometerKm != null) dueKm - currentOdometerKm else null
        val remDaysByTime = dueMs?.let { (it - nowMs) / 86_400_000.0 }
        val remDaysByKm = if (remKm != null && kmPerDay != null && kmPerDay > 0.5) remKm / kmPerDay else null
        val remDays = listOfNotNull(remDaysByTime, remDaysByKm).minOrNull()

        val fracKm = if (interval.km != null && remKm != null) 1.0 - remKm / interval.km else null
        val fracTime = if (interval.months != null && dueMs != null) {
            val span = (dueMs - last.timestampMs).toDouble()
            if (span > 0) (nowMs - last.timestampMs) / span else null
        } else null
        val frac = listOfNotNull(fracKm, fracTime).maxOrNull()?.let { max(0.0, it) }

        val status = when {
            frac == null -> HealthStatus.INSUFFICIENT_DATA
            frac >= 1.0 -> HealthStatus.WARNING
            frac >= DUE_SOON_FRACTION -> HealthStatus.WATCH
            else -> HealthStatus.HEALTHY
        }
        return ServiceStatus(
            item = item,
            interval = interval,
            lastDoneMs = last.timestampMs,
            lastDoneKm = last.odometerKm,
            dueAtKm = dueKm,
            dueAtMs = dueMs,
            remainingKm = remKm,
            remainingDays = remDays,
            usedFraction = frac?.let { min(it, 3.0) },
            status = status
        )
    }

    /** Latest completion time of a service that resets each component's learned baseline. */
    fun resetPoints(records: List<ServiceRecordEntity>): Map<Component, Long> {
        val out = mutableMapOf<Component, Long>()
        for (r in records) {
            val item = ServiceItem.fromKey(r.itemKey) ?: continue
            for (c in item.resets) {
                if ((out[c] ?: Long.MIN_VALUE) < r.timestampMs) out[c] = r.timestampMs
            }
        }
        return out
    }

    /** "ENGINE_OIL=5000:6;AIR_FILTER=10000:12" ⇄ map, for storing overrides in preferences. */
    fun encodeOverrides(map: Map<ServiceItem, ServiceInterval>): String =
        map.entries.joinToString(";") { (k, v) -> "${k.name}=${v.km ?: ""}:${v.months ?: ""}" }

    fun decodeOverrides(s: String?): Map<ServiceItem, ServiceInterval> {
        if (s.isNullOrBlank()) return emptyMap()
        return s.split(";").mapNotNull { part ->
            val kv = part.split("=")
            if (kv.size != 2) return@mapNotNull null
            val item = ServiceItem.fromKey(kv[0]) ?: return@mapNotNull null
            val nums = kv[1].split(":")
            if (nums.size != 2) return@mapNotNull null
            item to ServiceInterval(nums[0].toIntOrNull(), nums[1].toIntOrNull())
        }.toMap()
    }
}
