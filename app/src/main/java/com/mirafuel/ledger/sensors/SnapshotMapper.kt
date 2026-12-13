package com.mirafuel.ledger.sensors

import com.mirafuel.ledger.obd.FuelSystemLoopState
import com.mirafuel.ledger.obd.ObdPid

object SnapshotMapper {
    /**
     * Maps one decoded PID onto the snapshot. (v1.3.0 bug: barometric pressure, pedal,
     * upstream O2, timing and EGR were all written into `baroPressureKpa`, so pedal and
     * O2 never reached the fuel or health engines.)
     */
    fun apply(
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
            ObdPid.ACCEL_PEDAL_D -> snap.copy(pedalPosPct = value)
            ObdPid.O2_B1S1_V -> snap.copy(o2B1S1Volts = value)
            ObdPid.O2_B1S2_V -> snap.copy(o2B1S2Volts = value)
            ObdPid.TIMING_ADVANCE -> snap.copy(timingAdvanceDeg = value)
            ObdPid.COMMANDED_EGR -> snap.copy(egrCommandedPct = value)
            ObdPid.EGR_ERROR -> snap.copy(egrErrorPct = value)
            ObdPid.FUEL_TANK_LEVEL -> snap.copy(fuelTankLevelPct = value)
            ObdPid.AMBIENT_AIR_TEMP -> snap.copy(ambientTempC = value)
            ObdPid.RUN_TIME_SINCE_START -> snap.copy(runTimeSec = value)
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
