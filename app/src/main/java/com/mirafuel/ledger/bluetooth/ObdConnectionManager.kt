package com.mirafuel.ledger.bluetooth

import com.mirafuel.ledger.ecu.EcuSessionManager
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.obd.SimulatedElm327Transport
import com.mirafuel.ledger.sensors.SensorRepository
import com.mirafuel.ledger.settings.AppSettings
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One place that owns "connect → initialise ECU → remember adapter", plus silent
 * auto-reconnect to the last adapter when a trip starts or the link drops.
 */
@Singleton
class ObdConnectionManager @Inject constructor(
    private val bluetoothManager: BluetoothAdapterManager,
    private val ecuSessionManager: EcuSessionManager,
    private val sensorRepository: SensorRepository,
    private val settings: AppSettings
) {
    private val mutex = Mutex()
    private var lastAutoAttemptMs = 0L

    val connectionState get() = bluetoothManager.connectionState
    val ecuStatus get() = ecuSessionManager.ecuStatus

    suspend fun connect(adapter: DiscoveredAdapter): Result<String> = mutex.withLock {
        val res = bluetoothManager.connectToDevice(
            adapter.macAddress,
            adapter.transportType.takeIf { it != com.mirafuel.ledger.database.entity.BluetoothTransportType.UNKNOWN }
        )
        if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Bluetooth connection failed"))
        val ecu = ecuSessionManager.initializeSession()
        if (ecu.isFailure) return Result.failure(ecu.exceptionOrNull() ?: IllegalStateException("ECU init failed"))
        sensorRepository.clearLiveHistory()
        settings.update {
            it.copy(lastAdapterMac = adapter.macAddress, lastAdapterName = adapter.name, lastAdapterTransport = res.getOrNull()?.transportType)
        }
        val addr = (ecuSessionManager.ecuStatus.value as? EcuStatus.Ready)?.initResult?.detectedEcuAddress ?: "7E8"
        Result.success("ECU ready at $addr")
    }

    suspend fun connectSimulator(scenario: SimulatedElm327Transport.Scenario): Result<String> = mutex.withLock {
        bluetoothManager.connectSimulator(scenario)
        val ecu = ecuSessionManager.initializeSession()
        sensorRepository.clearLiveHistory()
        if (ecu.isFailure) Result.failure(ecu.exceptionOrNull() ?: IllegalStateException("Simulator init failed"))
        else Result.success("Simulator ready: ${scenario.label}")
    }

    suspend fun disconnect() = mutex.withLock {
        bluetoothManager.disconnect()
        ecuSessionManager.reset()
    }

    /**
     * If not connected and auto-connect is on, try the last adapter (rate-limited to once
     * every [minIntervalMs]). Returns true when the ECU is ready afterwards.
     */
    suspend fun ensureConnected(minIntervalMs: Long = 20_000L): Boolean {
        if (ecuSessionManager.isReady()) return true
        val s = settings.current
        val mac = s.lastAdapterMac ?: return false
        if (!s.autoConnect || !bluetoothManager.isBluetoothEnabled()) return false
        val now = System.currentTimeMillis()
        if (now - lastAutoAttemptMs < minIntervalMs) return false
        lastAutoAttemptMs = now
        val adapter = DiscoveredAdapter(
            name = s.lastAdapterName ?: mac,
            macAddress = mac,
            transportType = s.lastAdapterTransport ?: com.mirafuel.ledger.database.entity.BluetoothTransportType.UNKNOWN,
            isPaired = true
        )
        return connect(adapter).isSuccess
    }

    fun listPaired(): List<DiscoveredAdapter> = bluetoothManager.listPairedObdCandidates()
    fun isBluetoothEnabled(): Boolean = bluetoothManager.isBluetoothEnabled()
}
