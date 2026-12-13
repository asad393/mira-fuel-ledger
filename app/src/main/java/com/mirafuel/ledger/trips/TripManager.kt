package com.mirafuel.ledger.trips

import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.FuelCalculationDao
import com.mirafuel.ledger.database.dao.FuelPriceDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.dao.TripSegmentDao
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.ConfidenceLevel
import com.mirafuel.ledger.database.entity.FuelCalculationEntity
import com.mirafuel.ledger.database.entity.FuelCalculationMethod
import com.mirafuel.ledger.database.entity.SegmentType
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.database.entity.TripSegmentEntity
import com.mirafuel.ledger.fuel.FuelCalculationEngine
import com.mirafuel.ledger.fuel.FuelRateEstimate
import com.mirafuel.ledger.gps.GpsDistanceFilter
import com.mirafuel.ledger.gps.GpsPoint
import com.mirafuel.ledger.maintenance.MaintenanceRepository
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveTripState(
    val tripId: Long? = null,
    val category: TripCategory = TripCategory.CAR_POOLING,
    val isRecording: Boolean = false,
    val isPaused: Boolean = false,
    val startTimestampMs: Long = 0L,
    val distanceKm: Double = 0.0,
    val durationSeconds: Long = 0L,
    val fuelConsumedLitres: Double = 0.0,
    val currentFuelRateLph: Double = 0.0,
    val calculationMethod: FuelCalculationMethod = FuelCalculationMethod.MAP_ESTIMATED,
    val confidenceLevel: ConfidenceLevel = ConfidenceLevel.LOW,
    val engineState: EngineOperationalState = EngineOperationalState.STATIONARY_IDLE,
    val ecoIdleStoppedSeconds: Long = 0L,
    val stationaryIdleSeconds: Long = 0L,
    val hasIncompleteData: Boolean = false,
    val statusMessage: String = "Ready"
)

