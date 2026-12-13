package com.mirafuel.ledger.obd

import kotlin.math.max

/** One decoded OBD Mode 06 (on-board monitoring) test. */
data class Mode06Test(
    val mid: Int,
    val tid: Int,
    val uasid: Int,
    val value: Double,
    val min: Double,
    val max: Double,
    val unit: String,
    val ecuAddress: String
) {
    val monitorName: String get() = Mode06Decoder.monitorName(mid)
    val testName: String get() = Mode06Decoder.testName(mid, tid)
    val passed: Boolean get() = value >= min - EPS && value <= max + EPS

    /**
     * How much of the allowed band the result is using, 0 = comfortably inside,
     * 1 = sitting on the limit, > 1 = failing. Null when the ECU gives no usable limits.
     */
    val limitUsage: Double? get() = Mode06Decoder.limitUsage(value, min, max, uasid)

    companion object { private const val EPS = 1e-9 }
}

/** Emissions readiness monitors from PID 0101 bytes B..D. */
data class ReadinessMonitor(val name: String, val supported: Boolean, val complete: Boolean)

/**
 * Decoder for ISO 15031-5 / SAE J1979 Service 06 responses on CAN, plus the readiness
 * monitor bits of PID 0101. Each CAN Service 06 record is 9 bytes:
 * OBDMID, TID, UASID, value(2), min(2), max(2).
 */
object Mode06Decoder {

    private data class Scale(val factor: Double, val unit: String, val signed: Boolean = false, val offset: Double = 0.0)

    private val SCALES: Map<Int, Scale> = mapOf(
        0x01 to Scale(1.0, ""),
        0x02 to Scale(0.1, ""),
        0x03 to Scale(0.01, ""),
        0x04 to Scale(0.001, ""),
        0x05 to Scale(0.0000305, ""),
        0x06 to Scale(0.000305, ""),
        0x07 to Scale(0.25, "rpm"),
        0x08 to Scale(0.01, "km/h"),
        0x09 to Scale(1.0, "km/h"),
        0x0A to Scale(0.122, "mV"),
        0x0B to Scale(0.001, "V"),
        0x0C to Scale(0.01, "V"),
        0x0D to Scale(0.00390625, "mA"),
        0x0E to Scale(0.001, "A"),
        0x0F to Scale(0.01, "A"),
        0x10 to Scale(1.0, "ms"),
        0x11 to Scale(100.0, "ms"),
        0x12 to Scale(1.0, "s"),
        0x13 to Scale(1.0, "mΩ"),
        0x14 to Scale(1.0, "Ω"),
        0x15 to Scale(1.0, "kΩ"),
        0x16 to Scale(0.1, "°C", offset = -40.0),
        0x17 to Scale(0.01, "kPa"),
        0x18 to Scale(0.0117, "kPa"),
        0x19 to Scale(0.079, "kPa"),
        0x1A to Scale(1.0, "kPa"),
        0x1B to Scale(10.0, "kPa"),
        0x1C to Scale(0.01, "°"),
        0x1D to Scale(0.5, "°"),
        0x1E to Scale(0.0000305, "λ"),
        0x1F to Scale(0.05, "A/F"),
        0x20 to Scale(0.0039062, "ratio"),
        0x21 to Scale(1.0, "mHz"),
        0x22 to Scale(1.0, "Hz"),
        0x23 to Scale(1.0, "kHz"),
        0x24 to Scale(1.0, "counts"),
        0x25 to Scale(1.0, "km"),
        0x26 to Scale(0.1, "mV/ms"),
        0x27 to Scale(0.01, "g/s"),
        0x28 to Scale(1.0, "g/s"),
        0x29 to Scale(0.25, "Pa/s"),
        0x2A to Scale(0.001, "kg/h"),
        0x2B to Scale(1.0, "switches"),
        0x2C to Scale(0.01, "g/cyl"),
        0x2D to Scale(0.01, "mg/stroke"),
        0x2E to Scale(1.0, "bool"),
        0x2F to Scale(0.01, "%"),
        0x30 to Scale(0.001526, "%"),
        0x31 to Scale(0.001, "L"),
        0x34 to Scale(1.0, "min"),
        0x35 to Scale(10.0, "ms"),
        0x36 to Scale(0.01, "g"),
        0x37 to Scale(0.1, "g"),
        0x38 to Scale(1.0, "g"),
        0x3F to Scale(0.01, "L"),
        0x40 to Scale(1.0, "ppm"),
        // Signed variants
        0x81 to Scale(1.0, "", signed = true),
        0x82 to Scale(0.1, "", signed = true),
        0x83 to Scale(0.01, "", signed = true),
        0x84 to Scale(0.001, "", signed = true),
        0x85 to Scale(0.0000305, "", signed = true),
        0x86 to Scale(0.000305, "", signed = true),
        0x8A to Scale(0.122, "mV", signed = true),
        0x8B to Scale(0.001, "V", signed = true),
        0x8C to Scale(0.01, "V", signed = true),
        0x8D to Scale(0.00390625, "mA", signed = true),
        0x8E to Scale(0.001, "A", signed = true),
        0x90 to Scale(1.0, "ms", signed = true),
        0x96 to Scale(0.1, "°C", signed = true),
        0x9C to Scale(0.01, "°", signed = true),
        0x9D to Scale(0.5, "°", signed = true),
        0xA8 to Scale(1.0, "g/s", signed = true),
        0xA9 to Scale(0.25, "Pa/s", signed = true),
        0xAD to Scale(0.01, "mg/stroke", signed = true),
        0xAE to Scale(0.1, "mg/stroke", signed = true),
        0xAF to Scale(0.01, "%", signed = true),
        0xB0 to Scale(0.003052, "%", signed = true),
        0xB1 to Scale(2.0, "mV/s", signed = true),
        0xFD to Scale(0.001, "kPa", signed = true),
        0xFE to Scale(0.25, "Pa", signed = true)
    )

