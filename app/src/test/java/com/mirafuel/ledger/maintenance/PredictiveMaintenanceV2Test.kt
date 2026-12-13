package com.mirafuel.ledger.maintenance

import com.mirafuel.ledger.database.entity.DataQuality
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import com.mirafuel.ledger.maintenance.engine.Component
import com.mirafuel.ledger.maintenance.engine.DriveFeatureExtractor
import com.mirafuel.ledger.maintenance.engine.DtcSummary
import com.mirafuel.ledger.maintenance.engine.HealthTrendAnalyzer
import com.mirafuel.ledger.maintenance.engine.MonitorResult
import com.mirafuel.ledger.maintenance.engine.ServiceInterval
import com.mirafuel.ledger.maintenance.engine.ServiceItem
import com.mirafuel.ledger.maintenance.engine.ServiceSchedule
import com.mirafuel.ledger.maintenance.engine.Stats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class PredictiveMaintenanceV2Test {

    private fun r(pid: String, v: Double, t: Long) = SensorReadingEntity(
        tripId = 1L, timestampMs = t, pid = pid, rawResponse = "SIM", parsedValue = v,
        unit = "", dataQuality = DataQuality.VALID, sourceEcuAddress = "7E8"
    )

    /** Builds a synthetic 20-minute Karachi trip sampled at 1 Hz. */
    private fun syntheticTrip(
        idleTps: Double = 12.0,
        chargingV: Double = 14.2,
        offV: Double = 12.6,
        idleTrim: Double = 2.0,
        cruiseTrim: Double = 1.0
    ): List<SensorReadingEntity> {
        val out = ArrayList<SensorReadingEntity>()
        val t0 = 1_000_000L
        for (s in 0 until 1200) {
            val t = t0 + s * 1000L
            val coolant = minOf(90.0, 40.0 + s * 0.12)          // cold start, warm after ~7 min
            val phase = s % 120
            val ecoStop = s > 600 && phase in 100..109          // Eco Idle stop at signals
            val idle = phase in 80..99 || ecoStop
            val wot = s > 600 && phase in 10..13
            val rpm = when {
                ecoStop -> 0.0
                idle -> 750.0 + 8.0 * sin(s.toDouble())
                wot -> 4200.0
                else -> 2200.0
            }
            val speed = when { idle -> 0.0; wot -> 45.0 + (phase - 10) * 8.0; else -> 50.0 }
            out += r("010C", rpm, t)
            out += r("010D", speed, t)
            out += r("010B", when { ecoStop -> 100.0; idle -> 33.0; wot -> 92.0; else -> 50.0 }, t)
            out += r("0111", when { idle -> idleTps; wot -> 85.0; else -> 25.0 }, t)
            out += r("0104", when { idle -> 22.0; wot -> 90.0; else -> 35.0 }, t)
            out += r("0106", if (idle) idleTrim - 1.0 else cruiseTrim - 1.0, t)
            out += r("0114", if (s % 2 == 0) 0.15 else 0.80, t)                       // healthy switching
            out += r("0115", 0.68 + 0.02 * sin(s / 7.0), t)                         // steady rear O2
            if (s % 3 == 0) {
                out += r("0107", 1.0, t)
                out += r("010E", if (wot) 18.0 else 12.0, t)
                out += r("0103", if (coolant < 70) 1.0 else 2.0, t)
            }
            if (s % 10 == 0 || ecoStop) {
                out += r("0105", coolant, t)
                out += r("0142", if (ecoStop) offV else chargingV, t)
                out += r("0133", 101.0, t)
            }
        }
        return out
    }

    @Test
    fun `feature extractor measures warm idle, charging, eco idle battery and catalyst`() {
        val f = DriveFeatureExtractor().extract(1L, 0L, syntheticTrip(), 12.0, 1200, 0.6)
        assertTrue(f.coldStart)
        assertNotNull(f.warmupRateCPerMin)
        assertEquals(750.0, f.idleRpmMean!!, 15.0)
        assertTrue("idle roughness ${f.idleRpmStd}", f.idleRpmStd!! < 15.0)
        assertEquals(12.0, f.idleThrottlePct!!, 0.01)
        assertEquals(33.0, f.idleMapKpa!!, 0.5)
        assertEquals(14.2, f.chargingCruiseV!!, 0.05)
        assertEquals(12.6, f.engineOffMinV!!, 0.05)
        assertTrue("cat index ${f.catIndex}", f.catIndex!! < 0.3)
        assertTrue("wot deficit ${f.wotMapDeficitKpa}", f.wotMapDeficitKpa!! in 5.0..12.0)
        assertEquals(20.0, f.kmPerL!!, 0.01)
        assertTrue(f.ecoScore in 1..100)
    }

    @Test
    fun `vacuum leak signature appears as idle-vs-cruise trim gap`() {
        val f = DriveFeatureExtractor().extract(1L, 0L, syntheticTrip(idleTrim = 14.0, cruiseTrim = 2.0), 12.0, 1200, 0.6)
        val gap = f.trimIdleTotal!! - f.trimCruiseTotal!!
        assertTrue("gap $gap", gap > 10.0)
    }

    private fun features(n: Int, f: (Int) -> DriveFeatureEntity.() -> DriveFeatureEntity): List<DriveFeatureEntity> =
        (0 until n).map { i ->
            val base = DriveFeatureEntity(tripId = i.toLong(), timestampMs = i * 86_400_000L, distanceKm = 25.0, kmPerL = 21.0)
            f(i)(base)
        }

    @Test
    fun `stable car is healthy with no projections`() {
        val list = features(30) { i -> { copy(chargingIdleV = 14.1 + (i % 3) * 0.05, idleThrottlePct = 12.0, engineOffMinV = 12.6) } }
        val report = HealthTrendAnalyzer().analyze(list, nowMs = 30 * 86_400_000L)
        assertEquals(HealthStatus.HEALTHY, report.overallStatus)
        val charging = report.components.first { it.component == Component.CHARGING }
        assertNull(charging.kmToAttention)
        assertTrue(report.overallScore >= 80)
    }

    @Test
    fun `declining charging voltage is projected before it reaches the warning limit`() {
        // 14.2 V falling ~0.02 V per trip of 25 km  => ~0.8 V per 1000 km
        val list = features(30) { i -> { copy(chargingIdleV = 14.2 - i * 0.02) } }
        val report = HealthTrendAnalyzer().analyze(list, nowMs = 30 * 86_400_000L)
        val charging = report.components.first { it.component == Component.CHARGING }
        val m = charging.metrics.first { it.def.key == "chgIdle" }
        assertNotNull("projection expected", m.kmToWarn)
        assertTrue("slope ${m.slopePer1000Km}", m.slopePer1000Km!! < -0.5)
        assertNotNull(m.daysToWarn)
        assertTrue(charging.status == HealthStatus.WATCH || charging.status == HealthStatus.WARNING)
    }

    @Test
    fun `throttle body carbon detected relative to this car's own baseline`() {
        val list = features(24) { i -> { copy(idleThrottlePct = if (i < 12) 12.0 else 17.5) } }
        val report = HealthTrendAnalyzer().analyze(list)
        val tb = report.components.first { it.component == Component.THROTTLE_BODY }
        assertEquals(HealthStatus.WARNING, tb.status)
        assertTrue(tb.recommendation.contains("throttle", ignoreCase = true))
    }

    @Test
    fun `service record resets baseline so a cleaned throttle body reads healthy`() {
        val list = features(24) { i -> { copy(idleThrottlePct = if (i < 12) 12.0 else 17.5) } }
        val reset = mapOf(Component.THROTTLE_BODY to 12 * 86_400_000L)
        val report = HealthTrendAnalyzer().analyze(list, resetPoints = reset)
        val tb = report.components.first { it.component == Component.THROTTLE_BODY }
        assertEquals(HealthStatus.HEALTHY, tb.status)
    }

    @Test
    fun `mode 06 misfire counts and dtcs are fused into component health`() {
        val list = features(5) { { copy(idleRpmStd = 15.0) } }
        val monitors = listOf(MonitorResult(0xA3, 0x0B, "Misfire Cylinder 2", 25.0, true, null))
        val dtcs = DtcSummary(confirmed = listOf("P0302"), pending = emptyList(), permanent = emptyList(), milOn = true)
        val report = HealthTrendAnalyzer().analyze(list, monitors = monitors, dtcs = dtcs)
        assertEquals(HealthStatus.WARNING, report.overallStatus)
        val ign = report.components.first { it.component == Component.IGNITION }
        assertTrue(ign.status != HealthStatus.HEALTHY)
        assertTrue(ign.detail.contains("Misfire"))
    }

    @Test
    fun `service schedule flags due oil change by km and by time`() {
        val day = 86_400_000L
        val now = 200 * day
        val records = listOf(
            ServiceRecordEntity(itemKey = ServiceItem.ENGINE_OIL.name, timestampMs = 100 * day, odometerKm = 50_000.0),
            ServiceRecordEntity(itemKey = ServiceItem.BATTERY.name, timestampMs = 0L)
        )
        val st = ServiceSchedule.evaluate(records, currentOdometerKm = 54_600.0, nowMs = now, kmPerDay = 40.0)
        val oil = st.first { it.item == ServiceItem.ENGINE_OIL }
        assertEquals(400.0, oil.remainingKm!!, 0.01)
        assertEquals(HealthStatus.WATCH, oil.status)
        assertEquals(10.0, oil.remainingDays!!, 0.01)
        val air = st.first { it.item == ServiceItem.AIR_FILTER }
        assertEquals(HealthStatus.INSUFFICIENT_DATA, air.status)
        val enc = ServiceSchedule.encodeOverrides(mapOf(ServiceItem.ENGINE_OIL to ServiceInterval(3000, null)))
        assertEquals(ServiceInterval(3000, null), ServiceSchedule.decodeOverrides(enc)[ServiceItem.ENGINE_OIL])
    }

    @Test
    fun `theil-sen ignores a single outlier trip`() {
        val x = (0 until 20).map { it * 10.0 }
        val y = x.map { 14.0 - it * 0.001 }.toMutableList()
        y[10] = 9.0
        val fit = Stats.theilSen(x, y)!!
        assertEquals(-0.001, fit.slope, 0.0002)
        assertTrue(fit.kendallTau < -0.7)
    }
}
