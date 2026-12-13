package com.mirafuel.ledger.maintenance.engine

import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.HealthStatus

/** Physical subsystems the app reasons about. */
enum class Component(val displayName: String, val shortName: String, val what: String) {
    ENGINE_CODES("Trouble codes", "Codes", "Stored, pending and permanent DTCs from the ECU"),
    CHARGING("Alternator & charging", "Charging", "Charging voltage at idle and cruise, voltage stability"),
    BATTERY("12V battery (Eco Idle)", "Battery", "Engine-off voltage and the restart dip after each Eco Idle stop"),
    COOLING("Cooling system", "Cooling", "Thermostat, radiator fan and warm-up behaviour"),
    IGNITION("Spark plugs & ignition", "Ignition", "Idle smoothness, knock retard and misfire monitor counts"),
    FUEL_SYSTEM("Fuel trims & vacuum", "Fuel trims", "Long/short-term fuel trims at idle, cruise and load"),
    THROTTLE_BODY("Throttle body (carbon)", "Throttle", "How far the throttle must open to hold idle"),
    O2_SENSOR("Oxygen sensors", "O2 sensors", "Upstream sensor switching activity and voltage swing"),
    CATALYST("Catalytic converter", "Catalyst", "Downstream vs upstream O2 activity (oxygen storage)"),
    AIR_INTAKE("Air filter & intake", "Intake", "Manifold pressure deficit at full throttle, intake heat soak"),
    ENGINE_BREATHING("Engine vacuum", "Vacuum", "Warm-idle manifold pressure (vacuum leaks, valve wear)"),
    EGR("EGR valve", "EGR", "Commanded vs actual EGR error"),
    FUEL_ECONOMY("Fuel economy", "Economy", "km/L compared with this car's own baseline")
}

/** How a metric's thresholds are applied. */
enum class ThresholdMode {
    /** Thresholds apply to the value itself. */
    ABSOLUTE,
    /** Thresholds apply to (value − baseline) in the metric's own unit. */
    DELTA,
    /** Thresholds apply to (value − baseline) / baseline × 100 %. */
    RELATIVE_PCT
}

data class MetricDef(
    val key: String,
    val label: String,
    val unit: String,
    val component: Component,
    val extract: (DriveFeatureEntity) -> Double?,
    val watchHigh: Double? = null,
    val warnHigh: Double? = null,
    val watchLow: Double? = null,
    val warnLow: Double? = null,
    val mode: ThresholdMode = ThresholdMode.ABSOLUTE,
    val decimals: Int = 1,
    val minTripKm: Double = 0.0,
    val healthyHint: String = ""
)

data class TrendPoint(val timestampMs: Long, val cumulativeKm: Double, val value: Double)

data class MetricAssessment(
    val def: MetricDef,
    val points: List<TrendPoint>,
    val latest: Double?,
    /** Smoothed current value (EWMA of recent trips). */
    val current: Double?,
    val baseline: Double?,
    val severity: Double,
    val status: HealthStatus,
    val slopePer1000Km: Double?,
    val trendStrength: Double?,
    /** Projected km until the warning limit is reached at the current rate. */
    val kmToWarn: Double?,
    val daysToWarn: Double?,
    /** Which side is the problem: +1 too high, −1 too low, 0 fine. */
    val direction: Int
) {
    /** The value the thresholds are compared against (absolute, delta or %). */
    val thresholdValue: Double?
        get() = HealthTrendAnalyzer.thresholdValue(def, current, baseline)
}

data class ComponentHealth(
    val component: Component,
    val status: HealthStatus,
    val score: Int,
    val headline: String,
    val detail: String,
    val recommendation: String,
    val metrics: List<MetricAssessment>,
    val kmToAttention: Double?,
    val daysToAttention: Double?,
    val confidence: Double,
    val relearningSinceMs: Long? = null
)

data class VehicleHealthReport(
    val overallScore: Int,
    val overallStatus: HealthStatus,
    val components: List<ComponentHealth>,
    val tripsAnalyzed: Int,
    val kmAnalyzed: Double,
    val kmPerDay: Double?,
    val generatedAtMs: Long
) {
    val attention: List<ComponentHealth>
        get() = components.filter { it.status == HealthStatus.WARNING || it.status == HealthStatus.WATCH }
            .sortedWith(compareBy<ComponentHealth> { if (it.status == HealthStatus.WARNING) 0 else 1 }.thenBy { it.score })

    /** Components that are fine today but projected to need attention soon. */
    val predicted: List<ComponentHealth>
        get() = components.filter { it.status == HealthStatus.HEALTHY && it.kmToAttention != null }
            .sortedBy { it.kmToAttention }

    companion object {
        fun empty(now: Long = System.currentTimeMillis()) = VehicleHealthReport(
            overallScore = 0,
            overallStatus = HealthStatus.INSUFFICIENT_DATA,
            components = emptyList(),
            tripsAnalyzed = 0,
            kmAnalyzed = 0.0,
            kmPerDay = null,
            generatedAtMs = now
        )
    }
}

/** A Mode 06 result reduced to what the health model needs. */
data class MonitorResult(
    val mid: Int,
    val tid: Int,
    val name: String,
    val value: Double,
    val passed: Boolean,
    val limitUsage: Double?
)

/** DTC summary as seen by the health model. */
data class DtcSummary(val confirmed: List<String>, val pending: List<String>, val permanent: List<String>, val milOn: Boolean)