    fun monitorName(mid: Int): String = when (mid) {
        0x01 -> "O2 Sensor B1S1 (upstream)"
        0x02 -> "O2 Sensor B1S2 (downstream)"
        0x03 -> "O2 Sensor B1S3"
        0x05 -> "O2 Sensor B2S1"
        0x06 -> "O2 Sensor B2S2"
        0x21 -> "Catalyst Bank 1"
        0x22 -> "Catalyst Bank 2"
        0x31 -> "EGR Bank 1"
        0x35 -> "VVT Bank 1"
        0x39 -> "EVAP 0.150\" leak"
        0x3A -> "EVAP 0.090\" leak"
        0x3B -> "EVAP 0.040\" leak"
        0x3C -> "EVAP 0.020\" leak"
        0x3D -> "Purge Flow"
        0x41 -> "O2 Heater B1S1"
        0x42 -> "O2 Heater B1S2"
        0x61 -> "Heated Catalyst B1"
        0x71 -> "Secondary Air 1"
        0x81 -> "Fuel System Bank 1"
        0xA1 -> "Misfire (general)"
        in 0xA2..0xAD -> "Misfire Cylinder ${mid - 0xA1}"
        else -> "Monitor 0x%02X".format(mid)
    }

    fun testName(mid: Int, tid: Int): String = when {
        mid in 0xA1..0xAD && tid == 0x0B -> "Misfire count (EWMA, last 10 cycles)"
        mid in 0xA1..0xAD && tid == 0x0C -> "Misfire count (last/current cycle)"
        mid in 0x01..0x10 && tid == 0x01 -> "Rich-to-lean threshold voltage"
        mid in 0x01..0x10 && tid == 0x02 -> "Lean-to-rich threshold voltage"
        mid in 0x01..0x10 && tid == 0x05 -> "Rich-to-lean switch time"
        mid in 0x01..0x10 && tid == 0x06 -> "Lean-to-rich switch time"
        mid in 0x01..0x10 && tid == 0x07 -> "Minimum voltage"
        mid in 0x01..0x10 && tid == 0x08 -> "Maximum voltage"
        mid in 0x01..0x10 && tid == 0x09 -> "Time between transitions"
        else -> "Test 0x%02X".format(tid)
    }

