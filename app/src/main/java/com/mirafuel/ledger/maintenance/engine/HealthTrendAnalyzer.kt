package com.mirafuel.ledger.maintenance.engine

import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.HealthStatus
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Cross-trip predictive health model.
 *
 * For every metric it:
 *  1. builds the per-trip history (x = cumulative km driven, so no odometer is needed);
 *  2. learns this car's own baseline (median of the first trips, re-learned after a
 *     relevant service such as a battery swap or throttle-body clean);
 *  3. smooths the current value with an EWMA so one odd trip does not raise an alarm;
 *  4. scores severity against Mira e:S-specific watch / warning limits;
 *  5. fits a robust Theil–Sen trend and, when the trend is consistent (Kendall τ), projects
 *     how many km / days remain before the warning limit is reached.
 * Mode 06 monitor margins and DTCs are fused in on top.
 */
class HealthTrendAnalyzer(
    private val metrics: List<MetricDef> = DEFAULT_METRICS
) {

    fun analyze(
        features: List<DriveFeatureEntity>,
        nowMs: Long = System.currentTimeMillis(),
        resetPoints: Map<Component, Long> = emptyMap(),
        monitors: List<MonitorResult> = emptyList(),
        dtcs: DtcSummary? = null
    ): VehicleHealthReport {
        val sorted = features.sortedBy { it.timestampMs }
        val cum = DoubleArray(sorted.size)
        var acc = 0.0
        for (i in sorted.indices) { acc += max(0.0, sorted[i].distanceKm); cum[i] = acc }
        val kmPerDay = kmPerDay(sorted, acc)

        val byComponent = metrics.groupBy { it.component }
        val components = mutableListOf<ComponentHealth>()

        for ((component, defs) in byComponent) {
            val resetAt = resetPoints[component]
            val assessments = defs.mapNotNull { def ->
                assessMetric(def, sorted, cum, resetAt, kmPerDay)
            }
            val monitorAdj = monitorSeverity(component, monitors)
            if (assessments.isEmpty() && monitorAdj == null) continue
            components.add(buildComponent(component, assessments, monitorAdj, resetAt, sorted.size))
        }

        dtcs?.let { components.add(dtcComponent(it)) }

        val withData = components.filter { it.status != HealthStatus.INSUFFICIENT_DATA }
        val overallScore = if (withData.isEmpty()) 0 else {
            val wSum = withData.sumOf { weight(it.component) }
            val mean = withData.sumOf { it.score * weight(it.component) } / wSum
            val worst = withData.minOf { it.score }
            (0.6 * mean + 0.4 * worst).roundToInt().coerceIn(0, 100)
        }
        val overallStatus = when {
            withData.isEmpty() -> HealthStatus.INSUFFICIENT_DATA
            withData.any { it.status == HealthStatus.WARNING } -> HealthStatus.WARNING
            withData.any { it.status == HealthStatus.WATCH } -> HealthStatus.WATCH
            else -> HealthStatus.HEALTHY
        }

        val order = Component.entries
        return VehicleHealthReport(
            overallScore = overallScore,
            overallStatus = overallStatus,
            components = components.sortedWith(
                compareBy<ComponentHealth> { statusRank(it.status) }.thenBy { it.score }.thenBy { order.indexOf(it.component) }
            ),
            tripsAnalyzed = sorted.size,
            kmAnalyzed = acc,
            kmPerDay = kmPerDay,
            generatedAtMs = nowMs
        )
    }

    // ------------------------------------------------------------------ metrics

    private fun assessMetric(
        def: MetricDef,
        sorted: List<DriveFeatureEntity>,
        cum: DoubleArray,
        resetAt: Long?,
        kmPerDay: Double?
    ): MetricAssessment? {
        val allPoints = ArrayList<TrendPoint>()
        for (i in sorted.indices) {
            val f = sorted[i]
            if (f.distanceKm < def.minTripKm) continue
            val v = def.extract(f) ?: continue
            if (!v.isFinite()) continue
            allPoints.add(TrendPoint(f.timestampMs, cum[i], v))
        }
        if (allPoints.isEmpty()) return null
        val pts = if (resetAt != null) allPoints.filter { it.timestampMs >= resetAt }.ifEmpty { return null } else allPoints
        val values = pts.map { it.value }

        val baselineN = when {
            pts.size >= 9 -> pts.size / 3
            pts.size >= 4 -> 3
            else -> 0
        }
        val baseline = if (baselineN > 0) Stats.median(values.take(baselineN)) else null
        val current = Stats.ewma(values.takeLast(12))
        val latest = values.last()

        val tv = thresholdValue(def, current, baseline)
        val (sev, dir) = if (tv == null) 0.0 to 0 else severity(def, tv)

        // Trend over the most recent 40 trips.
        val recent = pts.takeLast(40)
        val fit = if (recent.size >= MIN_TREND_TRIPS && recent.last().cumulativeKm - recent.first().cumulativeKm >= MIN_TREND_SPAN_KM) {
            Stats.theilSen(recent.map { it.cumulativeKm }, recent.map { it.value })
        } else null

        var kmToWarn: Double? = null
        var daysToWarn: Double? = null
        if (fit != null && abs(fit.kendallTau) >= MIN_TAU && current != null && sev < 1.0) {
            val limit = projectionLimit(def, fit.slope, baseline)
            if (limit != null) {
                val remaining = (limit - current) / fit.slope
                if (remaining > 0 && remaining < MAX_PROJECTION_KM) {
                    kmToWarn = remaining
                    daysToWarn = kmPerDay?.takeIf { it > 0.5 }?.let { remaining / it }
                }
            }
        }

        // A confident projection inside the horizon raises a healthy metric to WATCH.
        val projectedSoon = kmToWarn != null && kmToWarn < PROJECTION_WATCH_KM
        val effSev = if (projectedSoon) max(sev, 0.5) else sev
        val status = statusFor(effSev, pts.size)

        return MetricAssessment(
            def = def,
            points = pts,
            latest = latest,
            current = current,
            baseline = baseline,
            severity = effSev,
            status = status,
            slopePer1000Km = fit?.slope?.times(1000.0),
            trendStrength = fit?.kendallTau,
            kmToWarn = kmToWarn,
            daysToWarn = daysToWarn,
            direction = if (dir == 0 && projectedSoon) (if ((fit?.slope ?: 0.0) > 0) 1 else -1) else dir
        )
    }

    /** Picks the warning limit the trend is heading towards, in the metric's raw units. */
    private fun projectionLimit(def: MetricDef, slope: Double, baseline: Double?): Double? {
        val raw = if (slope > 0) def.warnHigh else def.warnLow
        raw ?: return null
        return when (def.mode) {
            ThresholdMode.ABSOLUTE -> raw
            ThresholdMode.DELTA -> baseline?.let { it + raw }
            ThresholdMode.RELATIVE_PCT -> baseline?.let { it * (1 + raw / 100.0) }
        }
    }

    private fun statusFor(sev: Double, n: Int): HealthStatus = when {
        sev >= 1.0 && n >= 2 -> HealthStatus.WARNING
        sev >= 1.0 -> HealthStatus.WATCH // one trip is not enough evidence for a warning
        sev >= 0.5 -> HealthStatus.WATCH
        else -> HealthStatus.HEALTHY
    }

    // ---------------------------------------------------------------- components

    private data class MonitorAdj(val severity: Double, val note: String)

    private fun monitorSeverity(component: Component, monitors: List<MonitorResult>): MonitorAdj? {
        val relevant = monitors.filter {
            when (component) {
                Component.IGNITION -> it.mid in 0xA1..0xAD
                Component.CATALYST -> it.mid == 0x21 || it.mid == 0x22
                Component.O2_SENSOR -> it.mid in 0x01..0x10 || it.mid == 0x41 || it.mid == 0x42
                Component.EGR -> it.mid == 0x31
                Component.FUEL_SYSTEM -> it.mid == 0x81
                else -> false
            }
        }
        if (relevant.isEmpty()) return null
        val failed = relevant.filter { !it.passed }
        if (failed.isNotEmpty()) {
            return MonitorAdj(1.2, "ECU self-test failed: ${failed.first().name}")
        }
        if (component == Component.IGNITION) {
            val misfiring = relevant.filter { it.tid == 0x0B && it.value > 0.0 }
            if (misfiring.isNotEmpty()) {
                val worst = misfiring.maxBy { it.value }
                return MonitorAdj(if (worst.value >= 10) 0.8 else 0.5, "${worst.name}: ${worst.value.roundToInt()} misfires (avg of last 10 drives)")
            }
        }
        val worstUsage = relevant.mapNotNull { m -> m.limitUsage?.let { m to it } }.maxByOrNull { it.second }
        if (worstUsage != null && worstUsage.second >= 0.6) {
            val sev = 0.5 * ((worstUsage.second - 0.6) / 0.3).coerceIn(0.0, 1.0) + if (worstUsage.second >= 0.9) 0.5 else 0.0
            return MonitorAdj(sev, "${worstUsage.first.name} at ${(worstUsage.second * 100).roundToInt()}% of its fail limit")
        }
        return MonitorAdj(0.0, "ECU self-tests passing")
    }

    private fun buildComponent(
        component: Component,
        assessments: List<MetricAssessment>,
        monitor: MonitorAdj?,
        resetAt: Long?,
        tripCount: Int
    ): ComponentHealth {
        val sevs = assessments.map { it.severity } + listOfNotNull(monitor?.severity)
        val worstSev = sevs.maxOrNull() ?: 0.0
        val scores = sevs.map { severityToScore(it) }
        val score = if (scores.isEmpty()) 0 else (0.7 * scores.min() + 0.3 * scores.average()).roundToInt().coerceIn(5, 100)
        val n = assessments.maxOfOrNull { it.points.size } ?: 0
        val status = when {
            assessments.isEmpty() && monitor == null -> HealthStatus.INSUFFICIENT_DATA
            worstSev >= 1.0 && (n >= 2 || (monitor?.severity ?: 0.0) >= 1.0) -> HealthStatus.WARNING
            worstSev >= 0.5 -> HealthStatus.WATCH
            else -> HealthStatus.HEALTHY
        }
        val worst = assessments.maxByOrNull { it.severity }
        val soonest = assessments.filter { it.kmToWarn != null }.minByOrNull { it.kmToWarn!! }
        val confidence = (min(1.0, n / 15.0) * 0.7 + if (monitor != null) 0.3 else (abs(soonest?.trendStrength ?: 0.0) * 0.3)).coerceIn(0.05, 1.0)

        val text = Narratives.describe(component, status, worst, soonest, monitor?.note)
        return ComponentHealth(
            component = component,
            status = status,
            score = score,
            headline = text.headline,
            detail = text.detail,
            recommendation = text.recommendation,
            metrics = assessments,
            kmToAttention = soonest?.kmToWarn,
            daysToAttention = soonest?.daysToWarn,
            confidence = confidence,
            relearningSinceMs = resetAt?.takeIf { n < 4 }
        )
    }

    private fun dtcComponent(d: DtcSummary): ComponentHealth {
        val all = d.confirmed + d.permanent
        val status = when {
            all.isNotEmpty() || d.milOn -> HealthStatus.WARNING
            d.pending.isNotEmpty() -> HealthStatus.WATCH
            else -> HealthStatus.HEALTHY
        }
        val score = when (status) { HealthStatus.WARNING -> 35; HealthStatus.WATCH -> 70; else -> 100 }
        val headline = when {
            all.isNotEmpty() -> "${all.distinct().size} stored code(s): ${all.distinct().take(3).joinToString()}"
            d.milOn -> "Check-engine light is ON"
            d.pending.isNotEmpty() -> "Pending code(s): ${d.pending.take(3).joinToString()}"
            else -> "No trouble codes"
        }
        val rec = when (status) {
            HealthStatus.WARNING -> "Look up each code in the Codes tab. Fix the cause before clearing — clearing hides the evidence and resets readiness monitors."
            HealthStatus.WATCH -> "A pending code means the ECU saw a fault once. If it repeats on the next drive it will become confirmed and light the MIL."
            else -> "Nothing to do."
        }
        return ComponentHealth(
            component = Component.ENGINE_CODES, status = status, score = score, headline = headline,
            detail = "Confirmed: ${d.confirmed.size}, pending: ${d.pending.size}, permanent: ${d.permanent.size}",
            recommendation = rec, metrics = emptyList(), kmToAttention = null, daysToAttention = null, confidence = 1.0
        )
    }

    companion object {
        const val MIN_TREND_TRIPS = 6
        const val MIN_TREND_SPAN_KM = 60.0
        const val MIN_TAU = 0.30
        const val MAX_PROJECTION_KM = 20_000.0
        const val PROJECTION_WATCH_KM = 1_500.0

        fun statusRank(s: HealthStatus) = when (s) {
            HealthStatus.WARNING -> 0; HealthStatus.WATCH -> 1; HealthStatus.HEALTHY -> 2; HealthStatus.INSUFFICIENT_DATA -> 3
        }

        fun severityToScore(sev: Double): Int = (100.0 - 55.0 * sev).roundToInt().coerceIn(10, 100)

        private fun weight(c: Component) = when (c) {
            Component.CHARGING, Component.COOLING, Component.BATTERY, Component.IGNITION, Component.ENGINE_CODES -> 1.3
            Component.FUEL_ECONOMY -> 0.6
            else -> 1.0
        }

        fun thresholdValue(def: MetricDef, current: Double?, baseline: Double?): Double? {
            current ?: return null
            return when (def.mode) {
                ThresholdMode.ABSOLUTE -> current
                ThresholdMode.DELTA -> baseline?.let { current - it }
                ThresholdMode.RELATIVE_PCT -> baseline?.takeIf { abs(it) > 1e-6 }?.let { (current - it) / abs(it) * 100.0 }
            }
        }

        /**
         * 0 = healthy, 0.5 = at the watch limit, 1.0 = at the warning limit, up to 2.0 beyond.
         * Below the watch limit severity creeps up over two "bands" so a value drifting towards
         * the limit is already visible in the score. Returns (severity, direction).
         */
        fun severity(def: MetricDef, v: Double): Pair<Double, Int> {
            var hi = 0.0
            if (def.watchHigh != null && def.warnHigh != null) {
                val band = max(1e-9, abs(def.warnHigh - def.watchHigh))
                hi = when {
                    v >= def.warnHigh -> min(2.0, 1.0 + (v - def.warnHigh) / band * 0.5)
                    v >= def.watchHigh -> 0.5 + 0.5 * (v - def.watchHigh) / band
                    else -> 0.5 * (1.0 - (def.watchHigh - v) / (2 * band)).coerceIn(0.0, 1.0) * 0.6
                }
            }
            var lo = 0.0
            if (def.watchLow != null && def.warnLow != null) {
                val band = max(1e-9, abs(def.watchLow - def.warnLow))
                lo = when {
                    v <= def.warnLow -> min(2.0, 1.0 + (def.warnLow - v) / band * 0.5)
                    v <= def.watchLow -> 0.5 + 0.5 * (def.watchLow - v) / band
                    else -> 0.5 * (1.0 - (v - def.watchLow) / (2 * band)).coerceIn(0.0, 1.0) * 0.6
                }
            }
            return if (hi >= lo) hi to (if (hi >= 0.5) 1 else 0) else lo to (if (lo >= 0.5) -1 else 0)
        }

        private fun kmPerDay(sorted: List<DriveFeatureEntity>, totalKm: Double): Double? {
            if (sorted.size < 2) return null
            val days = (sorted.last().timestampMs - sorted.first().timestampMs) / 86_400_000.0
            return if (days >= 2.0) totalKm / days else null
        }

        /** Mira e:S (KF-VE 658 cc, Eco Idle) specific metric catalogue. */
        val DEFAULT_METRICS: List<MetricDef> = listOf(
            // Fuel system
            MetricDef("ltft", "Long-term fuel trim", "%", Component.FUEL_SYSTEM, { it.ltftMean },
                watchHigh = 8.0, warnHigh = 12.0, watchLow = -8.0, warnLow = -12.0,
                healthyHint = "Healthy: within ±5 %"),
            MetricDef("trimGap", "Idle vs cruise trim gap", "%", Component.FUEL_SYSTEM,
                { f -> if (f.trimIdleTotal != null && f.trimCruiseTotal != null) f.trimIdleTotal - f.trimCruiseTotal else null },
                watchHigh = 6.0, warnHigh = 10.0,
                healthyHint = "A large positive gap (lean only at idle) is the classic vacuum-leak signature"),
            MetricDef("trimHigh", "Fuel trim at high load", "%", Component.FUEL_SYSTEM, { it.trimHighLoadTotal },
                watchHigh = 10.0, warnHigh = 15.0, watchLow = -10.0, warnLow = -15.0,
                healthyHint = "Lean only under load points at fuel delivery (pump, filter, injectors)"),
            MetricDef("mafSd", "MAF vs speed-density", "%", Component.FUEL_SYSTEM, { it.mafSdDivergencePct },
                watchHigh = 15.0, warnHigh = 25.0, watchLow = -15.0, warnLow = -25.0),
            // Throttle body
            MetricDef("idleTps", "Idle throttle opening", "%", Component.THROTTLE_BODY, { it.idleThrottlePct },
                watchHigh = 2.0, warnHigh = 4.0, mode = ThresholdMode.DELTA,
                healthyHint = "Carbon on the throttle plate makes the ECU open it further to hold idle"),
            MetricDef("idleLoad", "Idle engine load", "%", Component.THROTTLE_BODY, { it.idleLoadPct },
                watchHigh = 5.0, warnHigh = 9.0, mode = ThresholdMode.DELTA),
            // Ignition
            MetricDef("idleRpmStd", "Idle RPM roughness", "rpm", Component.IGNITION, { it.idleRpmStd },
                watchHigh = 35.0, warnHigh = 60.0, decimals = 0,
                healthyHint = "Smooth warm idle: < 25 rpm standard deviation"),
            MetricDef("timingHigh", "Timing under load", "°", Component.IGNITION, { it.timingHighLoadDeg },
                watchLow = -3.0, warnLow = -6.0, mode = ThresholdMode.DELTA,
                healthyHint = "Falling advance under load = knock retard (fuel quality, carbon, plugs)"),
            // O2
            MetricDef("o2Amp", "Upstream O2 swing", "V", Component.O2_SENSOR, { it.o2UpAmplitudeV },
                watchLow = 0.55, warnLow = 0.35, decimals = 2,
                healthyHint = "Healthy narrow-band sensor swings ~0.1 ↔ 0.8 V"),
            MetricDef("o2Act", "Upstream O2 activity", "", Component.O2_SENSOR, { it.o2UpActivity },
                watchLow = -35.0, warnLow = -60.0, mode = ThresholdMode.RELATIVE_PCT, decimals = 2,
                healthyHint = "A lazy (aging) sensor switches less often"),
            // Catalyst
            MetricDef("catIndex", "Catalyst index (down/up)", "", Component.CATALYST, { it.catIndex },
                watchHigh = 0.45, warnHigh = 0.70, decimals = 2,
                healthyHint = "Healthy cat keeps the rear O2 steady: index < 0.3"),
            // Battery
            MetricDef("offV", "Engine-off voltage", "V", Component.BATTERY, { it.engineOffMinV },
                watchLow = 12.2, warnLow = 11.8, decimals = 2,
                healthyHint = "During Eco Idle stops a good battery holds ≥ 12.4 V"),
            MetricDef("dipV", "Restart voltage dip", "V", Component.BATTERY, { it.restartDipMinV },
                watchLow = 10.8, warnLow = 10.0, decimals = 2),
            // Charging
            MetricDef("chgIdle", "Charging voltage (idle)", "V", Component.CHARGING, { it.chargingIdleV },
                watchLow = 13.2, warnLow = 12.9, watchHigh = 14.9, warnHigh = 15.2, decimals = 2,
                healthyHint = "13.5–14.8 V (Eco Idle cars use smart charging, so it varies)"),
            MetricDef("chgCruise", "Charging voltage (cruise)", "V", Component.CHARGING, { it.chargingCruiseV },
                watchLow = 13.2, warnLow = 12.9, watchHigh = 14.9, warnHigh = 15.2, decimals = 2),
            MetricDef("vStd", "Voltage instability", "V", Component.CHARGING, { it.voltageStdRunning },
                watchHigh = 0.35, warnHigh = 0.60, decimals = 2),
            // Cooling
            MetricDef("coolCruise", "Coolant at cruise", "°C", Component.COOLING, { it.coolantCruiseC },
                watchLow = 80.0, warnLow = 75.0, watchHigh = 100.0, warnHigh = 105.0, decimals = 0,
                healthyHint = "82–95 °C. Low = thermostat stuck open, high = coolant/radiator"),
            MetricDef("coolIdle", "Coolant peak in traffic", "°C", Component.COOLING, { it.coolantIdleMaxC },
                watchHigh = 103.0, warnHigh = 108.0, decimals = 0,
                healthyHint = "Rising only when stationary points at the radiator fan"),
            MetricDef("warmup", "Warm-up rate", "°C/min", Component.COOLING, { it.warmupRateCPerMin },
                watchLow = 3.0, warnLow = 2.0, decimals = 1),
            // Intake
            MetricDef("wotDef", "Full-throttle MAP deficit", "kPa", Component.AIR_INTAKE, { it.wotMapDeficitKpa },
                watchHigh = 7.0, warnHigh = 11.0, decimals = 1,
                healthyHint = "Restriction (dirty air filter) lowers manifold pressure at full throttle"),
            MetricDef("iatRise", "Intake heat soak", "°C", Component.AIR_INTAKE, { it.iatRiseC },
                watchHigh = 25.0, warnHigh = 35.0, decimals = 0),
            // Vacuum
            MetricDef("idleMap", "Warm-idle manifold pressure", "kPa", Component.ENGINE_BREATHING, { it.idleMapKpa },
                watchHigh = 42.0, warnHigh = 48.0, decimals = 0,
                healthyHint = "Healthy KF-VE idle: ~30–38 kPa"),
            // EGR
            MetricDef("egrErr", "EGR error", "%", Component.EGR, { it.egrErrAbsMean },
                watchHigh = 8.0, warnHigh = 15.0),
            // Economy
            MetricDef("kmpl", "Fuel economy", "km/L", Component.FUEL_ECONOMY, { it.kmPerL },
                watchLow = -10.0, warnLow = -18.0, mode = ThresholdMode.RELATIVE_PCT, minTripKm = 3.0,
                healthyHint = "Compared with this car's own first trips")
        )
    }
}
