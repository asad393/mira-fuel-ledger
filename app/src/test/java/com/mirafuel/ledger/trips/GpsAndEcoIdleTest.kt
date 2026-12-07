package com.mirafuel.ledger.trips

import com.mirafuel.ledger.gps.GpsDistanceFilter
import com.mirafuel.ledger.gps.GpsPoint
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import org.junit.Assert.*
import org.junit.Test

class GpsAndEcoIdleTest {

    @Test
    fun `GPS filter suppresses stationary drift and rejects impossible jumps`() {
        val filter = GpsDistanceFilter()
        val p1 = GpsPoint(24.8607, 67.0011, 1_000L, 8f, 0f) // Karachi Saddar
        assertTrue(filter.evaluateStep(null, p1).accepted)

        // 1.5m drift while stationary -> suppressed
        val pDrift = GpsPoint(24.86071, 67.00111, 3_000L, 10f, 0.1f)
        val driftRes = filter.evaluateStep(p1, pDrift)
        assertFalse(driftRes.accepted)
        assertEquals(0.0, driftRes.deltaKm, 0.0)

        // Realistic 1 km move in 60s (60 km/h) -> accepted
        val pDrive = GpsPoint(24.8697, 67.0011, 61_000L, 6f, 16.6f)
        val driveRes = filter.evaluateStep(p1, pDrive)
        assertTrue(driveRes.accepted)
        assertEquals(1.0, driveRes.deltaKm, 0.05)

        // Unrealistic 5 km jump in 2 seconds -> rejected
        val pJump = GpsPoint(24.9147, 67.0011, 63_000L, 10f, 5f)
        assertFalse(filter.evaluateStep(pDrive, pJump).accepted)
    }

    @Test
    fun `Eco Idle state machine distinguishes stop-start from parked trip end`() {
        val sm = EcoIdleStateMachine(ecoIdleMaxSeconds = 120L, tripEndDelaySeconds = 300L)

        val driving = LiveSensorSnapshot(rpm = 2100.0, speedKmh = 45.0, communicationHealthy = true)
        val t1 = sm.evaluate(driving, 45.0, 10_000L)
        assertEquals(EngineOperationalState.DRIVING, t1.state)
        assertTrue(t1.shouldAccumulateFuel)

        // Traffic signal: Eco Idle kicks in -> RPM = 0, do not end trip, do not accumulate fuel
        val ecoStop = LiveSensorSnapshot(rpm = 0.0, speedKmh = 0.0, communicationHealthy = true)
        val t2 = sm.evaluate(ecoStop, 0.0, 20_000L)
        assertEquals(EngineOperationalState.ECO_IDLE_AUTO_STOP, t2.state)
        assertFalse(t2.shouldAccumulateFuel)
        assertFalse(t2.shouldAutoEndTrip)

        // Signal turns green: engine restarts
        val restart = LiveSensorSnapshot(rpm = 950.0, speedKmh = 5.0, communicationHealthy = true)
        val t3 = sm.evaluate(restart, 5.0, 45_000L)
        assertEquals(EngineOperationalState.ENGINE_RESTARTING, t3.state)
        assertTrue(t3.shouldAccumulateFuel)

        // Parked for > 300s -> auto-end trip
        sm.evaluate(ecoStop, 0.0, 100_000L)
        val parked = sm.evaluate(ecoStop, 0.0, 410_000L)
        assertEquals(EngineOperationalState.PARKED_ENGINE_OFF, parked.state)
        assertTrue(parked.shouldAutoEndTrip)
    }
}
