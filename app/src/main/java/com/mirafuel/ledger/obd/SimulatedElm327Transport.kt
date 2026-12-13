package com.mirafuel.ledger.obd

import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.bluetooth.ObdTransport
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Simulated ELM327 adapter for development and testing without physical vehicle connection.
 * Includes exact operating fixtures from the 2014 Daihatsu Mira e:S (Dataset A & Dataset B)
 * as well as a dynamic Karachi commute profile with Eco Idle stop-start events.
 */
class SimulatedElm327Transport(
    private val scenario: Scenario = Scenario.KARACHI_COMMUTE
) : ObdTransport {

    enum class Scenario {
        DATASET_A_STATIC,
        DATASET_B_STATIC,
        KARACHI_COMMUTE
    }

    override val transportType: BluetoothTransportType = BluetoothTransportType.SIMULATED

    private val _connectionState = MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    override val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private var connected = false
    private var headersEnabled = false
    private val startTimeMs = System.currentTimeMillis()

    override suspend fun connect(timeoutMs: Int): Result<Unit> {
        _connectionState.value = BluetoothConnectionState.Connecting("Mira e:S Simulator", transportType)
        delay(150)
        connected = true
        _connectionState.value = BluetoothConnectionState.Connected(
            deviceName = "ELM327 Simulator (Mira e:S)",
            macAddress = "00:00:00:00:00:01",
            transportType = transportType
        )
        return Result.success(Unit)
    }

    override suspend fun disconnect() {
        connected = false
        _connectionState.value = BluetoothConnectionState.Disconnected
    }

    override fun isConnected(): Boolean = connected

    override suspend fun sendAndReceive(command: String, timeoutMs: Int): Result<String> {
        if (!connected) return Result.failure(IllegalStateException("Simulator not connected"))
        val cmd = command.trim().uppercase()

        val body = when {
            cmd == "ATZ" -> "ELM327 v1.5 (SIM)"
            cmd.startsWith("ATE") || cmd.startsWith("ATL") || cmd.startsWith("ATS") ||
                cmd.startsWith("ATSP") || cmd.startsWith("ATCAF") || cmd.startsWith("ATSH") -> "OK"
            cmd == "ATH1" -> { headersEnabled = true; "OK" }
            cmd == "ATH0" -> { headersEnabled = false; "OK" }
            cmd == "ATDP" -> "ISO 15765-4 (CAN 11/500)"
            cmd == "0904" -> formatFrame("490401374834314D3130") // "7H41M10"
            cmd == "0906" -> formatFrame("4906011244FA0A00000000")
            cmd == "0100" -> {
                // Supported: 0101, 0103, 0104, 0105, 0106, 0107, 010B, 010C, 010D, 010F, 0111, 0120
                // Bitmap: 0101(1),0103(3),0104(4),0105(5),0106(6),0107(7),010B(11),010C(12),010D(13),010F(15),0111(17),0120(32)
                formatMode01(0x00, 0xBE, 0x3A, 0x80, 0x01)
            }
            cmd == "0120" -> {
                // Supported: 0140(32)
                formatMode01(0x20, 0x00, 0x00, 0x00, 0x01)
            }
            cmd == "0140" -> {
                // Supported: 0142 (Control Module Voltage) -> bit 2 = 0x40
                formatMode01(0x40, 0x40, 0x00, 0x00, 0x00)
            }
            cmd == "0160" || cmd == "0180" || cmd == "01A0" || cmd == "01C0" -> "NO DATA"
            cmd == "03" -> formatFrame("4300")
            cmd == "07" -> formatFrame("4700")
            cmd == "0A" -> formatFrame("4A00")
            else -> handleSensorPid(cmd)
        }

        return Result.success("$body\r\n>")
    }

    private fun handleSensorPid(cmd: String): String {
        val elapsedSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt()
        // Cycle through driving -> stationary idle -> Eco Idle stop -> restart
        val phase = elapsedSec % 45
        val isEcoIdleStop = scenario == Scenario.KARACHI_COMMUTE && phase in 22..31
        val isStationaryIdle = scenario == Scenario.KARACHI_COMMUTE && phase in 16..21

        return when (cmd) {
            "0101" -> formatMode01(0x01, 0x00, 0x07, 0x65, 0x00) // MIL OFF, DTC 0
            "0103" -> formatMode01(0x03, 0x02, 0x00) // Closed loop
            "0104" -> { // Calculated engine load
                val load = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 19.61
                    Scenario.DATASET_B_STATIC -> 21.96
                    Scenario.KARACHI_COMMUTE -> when {
                        isEcoIdleStop -> 0.0
                        isStationaryIdle -> 20.5
                        else -> 34.0
                    }
                }
                formatMode01(0x04, ((load * 255.0) / 100.0).roundToInt())
            }
            "0105" -> { // Coolant temp
                val temp = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 95
                    Scenario.DATASET_B_STATIC -> 85
                    Scenario.KARACHI_COMMUTE -> 88
                }
                formatMode01(0x05, temp + 40)
            }
            "0106" -> { // STFT
                val stft = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 3.13
                    Scenario.DATASET_B_STATIC -> 7.81
                    Scenario.KARACHI_COMMUTE -> if (isEcoIdleStop) 0.0 else 3.91
                }
                formatMode01(0x06, ((stft * 128.0 / 100.0) + 128.0).roundToInt())
            }
            "0107" -> { // LTFT
                val ltft = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 2.34
                    Scenario.DATASET_B_STATIC -> 11.72
                    Scenario.KARACHI_COMMUTE -> 4.69
                }
                formatMode01(0x07, ((ltft * 128.0 / 100.0) + 128.0).roundToInt())
            }
            "010B" -> { // MAP
                val map = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 36
                    Scenario.DATASET_B_STATIC -> 36
                    Scenario.KARACHI_COMMUTE -> when {
                        isEcoIdleStop -> 99 // Atmospheric when engine stopped
                        isStationaryIdle -> 35
                        else -> 52
                    }
                }
                formatMode01(0x0B, map)
            }
            "010C" -> { // RPM
                val rpm = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 1138
                    Scenario.DATASET_B_STATIC -> 794
                    Scenario.KARACHI_COMMUTE -> when {
                        isEcoIdleStop -> 0
                        isStationaryIdle -> 780
                        else -> 2150
                    }
                }
                val raw = rpm * 4
                formatMode01(0x0C, (raw shr 8) and 0xFF, raw and 0xFF)
            }
            "010D" -> { // Speed
                val speed = when (scenario) {
                    Scenario.DATASET_A_STATIC, Scenario.DATASET_B_STATIC -> 0
                    Scenario.KARACHI_COMMUTE -> if (isEcoIdleStop || isStationaryIdle) 0 else 42
                }
                formatMode01(0x0D, speed)
            }
            "010F" -> formatMode01(0x0F, 34 + 40) // 34°C Karachi ambient IAT
            "0111" -> formatMode01(0x11, if (isEcoIdleStop || isStationaryIdle) 32 else 68)
            "0142" -> { // Module voltage
                val volts = when (scenario) {
                    Scenario.DATASET_A_STATIC -> 13.6
                    Scenario.DATASET_B_STATIC -> 14.9
                    Scenario.KARACHI_COMMUTE -> if (isEcoIdleStop) 12.6 else 14.2
                }
                val mv = (volts * 1000.0).roundToInt()
                formatMode01(0x42, (mv shr 8) and 0xFF, mv and 0xFF)
            }
            else -> "NO DATA"
        }
    }

    private fun formatMode01(pid: Int, vararg data: Int): String {
        val allBytes = listOf(0x41, pid) + data.toList()
        val hexBody = allBytes.joinToString("") { "%02X".format(it and 0xFF) }
        return formatFrame(hexBody)
    }

    private fun formatFrame(hexPayload: String): String {
        if (!headersEnabled) return hexPayload
        val byteLen = hexPayload.length / 2
        return if (byteLen <= 7) {
            "7E8%02X%s".format(byteLen, hexPayload)
        } else {
            // Multi-frame ISO-TP
            val firstChunk = hexPayload.substring(0, 12)
            val rest = hexPayload.substring(12).chunked(14)
            val lines = mutableListOf("7E81%03X%s".format(byteLen, firstChunk))
            rest.forEachIndexed { idx, chunk ->
                lines.add("7E82%X%s".format((idx + 1) and 0x0F, chunk))
            }
            lines.joinToString("\r\n")
        }
    }
}
