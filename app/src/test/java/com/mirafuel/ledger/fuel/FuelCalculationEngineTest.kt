package com.mirafuel.ledger.fuel

import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.ConfidenceLevel
import com.mirafuel.ledger.database.entity.FuelCalculationMethod
import com.mirafuel.ledger.obd.FuelSystemLoopState
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import org.junit.Assert.*
import org.junit.Test

class FuelCalculationEngineTest {

    private val engine = FuelCalculationEngine(displacementCc = 658, maxIntegrationGapSeconds = 10.0)
    private val baselineCal = CalibrationProfileEntity(
        version = 1,
        createdAtMs = 0L,
        volumetricEfficiencyBase = 0.82,
        petrolDensityGPerL = 745.0,
        stoichiometricAfr = 14.7,
        calibrationFactor = 1.0,
        isCalibrated = false
    )

    @Test
    fun `direct ECU fuel rate 015E takes priority and integrates accurately`() {
        val snap = LiveSensorSnapshot(
            timestampMs = 1000L,
            rpm = 1800.0,
            mapKpa = 45.0,
            mafGps = 4.0,
            directFuelRateLph = 1.80,
            communicationHealthy = true
        )
        val est = engine.estimateInstantaneousFuelRate(snap, baselineCal)!!
        assertEquals(FuelCalculationMethod.DIRECT_ECU, est.method)
        assertEquals(ConfidenceLevel.HIGH, est.confidence)
        assertEquals(1.80, est.fuelRateLph, 0.001)

        // 1.80 L/h over 2.0 seconds = 1.80 * 2 / 3600 = 0.001 L
        val step = engine.integrateStep(1.80, est, 1000L, 3000L)
        assertFalse(step.gapRejected)
        assertEquals(0.001, step.fuelConsumedLitres, 1e-6)
    }

    @Test
    fun `large communication gap is rejected rather than silently interpolated`() {
        val snap = LiveSensorSnapshot(timestampMs = 30_000L, rpm = 1500.0, directFuelRateLph = 2.0, communicationHealthy = true)
        val est = engine.estimateInstantaneousFuelRate(snap, baselineCal)!!
        val step = engine.integrateStep(2.0, est, 1000L, 30_000L)
        assertTrue(step.gapRejected)
        assertEquals(0.0, step.fuelConsumedLitres, 0.0)
        assertEquals(ConfidenceLevel.INCOMPLETE, step.confidence)
    }

    @Test
    fun `MAF calculation does not double-count trims when commanded equivalence ratio is present`() {
        val snap = LiveSensorSnapshot(
            rpm = 2000.0,
            mafGps = 3.0,
            stftPct = 10.0,
            ltftPct = 5.0,
            commandedEqRatio = 1.0,
            fuelSystemLoop = FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK,
            communicationHealthy = true
        )
        val mult = engine.computeFuelTrimMultiplier(snap)
        assertEquals(1.0, mult, 1e-6)
        val est = engine.estimateInstantaneousFuelRate(snap, baselineCal)!!
        assertEquals(FuelCalculationMethod.MAF_ESTIMATED, est.method)
        val expectedLph = (3.0 * 3600.0) / (14.7 * 745.0)
        assertEquals(expectedLph, est.fuelRateLph, 0.001)
    }

    @Test
    fun `Speed Density calculation on Dataset A and Dataset B produces realistic Mira eS idle fuel rates`() {
        val datasetA = LiveSensorSnapshot(
            rpm = 1138.0,
            mapKpa = 36.0,
            coolantTempC = 95.0,
            calculatedLoadPct = 19.61,
            stftPct = 3.13,
            ltftPct = 2.34,
            moduleVoltageV = 13.6,
            fuelSystemLoop = FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK,
            communicationHealthy = true
        )
        val estA = engine.estimateInstantaneousFuelRate(datasetA, baselineCal)!!
        assertEquals(FuelCalculationMethod.MAP_ESTIMATED, estA.method)
        assertEquals(ConfidenceLevel.LOW, estA.confidence)
        assertTrue("Expected 0.35..1.2 L/h for 658cc fast idle, got ${estA.fuelRateLph}", estA.fuelRateLph in 0.35..1.2)

        val datasetB = LiveSensorSnapshot(
            rpm = 794.0,
            mapKpa = 36.0,
            coolantTempC = 85.0,
            calculatedLoadPct = 21.96,
            stftPct = 7.81,
            ltftPct = 11.72,
            moduleVoltageV = 14.9,
            fuelSystemLoop = FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK,
            communicationHealthy = true
        )
        val estB = engine.estimateInstantaneousFuelRate(datasetB, baselineCal)!!
        assertEquals(FuelCalculationMethod.MAP_ESTIMATED, estB.method)
        assertTrue("Expected 0.25..0.9 L/h for 658cc warm idle, got ${estB.fuelRateLph}", estB.fuelRateLph in 0.25..0.9)
    }

    @Test
    fun `Eco Idle RPM zero accumulates zero fuel`() {
        val ecoStop = LiveSensorSnapshot(rpm = 0.0, mapKpa = 99.0, communicationHealthy = true)
        val est = engine.estimateInstantaneousFuelRate(ecoStop, baselineCal)!!
        assertEquals(0.0, est.fuelRateLph, 0.0)
    }
}
