package com.mirafuel.ledger.obd

import com.mirafuel.ledger.bluetooth.ObdTransport
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import kotlinx.coroutines.delay

data class ElmInitResult(
    val elmVersion: String,
    val protocolDescription: String,
    val detectedEcuAddress: String,
    val calibrationId: String?,
    val cvn: String?
)

data class PidDiscoveryResult(
    val supportedPidNumbers: Set<Int>,
    val sensorStatuses: Map<ObdPid, SensorAvailabilityStatus>,
    val ecuAddress: String
)

class Elm327Client(
    private val transport: ObdTransport,
    private val commandTimeoutMs: Int = 2000,
    private val maxRetries: Int = 2
) {

    var activeEcuAddress: String = "7E8"
        private set

    suspend fun initialize(): Result<ElmInitResult> {
        val resetResp = sendWithRetry("ATZ", timeoutMs = 3000)
            .getOrElse { return Result.failure(it) }
        val elmVersion = resetResp.replace("\r", " ").replace(">", "").trim()

        val initCommands = listOf(
            "ATE0",     // Echo off
            "ATL0",     // Linefeeds off
            "ATS0",     // Spaces off for compact CAN parsing
            "ATH1",     // Headers ON so we observe actual ECU address (e.g., 7E8) dynamically
            "ATCAF1",   // CAN Auto Formatting ON
            "ATSH7DF"   // Functional OBD-II CAN request ID
        )

        for (cmd in initCommands) {
            sendWithRetry(cmd).getOrElse { return Result.failure(it) }
        }

        // Try ISO 15765-4 CAN (11-bit, 500 kbaud) = ATSP6 first; fallback to ATSP0 (Auto)
        sendWithRetry("ATSP6")
        val probe = queryPid(ObdPid.SUPPORTED_00)
        val protocolDesc = if (probe.isSuccess) {
            "ISO 15765-4 CAN (11-bit, 500 kbaud)"
        } else {
            sendWithRetry("ATSP0")
            val autoProbe = queryPid(ObdPid.SUPPORTED_00)
            if (autoProbe.isFailure) {
                return Result.failure(autoProbe.exceptionOrNull() ?: IllegalStateException("ECU did not respond"))
            }
            sendWithRetry("ATDP").getOrNull()?.replace(">", "")?.trim() ?: "Auto-detected OBD-II"
        }

        val calId = queryMode09String("0904")
        val cvn = queryMode09Hex("0906")

        return Result.success(
            ElmInitResult(
                elmVersion = elmVersion,
                protocolDescription = protocolDesc,
                detectedEcuAddress = activeEcuAddress,
                calibrationId = calId,
                cvn = cvn
            )
        )
    }

    /**
     * Dynamically discovers supported Mode 01 PIDs using 0100 -> 0120 -> 0140 -> 0160
     * without continuously polling unsupported PIDs.
     */
    suspend fun discoverSupportedPids(): Result<PidDiscoveryResult> {
        val supported = mutableSetOf<Int>()
        val bitmapChain = listOf(0x00, 0x20, 0x40, 0x60)

        for (base in bitmapChain) {
            val pidEnum = ObdPid.fromPidNumber(base) ?: break
            val rawResponse = sendWithRetry(pidEnum.code)
            if (rawResponse.isFailure) {
                val error = rawResponse.exceptionOrNull()
                    ?: IllegalStateException("Command ${pidEnum.code} failed")
                if (base == 0x00) {
                    return Result.failure(error)
                }
                break
            }

            val rawResp = rawResponse.getOrThrow()
            val parsed = CanFrameParser.parseResponse(rawResp, expectedMode = 0x41, expectedPid = base)
            if (parsed is CanParseResult.Success && parsed.payloads.isNotEmpty()) {
                val p = parsed.payloads.first()
                if (p.ecuAddress != "UNKNOWN") {
                    activeEcuAddress = p.ecuAddress
                }
                val bits = ObdPidDecoder.decodeSupportedPidBitmap(base, p.dataBytes)
                supported.addAll(bits)

                // Bit 32 (base + 0x20) indicates whether the next supported-PID range is supported
                val nextRangePid = base + 0x20
                if (!bits.contains(nextRangePid)) {
                    break
                }
            } else {
                break
            }
        }

        val statuses = mutableMapOf<ObdPid, SensorAvailabilityStatus>()
        for (pid in ObdPid.entries) {
            if (pid.isSupportBitmap) continue
            statuses[pid] = if (supported.contains(pid.pidNumber)) {
                SensorAvailabilityStatus.SUPPORTED
            } else {
                SensorAvailabilityStatus.UNSUPPORTED
            }
        }

        return Result.success(
            PidDiscoveryResult(
                supportedPidNumbers = supported,
                sensorStatuses = statuses,
                ecuAddress = activeEcuAddress
            )
        )
    }

    suspend fun queryPid(pid: ObdPid): Result<Pair<DecodedPidValue, String>> {
        val raw = sendWithRetry(pid.code).getOrElse { return Result.failure(it) }
        return when (val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x41, expectedPid = pid.pidNumber)) {
            is CanParseResult.Success -> {
                val payload = parsed.payloads.firstOrNull()
                    ?: return Result.failure(IllegalStateException("No payload for ${pid.code}"))
                if (payload.ecuAddress != "UNKNOWN") {
                    activeEcuAddress = payload.ecuAddress
                }
                val decoded = ObdPidDecoder.decode(payload)
                    ?: return Result.failure(IllegalStateException("Decoder failed for ${pid.code}"))
                Result.success(decoded to raw.trim())
            }
            is CanParseResult.NoData -> Result.failure(NoSuchElementException("NO DATA for ${pid.code}"))
            is CanParseResult.Error -> Result.failure(IllegalStateException("${parsed.reason} for ${pid.code}"))
        }
    }

    private suspend fun queryMode09String(cmd: String): String? {
        val raw = sendWithRetry(cmd).getOrNull() ?: return null
        val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x49)
        if (parsed !is CanParseResult.Success) return null
        val bytes = parsed.payloads.firstOrNull()?.dataBytes ?: return null
        return bytes.drop(1) // drop message count byte
            .filter { it in 0x20..0x7E }
            .map { it.toChar() }
            .joinToString("")
            .trim()
            .ifEmpty { null }
    }

    private suspend fun queryMode09Hex(cmd: String): String? {
        val raw = sendWithRetry(cmd).getOrNull() ?: return null
        val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x49)
        if (parsed !is CanParseResult.Success) return null
        val bytes = parsed.payloads.firstOrNull()?.dataBytes ?: return null
        return bytes.drop(1).joinToString("") { "%02X".format(it) }.ifEmpty { null }
    }

    private suspend fun sendWithRetry(command: String, timeoutMs: Int = commandTimeoutMs): Result<String> {
        var lastError: Throwable? = null
        repeat(maxRetries + 1) { attempt ->
            val res = transport.sendAndReceive(command, timeoutMs)
            if (res.isSuccess) return res
            lastError = res.exceptionOrNull()
            if (attempt < maxRetries) {
                delay(120L * (attempt + 1))
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Command $command failed"))
    }
}
