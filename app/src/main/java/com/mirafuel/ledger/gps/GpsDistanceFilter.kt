package com.mirafuel.ledger.gps

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsPoint(
    val latitude: Double,
    val longitude: Double,
    val timestampMs: Long,
    val accuracyMeters: Float,
    val speedMps: Float
)

data class FilteredDistanceResult(
    val accepted: Boolean,
    val deltaKm: Double,
    val derivedSpeedKmh: Double,
    val reason: String
)

/**
 * Filters GPS drift and unrealistic jumps before accumulating trip distance.
 */
class GpsDistanceFilter(
    private val maxAcceptedAccuracyMeters: Float = 35f,
    private val minMovementMeters: Double = 4.0,
    private val maxPlausibleSpeedKmh: Double = 160.0 // Mira e:S 658cc physical ceiling
) {
    fun evaluateStep(prev: GpsPoint?, curr: GpsPoint): FilteredDistanceResult {
        if (curr.accuracyMeters > maxAcceptedAccuracyMeters) {
            return FilteredDistanceResult(false, 0.0, 0.0, "Low GPS accuracy (${curr.accuracyMeters}m)")
        }
        if (prev == null) {
            return FilteredDistanceResult(true, 0.0, curr.speedMps * 3.6, "Initial anchor")
        }

        val dtSec = (curr.timestampMs - prev.timestampMs) / 1000.0
        if (dtSec <= 0.0) {
            return FilteredDistanceResult(false, 0.0, 0.0, "Non-increasing timestamp")
        }

        val distMeters = haversineMeters(prev.latitude, prev.longitude, curr.latitude, curr.longitude)
        val derivedSpeedKmh = (distMeters / dtSec) * 3.6

        // Reject GPS jumps
        if (derivedSpeedKmh > maxPlausibleSpeedKmh) {
            return FilteredDistanceResult(false, 0.0, derivedSpeedKmh, "Rejected GPS jump (${"%.1f".format(derivedSpeedKmh)} km/h)")
        }

        // Suppress stationary GPS drift
        val driftFloor = maxOf(minMovementMeters, curr.accuracyMeters * 0.35)
        if (distMeters < driftFloor && curr.speedMps < 0.8f) {
            return FilteredDistanceResult(false, 0.0, 0.0, "Stationary GPS drift suppressed")
        }

        return FilteredDistanceResult(
            accepted = true,
            deltaKm = distMeters / 1000.0,
            derivedSpeedKmh = derivedSpeedKmh,
            reason = "Accepted"
        )
    }

    companion object {
        private const val EARTH_RADIUS_M = 6_371_000.0

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return EARTH_RADIUS_M * c
        }
    }
}
