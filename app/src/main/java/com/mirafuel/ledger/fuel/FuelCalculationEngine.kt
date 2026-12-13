package com.mirafuel.ledger.fuel

import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.ConfidenceLevel
import com.mirafuel.ledger.database.entity.FuelCalculationMethod
import com.mirafuel.ledger.obd.FuelSystemLoopState
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import kotlin.math.max

data class FuelRateEstimate(
    val fuelRateLph: Double,
    val uncalibratedFuelRateLph: Double,
    val method: FuelCalculationMethod,
    val confidence: ConfidenceLevel,
    val estimatedMafGps: Double?,
    val effectiveAfr: Double,
    val notes: String
)

data class FuelIntegrationStep(
    val deltaSeconds: Double,
    val fuelConsumedLitres: Double,
    val uncalibratedFuelLitres: Double,
    val method: FuelCalculationMethod,
    val confidence: ConfidenceLevel,
    val gapRejected: Boolean = false
)

/**
 * Independently testable Fuel Calculation Engine for 2014 Daihatsu Mira e:S (658 cc, 4-stroke petrol).
 *
 * Priority hierarchy:
 *  1. DIRECT_ECU (PID 015E)
 *  2. MAF_ESTIMATED (PID 0110)
 *  3. MAP_ESTIMATED (Speed Density using PID 010B MAP + 010C RPM + 658 cc displacement)
 *  -> Wraps into CALIBRATED_MODEL when a multi-fill-up CalibrationProfile is active for estimated methods.
 */
