package com.mirafuel.ledger.obd

import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.bluetooth.ObdTransport
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Random
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Simulated ELM327 adapter for development and testing without the car.
 *
 *  - DATASET_A_STATIC / DATASET_B_STATIC: exact operating fixtures captured from the
 *    2014 Daihatsu Mira e:S (unchanged since v1.0).
 *  - KARACHI_COMMUTE: a healthy car on a repeating 150-second Karachi stop-go cycle:
 *    pull-away, cruise, signal stop with Eco Idle auto-stop, restart, full-throttle merge.
 *    Starts cold so the warm-up is visible.
 *  - WORN_CAR: the same cycle on a tired car — weak alternator and battery (Eco Idle
 *    disabled), carboned throttle body, small vacuum leak, lazy O2 sensor, aging catalyst,
 *    stuck-open thermostat, dirty air filter and a pending P0171. Use it to see every
 *    predictive-maintenance card light up.
 */
class SimulatedElm327Transport(
    private val scenario: Scenario = Scenario.KARACHI_COMMUTE,
    private val clock: () -> Long = { System.currentTimeMillis() }
) : ObdTransport {

    enum class Scenario(val label: String) {
        DATASET_A_STATIC("Dataset A (static idle)"),
        DATASET_B_STATIC("Dataset B (static idle)"),
        KARACHI_COMMUTE("Healthy Karachi commute"),
        WORN_CAR("Worn car (demo warnings)")
    }

    override val transportType: BluetoothTransportType = BluetoothTransportType.SIMULATED

    private val _connectionState = MutableStateFlow<BluetoothConnectionState>(BluetoothConnectionState.Disconnected)
    override val connectionState: StateFlow<BluetoothConnectionState> = _connectionState.asStateFlow()

    private var connected = false
    private var headersEnabled = false
    private var startTimeMs = clock()
    private val rnd = Random(42)
    private var o2UpHigh = false
    private var dtcsCleared = false

    private val worn get() = scenario == Scenario.WORN_CAR
    private val dynamic get() = scenario == Scenario.KARACHI_COMMUTE || scenario == Scenario.WORN_CAR

    /** PIDs answered by the dynamic scenarios (the static datasets keep the original bitmap). */
    private val dynamicPids: Set<Int> = setOf(
        0x01, 0x03, 0x04, 0x05, 0x06, 0x07, 0x0B, 0x0C, 0x0D, 0x0E, 0x0F, 0x11, 0x13, 0x14, 0x15,
        0x1C, 0x1F, 0x20, 0x2C, 0x33, 0x40, 0x42, 0x49, 0x4A, 0x4C, 0x4E
    )

    override suspend fun connect(timeoutMs: Int): Result<Unit> {
        _connectionState.value = BluetoothConnectionState.Connecting("Mira e:S Simulator", transportType)
        delay(150)
        connected = true
        startTimeMs = clock()
        _connectionState.value = BluetoothConnectionState.Connected(
            deviceName = "ELM327 Simulator (${scenario.label})",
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
                cmd.startsWith("ATSP") || cmd.startsWith("ATCAF") || cmd.startsWith("ATSH") ||
                cmd.startsWith("ATAT") || cmd.startsWith("ATST") -> "OK"
            cmd == "ATH1" -> { headersEnabled = true; "OK" }
            cmd == "ATH0" -> { headersEnabled = false; "OK" }
            cmd == "ATDP" -> "ISO 15765-4 (CAN 11/500)"
            cmd == "ATRV" -> "%.1fV".format(java.util.Locale.US, state().voltage)
            cmd == "0904" -> formatFrame("490401374834314D3130") // "7H41M10"
            cmd == "0906" -> formatFrame("4906011244FA0A00000000")
            cmd == "0100" -> if (dynamic) bitmap(0x00) else formatMode01(0x00, 0xBE, 0x3A, 0x80, 0x01)
            cmd == "0120" -> if (dynamic) bitmap(0x20) else formatMode01(0x20, 0x00, 0x00, 0x00, 0x01)
            cmd == "0140" -> if (dynamic) bitmap(0x40) else formatMode01(0x40, 0x40, 0x00, 0x00, 0x00)
            cmd == "0160" || cmd == "0180" || cmd == "01A0" || cmd == "01C0" -> "NO DATA"
            cmd == "03" -> formatFrame("4300")
            cmd == "07" -> if (worn && !dtcsCleared) formatFrame("47010171") else formatFrame("4700")
            cmd == "0A" -> formatFrame("4A00")
            cmd == "04" -> { dtcsCleared = true; formatFrame("44") }
            cmd.startsWith("06") && cmd.length == 4 -> mode06(cmd.substring(2).toInt(16))
            else -> if (dynamic) dynamicPid(cmd) else staticPid(cmd)
        }

        return Result.success("$body\r\n>")
    }

    // ------------------------------------------------------------------ static datasets

    private fun staticPid(cmd: String): String {
        val a = scenario == Scenario.DATASET_A_STATIC
        return when (cmd) {
            "0101" -> formatMode01(0x01, 0x00, 0x07, 0x65, 0x00)
            "0103" -> formatMode01(0x03, 0x02, 0x00)
            "0104" -> formatMode01(0x04, (((if (a) 19.61 else 21.96) * 255.0) / 100.0).roundToInt())
            "0105" -> formatMode01(0x05, (if (a) 95 else 85) + 40)
            "0106" -> formatMode01(0x06, (((if (a) 3.13 else 7.81) * 128.0 / 100.0) + 128.0).roundToInt())
            "0107" -> formatMode01(0x07, (((if (a) 2.34 else 11.72) * 128.0 / 100.0) + 128.0).roundToInt())
            "010B" -> formatMode01(0x0B, 36)
            "010C" -> { val raw = (if (a) 1138 else 794) * 4; formatMode01(0x0C, (raw shr 8) and 0xFF, raw and 0xFF) }
            "010D" -> formatMode01(0x0D, 0)
            "010F" -> formatMode01(0x0F, 34 + 40)
            "0111" -> formatMode01(0x11, 68)
            "0142" -> { val mv = ((if (a) 13.6 else 14.9) * 1000.0).roundToInt(); formatMode01(0x42, (mv shr 8) and 0xFF, mv and 0xFF) }
            else -> "NO DATA"
        }
    }

    // ------------------------------------------------------------------ dynamic model

    private data class SimState(
        val t: Double,
        val speed: Double,
        val accel: Double,
        val rpm: Double,
        val ecoStop: Boolean,
        val idle: Boolean,
        val wot: Boolean,
        val restarting: Boolean,
        val coolant: Double,
        val map: Double,
        val tps: Double,
        val pedal: Double,
        val load: Double,
        val voltage: Double,
        val closedLoop: Boolean
    )

    private fun state(): SimState {
        val t = (clock() - startTimeMs) / 1000.0
        val cycleIndex = (t / CYCLE_S).toInt()
        val tc = t % CYCLE_S
        val harsh = cycleIndex % 3 == 1

        // Coolant warms ~7 °C/min from a 35 °C cold start; thermostat regulates it.
        val target = if (worn) 77.0 else 88.0
        val coolant = min(target, 35.0 + t / 60.0 * 7.0) + if (tc in 70.0..115.0) 2.0 else 0.0
        val warm = coolant >= 70.0
        // Worn battery: the ECU inhibits Eco Idle, so the car idles through the signal instead.
        val ecoAllowed = warm && !worn

        var speed: Double
        var accel: Double
        var wot = false
        when {
            tc < 12 -> { val a = if (harsh) 2.9 else 1.15; speed = min(50.0, a * 3.6 * tc); accel = a }
            tc < 60 -> { speed = 50.0 + 5.0 * sin((tc - 12) / 48.0 * 2 * PI); accel = 0.3 }
            tc < 70 -> { speed = max(0.0, 50.0 - (tc - 60) * 5.0); accel = -1.4 }
            tc < 115 -> { speed = 0.0; accel = 0.0 }
            tc < 130 -> { speed = min(70.0, (tc - 115) * 4.7); accel = 1.3; wot = tc in 118.0..124.0 }
            tc < 142 -> { speed = 65.0 + 3.0 * sin(tc); accel = 0.0 }
            else -> { val rate = if (harsh) 13.0 else 8.2; speed = max(0.0, 65.0 - (tc - 142) * rate); accel = -rate / 3.6 }
        }
        val ecoStop = ecoAllowed && tc in 80.0..110.0
        val restarting = ecoAllowed && tc in 110.0..112.5
        val idle = speed < 1.0 && !ecoStop

        val idleRpm = if (worn) 760.0 + 55.0 * sin(t * 2.3) + rnd.nextGaussian() * 25.0 else 760.0 + 8.0 * sin(t * 2.3)
        val rpm = when {
            ecoStop -> 0.0
            idle -> idleRpm + if (!warm) 250.0 else 0.0
            wot -> 3800.0 + (tc - 118) * 120.0
            else -> 1150.0 + speed * 22.0 + max(0.0, accel) * 250.0
        }
        val baro = 101.0
        val map = when {
            ecoStop -> baro
            idle -> if (worn) 41.0 else 33.0
            wot -> if (worn) 84.0 else 95.0
            accel < -1.0 -> 22.0
            else -> 42.0 + accel * 9.0 + speed * 0.08
        }
        val tps = when {
            ecoStop -> 0.0
            idle -> if (worn) 17.0 else 12.0
            wot -> 86.0
            accel < -1.0 -> 10.0
            else -> 18.0 + accel * 8.0 + speed * 0.1
        }
        val pedal = when {
            ecoStop || idle || accel < -1.0 -> 0.0
            wot -> 92.0
            else -> 14.0 + accel * 14.0 + speed * 0.12
        }
        val load = if (ecoStop) 0.0 else (map / baro * 100.0 * 0.95).coerceIn(10.0, 100.0)
        val voltage = when {
            ecoStop -> if (worn) 12.0 else 12.55
            restarting -> if (worn) 10.2 else 11.3
            else -> (if (worn) 13.15 else 14.2) + 0.12 * sin(t / 9.0)
        }
        val closedLoop = warm && !wot && accel > -1.0 && !ecoStop
        return SimState(t, speed, accel, rpm, ecoStop, idle, wot, restarting, coolant, map, tps, pedal, load, voltage, closedLoop)
    }

    private fun dynamicPid(cmd: String): String {
        val s = state()
        val pid = cmd.takeIf { it.length == 4 && it.startsWith("01") }?.substring(2)?.toIntOrNull(16) ?: return "?"
        if (pid !in dynamicPids) return "NO DATA"
        fun pct(v: Double) = ((v.coerceIn(0.0, 100.0) * 255.0) / 100.0).roundToInt()
        fun trim(v: Double) = ((v.coerceIn(-100.0, 99.2) * 128.0 / 100.0) + 128.0).roundToInt()
        return when (pid) {
            0x01 -> if (worn && !dtcsCleared) formatMode01(0x01, 0x00, 0x27, 0x65, 0x01) else formatMode01(0x01, 0x00, 0x07, 0x65, 0x00)
            0x03 -> formatMode01(0x03, if (s.closedLoop) 0x02 else if (s.coolant < 70) 0x01 else 0x04, 0x00)
            0x04 -> formatMode01(0x04, pct(s.load))
            0x05 -> formatMode01(0x05, s.coolant.roundToInt() + 40)
            0x06 -> {
                val stft = when {
                    !s.closedLoop -> 0.0
                    s.idle -> (if (worn) 8.0 else 1.0) + (if (rnd.nextBoolean()) 2.5 else -2.5)
                    else -> (if (worn) 2.0 else 0.5) + (if (rnd.nextBoolean()) 2.0 else -2.0)
                }
                formatMode01(0x06, trim(stft))
            }
            0x07 -> formatMode01(0x07, trim(if (worn) 10.9 else 2.3))
            0x0B -> formatMode01(0x0B, s.map.roundToInt())
            0x0C -> { val raw = (s.rpm * 4).roundToInt(); formatMode01(0x0C, (raw shr 8) and 0xFF, raw and 0xFF) }
            0x0D -> formatMode01(0x0D, s.speed.roundToInt())
            0x0E -> {
                val adv = when { s.ecoStop -> 0.0; s.idle -> 10.0; s.wot -> if (worn) 8.0 else 14.0; else -> 24.0 }
                formatMode01(0x0E, ((adv + 64.0) * 2).roundToInt().coerceIn(0, 255))
            }
            0x0F -> formatMode01(0x0F, (34 + (if (s.idle || s.ecoStop) 8 else 2) + 40))
            0x11 -> formatMode01(0x11, pct(s.tps))
            0x13 -> formatMode01(0x13, 0x03)
            0x14 -> {
                val v = if (!s.closedLoop) 0.45 else {
                    val switchProb = if (worn) 0.3 else 0.85
                    if (rnd.nextDouble() < switchProb) o2UpHigh = !o2UpHigh
                    if (worn) (if (o2UpHigh) 0.62 else 0.30) else (if (o2UpHigh) 0.80 else 0.12)
                }
                formatMode01(0x14, (v * 200).roundToInt(), 0xFF)
            }
            0x15 -> {
                val v = if (worn) 0.35 + (if (o2UpHigh) 0.32 else 0.0) + rnd.nextGaussian() * 0.02
                else 0.68 + rnd.nextGaussian() * 0.015
                formatMode01(0x15, (v.coerceIn(0.0, 1.27) * 200).roundToInt(), 0xFF)
            }
            0x1C -> formatMode01(0x1C, 0x0A) // JOBD
            0x1F -> { val rt = s.t.roundToInt().coerceIn(0, 65535); formatMode01(0x1F, rt shr 8, rt and 0xFF) }
            0x20 -> bitmap(0x20)
            0x2C -> formatMode01(0x2C, pct(if (s.closedLoop && !s.idle && s.speed > 30) 8.0 else 0.0))
            0x33 -> formatMode01(0x33, 101)
            0x40 -> bitmap(0x40)
            0x42 -> { val mv = (s.voltage * 1000).roundToInt(); formatMode01(0x42, (mv shr 8) and 0xFF, mv and 0xFF) }
            0x49 -> formatMode01(0x49, pct(s.pedal * 0.8 + 15.0))
            0x4A -> formatMode01(0x4A, pct(s.pedal * 0.4 + 7.0))
            0x4C -> formatMode01(0x4C, pct(s.tps))
            0x4E -> formatMode01(0x4E, 0x03, 0xA1)
            else -> "NO DATA"
        }
    }

    private fun bitmap(base: Int): String {
        val bytes = IntArray(4)
        for (p in dynamicPids) {
            val off = p - base
            if (off in 1..32) {
                val idx = (off - 1) / 8
                val bit = 7 - ((off - 1) % 8)
                bytes[idx] = bytes[idx] or (1 shl bit)
            }
        }
        return formatMode01(base, bytes[0], bytes[1], bytes[2], bytes[3])
    }

    // ------------------------------------------------------------------ Mode 06

    private fun mode06(mid: Int): String {
        if (!dynamic) return "NO DATA"
        val supported = listOf(0x01, 0x02, 0x21, 0xA1, 0xA2, 0xA3, 0xA4)
        if (mid == 0x00) {
            val b = IntArray(4)
            for (m in supported) if (m in 1..32) { val i = (m - 1) / 8; b[i] = b[i] or (1 shl (7 - (m - 1) % 8)) }
            b[3] = b[3] or 0x01 // 0x20 next range
            return formatFrame("4600" + b.joinToString("") { "%02X".format(it) })
        }
        if (mid == 0x20 || mid == 0x40 || mid == 0x60 || mid == 0x80) {
            return formatFrame("46%02X000000%02X".format(mid, if (mid < 0xA0) 0x01 else 0x00))
        }
        if (mid == 0xA0) {
            // A1..A4 supported
            return formatFrame("46A0F0000000")
        }
        fun rec(m: Int, tid: Int, uas: Int, v: Int, mn: Int, mx: Int) =
            "%02X%02X%02X%04X%04X%04X".format(m, tid, uas, v, mn, mx)
        val records = when (mid) {
            0x01 -> rec(0x01, 0x05, 0x10, if (worn) 210 else 90, 0, 300) + rec(0x01, 0x06, 0x10, if (worn) 230 else 95, 0, 300)
            0x02 -> rec(0x02, 0x07, 0x0A, if (worn) 2200 else 820, 0, 3700)
            0x21 -> rec(0x21, 0x80, 0x20, if (worn) 168 else 64, 0, 192)
            0xA1 -> rec(0xA1, 0x0B, 0x24, if (worn) 14 else 0, 0, 0xFFFF)
            0xA2 -> rec(0xA2, 0x0B, 0x24, 0, 0, 0xFFFF) + rec(0xA2, 0x0C, 0x24, 0, 0, 0xFFFF)
            0xA3 -> rec(0xA3, 0x0B, 0x24, if (worn) 12 else 0, 0, 0xFFFF) + rec(0xA3, 0x0C, 0x24, if (worn) 9 else 0, 0, 0xFFFF)
            0xA4 -> rec(0xA4, 0x0B, 0x24, if (worn) 2 else 0, 0, 0xFFFF) + rec(0xA4, 0x0C, 0x24, 0, 0, 0xFFFF)
            else -> return "NO DATA"
        }
        return formatFrame("46$records")
    }

    // ------------------------------------------------------------------ framing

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
                lines.add("7E82%X%s".format((idx + 1) and 0x0F, chunk.padEnd(14, '0')))
            }
            lines.joinToString("\r\n")
        }
    }

    companion object {
        const val CYCLE_S = 150.0
    }
}
