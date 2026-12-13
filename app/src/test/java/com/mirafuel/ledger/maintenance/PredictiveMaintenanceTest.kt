package com.mirafuel.ledger.maintenance

import com.mirafuel.ledger.database.entity.DataQuality
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import org.junit.Assert.*
import org.junit.Test

class PredictiveMaintenanceTest {

    private fun reading(pid: String, value: Double, ts: Long): SensorReadingEntity =
        SensorReadingEntity(
            tripId = 1L,
            timestampMs = ts,
            pid = pid,
            rawResponse = "SIM",
            parsedValue = value,
            unit = "",
            dataQuality = DataQuality.VALID,
            sourceEcuAddress = "7E8"
        )

    @Test
    fun `detects healthy Mira eS drive and computes Eco Idle rupee savings`() {
        val engine = PredictiveMaintenanceEngine()
        val readings = listOf(
            reading("010C", 1138.0, 1000L),
            reading("010B", 36.0, 1000L),
            reading("0110", 1.95, 1000L),
            reading("010F", 36.0, 1000L),
            reading("0107", 2.34, 1000L),
            reading("0142", 14.1, 1000L),
            reading("012C", 4.0, 1000L),
            reading("012D", 1.5, 1000L),
            reading("0149", 18.0, 1000L)
        )

        val snap = engine.analyzeDrive(
            tripId = 1L,
            readings = readings,
            ecoIdleStoppedSeconds = 120L,
            stationaryIdleSeconds = 60L,
            petrolPricePerLitrePkr = 300.0
        )

        assertEquals(HealthStatus.HEALTHY, snap.mafVacuumStatus)
        assertEquals(HealthStatus.HEALTHY, snap.egrStatus)
        assertEquals(HealthStatus.HEALTHY, snap.batteryAlternatorStatus)
        assertTrue(snap.overallHealthScore >= 90)
        assertTrue(snap.ecoIdleSavedPkr > 5.0)
        assertTrue(snap.ecoDrivingScore >= 90)
    }

    @Test
    fun `flags vacuum leak, EGR sticking, weak battery, and catalyst mirroring warnings`() {
        val engine = PredictiveMaintenanceEngine()
        val readings = listOf(
            // Vacuum leak: low MAF vs high MAP/RPM + high +15% LTFT
            reading("010C", 2000.0, 1000L),
            reading("010B", 60.0, 1000L),
            reading("0110", 2.0, 1000L),
            reading("0107", 15.0, 1000L),
            // EGR sticking: 22% error when commanded
            reading("012C", 15.0, 1000L),
            reading("012D", 22.0, 1000L),
            // Weak alternator/battery: 12.4 V while running
            reading("0142", 12.4, 1000L),
            // Downstream O2 mirroring upstream O2
            reading("0114", 0.10, 1000L),
            reading("0114", 0.85, 2000L),
            reading("0114", 0.12, 3000L),
            reading("0114", 0.88, 4000L),
            reading("0114", 0.15, 5000L),
            reading("0115", 0.15, 1000L),
            reading("0115", 0.80, 2000L),
            reading("0115", 0.18, 3000L),
            reading("0115", 0.78, 4000L),
            reading("0115", 0.20, 5000L)
        )

        val snap = engine.analyzeDrive(
            tripId = 2L,
            readings = readings,
            ecoIdleStoppedSeconds = 0L,
            stationaryIdleSeconds = 600L,
            petrolPricePerLitrePkr = 300.0
        )

        assertEquals(HealthStatus.WARNING, snap.overallStatus)
        assertEquals(HealthStatus.WARNING, snap.mafVacuumStatus)
        assertEquals(HealthStatus.WARNING, snap.egrStatus)
        assertEquals(HealthStatus.WARNING, snap.batteryAlternatorStatus)
        assertEquals(HealthStatus.WARNING, snap.catO2Status)
        assertTrue(snap.overallHealthScore < 40)
        assertTrue(snap.activeWarnings.isNotBlank())
    }
}
