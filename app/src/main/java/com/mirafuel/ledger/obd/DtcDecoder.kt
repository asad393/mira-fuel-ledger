package com.mirafuel.ledger.obd

enum class DtcCategory(val label: String) {
    CONFIRMED("Confirmed (Mode 03)"),
    PENDING("Pending (Mode 07)"),
    PERMANENT("Permanent (Mode 0A)")
}

data class DiagnosticTroubleCode(
    val code: String,
    val category: DtcCategory,
    val description: String,
    val ecuAddress: String
)

data class DtcReadResult(
    val milOn: Boolean,
    val ecuReportedCount: Int,
    val confirmed: List<DiagnosticTroubleCode>,
    val pending: List<DiagnosticTroubleCode>,
    val permanent: List<DiagnosticTroubleCode>,
    val rawResponses: Map<String, String>,
    val readiness: List<ReadinessMonitor> = emptyList(),
    val readAtMs: Long = System.currentTimeMillis()
) {
    val allCodes: List<DiagnosticTroubleCode>
        get() = confirmed + pending + permanent
}

/**
 * Decodes OBD-II Mode 03 (0x43), Mode 07 (0x47), and Mode 0A (0x4A) DTC responses
 * per SAE J2012 / ISO 15031-6.
 */
object DtcDecoder {

    private val PREFIX_CHARS = charArrayOf('P', 'C', 'B', 'U')

    private val COMMON_DESCRIPTIONS = mapOf(
        "P0100" to "Mass or Volume Air Flow Circuit",
        "P0105" to "Manifold Absolute Pressure/Barometric Pressure Circuit",
        "P0106" to "MAP/BARO Circuit Range/Performance",
        "P0107" to "MAP/BARO Circuit Low Input",
        "P0108" to "MAP/BARO Circuit High Input",
        "P0110" to "Intake Air Temperature Sensor 1 Circuit",
        "P0115" to "Engine Coolant Temperature Sensor 1 Circuit",
        "P0120" to "Throttle/Pedal Position Sensor A Circuit",
        "P0130" to "O2 Sensor Circuit Bank 1 Sensor 1",
        "P0135" to "O2 Sensor Heater Circuit Bank 1 Sensor 1",
        "P0141" to "O2 Sensor Heater Circuit Bank 1 Sensor 2",
        "P0171" to "System Too Lean (Bank 1)",
        "P0172" to "System Too Rich (Bank 1)",
        "P0300" to "Random/Multiple Cylinder Misfire Detected",
        "P0301" to "Cylinder 1 Misfire Detected",
        "P0302" to "Cylinder 2 Misfire Detected",
        "P0303" to "Cylinder 3 Misfire Detected",
        "P0401" to "Exhaust Gas Recirculation Flow Insufficient",
        "P0420" to "Catalyst System Efficiency Below Threshold (Bank 1)",
        "P0443" to "Evaporative Emission System Purge Control Valve Circuit",
        "P0500" to "Vehicle Speed Sensor A",
        "P0505" to "Idle Air Control System",
        "P0562" to "System Voltage Low",
        "P0563" to "System Voltage High"
    )

    fun decodeDtcBytes(byteA: Int, byteB: Int): String? {
        val a = byteA and 0xFF
        val b = byteB and 0xFF
        if (a == 0 && b == 0) return null
        val prefix = PREFIX_CHARS[(a shr 6) and 0x03]
        val second = (a shr 4) and 0x03
        val third = a and 0x0F
        return "%c%d%X%02X".format(prefix, second, third, b)
    }

    fun parseDtcResponse(
        rawResponse: String,
        expectedResponseMode: Int,
        category: DtcCategory
    ): List<DiagnosticTroubleCode> {
        val cleaned = rawResponse.replace("\r", "\n").replace(">", "").trim().uppercase()
        if (cleaned.isEmpty() || cleaned.contains("NO DATA") || cleaned.contains("ERROR")) {
            return emptyList()
        }

        val lines = cleaned.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("SEARCHING") }

