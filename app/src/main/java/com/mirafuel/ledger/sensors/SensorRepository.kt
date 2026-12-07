package com.mirafuel.ledger.sensors

import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.entity.DataQuality
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.ecu.EcuSessionManager
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.obd.FuelSystemLoopState
import com.mirafuel.ledger.obd.ObdPid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class LiveSensorSnapshot(
    val timestampMs: Long = 0L,
    val rpm: Double? = null,
    val speedKmh: Double? = null,
    val mapKpa: Double? = null,
    val mafGps: Double? = null,
    val directFuelRateLph: Double? = null,
    val coolantTempC: Double? = null,
    val intakeAirTempC: Double? = null,
    val baroPressureKpa: Double? = null,
    val calculatedLoadPct: Double? = null,
    val stftPct: Double? = null,
    val ltftPct: Double? = null,
    val commandedEqRatio: Double? = null,
    val moduleVoltageV: Double? = null,
    val throttlePosPct: Double? = null,
    val fuelSystemLoop: FuelSystemLoopState = FuelSystemLoopState.UNKNOWN,
    val milOn: Boolean = false,
    val dtcCount: Int = 0,
    val ecuSourceAddress: String = "7E8",
    val communicationHealthy: Boolean = false
)

@Singleton
class SensorRepository @Inject constructor(
    private val ecuSessionManager: EcuSessionManager,
    private val sensorReadingDao: SensorReadingDao,
    private val supportedSensorDao: SupportedSensorDao
) {
    private val _liveSnapshot = MutableStateFlow(LiveSensorSnapshot())
    val liveSnapshot: StateFlow<LiveSensorSnapshot> = _liveSnapshot.asStateFlow()

    /**
     * Polls ONLY PIDs discovered as supported by the ECU.
     * Persists raw responses to Room so every fuel calculation can be reproduced later.
     */
    suspend fun pollOnce(tripId: Long? = null, vehicleId: Long = 1L): LiveSensorSnapshot? {
        val status = ecuSessionManager.ecuStatus.value
        val client = ecuSessionManager.getClient()
        if (status !is EcuStatus.Ready || client == null) {
            _liveSnapshot.value = _liveSnapshot.value.copy(communicationHealthy = false)
            return null
        }

        val supported = status.supportedPids
        val priorityPids = listOf(
            ObdPid.RPM,
            ObdPid.MAP,
            ObdPid.ENGINE_FUEL_RATE,
            ObdPid.MAF,
            ObdPid.SPEED,
            ObdPid.STFT_B1,
            ObdPid.LTFT_B1,
            ObdPid.COOLANT_TEMP,
            ObdPid.IAT,
            ObdPid.COMMANDED_EQ_RATIO,
            ObdPid.FUEL_SYSTEM_STATUS,
            ObdPid.ENGINE_LOAD,
            ObdPid.CONTROL_MODULE_VOLTAGE,
            ObdPid.BARO_PRESSURE
        ).filter { supported.contains(it) }

        val readingsToSave = mutableListOf<SensorReadingEntity>()
        var snap = LiveSensorSnapshot(
            timestampMs = System.currentTimeMillis(),
            ecuSourceAddress = client.activeEcuAddress,
            communicationHealthy = true
        )
        var anySuccess = false

        for (pid in priorityPids) {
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

        if (readingsToSave.isNotEmpty()) {
            sensorReadingDao.insertAll(readingsToSave)
        }

        val finalSnap = snap.copy(communicationHealthy = anySuccess)
        _liveSnapshot.value = finalSnap
        return if (anySuccess) finalSnap else null
    }

    suspend fun markSensorStatus(vehicleId: Long, pid: ObdPid, status: SensorAvailabilityStatus) {
        supportedSensorDao.upsert(
            com.mirafuel.ledger.database.entity.SupportedSensorEntity(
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

    private fun applyDecodedToSnapshot(
        snap: LiveSensorSnapshot,
        pid: ObdPid,
        value: Double?,
        extra: Map<String, Double>
    ): LiveSensorSnapshot {
        return when (pid) {
            ObdPid.RPM -> snap.copy(rpm = value)
            ObdPid.SPEED -> snap.copy(speedKmh = value)
            ObdPid.MAP -> snap.copy(mapKpa = value)
            ObdPid.MAF -> snap.copy(mafGps = value)
            ObdPid.ENGINE_FUEL_RATE -> snap.copy(directFuelRateLph = value)
            ObdPid.COOLANT_TEMP -> snap.copy(coolantTempC = value)
            ObdPid.IAT -> snap.copy(intakeAirTempC = value)
            ObdPid.BARO_PRESSURE -> snap.copy(baroPressureKpa = value)
            ObdPid.ENGINE_LOAD -> snap.copy(calculatedLoadPct = value)
            ObdPid.STFT_B1 -> snap.copy(stftPct = value)
            ObdPid.LTFT_B1 -> snap.copy(ltftPct = value)
            ObdPid.COMMANDED_EQ_RATIO -> snap.copy(commandedEqRatio = value)
            ObdPid.CONTROL_MODULE_VOLTAGE -> snap.copy(moduleVoltageV = value)
            ObdPid.THROTTLE_POS -> snap.copy(throttlePosPct = value)
            ObdPid.FUEL_SYSTEM_STATUS -> {
                val loop = when (value?.toInt()) {
                    1 -> FuelSystemLoopState.OPEN_LOOP_INSUFFICIENT_TEMP
                    2 -> FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK
                    4 -> FuelSystemLoopState.OPEN_LOOP_ENGINE_LOAD_OR_DECEL
                    8 -> FuelSystemLoopState.OPEN_LOOP_SYSTEM_FAILURE
                    16 -> FuelSystemLoopState.CLOSED_LOOP_O2_FAULT
                    else -> FuelSystemLoopState.UNKNOWN
                }
                snap.copy(fuelSystemLoop = loop)
            }
            ObdPid.MONITOR_STATUS -> snap.copy(
                milOn = (extra["milOn"] ?: 0.0) > 0.5,
                dtcCount = (extra["dtcCount"] ?: 0.0).toInt()
            )
            else -> snap
        }
    }
}