class FuelCalculationEngine(
    private val displacementCc: Int = 658,
    private val maxIntegrationGapSeconds: Double = 10.0
) {
    private val displacementM3: Double = displacementCc / 1_000_000.0

    fun estimateInstantaneousFuelRate(
        snapshot: LiveSensorSnapshot,
        calibration: CalibrationProfileEntity
    ): FuelRateEstimate? {
        // Eco Idle / Engine Stopped: zero fuel accumulation
        val rpm = snapshot.rpm
        if (rpm != null && rpm <= 0.0) {
            return FuelRateEstimate(
                fuelRateLph = 0.0,
                uncalibratedFuelRateLph = 0.0,
                method = FuelCalculationMethod.DIRECT_ECU,
                confidence = ConfidenceLevel.HIGH,
                estimatedMafGps = 0.0,
                effectiveAfr = calibration.stoichiometricAfr,
                notes = "Engine stopped (RPM=0 / Eco Idle)"
            )
        }

        // Priority 1: Direct ECU Fuel Rate (PID 015E)
        snapshot.directFuelRateLph?.let { directLph ->
            if (directLph >= 0.0) {
                return FuelRateEstimate(
                    fuelRateLph = directLph,
                    uncalibratedFuelRateLph = directLph,
                    method = FuelCalculationMethod.DIRECT_ECU,
                    confidence = ConfidenceLevel.HIGH,
                    estimatedMafGps = snapshot.mafGps,
                    effectiveAfr = calibration.stoichiometricAfr,
                    notes = "Direct ECU PID 015E"
                )
            }
        }

        val effectiveAfr = computeEffectiveAfr(snapshot, calibration.stoichiometricAfr)
        val trimMultiplier = computeFuelTrimMultiplier(snapshot)

        // Priority 2: MAF-based calculation (PID 0110)
        snapshot.mafGps?.let { maf ->
            if (maf >= 0.0) {
                val baseLph = (maf * 3600.0) / (effectiveAfr * calibration.petrolDensityGPerL)
                val uncalibratedLph = max(0.0, baseLph * trimMultiplier)
                val calibratedLph = if (calibration.isCalibrated) {
                    uncalibratedLph * calibration.calibrationFactor
                } else {
                    uncalibratedLph
                }
                val method = if (calibration.isCalibrated) {
                    FuelCalculationMethod.CALIBRATED_MODEL
                } else {
                    FuelCalculationMethod.MAF_ESTIMATED
                }
                val confidence = if (calibration.isCalibrated) ConfidenceLevel.HIGH else ConfidenceLevel.MEDIUM
                return FuelRateEstimate(
                    fuelRateLph = calibratedLph,
                    uncalibratedFuelRateLph = uncalibratedLph,
                    method = method,
                    confidence = confidence,
                    estimatedMafGps = maf,
                    effectiveAfr = effectiveAfr,
                    notes = "MAF-based (${if (calibration.isCalibrated) "calibrated" else "uncalibrated"})"
                )
            }
        }

        // Priority 3: MAP-based Speed Density (confirmed available on 2014 Mira e:S)
        val mapKpa = snapshot.mapKpa
        if (rpm != null && rpm > 0.0 && mapKpa != null && mapKpa > 0.0) {
            val intakeTempC = snapshot.intakeAirTempC
                ?: estimateIntakeAirTempC(snapshot.coolantTempC)
            val intakeTempK = intakeTempC + 273.15
            val mapPa = mapKpa * 1000.0

            // Ideal Gas Law: rho = P / (R_air * T), R_air = 287.058 J/(kg*K)
            val airDensityKgPerM3 = mapPa / (R_SPECIFIC_AIR * intakeTempK)

            // 4-stroke intake volume flow = Displacement * (RPM / 60) / 2
            val intakeVolumeFlowM3PerS = displacementM3 * (rpm / 60.0) / 2.0

            val ve = computeVolumetricEfficiency(
                baseVe = calibration.volumetricEfficiencyBase,
                rpm = rpm,
                mapKpa = mapKpa
            )

            // Air mass flow in g/s
            val estimatedMafGps = airDensityKgPerM3 * intakeVolumeFlowM3PerS * ve * 1000.0
            val baseLph = (estimatedMafGps * 3600.0) / (effectiveAfr * calibration.petrolDensityGPerL)
            val uncalibratedLph = max(0.0, baseLph * trimMultiplier)

            val calibratedLph = if (calibration.isCalibrated) {
                uncalibratedLph * calibration.calibrationFactor
            } else {
                uncalibratedLph
            }

            val method = if (calibration.isCalibrated) {
                FuelCalculationMethod.CALIBRATED_MODEL
            } else {
                FuelCalculationMethod.MAP_ESTIMATED
            }
            val confidence = if (calibration.isCalibrated) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW

            return FuelRateEstimate(
                fuelRateLph = calibratedLph,
                uncalibratedFuelRateLph = uncalibratedLph,
                method = method,
                confidence = confidence,
                estimatedMafGps = estimatedMafGps,
                effectiveAfr = effectiveAfr,
                notes = "Speed Density MAP=${mapKpa}kPa RPM=${rpm.toInt()} VE=${"%.2f".format(ve)}"
            )
        }

        return null
    }

    /**
     * Numerical integration using actual timestamps.
     * Conservative gap policy: if dt > maxIntegrationGapSeconds, do NOT silently interpolate
     * fuel across the blind window; return 0 fuel and flag gapRejected = true.
     */
    fun integrateStep(
        prevRateLph: Double,
        currEstimate: FuelRateEstimate,
        prevTimestampMs: Long,
        currTimestampMs: Long
    ): FuelIntegrationStep {
        val dtSec = (currTimestampMs - prevTimestampMs) / 1000.0
        if (dtSec <= 0.0) {
            return FuelIntegrationStep(
                deltaSeconds = 0.0,
                fuelConsumedLitres = 0.0,
                uncalibratedFuelLitres = 0.0,
                method = currEstimate.method,
                confidence = currEstimate.confidence
            )
        }

        if (dtSec > maxIntegrationGapSeconds) {
            return FuelIntegrationStep(
                deltaSeconds = dtSec,
                fuelConsumedLitres = 0.0,
                uncalibratedFuelLitres = 0.0,
                method = currEstimate.method,
                confidence = ConfidenceLevel.INCOMPLETE,
                gapRejected = true
            )
        }

        // Trapezoidal numerical integration
        val avgLph = (prevRateLph + currEstimate.fuelRateLph) / 2.0
        val avgUncalLph = (prevRateLph + currEstimate.uncalibratedFuelRateLph) / 2.0
        val litres = avgLph * dtSec / 3600.0
        val uncalLitres = avgUncalLph * dtSec / 3600.0

        return FuelIntegrationStep(
            deltaSeconds = dtSec,
            fuelConsumedLitres = max(0.0, litres),
            uncalibratedFuelLitres = max(0.0, uncalLitres),
            method = currEstimate.method,
            confidence = currEstimate.confidence,
            gapRejected = false
        )
    }

    /**
     * Accounts for Commanded Equivalence Ratio (PID 0144) and Open-Loop enrichment.
     * Avoids double-counting fuel trims when Commanded Equivalence Ratio is used.
     */
    fun computeEffectiveAfr(snapshot: LiveSensorSnapshot, stoichAfr: Double): Double {
        snapshot.commandedEqRatio?.let { lambda ->
            if (lambda in 0.5..1.5) {
                return stoichAfr * lambda
            }
        }
        // Open-loop enrichment (cold start or high-load acceleration)
        return when (snapshot.fuelSystemLoop) {
            FuelSystemLoopState.OPEN_LOOP_INSUFFICIENT_TEMP -> stoichAfr * 0.88 // ~12.9:1 warm-up enrichment
            FuelSystemLoopState.OPEN_LOOP_ENGINE_LOAD_OR_DECEL -> {
                val load = snapshot.calculatedLoadPct ?: 50.0
                val pedal = snapshot.pedalPosPct ?: 0.0
                if (load > 70.0 || pedal > 70.0) stoichAfr * 0.85 else stoichAfr
            }
            else -> stoichAfr
        }
    }

    /**
     * Applies STFT + LTFT ONLY in closed-loop operation when Commanded Equivalence Ratio
     * is not already reflecting the trim, preventing double-correction.
     */
    fun computeFuelTrimMultiplier(snapshot: LiveSensorSnapshot): Double {
        if (snapshot.commandedEqRatio != null) {
            return 1.0
        }
        val isClosedLoop = snapshot.fuelSystemLoop == FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK ||
            snapshot.fuelSystemLoop == FuelSystemLoopState.CLOSED_LOOP_O2_FAULT ||
            snapshot.fuelSystemLoop == FuelSystemLoopState.UNKNOWN

        if (!isClosedLoop) {
            // In open loop, only LTFT is typically carried as a learned base offset
            val ltft = (snapshot.ltftPct ?: 0.0).coerceIn(-25.0, 25.0)
            return 1.0 + (ltft / 100.0)
        }

        val stft = (snapshot.stftPct ?: 0.0).coerceIn(-25.0, 25.0)
        val ltft = (snapshot.ltftPct ?: 0.0).coerceIn(-25.0, 25.0)
        return (1.0 + (stft + ltft) / 100.0).coerceIn(0.65, 1.40)
    }

    /**
     * Configurable Volumetric Efficiency (VE) curve for small naturally-aspirated 3-cyl 658cc KF-VE engine.
     * Gently increases with mid-range RPM and higher MAP, bounded to realistic physical limits.
     */
    fun computeVolumetricEfficiency(baseVe: Double, rpm: Double, mapKpa: Double): Double {
        val rpmFactor = when {
            rpm < 1200.0 -> 0.94
            rpm < 2500.0 -> 0.98
            rpm < 4500.0 -> 1.03
            else -> 0.99
        }
        val loadFactor = if (mapKpa > 75.0) 1.04 else 1.0
        return (baseVe * rpmFactor * loadFactor).coerceIn(0.60, 0.98)
    }

    /**
     * Conservative fallback if PID 010F (IAT) is unsupported:
     * Underhood air in Karachi traffic is typically ~35°C when warm, slightly cooler on cold start.
     */
    private fun estimateIntakeAirTempC(coolantTempC: Double?): Double {
        return when {
            coolantTempC == null -> 35.0
            coolantTempC < 50.0 -> 28.0
            else -> 36.0
        }
    }

    companion object {
        const val R_SPECIFIC_AIR = 287.058 // J / (kg * K)
    }
}