        val framesByEcu = linkedMapOf<String, MutableList<String>>()
        for (line in lines) {
            val compact = line.replace(" ", "")
            val hasHeader = compact.length >= 5 &&
                compact.substring(0, 3).all { it in '0'..'9' || it in 'A'..'F' } &&
                compact.substring(0, 3).toInt(16) in 0x700..0x7FF
            if (hasHeader) {
                framesByEcu.getOrPut(compact.substring(0, 3)) { mutableListOf() }.add(compact.substring(3))
            } else {
                framesByEcu.getOrPut("7E8") { mutableListOf() }.add(compact)
            }
        }

        val results = mutableListOf<DiagnosticTroubleCode>()
        for ((ecu, frames) in framesByEcu) {
            val bytes = reassembleBytes(frames) ?: continue
            val modeIdx = bytes.indexOf(expectedResponseMode)
            if (modeIdx == -1) continue

            // On ISO 15765-4 CAN, byte after mode (0x43/0x47/0x4A) is DTC count when odd length or CAN mode;
            // handle both [43, count, A1, B1, ...] and [43, A1, B1, ...] cleanly
            val afterMode = bytes.drop(modeIdx + 1)
            val dtcData = if (afterMode.size % 2 == 1) afterMode.drop(1) else afterMode

            var i = 0
            while (i + 1 < dtcData.size) {
                val code = decodeDtcBytes(dtcData[i], dtcData[i + 1])
                if (code != null) {
                    results.add(
                        DiagnosticTroubleCode(
                            code = code,
                            category = category,
                            description = describeCode(code),
                            ecuAddress = ecu
                        )
                    )
                }
                i += 2
            }
        }
        return results
    }

    private fun reassembleBytes(frames: List<String>): List<Int>? {
        if (frames.isEmpty()) return null
        val first = hexToBytes(frames.first()) ?: return null
        if (first.isEmpty()) return null
        val pci = first[0]
        val frameType = (pci and 0xF0) shr 4

        if (frames.size == 1) {
            val len = pci and 0x0F
            return if (frameType == 0 && len in 1..7 && first.size > len) {
                first.subList(1, 1 + len)
            } else {
                first
            }
        }

        if (frameType == 1 && first.size >= 3) {
            val totalLen = ((pci and 0x0F) shl 8) or first[1]
            val collected = mutableListOf<Int>()
            collected.addAll(first.drop(2))
            for (i in 1 until frames.size) {
                val cf = hexToBytes(frames[i]) ?: continue
                if (cf.isEmpty()) continue
                if (((cf[0] and 0xF0) shr 4) == 2) {
                    collected.addAll(cf.drop(1))
                } else {
                    collected.addAll(cf)
                }
            }
            return if (collected.size >= totalLen) collected.take(totalLen) else collected
        }

        val merged = mutableListOf<Int>()
        for (f in frames) {
            val colonIdx = f.indexOf(':')
            val hexPart = if (colonIdx in 1..2) f.substring(colonIdx + 1) else f
            hexToBytes(hexPart)?.let { merged.addAll(it) }
        }
        return merged.ifEmpty { null }
    }

    private fun hexToBytes(hex: String): List<Int>? {
        val clean = hex.trim()
        if (clean.length % 2 != 0 || clean.isEmpty()) return null
        return try {
            clean.chunked(2).map { it.toInt(16) }
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun describeCode(code: String): String {
        return COMMON_DESCRIPTIONS[code] ?: when {
            code.startsWith("P0") || code.startsWith("P2") -> "Generic Powertrain OBD-II Code"
            code.startsWith("P1") || code.startsWith("P3") -> "Daihatsu / Manufacturer Powertrain Code"
            code.startsWith("C") -> "Chassis Code"
            code.startsWith("B") -> "Body Code"
            code.startsWith("U") -> "Network / CAN Communication Code"
            else -> "Diagnostic Trouble Code"
        }
    }
}
