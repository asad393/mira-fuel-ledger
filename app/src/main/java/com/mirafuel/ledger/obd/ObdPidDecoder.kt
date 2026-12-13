package com.mirafuel.ledger.obd

data class DecodedPidValue(
    val pid: ObdPid,
    val numericValue: Double?,
    val formattedText: String,
    val unit: String,
    val ecuAddress: String,
    val extraValues: Map<String, Double> = emptyMap()
)

enum class FuelSystemLoopState {
    OPEN_LOOP_INSUFFICIENT_TEMP,
    CLOSED_LOOP_O2_FEEDBACK,
    OPEN_LOOP_ENGINE_LOAD_OR_DECEL,
    OPEN_LOOP_SYSTEM_FAILURE,
    CLOSED_LOOP_O2_FAULT,
    UNKNOWN
}

object ObdPidDecoder {

    fun decodeSupportedPidBitmap(basePid: Int, dataBytes: List<Int>): Set<Int> {
        if (dataBytes.size < 4) return emptySet()
        val supported = mutableSetOf<Int>()
        for (byteIndex in 0 until 4) {
            val byteVal = dataBytes[byteIndex] and 0xFF
            for (bit in 7 downTo 0) {
                if ((byteVal and (1 shl bit)) != 0) {
                    val pidOffset = byteIndex * 8 + (7 - bit) + 1
                    supported.add(basePid + pidOffset)
                }
            }
        }
        return supported
    }

