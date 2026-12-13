package com.mirafuel.ledger.obd

import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class ObdParserAndDecoderTest {

    @Test
    fun `parse single-frame CAN response with 7E8 header and decode RPM`() {
        // 1138 RPM -> 1138 * 4 = 4552 = 0x11C8
        val raw = "7E804410C11C8\r\n>"
        val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x41, expectedPid = 0x0C)
        assertTrue(parsed is CanParseResult.Success)
        val payload = (parsed as CanParseResult.Success).payloads.first()
        assertEquals("7E8", payload.ecuAddress)
        val decoded = ObdPidDecoder.decode(payload)!!
        assertEquals(1138.0, decoded.numericValue!!, 0.5)
    }

    @Test
    fun `parse ISO-TP multi-frame CAN response for Mode 09 Calibration ID`() {
        // Total length 0x0A (10 bytes): 49 04 01 '7' 'H' '4' '1' 'M' '1' '0'
        val raw = "7E8100A490401374834\r\n7E821314D3130000000\r\n>"
        val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x49, expectedPid = 0x04)
        assertTrue(parsed is CanParseResult.Success)
        val payload = (parsed as CanParseResult.Success).payloads.first()
        assertEquals("7E8", payload.ecuAddress)
        assertEquals(8, payload.dataBytes.size) // 01 + 7H41M10
        val calId = payload.dataBytes.drop(1).map { it.toChar() }.joinToString("")
        assertEquals("7H41M10", calId)
    }

    @Test
    fun `decode supported PID bitmap 0100`() {
        // 0xBE 0x3A 0x80 0x01 -> bits: 1,3,4,5,6,7,11,12,13,15,17,32
        val supported = ObdPidDecoder.decodeSupportedPidBitmap(0x00, listOf(0xBE, 0x3A, 0x80, 0x01))
        assertTrue(supported.contains(0x01))
        assertTrue(supported.contains(0x04))
        assertTrue(supported.contains(0x05))
        assertTrue(supported.contains(0x06))
        assertTrue(supported.contains(0x07))
        assertTrue(supported.contains(0x0B))
        assertTrue(supported.contains(0x0C))
        assertFalse(supported.contains(0x10)) // MAF not set in this bitmap
        assertTrue(supported.contains(0x20)) // Next range supported
    }

    @Test
    fun `decode Dataset A and Dataset B via SimulatedElm327Transport`() = runTest {
        val simA = SimulatedElm327Transport(SimulatedElm327Transport.Scenario.DATASET_A_STATIC)
        simA.connect()
        val clientA = Elm327Client(simA)
        assertTrue(clientA.initialize().isSuccess)
        assertEquals(1138.0, clientA.queryPid(ObdPid.RPM).getOrThrow().first.numericValue!!, 1.0)
        assertEquals(36.0, clientA.queryPid(ObdPid.MAP).getOrThrow().first.numericValue!!, 0.1)
        assertEquals(95.0, clientA.queryPid(ObdPid.COOLANT_TEMP).getOrThrow().first.numericValue!!, 0.1)
        assertEquals(3.13, clientA.queryPid(ObdPid.STFT_B1).getOrThrow().first.numericValue!!, 0.5)
        assertEquals(2.34, clientA.queryPid(ObdPid.LTFT_B1).getOrThrow().first.numericValue!!, 0.5)
        assertEquals(13.6, clientA.queryPid(ObdPid.CONTROL_MODULE_VOLTAGE).getOrThrow().first.numericValue!!, 0.05)

        val simB = SimulatedElm327Transport(SimulatedElm327Transport.Scenario.DATASET_B_STATIC)
        simB.connect()
        val clientB = Elm327Client(simB)
        assertTrue(clientB.initialize().isSuccess)
        assertEquals(794.0, clientB.queryPid(ObdPid.RPM).getOrThrow().first.numericValue!!, 1.0)
        assertEquals(85.0, clientB.queryPid(ObdPid.COOLANT_TEMP).getOrThrow().first.numericValue!!, 0.1)
        assertEquals(7.81, clientB.queryPid(ObdPid.STFT_B1).getOrThrow().first.numericValue!!, 0.5)
        assertEquals(11.72, clientB.queryPid(ObdPid.LTFT_B1).getOrThrow().first.numericValue!!, 0.5)
        assertEquals(14.9, clientB.queryPid(ObdPid.CONTROL_MODULE_VOLTAGE).getOrThrow().first.numericValue!!, 0.05)
    }

    @Test
    fun `decode Mode 03 DTCs including P0171 and U0100`() {
        // 7E8 single frame: 06 bytes -> 43 02 01 71 C1 00 (P0171, U0100)
        val raw = "7E80643020171C100\r\n>"
        val dtcs = DtcDecoder.parseDtcResponse(raw, 0x43, DtcCategory.CONFIRMED)
        assertEquals(2, dtcs.size)
        assertEquals("P0171", dtcs[0].code)
        assertEquals("U0100", dtcs[1].code)
        assertEquals("7E8", dtcs[0].ecuAddress)
    }

    @Test
    fun `discoverAndProbeAllSensors probes and captures raw ELM327 data`() = runTest {
        val sim = SimulatedElm327Transport(SimulatedElm327Transport.Scenario.DATASET_A_STATIC)
        sim.connect()
        val client = Elm327Client(sim)
        assertTrue(client.initialize().isSuccess)
        val (discovery, records) = client.discoverAndProbeAllSensors().getOrThrow()
        assertTrue(discovery.supportedPidNumbers.contains(0x0C))
        assertTrue(records.any { it.pidCode == "010C" && it.success && it.rawResponse.contains("410C") })
    }

    @Test
    fun `decode newly discovered Mira eS PIDs 0114 011F 012C 0149 014E`() {
        val o2 = ObdPidDecoder.decode(CanFrameParser.parseResponse("7E8044114278C>", 0x41, 0x14).let { (it as CanParseResult.Success).payloads.first() })!!
        assertEquals(0.195, o2.numericValue!!, 0.005)
        assertEquals("V", o2.unit)

        val runtime = ObdPidDecoder.decode(CanFrameParser.parseResponse("7E804411F0035>", 0x41, 0x1F).let { (it as CanParseResult.Success).payloads.first() })!!
        assertEquals(53.0, runtime.numericValue!!, 0.1)
        assertEquals("s", runtime.unit)

        val egr = ObdPidDecoder.decode(CanFrameParser.parseResponse("7E803412C0A>", 0x41, 0x2C).let { (it as CanParseResult.Success).payloads.first() })!!
        assertEquals(3.92, egr.numericValue!!, 0.1)

        val pedalD = ObdPidDecoder.decode(CanFrameParser.parseResponse("7E803414929>", 0x41, 0x49).let { (it as CanParseResult.Success).payloads.first() })!!
        assertEquals(16.08, pedalD.numericValue!!, 0.1)

        val timeClr = ObdPidDecoder.decode(CanFrameParser.parseResponse("7E804414E03A1>", 0x41, 0x4E).let { (it as CanParseResult.Success).payloads.first() })!!
        assertEquals(929.0, timeClr.numericValue!!, 0.1)
        assertEquals("min", timeClr.unit)
    }
}