package com.mirafuel.ledger.maintenance.engine

import com.mirafuel.ledger.database.entity.SensorReadingEntity
import kotlin.math.abs

/**
 * Per-PID sorted time series with O(log n) nearest-sample lookup
 * (v1.3.0 used a linear scan per lookup — O(n²) over a 30-minute trip).
 */
class SeriesIndex(readings: List<SensorReadingEntity>) {
    private val times: Map<String, LongArray>
    private val values: Map<String, DoubleArray>

    init {
        val grouped = readings.asSequence()
            .filter { it.parsedValue != null && it.parsedValue.isFinite() }
            .groupBy { it.pid.uppercase() }
        times = grouped.mapValues { (_, l) -> l.sortedBy { it.timestampMs }.map { it.timestampMs }.toLongArray() }
        values = grouped.mapValues { (_, l) -> l.sortedBy { it.timestampMs }.map { it.parsedValue!! }.toDoubleArray() }
    }

    fun has(pid: String): Boolean = (times[pid]?.size ?: 0) > 0
    fun count(pid: String): Int = times[pid]?.size ?: 0
    fun pids(): Set<String> = times.keys

    fun times(pid: String): LongArray = times[pid] ?: LongArray(0)
    fun values(pid: String): DoubleArray = values[pid] ?: DoubleArray(0)

    /** Value of [pid] closest in time to [t], if within [maxAgeMs]. */
    fun at(pid: String, t: Long, maxAgeMs: Long): Double? {
        val ts = times[pid] ?: return null
        if (ts.isEmpty()) return null
        var lo = 0
        var hi = ts.size - 1
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (ts[mid] < t) lo = mid + 1 else hi = mid
        }
        var best = lo
        if (lo > 0 && abs(ts[lo - 1] - t) <= abs(ts[lo] - t)) best = lo - 1
        return if (abs(ts[best] - t) <= maxAgeMs) values[pid]!![best] else null
    }

    fun all(pid: String): List<Double> = values[pid]?.toList() ?: emptyList()
}
