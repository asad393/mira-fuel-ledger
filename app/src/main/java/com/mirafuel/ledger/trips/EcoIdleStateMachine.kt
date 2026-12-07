package com.mirafuel.ledger.trips

import com.mirafuel.ledger.database.entity.SegmentType
import com.mirafuel.ledger.sensors.LiveSensorSnapshot

enum class EngineOperationalState {
    DRIVING,
    STATIONARY_IDLE,
    ECO_IDLE_AUTO_STOP,
    ENGINE_RESTARTING,
    OBD_INTERRUPTED,
    PARKED_ENGINE_OFF
}

data class EcoIdleTransition(
    val state: EngineOperationalState,
    val segmentType: SegmentType,
    val shouldAccumulateFuel: Boolean,
    val shouldAutoEndTrip: Boolean,
    val reason: String
)

/**
 * State machine tailored for the 2014 Daihatsu Mira e:S Eco Idle stop-start system.
 * Distinguishes:
 *  1. Stationary idling (RPM > 0, speed ~0)
 *  2. Eco Idle auto-stop at traffic signal (RPM == 0, OBD alive, ignition/voltage ~12.2-13.0V, short duration)
 *  3. Engine restarting after traffic signal (transition from ECO_IDLE_AUTO_STOP -> RPM > 0)
 *  4. OBD temporarily interrupted (communicationHealthy == false)
 *  5. Parked engine off (RPM == 0 or OBD lost for > tripEndDelaySeconds while stationary)
 */
class EcoIdleStateMachine(
    private val ecoIdleMaxSeconds: Long = 180L,
    private val tripEndDelaySeconds: Long = 300L
) {
    private var previousState: EngineOperationalState = EngineOperationalState.STATIONARY_IDLE
    private var zeroRpmStartedAtMs: Long? = null
    private var obdLostStartedAtMs: Long? = null

    fun evaluate(
        snapshot: LiveSensorSnapshot?,
        gpsSpeedKmh: Double,
        nowMs: Long
    ): EcoIdleTransition {
        if (snapshot == null || !snapshot.communicationHealthy) {
            if (obdLostStartedAtMs == null) obdLostStartedAtMs = nowMs
            val lostSec = (nowMs - (obdLostStartedAtMs ?: nowMs)) / 1000L
            val autoEnd = lostSec >= tripEndDelaySeconds && gpsSpeedKmh < 2.0
            val state = if (autoEnd) EngineOperationalState.PARKED_ENGINE_OFF else EngineOperationalState.OBD_INTERRUPTED
            previousState = state
            return EcoIdleTransition(
                state = state,
                segmentType = if (autoEnd) SegmentType.PARKED_WAIT else SegmentType.OBD_INTERRUPTED,
                shouldAccumulateFuel = false,
                shouldAutoEndTrip = autoEnd,
                reason = if (autoEnd) "OBD lost > ${tripEndDelaySeconds}s while parked" else "OBD communication temporarily interrupted"
            )
        }

        obdLostStartedAtMs = null
        val rpm = snapshot.rpm ?: 0.0
        val effectiveSpeed = snapshot.speedKmh ?: gpsSpeedKmh

        if (rpm <= 0.0) {
            if (zeroRpmStartedAtMs == null) zeroRpmStartedAtMs = nowMs
            val stoppedSec = (nowMs - (zeroRpmStartedAtMs ?: nowMs)) / 1000L
            val isParked = stoppedSec >= tripEndDelaySeconds && effectiveSpeed < 2.0

            val state = when {
                isParked -> EngineOperationalState.PARKED_ENGINE_OFF
                stoppedSec <= ecoIdleMaxSeconds -> EngineOperationalState.ECO_IDLE_AUTO_STOP
                else -> EngineOperationalState.PARKED_ENGINE_OFF
            }
            val seg = if (state == EngineOperationalState.ECO_IDLE_AUTO_STOP) {
                SegmentType.ECO_IDLE_STOP
            } else {
                SegmentType.PARKED_WAIT
            }
            previousState = state
            return EcoIdleTransition(
                state = state,
                segmentType = seg,
                shouldAccumulateFuel = false,
                shouldAutoEndTrip = isParked,
                reason = if (state == EngineOperationalState.ECO_IDLE_AUTO_STOP) {
                    "Eco Idle auto-stop (${stoppedSec}s)"
                } else {
                    "Engine off while parked (${stoppedSec}s)"
                }
            )
        }

        // RPM > 0
        val wasEcoStopped = previousState == EngineOperationalState.ECO_IDLE_AUTO_STOP
        zeroRpmStartedAtMs = null

        return if (wasEcoStopped) {
            previousState = EngineOperationalState.DRIVING
            EcoIdleTransition(
                state = EngineOperationalState.ENGINE_RESTARTING,
                segmentType = if (effectiveSpeed > 3.0) SegmentType.DRIVING else SegmentType.STATIONARY_IDLE,
                shouldAccumulateFuel = true,
                shouldAutoEndTrip = false,
                reason = "Engine restarted after Eco Idle"
            )
        } else if (effectiveSpeed <= 2.5) {
            previousState = EngineOperationalState.STATIONARY_IDLE
            EcoIdleTransition(
                state = EngineOperationalState.STATIONARY_IDLE,
                segmentType = SegmentType.STATIONARY_IDLE,
                shouldAccumulateFuel = true,
                shouldAutoEndTrip = false,
                reason = "Stationary idle (RPM=${rpm.toInt()})"
            )
        } else {
            previousState = EngineOperationalState.DRIVING
            EcoIdleTransition(
                state = EngineOperationalState.DRIVING,
                segmentType = SegmentType.DRIVING,
                shouldAccumulateFuel = true,
                shouldAutoEndTrip = false,
                reason = "Driving (${"%.0f".format(effectiveSpeed)} km/h)"
            )
        }
    }

    fun reset() {
        previousState = EngineOperationalState.STATIONARY_IDLE
        zeroRpmStartedAtMs = null
        obdLostStartedAtMs = null
    }
}