@Singleton
class TripManager @Inject constructor(
    private val tripDao: TripDao,
    private val segmentDao: TripSegmentDao,
    private val fuelCalcDao: FuelCalculationDao,
    private val fuelPriceDao: FuelPriceDao,
    private val calibrationDao: CalibrationDao,
    private val maintenanceRepository: MaintenanceRepository
) {
    private val mutex = Mutex()
    private val fuelEngine = FuelCalculationEngine(displacementCc = 658)
    private val gpsFilter = GpsDistanceFilter()
    private var ecoIdleMachine = EcoIdleStateMachine()

    private val _activeState = MutableStateFlow(ActiveTripState())
    val activeState: StateFlow<ActiveTripState> = _activeState.asStateFlow()

    private var prevGpsPoint: GpsPoint? = null
    private var lastSampleTimestampMs: Long? = null
    private var lastFuelRateLph: Double = 0.0
    private var activeSegmentId: Long? = null
    private var activeSegmentType: SegmentType? = null
    private var activeSegmentStartMs: Long = 0L
    private var activeSegmentFuel: Double = 0.0
    private var activeSegmentDist: Double = 0.0

    suspend fun recoverActiveTripIfAny(): TripEntity? = mutex.withLock {
        val unfinished = tripDao.getActiveUnfinishedTrip() ?: return null
        _activeState.value = ActiveTripState(
            tripId = unfinished.id,
            category = unfinished.category,
            isRecording = true,
            isPaused = false,
            startTimestampMs = unfinished.startTimestampMs,
            distanceKm = unfinished.distanceKm,
            durationSeconds = unfinished.durationSeconds,
            fuelConsumedLitres = unfinished.estimatedFuelLitres,
            calculationMethod = unfinished.calculationMethod,
            confidenceLevel = unfinished.confidenceLevel,
            ecoIdleStoppedSeconds = unfinished.ecoIdleStoppedSeconds,
            hasIncompleteData = true, // Recovered after app restart -> mark gap
            statusMessage = "Recovered active trip after restart"
        )
        lastSampleTimestampMs = null // Prevents integrating across app-dead gap
        prevGpsPoint = null
        return unfinished
    }

    suspend fun startTrip(
        category: TripCategory,
        classificationConfirmed: Boolean = true,
        tripEndDelaySeconds: Long = 300L
    ): Long = mutex.withLock {
        // Prevent duplicate active trips
        val existing = tripDao.getActiveUnfinishedTrip()
        if (existing != null) {
            return existing.id
        }

        ecoIdleMachine = EcoIdleStateMachine(tripEndDelaySeconds = tripEndDelaySeconds)
        prevGpsPoint = null
        lastSampleTimestampMs = null
        lastFuelRateLph = 0.0
        activeSegmentId = null
        activeSegmentType = null

        val now = System.currentTimeMillis()
        val price = fuelPriceDao.getLatestPrice()?.pricePerLitrePkr ?: 300.0
        val cal = calibrationDao.getLatestProfile() ?: CalibrationProfileEntity(version = 1, createdAtMs = now)

        val trip = TripEntity(
            vehicleId = 1L,
            startTimestampMs = now,
            category = category,
            classificationConfirmed = classificationConfirmed,
            fuelPricePerLitre = price,
            calibrationVersion = cal.version,
            isCompleted = false
        )
        val tripId = tripDao.insert(trip)

        _activeState.value = ActiveTripState(
            tripId = tripId,
            category = category,
            isRecording = true,
            isPaused = false,
            startTimestampMs = now,
            statusMessage = "${category.displayName} trip started"
        )
        return tripId
    }

    suspend fun pauseTrip() = mutex.withLock {
        if (_activeState.value.isRecording) {
            lastSampleTimestampMs = null
            _activeState.value = _activeState.value.copy(isPaused = true, statusMessage = "Trip paused")
        }
    }

    suspend fun resumeTrip() = mutex.withLock {
        if (_activeState.value.isRecording && _activeState.value.isPaused) {
            lastSampleTimestampMs = null // Do not integrate across pause duration
            _activeState.value = _activeState.value.copy(isPaused = false, statusMessage = "Trip resumed")
        }
    }

    suspend fun onGpsPoint(point: GpsPoint) = mutex.withLock {
        val state = _activeState.value
        if (!state.isRecording || state.isPaused || state.tripId == null) return

        val step = gpsFilter.evaluateStep(prevGpsPoint, point)
        if (step.accepted) {
            prevGpsPoint = point
            if (step.deltaKm > 0.0) {
                val newDist = state.distanceKm + step.deltaKm
                activeSegmentDist += step.deltaKm
                val now = System.currentTimeMillis()
                _activeState.value = state.copy(
                    distanceKm = newDist,
                    durationSeconds = (now - state.startTimestampMs) / 1000L
                )
                persistProgress()
            }
        }
    }

    suspend fun onSensorSnapshot(snapshot: LiveSensorSnapshot?, gpsSpeedKmh: Double) = mutex.withLock {
        val state = _activeState.value
        val tripId = state.tripId ?: return
        if (!state.isRecording || state.isPaused) return

        val now = snapshot?.timestampMs?.takeIf { it > 0L } ?: System.currentTimeMillis()
        val transition = ecoIdleMachine.evaluate(snapshot, gpsSpeedKmh, now)

        // Segment transition tracking
        if (activeSegmentType != transition.segmentType) {
            closeCurrentSegment(now)
            val segId = segmentDao.insert(
                TripSegmentEntity(
                    tripId = tripId,
                    startTimestampMs = now,
                    segmentType = transition.segmentType,
                    startLat = prevGpsPoint?.latitude,
                    startLon = prevGpsPoint?.longitude
                )
            )
            activeSegmentId = segId
            activeSegmentType = transition.segmentType
            activeSegmentStartMs = now
            activeSegmentFuel = 0.0
            activeSegmentDist = 0.0
        }

        val stepSec = if (lastSampleTimestampMs != null) ((now - (lastSampleTimestampMs ?: now)) / 1000L).coerceIn(0L, 10L) else 0L
        val ecoDeltaSec = if (transition.state == EngineOperationalState.ECO_IDLE_AUTO_STOP) stepSec else 0L
        val idleDeltaSec = if (transition.state == EngineOperationalState.STATIONARY_IDLE) stepSec else 0L

        val cal = calibrationDao.getLatestProfile() ?: CalibrationProfileEntity(version = 1, createdAtMs = now)
        val estimate: FuelRateEstimate? = if (snapshot != null && transition.shouldAccumulateFuel) {
            fuelEngine.estimateInstantaneousFuelRate(snapshot, cal)
        } else null

        var fuelAdded = 0.0
        var method = state.calculationMethod
        var confidence = state.confidenceLevel
        var incomplete = state.hasIncompleteData
        var currRate = 0.0

        if (transition.state == EngineOperationalState.ECO_IDLE_AUTO_STOP ||
            transition.state == EngineOperationalState.PARKED_ENGINE_OFF
        ) {
            currRate = 0.0
            lastFuelRateLph = 0.0
            lastSampleTimestampMs = now
        } else if (transition.state == EngineOperationalState.OBD_INTERRUPTED) {
            currRate = 0.0
            lastSampleTimestampMs = null // Prevents double-integration or blind interpolation on reconnect
            incomplete = true
        } else if (estimate != null) {
            currRate = estimate.fuelRateLph
            method = estimate.method
            confidence = estimate.confidence

            val prevTs = lastSampleTimestampMs
            // ECU speed (PID 010D) fallback distance when GPS has been silent > 3s (e.g. underpass/tunnel)
            val gpsStale = prevGpsPoint == null || (now - (prevGpsPoint?.timestampMs ?: 0L)) > 3500L
            val ecuSpeed = snapshot?.speedKmh
            var ecuFallbackDistKm = 0.0
            if (gpsStale && ecuSpeed != null && ecuSpeed > 1.0 && prevTs != null && now > prevTs) {
                val dtHours = ((now - prevTs) / 1000.0).coerceAtMost(10.0) / 3600.0
                ecuFallbackDistKm = ecuSpeed * dtHours
                activeSegmentDist += ecuFallbackDistKm
            }
            if (prevTs != null && now > prevTs) {
                val step = fuelEngine.integrateStep(lastFuelRateLph, estimate, prevTs, now)
                if (step.gapRejected) {
                    incomplete = true
                } else {
                    fuelAdded = step.fuelConsumedLitres
                    activeSegmentFuel += fuelAdded
                    fuelCalcDao.insert(
                        FuelCalculationEntity(
                            tripId = tripId,
                            timestampMs = now,
                            deltaSeconds = step.deltaSeconds,
                            methodUsed = step.method,
                            instantaneousFuelRateLph = estimate.fuelRateLph,
                            fuelConsumedLitres = fuelAdded,
                            calibrationFactorApplied = if (cal.isCalibrated) cal.calibrationFactor else 1.0,
                            confidenceLevel = step.confidence
                        )
                    )
                }
            }
            lastFuelRateLph = estimate.fuelRateLph
            lastSampleTimestampMs = now
        }

        _activeState.value = state.copy(
            distanceKm = state.distanceKm + ecuFallbackDistKm,
            durationSeconds = (now - state.startTimestampMs) / 1000L,
            fuelConsumedLitres = state.fuelConsumedLitres + fuelAdded,
            currentFuelRateLph = currRate,
            calculationMethod = method,
            confidenceLevel = confidence,
            engineState = transition.state,
            ecoIdleStoppedSeconds = state.ecoIdleStoppedSeconds + ecoDeltaSec,
            stationaryIdleSeconds = state.stationaryIdleSeconds + idleDeltaSec,
            hasIncompleteData = incomplete,
            statusMessage = transition.reason
        )

        persistProgress()

        if (transition.shouldAutoEndTrip) {
            endTripInternal(reason = "Auto-ended: ${transition.reason}")
        }
    }

    suspend fun endTrip(manualNote: String? = null): TripEntity? = mutex.withLock {
        endTripInternal(manualNote)
    }

    private suspend fun endTripInternal(reason: String?): TripEntity? {
        val state = _activeState.value
        val tripId = state.tripId ?: return null
        val now = System.currentTimeMillis()
        closeCurrentSegment(now)

        val existing = tripDao.getById(tripId) ?: return null
        val durationSec = ((now - existing.startTimestampMs) / 1000L).coerceAtLeast(0L)
        val expense = state.fuelConsumedLitres * existing.fuelPricePerLitre

        val completed = existing.copy(
            endTimestampMs = now,
            distanceKm = state.distanceKm,
            durationSeconds = durationSec,
            ecoIdleStoppedSeconds = state.ecoIdleStoppedSeconds,
            stationaryIdleSeconds = state.stationaryIdleSeconds,
            estimatedFuelLitres = state.fuelConsumedLitres,
            calculationMethod = state.calculationMethod,
            fuelExpensePkr = expense,
            confidenceLevel = if (state.hasIncompleteData && state.confidenceLevel == ConfidenceLevel.HIGH) {
                ConfidenceLevel.MEDIUM
            } else {
                state.confidenceLevel
            },
            isCompleted = true,
            hasIncompleteData = state.hasIncompleteData,
            incompleteReason = if (state.hasIncompleteData) "OBD/GPS gap or restart occurred" else null,
            notes = reason ?: existing.notes
        )
        tripDao.update(completed)
        try { maintenanceRepository.evaluateAndSaveForTrip(tripId) } catch (_: Exception) {}

        _activeState.value = ActiveTripState(statusMessage = "Trip saved")
        prevGpsPoint = null
        lastSampleTimestampMs = null
        lastFuelRateLph = 0.0
        ecoIdleMachine.reset()
        return completed
    }

    private suspend fun persistProgress() {
        val state = _activeState.value
        val tripId = state.tripId ?: return
        val existing = tripDao.getById(tripId) ?: return
        tripDao.update(
            existing.copy(
                distanceKm = state.distanceKm,
                durationSeconds = state.durationSeconds,
                ecoIdleStoppedSeconds = state.ecoIdleStoppedSeconds,
                estimatedFuelLitres = state.fuelConsumedLitres,
                calculationMethod = state.calculationMethod,
                fuelExpensePkr = state.fuelConsumedLitres * existing.fuelPricePerLitre,
                confidenceLevel = state.confidenceLevel,
                hasIncompleteData = state.hasIncompleteData
            )
        )
    }

    private suspend fun closeCurrentSegment(nowMs: Long) {
        val segId = activeSegmentId ?: return
        val tripId = _activeState.value.tripId ?: return
        val segs = segmentDao.getSegmentsForTrip(tripId)
        val current = segs.find { it.id == segId } ?: return
        segmentDao.update(
            current.copy(
                endTimestampMs = nowMs,
                distanceKm = activeSegmentDist,
                fuelLitres = activeSegmentFuel,
                endLat = prevGpsPoint?.latitude,
                endLon = prevGpsPoint?.longitude
            )
        )
        activeSegmentId = null
    }

    suspend fun updateTripClassificationAndCorrection(
        tripId: Long,
        newCategory: TripCategory,
        correctedFuelLitres: Double?,
        correctedDistanceKm: Double?,
        auditNote: String
    ) {
        val trip = tripDao.getById(tripId) ?: return
        val finalFuel = correctedFuelLitres ?: trip.estimatedFuelLitres
        val finalDist = correctedDistanceKm ?: trip.distanceKm
        tripDao.update(
            trip.copy(
                category = newCategory,
                classificationConfirmed = true,
                estimatedFuelLitres = finalFuel,
                distanceKm = finalDist,
                fuelExpensePkr = finalFuel * trip.fuelPricePerLitre,
                manualCorrectionNote = auditNote.ifBlank { "Manual edit" },
                correctedAtMs = System.currentTimeMillis()
            )
        )
    }

    /**
     * Splits a completed trip into two trips by fraction (e.g., 0.5 = 50/50 split).
     */
    suspend fun splitTrip(tripId: Long, firstPartFraction: Double, secondCategory: TripCategory): Pair<Long, Long>? {
        val original = tripDao.getById(tripId) ?: return null
        val frac = firstPartFraction.coerceIn(0.1, 0.9)
        val endMs = original.endTimestampMs ?: (original.startTimestampMs + original.durationSeconds * 1000L)
        val splitMs = original.startTimestampMs + ((endMs - original.startTimestampMs) * frac).toLong()

        val first = original.copy(
            endTimestampMs = splitMs,
            distanceKm = original.distanceKm * frac,
            durationSeconds = (original.durationSeconds * frac).toLong(),
            estimatedFuelLitres = original.estimatedFuelLitres * frac,
            fuelExpensePkr = (original.estimatedFuelLitres * frac) * original.fuelPricePerLitre,
            manualCorrectionNote = "Split from trip #$tripId (part 1)",
            correctedAtMs = System.currentTimeMillis()
        )
        tripDao.update(first)

        val second = original.copy(
            id = 0,
            startTimestampMs = splitMs,
            endTimestampMs = endMs,
            category = secondCategory,
            distanceKm = original.distanceKm * (1.0 - frac),
            durationSeconds = (original.durationSeconds * (1.0 - frac)).toLong(),
            estimatedFuelLitres = original.estimatedFuelLitres * (1.0 - frac),
            fuelExpensePkr = (original.estimatedFuelLitres * (1.0 - frac)) * original.fuelPricePerLitre,
            manualCorrectionNote = "Split from trip #$tripId (part 2)",
            correctedAtMs = System.currentTimeMillis()
        )
        val secondId = tripDao.insert(second)
        return tripId to secondId
    }

    /**
     * Merges two trips into a single trip, preserving total distance, fuel, and audit trail.
     */
    suspend fun mergeTrips(firstTripId: Long, secondTripId: Long, mergedCategory: TripCategory): Long? {
        val t1 = tripDao.getById(firstTripId) ?: return null
        val t2 = tripDao.getById(secondTripId) ?: return null
        val totalFuel = t1.estimatedFuelLitres + t2.estimatedFuelLitres
        val totalDist = t1.distanceKm + t2.distanceKm
        val weightedPrice = if (totalFuel > 0) {
            (t1.fuelExpensePkr + t2.fuelExpensePkr) / totalFuel
        } else {
            t1.fuelPricePerLitre
        }

        val merged = TripEntity(
            vehicleId = t1.vehicleId,
            startTimestampMs = minOf(t1.startTimestampMs, t2.startTimestampMs),
            endTimestampMs = maxOf(t1.endTimestampMs ?: t1.startTimestampMs, t2.endTimestampMs ?: t2.startTimestampMs),
            category = mergedCategory,
            classificationConfirmed = true,
            distanceKm = totalDist,
            durationSeconds = t1.durationSeconds + t2.durationSeconds,
            ecoIdleStoppedSeconds = t1.ecoIdleStoppedSeconds + t2.ecoIdleStoppedSeconds,
            estimatedFuelLitres = totalFuel,
            calculationMethod = t1.calculationMethod,
            fuelPricePerLitre = weightedPrice,
            fuelExpensePkr = t1.fuelExpensePkr + t2.fuelExpensePkr,
            confidenceLevel = minOfConfidence(t1.confidenceLevel, t2.confidenceLevel),
            calibrationVersion = t1.calibrationVersion,
            isCompleted = true,
            hasIncompleteData = t1.hasIncompleteData || t2.hasIncompleteData,
            parentMergedFromIds = "$firstTripId,$secondTripId",
            manualCorrectionNote = "Merged trips #$firstTripId & #$secondTripId",
            correctedAtMs = System.currentTimeMillis()
        )
        val mergedId = tripDao.insert(merged)
        tripDao.deleteById(firstTripId)
        tripDao.deleteById(secondTripId)
        return mergedId
    }

    private fun minOfConfidence(a: ConfidenceLevel, b: ConfidenceLevel): ConfidenceLevel {
        val order = listOf(ConfidenceLevel.INCOMPLETE, ConfidenceLevel.LOW, ConfidenceLevel.MEDIUM, ConfidenceLevel.HIGH)
        return if (order.indexOf(a) <= order.indexOf(b)) a else b
    }
}