    /** True if Service 06 support bitmap MIDs (00,20,40...) */
    fun isSupportMid(mid: Int): Boolean = mid % 0x20 == 0

    /** Parses the data bytes of a reassembled 0x46 response (bytes after the 0x46 service byte). */
    fun parseRecords(bytesAfterService: List<Int>, ecuAddress: String): List<Mode06Test> {
        val out = mutableListOf<Mode06Test>()
        var i = 0
        while (i + 9 <= bytesAfterService.size) {
            val mid = bytesAfterService[i]
            val tid = bytesAfterService[i + 1]
            val uasid = bytesAfterService[i + 2]
            val rv = (bytesAfterService[i + 3] shl 8) or bytesAfterService[i + 4]
            val rmin = (bytesAfterService[i + 5] shl 8) or bytesAfterService[i + 6]
            val rmax = (bytesAfterService[i + 7] shl 8) or bytesAfterService[i + 8]
            val s = SCALES[uasid] ?: Scale(1.0, "raw", signed = uasid >= 0x80)
            fun conv(raw: Int): Double {
                val v = if (s.signed && raw >= 0x8000) raw - 0x10000 else raw
                return v * s.factor + s.offset
            }
            out.add(
                Mode06Test(
                    mid = mid, tid = tid, uasid = uasid,
                    value = conv(rv), min = conv(rmin), max = conv(rmax),
                    unit = s.unit, ecuAddress = ecuAddress
                )
            )
            i += 9
        }
        return out
    }

    /** Decodes a Service 06 support bitmap (e.g. response to 0600) → supported MIDs. */
    fun decodeSupportedMids(baseMid: Int, bitmap: List<Int>): Set<Int> =
        ObdPidDecoder.decodeSupportedPidBitmap(baseMid, bitmap)

    fun limitUsage(value: Double, min: Double, max: Double, uasid: Int): Double? {
        val signed = uasid >= 0x80
        val s = SCALES[uasid]
        val typeMax = if (s != null) (if (signed) 0x7FFF else 0xFFFF) * s.factor + s.offset else Double.MAX_VALUE
        val typeMin = if (s != null) (if (signed) -0x8000 else 0) * s.factor + s.offset else -Double.MAX_VALUE
        val hasMin = min > typeMin + 1e-9
        val hasMax = max < typeMax - 1e-9 && max > 0.0
        return when {
            hasMax && !hasMin -> if (max > 0) value / max else null
            hasMin && !hasMax -> if (value > 0) min / value else 2.0
            hasMin && hasMax && max > min -> {
                val center = (min + max) / 2.0
                val half = (max - min) / 2.0
                kotlin.math.abs(value - center) / half
            }
            else -> null
        }?.let { max(0.0, it) }
    }

    /**
     * PID 0101 readiness: data bytes A..D. Spark-ignition layout (B bit3 == 0).
     * "complete" = test has run since codes were last cleared.
     */
    fun decodeReadiness(d: List<Int>): List<ReadinessMonitor> {
        if (d.size < 4) return emptyList()
        val b = d[1]; val c = d[2]; val dd = d[3]
        val out = mutableListOf(
            ReadinessMonitor("Misfire", b and 0x01 != 0, b and 0x10 == 0),
            ReadinessMonitor("Fuel system", b and 0x02 != 0, b and 0x20 == 0),
            ReadinessMonitor("Components", b and 0x04 != 0, b and 0x40 == 0)
        )
        val compression = b and 0x08 != 0
        val names = if (!compression) {
            listOf("Catalyst", "Heated catalyst", "EVAP system", "Secondary air", "A/C refrigerant", "O2 sensor", "O2 sensor heater", "EGR / VVT")
        } else {
            listOf("NMHC catalyst", "NOx/SCR", "Reserved", "Boost pressure", "Reserved", "Exhaust gas sensor", "PM filter", "EGR / VVT")
        }
        for (bit in 0..7) {
            val supported = c and (1 shl bit) != 0
            if (!supported) continue
            if (names[bit] == "Reserved") continue
            out.add(ReadinessMonitor(names[bit], true, dd and (1 shl bit) == 0))
        }
        return out.filter { it.supported }
    }
}
