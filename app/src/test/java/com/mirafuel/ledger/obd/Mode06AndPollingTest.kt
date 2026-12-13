package com.mirafuel.ledger.obd

import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import com.mirafuel.ledger.sensors.PollScheduler
import com.mirafuel.ledger.sensors.SnapshotMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Mode06AndPollingTest {

    @Test
    fun `snapshot mapper keeps pedal, O2, timing and baro in their own fields`() {
        var s = LiveSensorSnapshot()
        s = SnapshotMapper.apply(s, ObdPid.BARO_PRESSURE, 101.0, emptyMap())
        s = SnapshotMapper.apply(s, ObdPid.ACCEL_PEDAL_D, 23.0, emptyMap())
        s = SnapshotMapper.apply(s, ObdPid.O2_B1S1_V, 0.71, emptyMap())
        s = SnapshotMapper.apply(s, ObdPid.TIMING_ADVANCE, 12.5, emptyMap())
        s = SnapshotMapper.apply(s, ObdPid.COMMANDED_EGR, 4.0, emptyMap())
        assertEquals(101.0, s.baroPressureKpa!!, 0.0)
        assertEquals(23.0, s.pedalPosPct!!, 0.0)
        assertEquals(0.71, s.o2B1S1Volts!!, 0.0)
        assertEquals(12.5, s.timingAdvanceDeg!!, 0.0)
        assertEquals(4.0, s.egrCommandedPct!!, 0.0)
    }

    @Test
    fun `poll scheduler tiers pids and only requests supported ones`() {
        val supported = setOf(ObdPid.RPM, ObdPid.SPEED, ObdPid.MAP, ObdPid.LTFT_B1, ObdPid.COOLANT_TEMP, ObdPid.CONTROL_MODULE_VOLTAGE, ObdPid.O2_B1S2_V)
        val c0 = PollScheduler.pidsForCycle(0, supported)
        assertEquals(supported, c0.toSet())
        val c1 = PollScheduler.pidsForCycle(1, supported)
        assertEquals(setOf(ObdPid.RPM, ObdPid.SPEED, ObdPid.MAP), c1.toSet())
        val c3 = PollScheduler.pidsForCycle(3, supported)
        assertTrue(c3.contains(ObdPid.LTFT_B1) && c3.contains(ObdPid.O2_B1S2_V))
        assertFalse(c3.contains(ObdPid.COOLANT_TEMP))
        val stopped = PollScheduler.pidsForCycle(1, supported, engineStopped = true)
        assertTrue("voltage promoted during Eco Idle", stopped.contains(ObdPid.CONTROL_MODULE_VOLTAGE))
        // Fast PIDs come first so the fuel integral stays at ~1 Hz.
        assertEquals(ObdPid.RPM, c0.first())
    }

    @Test
    fun `mode 06 records decode scaling, pass-fail and limit usage`() {
        // MID 21 (cat B1), TID 80, UASID 0x20 ratio: value 0x0080 (0.5), min 0, max 0x00C0 (0.75)
        // MID A2 (misfire cyl 1), TID 0B, UASID 0x24 counts: 3, min 0, max 0xFFFF (no limit)
        val bytes = listOf(
            0x21, 0x80, 0x20, 0x00, 0x80, 0x00, 0x00, 0x00, 0xC0,
            0xA2, 0x0B, 0x24, 0x00, 0x03, 0x00, 0x00, 0xFF, 0xFF
        )
        val tests = Mode06Decoder.parseRecords(bytes, "7E8")
        assertEquals(2, tests.size)
        val cat = tests[0]
        assertEquals("Catalyst Bank 1", cat.monitorName)
        assertEquals(0.5, cat.value, 0.001)
        assertTrue(cat.passed)
        assertEquals(0.667, cat.limitUsage!!, 0.01)
        val mis = tests[1]
        assertEquals("Misfire Cylinder 1", mis.monitorName)
        assertEquals(3.0, mis.value, 0.0)
        assertNull(mis.limitUsage)
    }

    @Test
    fun `readiness monitors decode from pid 0101`() {
        // B: misfire/fuel/components supported, fuel incomplete (bit5). C: cat(0)+evap(2)+O2(5)+O2htr(6). D: cat incomplete(0)
        val r = Mode06Decoder.decodeReadiness(listOf(0x00, 0x27, 0x65, 0x01))
        val names = r.associateBy { it.name }
        assertTrue(names["Misfire"]!!.complete)
        assertFalse(names["Fuel system"]!!.complete)
        assertFalse(names["Catalyst"]!!.complete)
        assertTrue(names["O2 sensor"]!!.complete)
        assertTrue(names.containsKey("EVAP system"))
    }

    @Test
    fun `mode 06 response parses through the CAN frame parser`() {
        val raw = "7E8 10 13 46 21 80 20 00 80\r\n7E8 21 00 00 00 C0 A2 0B 24\r\n7E8 22 00 03 00 00 FF FF 00\r\n>"
        val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x46, expectedPid = 0x21)
        assertTrue(parsed is CanParseResult.Success)
        val p = (parsed as CanParseResult.Success).payloads.first()
        val tests = Mode06Decoder.parseRecords(listOf(p.pid) + p.dataBytes, p.ecuAddress)
        assertEquals(2, tests.size)
        assertEquals(0xA2, tests[1].mid)
    }
}
