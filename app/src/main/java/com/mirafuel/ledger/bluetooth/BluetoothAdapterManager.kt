package com.mirafuel.ledger.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import com.mirafuel.ledger.obd.SimulatedElm327Transport
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BluetoothAdapterManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private var activeTransport: ObdTransport? = null

    private val _connectionState = MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    fun isBluetoothAvailable(): Boolean = bluetoothAdapter != null
    fun isBluetoothEnabled(): Boolean = bluetoothAdapter?.isEnabled == true

    @SuppressLint("MissingPermission")
    fun listPairedObdCandidates(): List<DiscoveredAdapter> {
        val adapter = bluetoothAdapter ?: return emptyList()
        return try {
            adapter.bondedDevices.orEmpty().map { device ->
                DiscoveredAdapter(
                    name = device.name ?: "Unknown (${device.address})",
                    macAddress = device.address,
                    transportType = detectTransportType(device),
                    isPaired = true
                )
            }.sortedByDescending {
                val n = it.name.uppercase()
                n.contains("OBD") || n.contains("ELM") || n.contains("VGATE") || n.contains("CAR")
            }
        } catch (_: SecurityException) {
            emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    fun detectTransportType(device: BluetoothDevice): BluetoothTransportType {
        return when (device.type) {
            BluetoothDevice.DEVICE_TYPE_CLASSIC -> BluetoothTransportType.CLASSIC_SPP
            BluetoothDevice.DEVICE_TYPE_LE -> BluetoothTransportType.BLE_GATT
            BluetoothDevice.DEVICE_TYPE_DUAL -> {
                // Prefer Classic SPP on dual-mode ELM327 adapters if SPP UUID is advertised
                val hasSpp = device.uuids?.any { it.uuid == ClassicSppTransport.SPP_UUID } == true
                if (hasSpp) BluetoothTransportType.CLASSIC_SPP else BluetoothTransportType.BLE_GATT
            }
            else -> BluetoothTransportType.CLASSIC_SPP
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun connectToDevice(
        macAddress: String,
        preferredTransport: BluetoothTransportType? = null,
        timeoutMs: Int = 5000
    ): Result<ObdTransport> {
        disconnect()
        val adapter = bluetoothAdapter ?: return Result.failure(IllegalStateException("Bluetooth unavailable"))
        val device = adapter.getRemoteDevice(macAddress)
        val detected = preferredTransport ?: detectTransportType(device)

        val transport: ObdTransport = when (detected) {
            BluetoothTransportType.BLE_GATT -> BleGattTransport(context, device)
            BluetoothTransportType.CLASSIC_SPP, BluetoothTransportType.UNKNOWN -> ClassicSppTransport(device, adapter)
            BluetoothTransportType.SIMULATED -> SimulatedElm327Transport()
        }

        _connectionState.value = BluetoothConnectionState.Connecting(device.name ?: macAddress, transport.transportType)
        val result = transport.connect(timeoutMs)
        if (result.isSuccess) {
            activeTransport = transport
            _connectionState.value = transport.connectionState.value
            return Result.success(transport)
        }

        // If dual-mode device failed on Classic SPP, automatically try BLE GATT fallback
        if (device.type == BluetoothDevice.DEVICE_TYPE_DUAL && detected == BluetoothTransportType.CLASSIC_SPP) {
            val bleFallback = BleGattTransport(context, device)
            val bleResult = bleFallback.connect(timeoutMs)
            if (bleResult.isSuccess) {
                activeTransport = bleFallback
                _connectionState.value = bleFallback.connectionState.value
                return Result.success(bleFallback)
            }
        }

        _connectionState.value = transport.connectionState.value
        return Result.failure(result.exceptionOrNull() ?: IllegalStateException("Connection failed"))
    }

    suspend fun connectSimulator(scenario: SimulatedElm327Transport.Scenario = SimulatedElm327Transport.Scenario.KARACHI_COMMUTE): Result<ObdTransport> {
        disconnect()
        val sim = SimulatedElm327Transport(scenario)
        sim.connect()
        activeTransport = sim
        _connectionState.value = sim.connectionState.value
        return Result.success(sim)
    }

    fun getActiveTransport(): ObdTransport? = activeTransport

    suspend fun disconnect() {
        activeTransport?.disconnect()
        activeTransport = null
        _connectionState.value = BluetoothConnectionState.Disconnected
    }
}
