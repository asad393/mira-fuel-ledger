package com.mirafuel.ledger.sensors

import com.mirafuel.ledger.obd.ObdPid

/**
 * Tiered polling plan. An ELM327 over Bluetooth answers roughly 8–15 requests per second,
 * so asking for every PID every second would slow the fuel-critical PIDs down to one
 * reading every 2–3 s. Instead:
 *  - FAST (every cycle ≈ 1 s): everything the fuel integral and driving analysis needs
 *  - MEDIUM (every 3rd cycle): trims, downstream O2, ignition timing, EGR, IAT
 *  - SLOW (every 10th cycle): temperatures, voltage, fuel level, counters
 * Battery voltage is promoted to FAST whenever the engine is stopped (Eco Idle) so the
 * restart voltage dip — the earliest sign of a tired Eco Idle battery — is captured.
 * Any other PID the ECU reports as supported is polled in the SLOW tier, so every
 * transmitted sensor ends up in the research log and predictive-maintenance models.
 */
object PollScheduler {

    val FAST: List<ObdPid> = listOf(
        ObdPid.RPM,
        ObdPid.SPEED,
        ObdPid.MAP,
        ObdPid.MAF,
        ObdPid.ENGINE_FUEL_RATE,
        ObdPid.ENGINE_LOAD,
        ObdPid.THROTTLE_POS,
        ObdPid.ACCEL_PEDAL_D,
        ObdPid.STFT_B1,
        ObdPid.O2_B1S1_V
    )

    val MEDIUM: List<ObdPid> = listOf(
        ObdPid.LTFT_B1,
        ObdPid.O2_B1S2_V,
        ObdPid.TIMING_ADVANCE,
        ObdPid.COMMANDED_EQ_RATIO,
        ObdPid.FUEL_SYSTEM_STATUS,
        ObdPid.IAT,
        ObdPid.COMMANDED_EGR,
        ObdPid.EGR_ERROR,
        ObdPid.CMD_THROTTLE_ACTUATOR,
        ObdPid.REL_THROTTLE_POS,
        ObdPid.O2_S1_EQ_V
    )

    val SLOW: List<ObdPid> = listOf(
        ObdPid.COOLANT_TEMP,
        ObdPid.CONTROL_MODULE_VOLTAGE,
        ObdPid.BARO_PRESSURE,
        ObdPid.FUEL_TANK_LEVEL,
        ObdPid.AMBIENT_AIR_TEMP,
        ObdPid.EVAP_PURGE,
        ObdPid.MONITOR_STATUS,
        ObdPid.RUN_TIME_SINCE_START,
        ObdPid.ABS_THROTTLE_POS_B,
        ObdPid.ACCEL_PEDAL_E,
        ObdPid.O2_S2_EQ_V
    )

    /** PIDs that never change during a drive; read once at discovery, never polled. */
    val STATIC: Set<ObdPid> = setOf(
        ObdPid.O2_SENSORS_PRESENT,
        ObdPid.OBD_STANDARD,
        ObdPid.FUEL_TYPE,
        ObdPid.MAX_VAL_EQ_O2_MAP,
        ObdPid.MAX_MAF_RATE,
        ObdPid.DIST_SINCE_CLR,
        ObdPid.DIST_WITH_MIL,
        ObdPid.TIME_RUN_WITH_MIL,
        ObdPid.TIME_SINCE_DTC_CLR
    )

    const val MEDIUM_EVERY = 3L
    const val SLOW_EVERY = 10L

    /**
     * Returns the PIDs to request on [cycle] (0-based, incremented once per poll loop),
     * filtered to what the ECU supports. Cycle 0 requests every tier so the first
     * snapshot is complete.
     */
    fun pidsForCycle(cycle: Long, supported: Set<ObdPid>, engineStopped: Boolean = false): List<ObdPid> {
        val out = LinkedHashSet<ObdPid>()
        out.addAll(FAST)
        if (engineStopped) out.add(ObdPid.CONTROL_MODULE_VOLTAGE)
        if (cycle % MEDIUM_EVERY == 0L) out.addAll(MEDIUM)
        if (cycle % SLOW_EVERY == 0L) {
            out.addAll(SLOW)
            // Everything else the ECU transmits that we have not tiered explicitly.
            val tiered = FAST.toSet() + MEDIUM + SLOW + STATIC
            supported.filter { !it.isSupportBitmap && it !in tiered }
                .sortedBy { it.pidNumber }
                .forEach { out.add(it) }
        }
        return out.filter { supported.contains(it) }
    }
}
