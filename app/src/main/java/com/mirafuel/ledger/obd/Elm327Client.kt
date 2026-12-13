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

data class ProbedSensorRecord(
    val pidCode: String,
    val pidNumber: Int,
    val name: String,
    val unit: String,
    val rawResponse: String,
    val parsedValue: Double?,
    val ecuAddress: String,
    val success: Boolean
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
     * Dynamically discovers supported Mode 01 PIDs using 0100 -> 0120 -> 0140 -> 0160 -> 0180 -> 01A0 -> 01C0
     * without continuously polling unsupported PIDs.
     */
    suspend fun discoverSupportedPids(): Result<PidDiscoveryResult> {
        val supported = mutableSetOf<Int>()
        val bitmapChain = listOf(0x00, 0x20, 0x40, 0x60, 0x80, 0xA0, 0xC0)

        for (base in bitmapChain) {
            val pidEnum = ObdPid.fromPidNumber(base) ?: break
            val respResult = sendWithRetry(pidEnum.code)
            if (respResult.isFailure) {
                if (base == 0x00) {
                    return Result.failure(respResult.exceptionOrNull() ?: IllegalStateException("0100 failed"))
                } else {
                    break
                }
            }
            val rawResp = respResult.getOrThrow()

            val parsed = CanFrameParser.parseResponse(rawResp, expectedMode = 0x41, expectedPid = base)
            if (parsed is CanParseResult.Success && parsed.payloads.isNotEmpty()) {
                val p = parsed.payloads.first()
                if (p.ecuAddress != "UNKNOWN") {
                    activeEcuAddress = p.ecuAddress
                }
                val bits = ObdPidDecoder.decodeSupportedPidBitmap(base, p.dataBytes)
                supported.addAll(bits)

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

    /**
     * Discovers all supported PIDs across 0100..01C0 and probes EVERY discovered PID
     * (including unmapped/unknown PIDs) to capture raw ELM327 data for research & development.
     */
    suspend fun discoverAndProbeAllSensors(): Result<Pair<PidDiscoveryResult, List<ProbedSensorRecord>>> {
        val discovery = discoverSupportedPids().getOrElse { return Result.failure(it) }
        val records = mutableListOf<ProbedSensorRecord>()
        val bitmapBases = setOf(0x00, 0x20, 0x40, 0x60, 0x80, 0xA0, 0xC0)

        for (pidNum in discovery.supportedPidNumbers.sorted()) {
            if (bitmapBases.contains(pidNum)) continue
            val pidCode = "01%02X".format(pidNum)
            val knownPid = ObdPid.fromPidNumber(pidNum)
            val rawRes = sendWithRetry(pidCode)
            if (rawRes.isFailure) {
                records.add(
                    ProbedSensorRecord(
                        pidCode = pidCode,
                        pidNumber = pidNum,
                        name = knownPid?.displayName ?: "Unknown PID $pidCode",
                        unit = knownPid?.unit ?: "raw",
                        rawResponse = rawRes.exceptionOrNull()?.message ?: "ERR",
                        parsedValue = null,
                        ecuAddress = activeEcuAddress,
                        success = false
                    )
                )
                continue
            }

            val rawStr = rawRes.getOrThrow().trim()
            val parsed = CanFrameParser.parseResponse(rawStr, expectedMode = 0x41, expectedPid = pidNum)
            if (parsed is CanParseResult.Success && parsed.payloads.isNotEmpty()) {
                val payload = parsed.payloads.first()
                if (payload.ecuAddress != "UNKNOWN") activeEcuAddress = payload.ecuAddress
                val decoded = ObdPidDecoder.decode(payload)
                records.add(
                    ProbedSensorRecord(
                        pidCode = pidCode,
                        pidNumber = pidNum,
                        name = knownPid?.displayName ?: "Discovered PID $pidCode",
                        unit = decoded?.unit ?: knownPid?.unit ?: "raw",
                        rawResponse = rawStr,
                        parsedValue = decoded?.numericValue,
                        ecuAddress = payload.ecuAddress,
                        success = true
                    )
                )
            } else {
                records.add(
                    ProbedSensorRecord(
                        pidCode = pidCode,
                        pidNumber = pidNum,
                        name = knownPid?.displayName ?: "Discovered PID $pidCode",
                        unit = knownPid?.unit ?: "raw",
                        rawResponse = rawStr,
                        parsedValue = null,
                        ecuAddress = activeEcuAddress,
                        success = false
                    )
                )
            }
        }
        return Result.success(discovery to records)
    }

    /**
     * Reads MIL status + DTC count (0101), Confirmed DTCs (03), Pending DTCs (07), and Permanent DTCs (0A).
     */
    suspend fun readAllDtcs(): Result<DtcReadResult> {
        val rawMap = linkedMapOf<String, String>()
        var milOn = false
        var ecuCount = 0
        var readiness: List<ReadinessMonitor> = emptyList()

        queryPid(ObdPid.MONITOR_STATUS).onSuccess { (decoded, raw) ->
            rawMap["0101"] = raw
            milOn = (decoded.extraValues["milOn"] ?: 0.0) > 0.5
            ecuCount = (decoded.extraValues["dtcCount"] ?: 0.0).toInt()
            readiness = Mode06Decoder.decodeReadiness(
                listOf(
                    0,
                    (decoded.extraValues["rdyB"] ?: 0.0).toInt(),
                    (decoded.extraValues["rdyC"] ?: 0.0).toInt(),
                    (decoded.extraValues["rdyD"] ?: 0.0).toInt()
                )
            )
        }

        val raw03 = sendWithRetry("03").getOrElse { return Result.failure(it) }.trim()
        rawMap["03"] = raw03
        val confirmed = DtcDecoder.parseDtcResponse(raw03, 0x43, DtcCategory.CONFIRMED)

        val raw07 = sendWithRetry("07").getOrNull()?.trim().orEmpty()
        if (raw07.isNotEmpty()) rawMap["07"] = raw07
        val pending = if (raw07.isNotEmpty()) DtcDecoder.parseDtcResponse(raw07, 0x47, DtcCategory.PENDING) else emptyList()

        val raw0A = sendWithRetry("0A").getOrNull()?.trim().orEmpty()
        if (raw0A.isNotEmpty()) rawMap["0A"] = raw0A
        val permanent = if (raw0A.isNotEmpty()) DtcDecoder.parseDtcResponse(raw0A, 0x4A, DtcCategory.PERMANENT) else emptyList()

        return Result.success(
            DtcReadResult(
                milOn = milOn,
                ecuReportedCount = ecuCount,
                confirmed = confirmed,
                pending = pending,
                permanent = permanent,
                rawResponses = rawMap,
                readiness = readiness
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

    /**
     * Queries a Mode 01 PID by number, including PIDs this app has no decoder for.
     * Returns the raw response and the payload data bytes.
     */
    suspend fun queryRawMode01(pidNumber: Int): Result<Pair<String, List<Int>>> {
        val code = "01%02X".format(pidNumber)
        val raw = sendWithRetry(code).getOrElse { return Result.failure(it) }
        return when (val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x41, expectedPid = pidNumber)) {
            is CanParseResult.Success -> Result.success(raw.trim() to parsed.payloads.first().dataBytes)
            is CanParseResult.NoData -> Result.failure(NoSuchElementException("NO DATA for $code"))
            is CanParseResult.Error -> Result.failure(IllegalStateException("${parsed.reason} for $code"))
        }
    }

    /** Mode 04: clears stored DTCs, freeze frame and resets readiness monitors. */
    suspend fun clearDtcs(): Result<Unit> {
        val raw = sendWithRetry("04", timeoutMs = 5000).getOrElse { return Result.failure(it) }
        val clean = raw.uppercase().replace(" ", "")
        return if (clean.contains("44")) Result.success(Unit)
        else Result.failure(IllegalStateException("ECU refused clear: ${raw.trim()}"))
    }

    /** Discovers which Mode 06 monitor IDs (MIDs) the ECU supports. */
    suspend fun discoverMode06Mids(): Result<Set<Int>> {
        val supported = mutableSetOf<Int>()
        for (base in listOf(0x00, 0x20, 0x40, 0x60, 0x80, 0xA0, 0xC0, 0xE0)) {
            val cmd = "06%02X".format(base)
            val raw = sendWithRetry(cmd).getOrNull() ?: break
            val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x46, expectedPid = base)
            if (parsed !is CanParseResult.Success) {
                if (base == 0x00) return Result.failure(NoSuchElementException("Mode 06 not supported"))
                break
            }
            val bits = Mode06Decoder.decodeSupportedMids(base, parsed.payloads.first().dataBytes)
            supported.addAll(bits.filter { !Mode06Decoder.isSupportMid(it) })
            if (!bits.contains(base + 0x20)) break
        }
        return if (supported.isEmpty()) Result.failure(NoSuchElementException("No Mode 06 monitors")) else Result.success(supported)
    }

    /** Reads every test result of the given Mode 06 monitors. */
    suspend fun readMode06(mids: Collection<Int>): List<Mode06Test> {
        val out = mutableListOf<Mode06Test>()
        for (mid in mids.sorted()) {
            val raw = sendWithRetry("06%02X".format(mid)).getOrNull() ?: continue
            val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x46, expectedPid = mid)
            if (parsed is CanParseResult.Success) {
                parsed.payloads.forEach { p ->
                    out.addAll(Mode06Decoder.parseRecords(listOf(p.pid) + p.dataBytes, p.ecuAddress))
                }
            }
        }
        return out
    }

    private suspend fun queryMode09String(cmd: String): String? {
        val raw = sendWithRetry(cmd).getOrNull() ?: return null
        val parsed = CanFrameParser.parseResponse(raw, expectedMode = 0x49)
        if (parsed !is CanParseResult.Success) return null
        val bytes = parsed.payloads.firstOrNull()?.dataBytes ?: return null
        return bytes.drop(1)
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