    fun decode(payload: ParsedCanPayload): DecodedPidValue? {
        val pid = ObdPid.fromPidNumber(payload.pid) ?: return null
        val d = payload.dataBytes

        return when (pid) {
            ObdPid.MONITOR_STATUS -> {
                if (d.isEmpty()) return null
                val b0 = d[0]
                val milOn = (b0 and 0x80) != 0
                val dtcCount = (b0 and 0x7F)
                DecodedPidValue(
                    pid = pid,
                    numericValue = dtcCount.toDouble(),
                    formattedText = "MIL ${if (milOn) "ON" else "OFF"}, DTCs: $dtcCount",
                    unit = "count",
                    ecuAddress = payload.ecuAddress,
                    extraValues = mapOf(
                        "milOn" to if (milOn) 1.0 else 0.0,
                        "dtcCount" to dtcCount.toDouble(),
                        "rdyB" to (d.getOrNull(1) ?: 0).toDouble(),
                        "rdyC" to (d.getOrNull(2) ?: 0).toDouble(),
                        "rdyD" to (d.getOrNull(3) ?: 0).toDouble()
                    )
                )
            }

            ObdPid.FUEL_SYSTEM_STATUS -> {
                if (d.isEmpty()) return null
                val loopState = when (d[0]) {
                    1 -> FuelSystemLoopState.OPEN_LOOP_INSUFFICIENT_TEMP
                    2 -> FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK
                    4 -> FuelSystemLoopState.OPEN_LOOP_ENGINE_LOAD_OR_DECEL
                    8 -> FuelSystemLoopState.OPEN_LOOP_SYSTEM_FAILURE
                    16 -> FuelSystemLoopState.CLOSED_LOOP_O2_FAULT
                    else -> FuelSystemLoopState.UNKNOWN
                }
                val label = when (loopState) {
                    FuelSystemLoopState.CLOSED_LOOP_O2_FEEDBACK -> "Closed loop"
                    FuelSystemLoopState.OPEN_LOOP_INSUFFICIENT_TEMP -> "Open loop (cold)"
                    FuelSystemLoopState.OPEN_LOOP_ENGINE_LOAD_OR_DECEL -> "Open loop (load/decel)"
                    FuelSystemLoopState.OPEN_LOOP_SYSTEM_FAILURE -> "Open loop (fault)"
                    FuelSystemLoopState.CLOSED_LOOP_O2_FAULT -> "Closed loop (O2 fault)"
                    FuelSystemLoopState.UNKNOWN -> "Unknown (${d[0]})"
                }
                DecodedPidValue(
                    pid = pid,
                    numericValue = d[0].toDouble(),
                    formattedText = label,
                    unit = "enum",
                    ecuAddress = payload.ecuAddress,
                    extraValues = mapOf("isClosedLoop" to if (d[0] == 2 || d[0] == 16) 1.0 else 0.0)
                )
            }

            ObdPid.ENGINE_LOAD, ObdPid.THROTTLE_POS, ObdPid.REL_THROTTLE_POS, ObdPid.FUEL_TANK_LEVEL,
            ObdPid.COMMANDED_EGR, ObdPid.EVAP_PURGE, ObdPid.ABS_THROTTLE_POS_B,
            ObdPid.ACCEL_PEDAL_D, ObdPid.ACCEL_PEDAL_E, ObdPid.CMD_THROTTLE_ACTUATOR -> {
                if (d.isEmpty()) return null
                val pct = (d[0] * 100.0) / 255.0
                DecodedPidValue(pid, pct, "%.2f%%".format(pct), "%", payload.ecuAddress)
            }

            ObdPid.COOLANT_TEMP, ObdPid.IAT, ObdPid.AMBIENT_AIR_TEMP -> {
                if (d.isEmpty()) return null
                val tempC = (d[0] - 40).toDouble()
                DecodedPidValue(pid, tempC, "%.0f °C".format(tempC), "°C", payload.ecuAddress)
            }

            ObdPid.STFT_B1, ObdPid.LTFT_B1, ObdPid.EGR_ERROR -> {
                if (d.isEmpty()) return null
                val pct = ((d[0] - 128) * 100.0) / 128.0
                DecodedPidValue(pid, pct, "%+.2f%%".format(pct), "%", payload.ecuAddress)
            }

            ObdPid.MAP, ObdPid.BARO_PRESSURE -> {
                if (d.isEmpty()) return null
                val kpa = d[0].toDouble()
                DecodedPidValue(pid, kpa, "%.0f kPa".format(kpa), "kPa", payload.ecuAddress)
            }

            ObdPid.RPM -> {
                if (d.size < 2) return null
                val rpm = ((256.0 * d[0]) + d[1]) / 4.0
                DecodedPidValue(pid, rpm, "%.0f RPM".format(rpm), "RPM", payload.ecuAddress)
            }

            ObdPid.SPEED -> {
                if (d.isEmpty()) return null
                val kmh = d[0].toDouble()
                DecodedPidValue(pid, kmh, "%.0f km/h".format(kmh), "km/h", payload.ecuAddress)
            }

            ObdPid.TIMING_ADVANCE -> {
                if (d.isEmpty()) return null
                val deg = (d[0] / 2.0) - 64.0
                DecodedPidValue(pid, deg, "%.1f°".format(deg), "°", payload.ecuAddress)
            }

            ObdPid.MAF -> {
                if (d.size < 2) return null
                val gPerSec = ((256.0 * d[0]) + d[1]) / 100.0
                DecodedPidValue(pid, gPerSec, "%.2f g/s".format(gPerSec), "g/s", payload.ecuAddress)
            }

            ObdPid.O2_B1S1_V, ObdPid.O2_B1S2_V -> {
                if (d.size < 2) return null
                val volts = d[0] / 200.0
                val trim = ((d[1] - 128) * 100.0) / 128.0
                DecodedPidValue(
                    pid,
                    volts,
                    "%.3f V (%+.1f%%)".format(volts, trim),
                    "V",
                    payload.ecuAddress,
                    extraValues = mapOf("stftPct" to trim)
                )
            }

            ObdPid.RUN_TIME_SINCE_START -> {
                if (d.size < 2) return null
                val sec = ((256 * d[0]) + d[1]).toDouble()
                DecodedPidValue(pid, sec, "%.0f s".format(sec), "s", payload.ecuAddress)
            }

            ObdPid.DIST_SINCE_CLR, ObdPid.DIST_WITH_MIL -> {
                if (d.size < 2) return null
                val km = ((256 * d[0]) + d[1]).toDouble()
                DecodedPidValue(pid, km, "%.0f km".format(km), "km", payload.ecuAddress)
            }

            ObdPid.TIME_RUN_WITH_MIL, ObdPid.TIME_SINCE_DTC_CLR -> {
                if (d.size < 2) return null
                val mins = ((256 * d[0]) + d[1]).toDouble()
                DecodedPidValue(pid, mins, "%.0f min".format(mins), "min", payload.ecuAddress)
            }

            ObdPid.MAX_MAF_RATE -> {
                if (d.isEmpty()) return null
                val gps = d[0] * 10.0
                DecodedPidValue(pid, gps, "%.0f g/s".format(gps), "g/s", payload.ecuAddress)
            }

            ObdPid.MAX_VAL_EQ_O2_MAP -> {
                if (d.isEmpty()) return null
                DecodedPidValue(pid, d[0].toDouble(), "0x%02X".format(d[0]), "raw", payload.ecuAddress)
            }

            ObdPid.O2_S1_EQ_V, ObdPid.O2_S2_EQ_V, ObdPid.O2_S3_EQ_V, ObdPid.O2_S4_EQ_V,
            ObdPid.O2_S5_EQ_V, ObdPid.O2_S6_EQ_V, ObdPid.O2_S7_EQ_V, ObdPid.O2_S8_EQ_V -> {
                if (d.size < 4) return null
                val eqRatio = (2.0 / 65536.0) * ((256.0 * d[0]) + d[1])
                val currentMa = ((256.0 * d[2]) + d[3]) / 256.0 - 128.0
                DecodedPidValue(
                    pid,
                    eqRatio,
                    "λ=%.3f (%.2f mA)".format(eqRatio, currentMa),
                    "λ",
                    payload.ecuAddress,
                    extraValues = mapOf("currentMa" to currentMa)
                )
            }

            ObdPid.CONTROL_MODULE_VOLTAGE -> {
                if (d.size < 2) return null
                val volts = ((256.0 * d[0]) + d[1]) / 1000.0
                DecodedPidValue(pid, volts, "%.2f V".format(volts), "V", payload.ecuAddress)
            }

            ObdPid.COMMANDED_EQ_RATIO -> {
                if (d.size < 2) return null
                val lambda = (2.0 / 65536.0) * ((256.0 * d[0]) + d[1])
                DecodedPidValue(pid, lambda, "λ=%.3f".format(lambda), "λ", payload.ecuAddress)
            }

            ObdPid.ENGINE_FUEL_RATE -> {
                if (d.size < 2) return null
                val lph = ((256.0 * d[0]) + d[1]) / 20.0
                DecodedPidValue(pid, lph, "%.2f L/h".format(lph), "L/h", payload.ecuAddress)
            }

            ObdPid.O2_SENSORS_PRESENT, ObdPid.OBD_STANDARD, ObdPid.FUEL_TYPE -> {
                if (d.isEmpty()) return null
                DecodedPidValue(pid, d[0].toDouble(), "0x%02X".format(d[0]), pid.unit, payload.ecuAddress)
            }

            ObdPid.SUPPORTED_00, ObdPid.SUPPORTED_20, ObdPid.SUPPORTED_40, ObdPid.SUPPORTED_60,
            ObdPid.SUPPORTED_80, ObdPid.SUPPORTED_A0, ObdPid.SUPPORTED_C0 -> {
                val base = pid.pidNumber
                val set = decodeSupportedPidBitmap(base, d)
                DecodedPidValue(
                    pid,
                    set.size.toDouble(),
                    "${set.size} PIDs supported",
                    "bitmap",
                    payload.ecuAddress
                )
            }
        }
    }
}
