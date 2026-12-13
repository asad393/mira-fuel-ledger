package com.mirafuel.ledger.sensors

import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.entity.DataQuality
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.ecu.EcuSessionManager
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.obd.DtcReadResult
import com.mirafuel.ledger.obd.FuelSystemLoopState
import com.mirafuel.ledger.obd.Mode06Test
import com.mirafuel.ledger.obd.ObdPid
import com.mirafuel.ledger.obd.ProbedSensorRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/** One plotted point of the in-memory live history. */
data class LivePoint(val timestampMs: Long, val value: Double)

@Singleton
class SensorRepository @Inject constructor(
    private val ecuSessionManager: EcuSessionManager,
    private val sensorReadingDao: SensorReadingDao,
    private val supportedSensorDao: SupportedSensorDao
) {
    private val _liveSnapshot = MutableStateFlow(LiveSensorSnapshot())
    val liveSnapshot: StateFlow<LiveSensorSnapshot> = _liveSnapshot.asStateFlow()

    /** Last [HISTORY_POINTS] values per PID code, for real-time charts without hitting SQLite. */
    private val _liveHistory = MutableStateFlow<Map<String, List<LivePoint>>>(emptyMap())
    val liveHistory: StateFlow<Map<String, List<LivePoint>>> = _liveHistory.asStateFlow()

    private var cycle = 0L
    private var consecutiveFailedCycles = 0

    /**
     * Polls the PIDs scheduled for this cycle (see [PollScheduler]) — only PIDs the ECU
     * reported as supported — and persists every raw response so all fuel and health
     * calculations can be reproduced later.
     */
    suspend fun pollOnce(tripId: Long? = null, vehicleId: Long = 1L): LiveSensorSnapshot? {
        val status = ecuSessionManager.ecuStatus.value
        val client = ecuSessionManager.getClient()
        if (status !is EcuStatus.Ready || client == null) {
            _liveSnapshot.value = _liveSnapshot.value.copy(communicationHealthy = false)
            return null
        }

        val previous = _liveSnapshot.value
        val engineStopped = previous.communicationHealthy && (previous.rpm ?: 1.0) <= 0.0
        val pids = PollScheduler.pidsForCycle(cycle, status.supportedPids, engineStopped)
        cycle++

        val readingsToSave = mutableListOf<SensorReadingEntity>()
        val now0 = System.currentTimeMillis()
        // Carry forward slower-tier values unless they are stale (> 30 s old).
        var snap = if (now0 - previous.timestampMs < 30_000L) {
            previous.copy(timestampMs = now0, ecuSourceAddress = client.activeEcuAddress, communicationHealthy = true)
        } else {
            LiveSensorSnapshot(timestampMs = now0, ecuSourceAddress = client.activeEcuAddress, communicationHealthy = true)
        }
        var anySuccess = false
        val historyUpdates = mutableListOf<Pair<String, LivePoint>>()

        for (pid in pids) {
            val res = client.queryPid(pid)
            val now = System.currentTimeMillis()
            if (res.isSuccess) {
                anySuccess = true
                val (decoded, raw) = res.getOrThrow()
                readingsToSave.add(
                    SensorReadingEntity(
                        tripId = tripId,
                        timestampMs = now,
                        pid = pid.code,
                        rawResponse = raw,
                        parsedValue = decoded.numericValue,
                        unit = decoded.unit,
                        dataQuality = DataQuality.VALID,
                        sourceEcuAddress = decoded.ecuAddress
                    )
                )
                decoded.numericValue?.let { historyUpdates.add(pid.code to LivePoint(now, it)) }
                snap = applyDecodedToSnapshot(snap, pid, decoded.numericValue, decoded.extraValues)
            } else {
                readingsToSave.add(
                    SensorReadingEntity(
                        tripId = tripId,
                        timestampMs = now,
                        pid = pid.code,
                        rawResponse = res.exceptionOrNull()?.message ?: "ERR",
                        parsedValue = null,
                        unit = pid.unit,
                        dataQuality = DataQuality.COMMUNICATION_ERROR,
                        sourceEcuAddress = client.activeEcuAddress
                    )
                )
            }
        }

        // Research log: PIDs the ECU transmits that this app has no decoder for (raw only).
        if (cycle % RAW_EXTRA_EVERY == 1L && status.extraPidNumbers.isNotEmpty()) {
            for (num in status.extraPidNumbers) {
                client.queryRawMode01(num).onSuccess { (raw, _) ->
                    readingsToSave.add(
                        SensorReadingEntity(
                            tripId = tripId,
                            timestampMs = System.currentTimeMillis(),
                            pid = "01%02X".format(num),
                            rawResponse = raw,
                            parsedValue = null,
                            unit = "raw",
                            dataQuality = DataQuality.VALID,
                            sourceEcuAddress = client.activeEcuAddress
                        )
                    )
                }
            }
        }

        if (readingsToSave.isNotEmpty()) {
            sensorReadingDao.insertAll(readingsToSave)
        }
        if (historyUpdates.isNotEmpty()) appendHistory(historyUpdates)

        if (anySuccess) {
            consecutiveFailedCycles = 0
        } else {
            consecutiveFailedCycles++
            if (consecutiveFailedCycles >= LOST_AFTER_FAILED_CYCLES) {
                consecutiveFailedCycles = 0
                ecuSessionManager.markConnectionLost("No ECU response for $LOST_AFTER_FAILED_CYCLES cycles")
            }
        }

        val finalSnap = snap.copy(communicationHealthy = anySuccess)
        _liveSnapshot.value = finalSnap
        return if (anySuccess) finalSnap else null
    }

    private fun appendHistory(updates: List<Pair<String, LivePoint>>) {
        val map = _liveHistory.value.toMutableMap()
        for ((code, point) in updates) {
            val list = map[code].orEmpty()
            map[code] = (list + point).takeLast(HISTORY_POINTS)
        }
        _liveHistory.value = map
    }

    fun clearLiveHistory() {
        _liveHistory.value = emptyMap()
        cycle = 0L
    }

    fun observeLoggedReadingsCount(): Flow<Int> = sensorReadingDao.observeTotalCount()

    fun observeRecentNumericReadings(limit: Int = 3000): Flow<List<SensorReadingEntity>> =
        sensorReadingDao.observeRecentNumericReadings(limit)

    suspend fun getLoggedReadings(limit: Int = 50000): List<SensorReadingEntity> =
        sensorReadingDao.getAllReadings(limit)

    /** Deletes raw readings older than [retentionDays]; trip features are kept forever. */
    suspend fun pruneOldReadings(retentionDays: Int): Int {
        if (retentionDays <= 0) return 0
        val cutoff = System.currentTimeMillis() - retentionDays * 24L * 3600_000L
        return sensorReadingDao.deleteOlderThan(cutoff)
    }

    /**
     * Discovers all transmitted Mode 01 PIDs (0100..01C0), probes each one,
     * updates SupportedSensorEntity, and logs every raw ELM327 response to Room
     * for later research export.
     */
    suspend fun runFullSensorDiscoveryAndLog(vehicleId: Long = 1L): Result<List<ProbedSensorRecord>> {
        val client = ecuSessionManager.getClient()
            ?: return Result.failure(IllegalStateException("ECU not connected"))

        val (discovery, probed) = client.discoverAndProbeAllSensors()
            .getOrElse { return Result.failure(it) }

        val now = System.currentTimeMillis()
        val sensorEntities = mutableListOf<SupportedSensorEntity>()
        val readingsToLog = mutableListOf<SensorReadingEntity>()

        for ((pid, status) in discovery.sensorStatuses) {
            sensorEntities.add(
                SupportedSensorEntity(
                    vehicleId = vehicleId,
                    pid = pid.code,
                    name = pid.displayName,
                    unit = pid.unit,
                    status = status,
                    lastTestedAtMs = now,
                    ecuSourceAddress = discovery.ecuAddress
                )
            )
        }

        for (rec in probed) {
            sensorEntities.add(
                SupportedSensorEntity(
                    vehicleId = vehicleId,
                    pid = rec.pidCode,
                    name = rec.name,
                    unit = rec.unit,
                    status = if (rec.success) SensorAvailabilityStatus.SUPPORTED else SensorAvailabilityStatus.COMMUNICATION_ERROR,
                    lastTestedAtMs = now,
                    ecuSourceAddress = rec.ecuAddress
                )
            )
            readingsToLog.add(
                SensorReadingEntity(
                    tripId = null,
                    timestampMs = now,
                    pid = rec.pidCode,
                    rawResponse = rec.rawResponse,
                    parsedValue = rec.parsedValue,
                    unit = rec.unit,
                    dataQuality = if (rec.success) DataQuality.VALID else DataQuality.COMMUNICATION_ERROR,
                    sourceEcuAddress = rec.ecuAddress
                )
            )
            rec.parsedValue?.let { appendHistory(listOf(rec.pidCode to LivePoint(now, it))) }
        }

        if (sensorEntities.isNotEmpty()) {
            supportedSensorDao.upsertAll(sensorEntities)
        }
        if (readingsToLog.isNotEmpty()) {
            sensorReadingDao.insertAll(readingsToLog)
        }
        return Result.success(probed)
    }

    suspend fun readDtcs(): Result<DtcReadResult> {
        val client = ecuSessionManager.getClient()
            ?: return Result.failure(IllegalStateException("ECU not connected"))
        return client.readAllDtcs()
    }

    suspend fun clearDtcs(): Result<Unit> {
        val client = ecuSessionManager.getClient()
            ?: return Result.failure(IllegalStateException("ECU not connected"))
        return client.clearDtcs()
    }

    /** Reads all Mode 06 monitor results; empty list if the ECU does not support Service 06. */
    suspend fun readMode06(): Result<List<Mode06Test>> {
        val client = ecuSessionManager.getClient()
            ?: return Result.failure(IllegalStateException("ECU not connected"))
        val mids = ecuSessionManager.mode06Mids ?: client.discoverMode06Mids().getOrElse {
            ecuSessionManager.mode06Mids = emptySet()
            return Result.failure(it)
        }.also { ecuSessionManager.mode06Mids = it }
        if (mids.isEmpty()) return Result.failure(NoSuchElementException("Mode 06 not supported by this ECU"))
        return Result.success(client.readMode06(mids))
    }

    suspend fun markSensorStatus(vehicleId: Long, pid: ObdPid, status: SensorAvailabilityStatus) {
        supportedSensorDao.upsert(
            SupportedSensorEntity(
                vehicleId = vehicleId,
                pid = pid.code,
                name = pid.displayName,
                unit = pid.unit,
                status = status,
                lastTestedAtMs = System.currentTimeMillis(),
                ecuSourceAddress = ecuSessionManager.getClient()?.activeEcuAddress ?: "7E8"
            )
        )
    }

    companion object {
        const val HISTORY_POINTS = 180
        const val LOST_AFTER_FAILED_CYCLES = 6
        const val RAW_EXTRA_EVERY = 30L

        fun applyDecodedToSnapshot(
            snap: LiveSensorSnapshot,
            pid: ObdPid,
            value: Double?,
            extra: Map<String, Double>
        ): LiveSensorSnapshot = SnapshotMapper.apply(snap, pid, value, extra)
    }
}
