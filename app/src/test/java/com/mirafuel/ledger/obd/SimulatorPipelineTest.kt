package com.mirafuel.ledger.obd

import com.mirafuel.ledger.database.entity.DataQuality
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.maintenance.engine.Component
import com.mirafuel.ledger.maintenance.engine.DriveFeatureExtractor
import com.mirafuel.ledger.maintenance.engine.HealthTrendAnalyzer
import com.mirafuel.ledger.maintenance.engine.MonitorResult
import com.mirafuel.ledger.sensors.PollScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * End-to-end: simulator → ELM327 client → CAN parser → PID decoder → tiered polling →
 * trip features → cross-trip health model. Uses a fake clock so a 15-minute drive
 * runs instantly.
 */
class SimulatorPipelineTest {

    private suspend fun simulateTrip(scenario: SimulatedElm327Transport.Scenario, seconds: Int): Pair<List<SensorReadingEntity>, List<Mode06Test>> {
        var now = 1_700_000_000_000L
        val sim = SimulatedElm327Transport(scenario) { now }
        sim.connect()
        val client = Elm327Client(sim)
        assertTrue(client.initialize().isSuccess)
        val supported = client.discoverSupportedPids().getOrThrow()
            .sensorStatuses.filterValues { it.name == "SUPPORTED" }.keys
        val readings = ArrayList<SensorReadingEntity>()
        var rpm = 1.0
        for (cycle in 0 until seconds) {
            for (pid in PollScheduler.pidsForCycle(cycle.toLong(), supported, engineStopped = rpm <= 0.0)) {
                val res = client.queryPid(pid).getOrNull() ?: continue
                val v = res.first.numericValue ?: continue
                if (pid == ObdPid.RPM) rpm = v
                readings.add(SensorReadingEntity(tripId = 1, timestampMs = now, pid = pid.code, rawResponse = res.second, parsedValue = v, unit = pid.unit, dataQuality = DataQuality.VALID, sourceEcuAddress = "7E8"))
            }
            now += 1000L
        }
        val mids = client.discoverMode06Mids().getOrThrow()
        return readings to client.readMode06(mids)
    }

    @Test
    fun `healthy commute stays healthy and worn car lights up the right components`() = runTest {
        val extractor = DriveFeatureExtractor()
        val (healthyReadings, healthyMon) = simulateTrip(SimulatedElm327Transport.Scenario.KARACHI_COMMUTE, 900)
        val (wornReadings, wornMon) = simulateTrip(SimulatedElm327Transport.Scenario.WORN_CAR, 900)

        val hf = extractor.extract(1, 0, healthyReadings, 9.0, 900, 0.45)
        val wf = extractor.extract(2, 0, wornReadings, 9.0, 900, 0.55)

        // Healthy: smooth idle, charging ~14.2 V, Eco Idle stops seen, catalyst fine
        assertTrue("healthy idle std ${hf.idleRpmStd}", (hf.idleRpmStd ?: 99.0) < 20.0)
        assertEquals(14.2, hf.chargingCruiseV!!, 0.25)
        assertTrue("eco-idle voltage ${hf.engineOffMinV}", (hf.engineOffMinV ?: 0.0) > 12.3)
        assertTrue("cat ${hf.catIndex}", (hf.catIndex ?: 1.0) < 0.3)
        assertTrue(hf.coldStart)
        // Worn: everything the scenario breaks
        assertTrue("worn idle std ${wf.idleRpmStd}", (wf.idleRpmStd ?: 0.0) > 35.0)
        assertTrue("worn charging ${wf.chargingCruiseV}", (wf.chargingCruiseV ?: 99.0) < 13.3)
        assertTrue("worn cat ${wf.catIndex}", (wf.catIndex ?: 0.0) > 0.45)
        assertTrue("worn trim gap", (wf.trimIdleTotal ?: 0.0) - (wf.trimCruiseTotal ?: 0.0) > 5.0)
        assertTrue("worn coolant ${wf.coolantCruiseC}", (wf.coolantCruiseC ?: 99.0) < 80.0)
        assertTrue("worn wot ${wf.wotMapDeficitKpa}", (wf.wotMapDeficitKpa ?: 0.0) > 11.0)

        fun mon(list: List<Mode06Test>) = list.map { MonitorResult(it.mid, it.tid, it.monitorName, it.value, it.passed, it.limitUsage) }
        val analyzer = HealthTrendAnalyzer()
        fun series(f: DriveFeatureEntity) = (0 until 6).map { f.copy(tripId = it.toLong(), timestampMs = it * 86_400_000L) }

        val healthy = analyzer.analyze(series(hf), monitors = mon(healthyMon))
        val worn = analyzer.analyze(series(wf), monitors = mon(wornMon))
        val healthyBad = healthy.components.filter { it.status == HealthStatus.WARNING }.map { it.component }
        assertTrue("healthy car warnings: $healthyBad", healthyBad.isEmpty())
        val wornBad = worn.components.filter { it.status != HealthStatus.HEALTHY }.map { it.component }.toSet()
        for (c in listOf(Component.CHARGING, Component.IGNITION, Component.CATALYST, Component.COOLING, Component.AIR_INTAKE, Component.FUEL_SYSTEM)) {
            assertTrue("$c expected in $wornBad", c in wornBad)
        }
        assertTrue(worn.overallScore < healthy.overallScore)
    }

    @Test
    fun `worn car reports pending P0171 and clearing works`() = runTest {
        val sim = SimulatedElm327Transport(SimulatedElm327Transport.Scenario.WORN_CAR)
        sim.connect()
        val client = Elm327Client(sim)
        client.initialize()
        val dtcs = client.readAllDtcs().getOrThrow()
        assertEquals(listOf("P0171"), dtcs.pending.map { it.code })
        assertTrue(dtcs.readiness.isNotEmpty())
        assertTrue(client.clearDtcs().isSuccess)
        assertTrue(client.readAllDtcs().getOrThrow().pending.isEmpty())
    }
}
