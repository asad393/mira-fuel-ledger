package com.mirafuel.ledger.maintenance

import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.fuel.FuelCalculationEngine
import kotlin.math.abs

/**
 * Pure, independently testable Predictive Maintenance & Eco-Driving Analytics Engine
 * tailored for the 2014 Daihatsu Mira e:S (658 cc KF-VE, JOBD).
 */
class PredictiveMaintenanceEngine(
    private val displacementCc: Int = 658,
    private val baseVolumetricEfficiency: Double = 0.82
) {
    private val displacementM3 = displacementCc / 1_000_000.0
    private val fuelEngine = FuelCalculationEngine(displacementCc)

    fun analyzeDrive(
        tripId: Long?,
        readings: List<SensorReadingEntity>,
        ecoIdleStoppedSeconds: Long,
        stationaryIdleSeconds: Long,
        petrolPricePerLitrePkr: Double,
        nowMs: Long = System.currentTimeMillis()
    ): MaintenanceSnapshotEntity {
        val byPid = readings.filter { it.parsedValue != null }
            .groupBy { it.pid }
            .mapValues { (_, list) -> list.sortedBy { it.timestampMs } }

        val warnings = mutableListOf<String>()

        // 1. Vacuum Leak & Dirty MAF Detector (0110 MAF vs 010B MAP + 010C RPM + 010F IAT + 0107 LTFT)
        val mafResult = evaluateMafVsSpeedDensity(byPid, warnings)

        // 2. Catalytic Converter & O2 Sensor Health (0114 Upstream vs 0115 Downstream)
        val catResult = evaluateCatalystAndO2(byPid, warnings)

        // 3. EGR Valve Sticking Detector (012C Commanded EGR + 012D EGR Error)
        val egrResult = evaluateEgrHealth(byPid, warnings)

        // 4. Eco Idle Battery & Alternator Monitor (0142 Voltage + 010C RPM)
        val battResult = evaluateBatteryAndAlternator(byPid, warnings)

        // 5. Karachi Eco-Driving & Rupee Savings Coach (0149 Pedal + 0110 MAF + Eco Idle)
        val ecoResult = evaluateEcoDriving(
            byPid = byPid,
            ecoIdleStoppedSeconds = ecoIdleStoppedSeconds,
            stationaryIdleSeconds = stationaryIdleSeconds,
            petrolPricePerLitrePkr = petrolPricePerLitrePkr,
            warnings = warnings
        )

        val statuses = listOf(
            mafResult.status,
            catResult.status,
            egrResult.status,
            battResult.status
        )

        val overallStatus = when {
            statuses.any { it == HealthStatus.WARNING } -> HealthStatus.WARNING
            statuses.any { it == HealthStatus.WATCH } -> HealthStatus.WATCH
            statuses.all { it == HealthStatus.INSUFFICIENT_DATA } -> HealthStatus.INSUFFICIENT_DATA
            else -> HealthStatus.HEALTHY
        }

        var score = 100
        statuses.forEach { st ->
            when (st) {
                HealthStatus.WARNING -> score -= 22
                HealthStatus.WATCH -> score -= 10
                else -> {}
            }
        }
        if (ecoResult.score < 60) score -= 5
        val finalScore = score.coerceIn(0, 100)

        val summaryNote = if (warnings.isEmpty()) {
            "All monitored Mira e:S subsystems operating within normal limits."
        } else {
            warnings.joinToString(" | ")
        }

        return MaintenanceSnapshotEntity(
            tripId = tripId,
            timestampMs = nowMs,
            overallHealthScore = finalScore,
            overallStatus = overallStatus,
            mafVsSdDivergencePct = mafResult.divergencePct,
            avgLtftPct = mafResult.avgLtftPct,
            mafVacuumStatus = mafResult.status,
            o2UpstreamAmpV = catResult.upstreamAmpV,
            o2DownstreamAmpV = catResult.downstreamAmpV,
            catEfficiencyRatio = catResult.efficiencyRatio,
            catO2Status = catResult.status,
            avgEgrErrorPct = egrResult.avgErrorPct,
            peakEgrErrorPct = egrResult.peakErrorPct,
            egrStatus = egrResult.status,
            minRestartVoltageV = battResult.minRestartV,
            avgChargingVoltageV = battResult.avgChargingV,
            batteryAlternatorStatus = battResult.status,
            ecoDrivingScore = ecoResult.score,
            ecoIdleSavedPkr = ecoResult.ecoIdleSavedPkr,
            stationaryIdleBurnedPkr = ecoResult.stationaryBurnedPkr,
            hardPedalEvents = ecoResult.hardPedalEvents,
            activeWarnings = warnings.joinToString("\n"),
            summaryNote = summaryNote
        )
    }

    private data class MafEval(val divergencePct: Double?, val avgLtftPct: Double?, val status: HealthStatus)

    private fun evaluateMafVsSpeedDensity(
        byPid: Map<String, List<SensorReadingEntity>>,
        warnings: MutableList<String>
    ): MafEval {
        val mafs = byPid["0110"].orEmpty()
        val maps = byPid["010B"].orEmpty()
        val rpms = byPid["010C"].orEmpty()
        val iats = byPid["010F"].orEmpty()
        val ltfts = byPid["0107"].orEmpty().mapNotNull { it.parsedValue }
        val avgLtft = if (ltfts.isNotEmpty()) ltfts.average() else null

        val divergences = mutableListOf<Double>()
        for (m in mafs) {
            val measuredMaf = m.parsedValue ?: continue
            if (measuredMaf <= 0.1) continue
            val rpm = nearestValue(rpms, m.timestampMs, 3000L) ?: continue
            if (rpm < 500.0) continue
            val mapKpa = nearestValue(maps, m.timestampMs, 3000L) ?: continue
            val iatC = nearestValue(iats, m.timestampMs, 10000L) ?: 36.0

            val rho = (mapKpa * 1000.0) / (FuelCalculationEngine.R_SPECIFIC_AIR * (iatC + 273.15))
            val volFlow = displacementM3 * (rpm / 60.0) / 2.0
            val ve = fuelEngine.computeVolumetricEfficiency(baseVolumetricEfficiency, rpm, mapKpa)
            val sdMafGps = rho * volFlow * ve * 1000.0
            if (sdMafGps > 0.2) {
                val pct = ((measuredMaf - sdMafGps) / sdMafGps) * 100.0
                divergences.add(pct)
            }
        }

        if (divergences.isEmpty() && avgLtft == null) {
            return MafEval(null, null, HealthStatus.INSUFFICIENT_DATA)
        }

        val avgDiv = if (divergences.isNotEmpty()) divergences.average() else null
        val absDiv = avgDiv?.let { abs(it) } ?: 0.0
        val absLtft = avgLtft?.let { abs(it) } ?: 0.0

        val status = when {
            absDiv > 25.0 || absLtft > 12.0 -> HealthStatus.WARNING
            absDiv > 15.0 || absLtft > 8.0 -> HealthStatus.WATCH
            else -> HealthStatus.HEALTHY
        }

        if (status == HealthStatus.WARNING) {
            if ((avgLtft ?: 0.0) > 10.0 && (avgDiv ?: 0.0) < -15.0) {
                warnings.add("Possible vacuum leak: MAF reads ${"%.1f".format(avgDiv)}% vs MAP & LTFT is ${"%+.1f".format(avgLtft)}%")
            } else if (absDiv > 25.0) {
                warnings.add("Dirty/skewed MAF sensor: MAF vs Speed-Density divergence ${"%+.1f".format(avgDiv)}%")
            } else {
                warnings.add("High Long-Term Fuel Trim (${"%+.1f".format(avgLtft)}%) — check intake/injectors/O2")
            }
        } else if (status == HealthStatus.WATCH) {
            warnings.add("Watch intake/fuel trim: MAF diff ${avgDiv?.let { "%+.1f%%".format(it) } ?: "N/A"}, LTFT ${avgLtft?.let { "%+.1f%%".format(it) } ?: "N/A"}")
        }

        return MafEval(avgDiv, avgLtft, status)
    }

    private data class CatEval(val upstreamAmpV: Double?, val downstreamAmpV: Double?, val efficiencyRatio: Double?, val status: HealthStatus)

    private fun evaluateCatalystAndO2(
        byPid: Map<String, List<SensorReadingEntity>>,
        warnings: MutableList<String>
    ): CatEval {
        val up = byPid["0114"].orEmpty().mapNotNull { it.parsedValue }
        val down = byPid["0115"].orEmpty().mapNotNull { it.parsedValue }
        if (up.size < 2 && down.size < 2) {
            return CatEval(null, null, null, HealthStatus.INSUFFICIENT_DATA)
        }

        val upAmp = if (up.size >= 2) (up.max() - up.min()) else null
        val downAmp = if (down.size >= 2) (down.max() - down.min()) else null
        val ratio = if (upAmp != null && downAmp != null && upAmp > 0.1) {
            (1.0 - (downAmp / upAmp)).coerceIn(0.0, 1.0)
        } else null

        val status = when {
            upAmp != null && up.size >= 6 && upAmp < 0.15 -> {
                warnings.add("Upstream O2 sensor (0114) appears sluggish (swing only ${"%.2f".format(upAmp)} V)")
                HealthStatus.WARNING
            }
            ratio != null && up.size >= 5 && down.size >= 5 && ratio < 0.35 -> {
                warnings.add("Catalyst efficiency low (${"%.0f".format(ratio * 100)}%) — downstream O2 mirroring upstream")
                HealthStatus.WARNING
            }
            ratio != null && up.size >= 5 && down.size >= 5 && ratio < 0.55 -> {
                warnings.add("Watch catalytic converter efficiency (${"%.0f".format(ratio * 100)}%)")
                HealthStatus.WATCH
            }
            else -> HealthStatus.HEALTHY
        }

        return CatEval(upAmp, downAmp, ratio, status)
    }

    private data class EgrEval(val avgErrorPct: Double?, val peakErrorPct: Double?, val status: HealthStatus)

    private fun evaluateEgrHealth(
        byPid: Map<String, List<SensorReadingEntity>>,
        warnings: MutableList<String>
    ): EgrEval {
        val cmds = byPid["012C"].orEmpty()
        val errs = byPid["012D"].orEmpty()
        if (errs.isEmpty()) return EgrEval(null, null, HealthStatus.INSUFFICIENT_DATA)

        val activeErrors = mutableListOf<Double>()
        for (e in errs) {
            val errVal = e.parsedValue ?: continue
            val cmdVal = nearestValue(cmds, e.timestampMs, 3000L)
            if (cmdVal == null || cmdVal > 2.0) {
                activeErrors.add(abs(errVal))
            }
        }
        val list = if (activeErrors.isNotEmpty()) activeErrors else errs.mapNotNull { it.parsedValue?.let(::abs) }
        if (list.isEmpty()) return EgrEval(null, null, HealthStatus.INSUFFICIENT_DATA)

        val avgErr = list.average()
        val peakErr = list.max()
        val status = when {
            avgErr > 15.0 || peakErr > 25.0 -> {
                warnings.add("EGR valve sticking / carbon buildup suspected (avg err ${"%.1f".format(avgErr)}%, peak ${"%.1f".format(peakErr)}%)")
                HealthStatus.WARNING
            }
            avgErr > 8.0 || peakErr > 15.0 -> {
                warnings.add("Watch EGR flow error (avg ${"%.1f".format(avgErr)}%)")
                HealthStatus.WATCH
            }
            else -> HealthStatus.HEALTHY
        }
        return EgrEval(avgErr, peakErr, status)
    }

    private data class BattEval(val minRestartV: Double?, val avgChargingV: Double?, val status: HealthStatus)

    private fun evaluateBatteryAndAlternator(
        byPid: Map<String, List<SensorReadingEntity>>,
        warnings: MutableList<String>
    ): BattEval {
        val volts = byPid["0142"].orEmpty()
        val rpms = byPid["010C"].orEmpty()
        if (volts.isEmpty()) return BattEval(null, null, HealthStatus.INSUFFICIENT_DATA)

        val runningVolts = mutableListOf<Double>()
        val restartVolts = mutableListOf<Double>()
        var prevRpm: Double? = null

        for (v in volts) {
            val vVal = v.parsedValue ?: continue
            val rpm = nearestValue(rpms, v.timestampMs, 3000L)
            if (rpm != null) {
                if (rpm > 650.0) {
                    runningVolts.add(vVal)
                    if (prevRpm != null && prevRpm <= 10.0) {
                        restartVolts.add(vVal)
                    }
                } else {
                    restartVolts.add(vVal)
                }
                prevRpm = rpm
            } else {
                runningVolts.add(vVal)
            }
        }

        val minRestart = (if (restartVolts.isNotEmpty()) restartVolts else volts.mapNotNull { it.parsedValue }).minOrNull()
        val avgCharging = if (runningVolts.isNotEmpty()) runningVolts.average() else null

        val status = when {
            (avgCharging != null && (avgCharging < 13.0 || avgCharging > 15.1)) ||
                (minRestart != null && minRestart < 10.0) -> {
                warnings.add("Battery/Alternator warning: charging ${avgCharging?.let { "%.2fV".format(it) } ?: "N/A"}, min ${minRestart?.let { "%.2fV".format(it) } ?: "N/A"}")
                HealthStatus.WARNING
            }
            (avgCharging != null && avgCharging < 13.5) || (minRestart != null && minRestart < 10.8) -> {
                warnings.add("Watch 12V battery / Eco Idle cranking dip (${minRestart?.let { "%.2fV".format(it) } ?: "N/A"})")
                HealthStatus.WATCH
            }
            else -> HealthStatus.HEALTHY
        }
        return BattEval(minRestart, avgCharging, status)
    }

    private data class EcoEval(
        val score: Int,
        val ecoIdleSavedPkr: Double,
        val stationaryBurnedPkr: Double,
        val hardPedalEvents: Int
    )

    private fun evaluateEcoDriving(
        byPid: Map<String, List<SensorReadingEntity>>,
        ecoIdleStoppedSeconds: Long,
        stationaryIdleSeconds: Long,
        petrolPricePerLitrePkr: Double,
        warnings: MutableList<String>
    ): EcoEval {
        val pedals = byPid["0149"].orEmpty().mapNotNull { it.parsedValue }
        val mafs = byPid["0110"].orEmpty().mapNotNull { it.parsedValue }

        val hardPedalEvents = pedals.count { it > 55.0 } +
            if (pedals.isEmpty()) mafs.count { it > 12.0 } else 0

        // Typical 658cc Mira e:S warm idle fuel rate ~0.55 L/h
        val idleLph = 0.55
        val ecoIdleSavedPkr = (ecoIdleStoppedSeconds / 3600.0) * idleLph * petrolPricePerLitrePkr
        val stationaryBurnedPkr = (stationaryIdleSeconds / 3600.0) * idleLph * petrolPricePerLitrePkr

        var score = 95
        score -= (hardPedalEvents * 4).coerceAtMost(40)
        if (stationaryIdleSeconds > 300) {
            score -= ((stationaryIdleSeconds - 300) / 60).toInt().coerceAtMost(20)
        }
        if (ecoIdleStoppedSeconds > 30) {
            score = (score + 5).coerceAtMost(100)
        }
        val finalScore = score.coerceIn(10, 100)

        if (hardPedalEvents >= 5) {
            warnings.add("Eco tip: $hardPedalEvents hard-pedal launches (>55%) increased fuel burn")
        }
        return EcoEval(finalScore, ecoIdleSavedPkr, stationaryBurnedPkr, hardPedalEvents)
    }

    /** Binary search over readings already sorted by time (was a linear scan per lookup). */
    private fun nearestValue(
        sortedReadings: List<SensorReadingEntity>,
        targetTs: Long,
        maxDeltaMs: Long
    ): Double? {
        if (sortedReadings.isEmpty()) return null
        var lo = 0
        var hi = sortedReadings.size - 1
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (sortedReadings[mid].timestampMs < targetTs) lo = mid + 1 else hi = mid
        }
        var best: Double? = null
        var bestDiff = Long.MAX_VALUE
        for (i in maxOf(0, lo - 2)..minOf(sortedReadings.size - 1, lo + 2)) {
            val r = sortedReadings[i]
            val v = r.parsedValue ?: continue
            val diff = abs(r.timestampMs - targetTs)
            if (diff <= maxDeltaMs && diff < bestDiff) {
                bestDiff = diff
                best = v
            }
        }
        return best
    }
}
