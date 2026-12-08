package com.mirafuel.ledger.obd

data class ParsedCanPayload(
    val ecuAddress: String,
    val mode: Int,
    val pid: Int,
    val dataBytes: List<Int>,
    val rawCleaned: String
)

sealed class CanParseResult {
    data class Success(val payloads: List<ParsedCanPayload>) : CanParseResult()
    data class NoData(val raw: String) : CanParseResult()
    data class Error(val reason: String, val raw: String) : CanParseResult()
}

/**
 * Parses ELM327 responses with ATH1 (headers enabled) or ATH0 (headers disabled)
 * for ISO 15765-4 11-bit CAN (e.g., ECU address 7E8, or any 7E8..7EF responder).
 * Supports single-frame and ISO-TP multi-frame (10 xx / 21 xx / 22 xx) reassembly.
 */
object CanFrameParser {

    private val NON_DATA_TOKENS = listOf(
        "SEARCHING...", "BUS INIT...", "NO DATA", "UNABLE TO CONNECT",
        "CAN ERROR", "BUS ERROR", "DATA ERROR", "STOPPED", "?"
    )

    fun parseResponse(rawResponse: String, expectedMode: Int = 0x41, expectedPid: Int? = null): CanParseResult {
        val cleaned = rawResponse
            .replace("\r", "\n")
            .replace(">", "")
            .trim()

        if (cleaned.isEmpty()) {
            return CanParseResult.Error("Empty response", rawResponse)
        }

        val upper = cleaned.uppercase()
        if (upper.contains("NO DATA")) {
            return CanParseResult.NoData(cleaned)
        }
        for (err in listOf("UNABLE TO CONNECT", "CAN ERROR", "BUS ERROR", "DATA ERROR", "ERROR")) {
            if (upper.contains(err)) {
                return CanParseResult.Error(err, cleaned)
            }
        }

        val lines = cleaned.lines()
            .map { it.trim().uppercase() }
            .filter { line ->
                line.isNotEmpty() && NON_DATA_TOKENS.none { token -> line.startsWith(token) }
            }

        if (lines.isEmpty()) {
            return CanParseResult.NoData(cleaned)
        }

        // Group frames by ECU CAN ID (if ATH1 is on, lines start with 3 hex chars like 7E8)
        val framesByEcu = linkedMapOf<String, MutableList<String>>()
        for (line in lines) {
            val compact = line.replace(" ", "")
            val hasCanHeader = compact.length >= 5 && isThreeHexHeader(compact.substring(0, 3))
            if (hasCanHeader) {
                val ecu = compact.substring(0, 3)
                val body = compact.substring(3)
                framesByEcu.getOrPut(ecu) { mutableListOf() }.add(body)
            } else {
                framesByEcu.getOrPut("UNKNOWN") { mutableListOf() }.add(compact)
            }
        }

        val payloads = mutableListOf<ParsedCanPayload>()
        for ((ecu, frames) in framesByEcu) {
            val reassembled = reassembleIsoTpOrRaw(frames) ?: continue
            val payload = extractModePidPayload(ecu, reassembled, expectedMode, expectedPid, cleaned)
            if (payload != null) {
                payloads.add(payload)
            }
        }

        return if (payloads.isNotEmpty()) {
            CanParseResult.Success(payloads)
        } else {
            CanParseResult.Error("Could not decode OBD payload", cleaned)
        }
    }

    private fun isThreeHexHeader(prefix: String): Boolean {
        if (prefix.length != 3) return false
        val isHex = prefix.all { it in '0'..'9' || it in 'A'..'F' }
        if (!isHex) return false
        val id = prefix.toInt(16)
        // Standard 11-bit OBD-II ECU response range is 0x7E8..0x7EF (also allow 7DF/other 7xx)
        return id in 0x700..0x7FF
    }

    private fun reassembleIsoTpOrRaw(frames: List<String>): List<Int>? {
        if (frames.isEmpty()) return null
        val firstBytes = hexToBytes(frames.first()) ?: return null
        if (firstBytes.isEmpty()) return null

        // Check if ISO-TP PCI byte is present (when ATH1 is active):
        // Single frame: 0x0N (N = 1..7)
        // First frame of multi-frame: 0x1N LL (total length = ((N & 0x0F) << 8) | LL)
        val pci = firstBytes[0]
        val frameType = (pci and 0xF0) shr 4

        if (frames.size == 1) {
            return if (frameType == 0 && (pci and 0x0F) in 1..7 && firstBytes.size > (pci and 0x0F)) {
                val len = pci and 0x0F
                firstBytes.subList(1, 1 + len)
            } else {
                // Headerless ELM327 response (e.g., "410C11E8")
                firstBytes
            }
        }

        // Multi-frame ISO-TP reassembly
        if (frameType == 1 && firstBytes.size >= 3) {
            val totalLen = ((pci and 0x0F) shl 8) or firstBytes[1]
            val collected = mutableListOf<Int>()
            collected.addAll(firstBytes.drop(2))

            for (i in 1 until frames.size) {
                val cfBytes = hexToBytes(frames[i]) ?: continue
                if (cfBytes.isEmpty()) continue
                val cfType = (cfBytes[0] and 0xF0) shr 4
                if (cfType == 2) {
                    collected.addAll(cfBytes.drop(1))
                } else {
                    collected.addAll(cfBytes)
                }
            }
            return if (collected.size >= totalLen) collected.take(totalLen) else collected
        }

        // ELM327 headerless multi-line (e.g., "014\n0: 49 04 ...\n1: ...")
        val merged = mutableListOf<Int>()
        for (frame in frames) {
            val colonIdx = frame.indexOf(':')
            val hexPart = if (colonIdx in 1..2) frame.substring(colonIdx + 1) else frame
            val bytes = hexToBytes(hexPart)
            if (bytes != null && !(bytes.size == 2 && colonIdx == -1 && frames.size > 1)) {
                merged.addAll(bytes)
            }
        }
        return merged.ifEmpty { null }
    }

    private fun extractModePidPayload(
        ecu: String,
        bytes: List<Int>,
        expectedMode: Int,
        expectedPid: Int?,
        rawCleaned: String
    ): ParsedCanPayload? {
        if (bytes.size < 2) return null
        val mode = bytes[0]
        if (mode != expectedMode) return null
        val pid = bytes[1]
        if (expectedPid != null && pid != expectedPid) return null
        return ParsedCanPayload(
            ecuAddress = ecu,
            mode = mode,
            pid = pid,
            dataBytes = bytes.drop(2),
            rawCleaned = rawCleaned
        )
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
}
