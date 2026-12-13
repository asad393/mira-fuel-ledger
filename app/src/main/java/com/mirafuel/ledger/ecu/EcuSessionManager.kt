package com.mirafuel.ledger.ecu

import com.mirafuel.ledger.bluetooth.BluetoothAdapterManager
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.dao.VehicleDao
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.obd.Elm327Client
import com.mirafuel.ledger.obd.ElmInitResult
import com.mirafuel.ledger.obd.ObdPid
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

sealed class EcuStatus {
    data object Idle : EcuStatus()
    data object Initializing : EcuStatus()
    data class Ready(
        val initResult: ElmInitResult,
        val supportedPids: Set<ObdPid>,
        /** Supported Mode 01 PID numbers this app has no decoder for (logged raw for research). */
        val extraPidNumbers: Set<Int> = emptySet()
    ) : EcuStatus()
    data class CommunicationError(val message: String) : EcuStatus()
}

@Singleton
class EcuSessionManager @Inject constructor(
    private val bluetoothManager: BluetoothAdapterManager,
    private val vehicleDao: VehicleDao,
    private val supportedSensorDao: SupportedSensorDao
) {
    private val _ecuStatus = MutableStateFlow<EcuStatus>(EcuStatus.Idle)
    val ecuStatus: StateFlow<EcuStatus> = _ecuStatus.asStateFlow()

    private var activeClient: Elm327Client? = null

    /** Cached Mode 06 monitor IDs for this session (null = not yet probed, empty = unsupported). */
    var mode06Mids: Set<Int>? = null

    suspend fun initializeSession(timeoutMs: Int = 2000, retries: Int = 2): Result<Elm327Client> {
        val transport = bluetoothManager.getActiveTransport()
            ?: return Result.failure(IllegalStateException("No active Bluetooth transport"))

        _ecuStatus.value = EcuStatus.Initializing
        val client = Elm327Client(transport, commandTimeoutMs = timeoutMs, maxRetries = retries)
        val initRes = client.initialize().getOrElse { err ->
            _ecuStatus.value = EcuStatus.CommunicationError(err.message ?: "ECU init failed")
            return Result.failure(err)
        }

        val discovery = client.discoverSupportedPids().getOrElse { err ->
            _ecuStatus.value = EcuStatus.CommunicationError("PID discovery failed: ${err.message}")
            return Result.failure(err)
        }

        val vehicle = vehicleDao.getActiveVehicle()
        val vehicleId = vehicle?.id ?: 1L
        val now = System.currentTimeMillis()

        val entities = discovery.sensorStatuses.map { (pid, status) ->
            SupportedSensorEntity(
                vehicleId = vehicleId,
                pid = pid.code,
                name = pid.displayName,
                unit = pid.unit,
                status = status,
                lastTestedAtMs = now,
                ecuSourceAddress = discovery.ecuAddress
            )
        }
        supportedSensorDao.upsertAll(entities)

        val supportedSet = discovery.sensorStatuses
            .filterValues { it == SensorAvailabilityStatus.SUPPORTED }
            .keys

        val bitmapBases = setOf(0x00, 0x20, 0x40, 0x60, 0x80, 0xA0, 0xC0)
        val extra = discovery.supportedPidNumbers
            .filter { it !in bitmapBases && ObdPid.fromPidNumber(it) == null }
            .toSet()

        activeClient = client
        mode06Mids = null
        _ecuStatus.value = EcuStatus.Ready(initRes, supportedSet, extra)
        return Result.success(client)
    }

    fun getClient(): Elm327Client? = activeClient

    fun reset() {
        activeClient = null
        mode06Mids = null
        _ecuStatus.value = EcuStatus.Idle
    }

    /** Called when the adapter stops answering mid-session so auto-reconnect can kick in. */
    fun markConnectionLost(reason: String) {
        activeClient = null
        mode06Mids = null
        _ecuStatus.value = EcuStatus.CommunicationError(reason)
    }

    fun isReady(): Boolean = _ecuStatus.value is EcuStatus.Ready && activeClient != null
}
