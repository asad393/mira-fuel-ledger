package com.mirafuel.ledger.bluetooth

import com.mirafuel.ledger.database.entity.BluetoothTransportType
import kotlinx.coroutines.flow.StateFlow

sealed class BluetoothConnectionState {
    data object Disconnected : BluetoothConnectionState()
    data class Connecting(val deviceName: String, val transportType: BluetoothTransportType) : BluetoothConnectionState()
    data class Connected(
        val deviceName: String,
        val macAddress: String,
        val transportType: BluetoothTransportType
    ) : BluetoothConnectionState()
    data class Error(val message: String, val recoverable: Boolean = true) : BluetoothConnectionState()
}

data class DiscoveredAdapter(
    val name: String,
    val macAddress: String,
    val transportType: BluetoothTransportType,
    val isPaired: Boolean,
    val rssi: Int? = null
)

interface ObdTransport {
    val transportType: BluetoothTransportType
    val connectionState: StateFlow<BluetoothConnectionState>

    suspend fun connect(timeoutMs: Int = 5000): Result<Unit>
    suspend fun disconnect()
    suspend fun sendAndReceive(command: String, timeoutMs: Int = 2000): Result<String>
    fun isConnected(): Boolean
}
