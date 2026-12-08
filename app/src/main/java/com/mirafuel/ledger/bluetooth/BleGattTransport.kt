package com.mirafuel.ledger.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.os.Build
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.util.UUID

/**
 * BLE GATT transport supporting common ELM327 BLE profiles:
 * - FFE0/FFE1 (HC-08 / generic ELM327 BLE)
 * - FFF0/FFF1/FFF2 (Vgate iCar Pro BLE / OBDII clones)
 * - E7810A71-73AE-499D-8C15-FAA9AEF0C3F2 (Nordic/Veepeak UART)
 */
class BleGattTransport(
    private val context: Context,
    private val device: BluetoothDevice
) : ObdTransport {

    override val transportType: BluetoothTransportType = BluetoothTransportType.BLE_GATT

    private val _connectionState = MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    override val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private var gatt: BluetoothGatt? = null
    private var writeChar: BluetoothGattCharacteristic? = null
    private var notifyChar: BluetoothGattCharacteristic? = null

    private var connectDeferred: CompletableDeferred<Unit>? = null
    private var responseDeferred: CompletableDeferred<String>? = null
    private val responseBuffer = StringBuilder()
    private val ioMutex = Mutex()
    private var connectedFlag = false

    @SuppressLint("MissingPermission")
    override suspend fun connect(timeoutMs: Int): Result<Unit> = withContext(Dispatchers.Main) {
        val deviceName = device.name ?: device.address
        _connectionState.value = BluetoothConnectionState.Connecting(deviceName, transportType)
        val deferred = CompletableDeferred<Unit>()
        connectDeferred = deferred

        try {
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
            withTimeout(timeoutMs.toLong()) {
                deferred.await()
            }
            connectedFlag = true
            _connectionState.value = BluetoothConnectionState.Connected(
                deviceName = deviceName,
                macAddress = device.address,
                transportType = transportType
            )
            Result.success(Unit)
        } catch (e: Exception) {
            closeGatt()
            _connectionState.value = BluetoothConnectionState.Error(
                message = "BLE GATT connection failed: ${e.message ?: "Unknown error"}",
                recoverable = true
            )
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    override suspend fun disconnect() = withContext(Dispatchers.Main) {
        closeGatt()
        _connectionState.value = BluetoothConnectionState.Disconnected
    }

    override fun isConnected(): Boolean = connectedFlag && gatt != null && writeChar != null

    @SuppressLint("MissingPermission")
    override suspend fun sendAndReceive(command: String, timeoutMs: Int): Result<String> = ioMutex.withLock {
        val activeGatt = gatt ?: return Result.failure(IOException("BLE GATT not connected"))
        val wChar = writeChar ?: return Result.failure(IOException("BLE write characteristic missing"))

        val deferred = CompletableDeferred<String>()
        synchronized(responseBuffer) {
            responseBuffer.clear()
        }
        responseDeferred = deferred

        val bytes = (command.trim() + "\r").toByteArray(Charsets.US_ASCII)
        val writeOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            activeGatt.writeCharacteristic(
                wChar,
                bytes,
                BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
            ) == android.bluetooth.BluetoothStatusCodes.SUCCESS
        } else {
            @Suppress("DEPRECATION")
            wChar.value = bytes
            @Suppress("DEPRECATION")
            activeGatt.writeCharacteristic(wChar)
        }

        if (!writeOk) {
            responseDeferred = null
            return Result.failure(IOException("BLE writeCharacteristic failed"))
        }

        return try {
            val result = withTimeout(timeoutMs.toLong()) {
                deferred.await()
            }
            Result.success(result)
        } catch (e: Exception) {
            responseDeferred = null
            Result.failure(e)
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED) {
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                connectedFlag = false
                connectDeferred?.completeExceptionally(IOException("BLE disconnected (status=$status)"))
                _connectionState.value = BluetoothConnectionState.Disconnected
            }
        }

        @SuppressLint("MissingPermission")
        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                connectDeferred?.completeExceptionally(IOException("Service discovery failed: $status"))
                return
            }

            val resolved = resolveCharacteristics(gatt)
            if (!resolved) {
                connectDeferred?.completeExceptionally(IOException("No compatible ELM327 BLE UART characteristics found"))
                return
            }

            notifyChar?.let { nChar ->
                gatt.setCharacteristicNotification(nChar, true)
                val cccd = nChar.getDescriptor(CCCD_UUID)
                if (cccd != null) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
                    } else {
                        @Suppress("DEPRECATION")
                        cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                        @Suppress("DEPRECATION")
                        gatt.writeDescriptor(cccd)
                    }
                } else {
                    connectDeferred?.complete(Unit)
                }
            } ?: connectDeferred?.completeExceptionally(IOException("Notify characteristic missing"))
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            connectDeferred?.complete(Unit)
        }

        @Deprecated("Deprecated in API 33")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            @Suppress("DEPRECATION")
            val chunk = characteristic.value?.toString(Charsets.US_ASCII) ?: return
            handleIncomingChunk(chunk)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            handleIncomingChunk(value.toString(Charsets.US_ASCII))
        }
    }

    private fun handleIncomingChunk(chunk: String) {
        synchronized(responseBuffer) {
            responseBuffer.append(chunk)
            if (responseBuffer.contains('>')) {
                val full = responseBuffer.toString()
                responseBuffer.clear()
                responseDeferred?.complete(full)
                responseDeferred = null
            }
        }
    }

    private fun resolveCharacteristics(gatt: BluetoothGatt): Boolean {
        for ((serviceUuid, writeUuid, notifyUuid) in KNOWN_PROFILES) {
            val service = gatt.getService(serviceUuid) ?: continue
            val w = service.getCharacteristic(writeUuid)
            val n = service.getCharacteristic(notifyUuid)
            if (w != null && n != null) {
                writeChar = w
                notifyChar = n
                return true
            }
        }
        return false
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        connectedFlag = false
        try { gatt?.disconnect() } catch (_: Exception) {}
        try { gatt?.close() } catch (_: Exception) {}
        gatt = null
        writeChar = null
        notifyChar = null
    }

    companion object {
        private val CCCD_UUID = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
        private val KNOWN_PROFILES = listOf(
            Triple(
                UUID.fromString("0000ffe0-0000-1000-8000-00805f9b34fb"),
                UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb"),
                UUID.fromString("0000ffe1-0000-1000-8000-00805f9b34fb")
            ),
            Triple(
                UUID.fromString("0000fff0-0000-1000-8000-00805f9b34fb"),
                UUID.fromString("0000fff2-0000-1000-8000-00805f9b34fb"),
                UUID.fromString("0000fff1-0000-1000-8000-00805f9b34fb")
            ),
            Triple(
                UUID.fromString("e7810a71-73ae-499d-8c15-faa9aef0c3f2"),
                UUID.fromString("bef8d6c9-9c21-4c9e-b632-bd58c1009f9f"),
                UUID.fromString("bef8d6c9-9c21-4c9e-b632-bd58c1009f9f")
            )
        )
    }
}
