package com.mirafuel.ledger.sensors

import com.mirafuel.ledger.obd.FuelSystemLoopState

/**
 * Latest decoded value of every polled PID. Because PIDs are polled in tiers
 * (fast every second, medium every 3 s, slow every 10 s) each snapshot carries the
 * most recent value of slower PIDs forward, so the fuel engine always has IAT/LTFT etc.
 */
data class LiveSensorSnapshot(
    val timestampMs: Long = 0L,
    val rpm: Double? = null,
    val speedKmh: Double? = null,
    val mapKpa: Double? = null,
    val mafGps: Double? = null,
    val directFuelRateLph: Double? = null,
    val coolantTempC: Double? = null,
    val intakeAirTempC: Double? = null,
    val baroPressureKpa: Double? = null,
    val calculatedLoadPct: Double? = null,
    val stftPct: Double? = null,
    val ltftPct: Double? = null,
    val commandedEqRatio: Double? = null,
    val moduleVoltageV: Double? = null,
    val throttlePosPct: Double? = null,
    val pedalPosPct: Double? = null,
    val o2B1S1Volts: Double? = null,
    val o2B1S2Volts: Double? = null,
    val timingAdvanceDeg: Double? = null,
    val egrCommandedPct: Double? = null,
    val egrErrorPct: Double? = null,
    val fuelTankLevelPct: Double? = null,
    val ambientTempC: Double? = null,
    val runTimeSec: Double? = null,
    val fuelSystemLoop: FuelSystemLoopState = FuelSystemLoopState.UNKNOWN,
    val milOn: Boolean = false,
    val dtcCount: Int = 0,
    val ecuSourceAddress: String = "7E8",
    val communicationHealthy: Boolean = false
)
