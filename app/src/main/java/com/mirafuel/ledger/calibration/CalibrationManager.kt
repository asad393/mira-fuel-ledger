package com.mirafuel.ledger.calibration

import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

data class CalibrationResult(
    val accepted: Boolean,
    val newProfile: CalibrationProfileEntity,
    val message: String
)

/**
 * Full-tank fuel calibration system.
 * Guards against calibrating the entire vehicle model from a single short trip or insufficient fuel sample.
 */
@Singleton
class CalibrationManager @Inject constructor(
    private val calibrationDao: CalibrationDao,
    private val tripDao: TripDao
) {
    fun observeLatestProfile(): Flow<CalibrationProfileEntity?> = calibrationDao.observeLatestProfile()
    fun observeFillUps(): Flow<List<FillUpRecordEntity>> = calibrationDao.observeFillUps()

    /**
     * Estimates OBD fuel consumed since the last recorded full tank fill-up.
     */
    suspend fun getObdEstimatedLitresSinceLastFillUp(): Double {
        val lastFill = calibrationDao.getAllFillUps().firstOrNull { it.isFullTank }
        val fromMs = lastFill?.timestampMs ?: 0L
        val trips = tripDao.getTripsInRange(fromMs, System.currentTimeMillis())
        return trips.filter { it.isCompleted }.sumOf { it.estimatedFuelLitres }
    }

    suspend fun recordFullTankFillUp(
        odometerKm: Double,
        actualLitresPurchased: Double,
        obdEstimatedLitres: Double,
        pricePerLitrePkr: Double,
        notes: String? = null
    ): CalibrationResult {
        require(actualLitresPurchased > 0.0) { "Actual litres must be > 0" }
        val currentProfile = calibrationDao.getLatestProfile()
            ?: CalibrationProfileEntity(version = 1, createdAtMs = System.currentTimeMillis())

        val ratio = if (obdEstimatedLitres > 0.1) {
            (actualLitresPurchased / obdEstimatedLitres).coerceIn(0.5, 2.0)
        } else {
            1.0
        }

        val allBefore = calibrationDao.getAllFillUps()
        val eligibleSample = actualLitresPurchased >= MIN_SINGLE_FILLUP_LITRES && obdEstimatedLitres >= MIN_OBD_LITRES_FOR_CAL

        val recordId = calibrationDao.insertFillUp(
            FillUpRecordEntity(
                timestampMs = System.currentTimeMillis(),
                odometerKm = odometerKm,
                isFullTank = true,
                actualLitresPurchased = actualLitresPurchased,
                obdEstimatedLitresSinceLastFull = obdEstimatedLitres,
                pricePerLitrePkr = pricePerLitrePkr,
                ratioActualToEstimated = ratio,
                includedInCalibration = eligibleSample,
                notes = notes
            )
        )

        if (!eligibleSample) {
            return CalibrationResult(
                accepted = false,
                newProfile = currentProfile,
                message = "Fill-up #$recordId saved, but sample too small (need >= $MIN_SINGLE_FILLUP_LITRES L actual and >= $MIN_OBD_LITRES_FOR_CAL L OBD) to calibrate model."
            )
        }

        val includedRecords = (allBefore.filter { it.includedInCalibration } + FillUpRecordEntity(
            id = recordId,
            timestampMs = System.currentTimeMillis(),
            odometerKm = odometerKm,
            actualLitresPurchased = actualLitresPurchased,
            obdEstimatedLitresSinceLastFull = obdEstimatedLitres,
            pricePerLitrePkr = pricePerLitrePkr,
            ratioActualToEstimated = ratio,
            includedInCalibration = true
        ))

        val totalActual = includedRecords.sumOf { it.actualLitresPurchased }
        val totalObd = includedRecords.sumOf { it.obdEstimatedLitresSinceLastFull }
        val weightedFactor = if (totalObd > 0.0) (totalActual / totalObd).coerceIn(0.65, 1.50) else 1.0

        val enoughDataForCalibratedBadge = includedRecords.size >= MIN_FILLUPS_FOR_CALIBRATED || totalActual >= 25.0

        val newProfile = currentProfile.copy(
            id = 0,
            version = currentProfile.version + 1,
            createdAtMs = System.currentTimeMillis(),
            calibrationFactor = weightedFactor,
            totalActualLitresSampled = totalActual,
            totalEstimatedLitresSampled = totalObd,
            fillUpCount = includedRecords.size,
            isCalibrated = enoughDataForCalibratedBadge,
            notes = if (enoughDataForCalibratedBadge) {
                "Calibrated across ${includedRecords.size} fill-ups (${"%.1f".format(totalActual)} L)"
            } else {
                "Preliminary factor from ${includedRecords.size} fill-up; record >= $MIN_FILLUPS_FOR_CALIBRATED full tanks for calibrated status"
            }
        )
        calibrationDao.insertProfile(newProfile)

        return CalibrationResult(
            accepted = true,
            newProfile = newProfile,
            message = newProfile.notes ?: "Calibration updated"
        )
    }

    companion object {
        const val MIN_SINGLE_FILLUP_LITRES = 5.0
        const val MIN_OBD_LITRES_FOR_CAL = 3.0
        const val MIN_FILLUPS_FOR_CALIBRATED = 2
    }
}
