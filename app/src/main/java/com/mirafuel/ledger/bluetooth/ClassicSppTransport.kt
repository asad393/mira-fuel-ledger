package com.mirafuel.ledger.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

class ClassicSppTransport(
    private val device: BluetoothDevice,
    private val bluetoothAdapter: BluetoothAdapter?
) : ObdTransport {

    override val transportType: BluetoothTransportType = BluetoothTransportType.CLASSIC_SPP

    private val _connectionState = MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    override val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private var socket: BluetoothSocket? = null
    private var inputStream: InputStream? = null
    private var outputStream: OutputStream? = null
    private val ioMutex = Mutex()

    @SuppressLint("MissingPermission")
    override suspend fun connect(timeoutMs: Int): Result<Unit> = withContext(Dispatchers.IO) {
        val deviceName = device.name ?: device.address
        _connectionState.value = BluetoothConnectionState.Connecting(deviceName, transportType)
        try {
            bluetoothAdapter?.cancelDiscovery()
            val rfcommSocket = try {
                device.createRfcommSocketToServiceRecord(SPP_UUID)
            } catch (_: Exception) {
                device.createInsecureRfcommSocketToServiceRecord(SPP_UUID)
            }

            withTimeout(timeoutMs.toLong()) {
                rfcommSocket.connect()
            }

            socket = rfcommSocket
            inputStream = rfcommSocket.inputStream
            outputStream = rfcommSocket.outputStream

            _connectionState.value = BluetoothConnectionState.Connected(
                deviceName = deviceName,
                macAddress = device.address,
                transportType = transportType
            )
            Result.success(Unit)
        } catch (e: Exception) {
            closeQuietly()
            _connectionState.value = BluetoothConnectionState.Error(
                message = "SPP connection failed: ${e.message ?: "Unknown error"}",
                recoverable = true
            )
            Result.failure(e)
        }
    }

    override suspend fun disconnect() = withContext(Dispatchers.IO) {
        closeQuietly()
        _connectionState.value = BluetoothConnectionState.Disconnected
    }

    override fun isConnected(): Boolean = socket?.isConnected == true

    override suspend fun sendAndReceive(command: String, timeoutMs: Int): Result<String> = ioMutex.withLock {
        withContext(Dispatchers.IO) {
            val out = outputStream ?: return@withContext Result.failure(IOException("Not connected"))
            val inp = inputStream ?: return@withContext Result.failure(IOException("Not connected"))

            try {
                // Drain any stale bytes before sending
                while (inp.available() > 0) {
                    inp.read()
                }

                val payload = (command.trim() + "\r").toByteArray(Charsets.US_ASCII)
                out.write(payload)
                out.flush()

                val response = withTimeout(timeoutMs.toLong()) {
                    val sb = StringBuilder()
                    val buffer = ByteArray(1024)
                    while (true) {
                        if (inp.available() > 0) {
                            val readCount = inp.read(buffer)
                            if (readCount == -1) throw IOException("Stream closed")
                            val chunk = String(buffer, 0, readCount, Charsets.US_ASCII)
                            sb.append(chunk)
                            if (sb.contains('>')) {
                                break
                            }
                        } else {
                            Thread.sleep(10)
                        }
                    }
                    sb.toString()
                }
                Result.success(response)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    private fun closeQuietly() {
        try { inputStream?.close() } catch (_: Exception) {}
        try { outputStream?.close() } catch (_: Exception) {}
        try { socket?.close() } catch (_: Exception) {}
        inputStream = null
        outputStream = null
        socket = null
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}
