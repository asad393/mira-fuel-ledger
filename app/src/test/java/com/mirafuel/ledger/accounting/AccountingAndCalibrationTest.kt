package com.mirafuel.ledger.accounting

import com.mirafuel.ledger.calibration.CalibrationManager
import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AccountingAndCalibrationTest {

    @Test
    fun `50-50 accounting applies only to CAR_POOLING and excludes OFFICE_SELF and PERSONAL`() {
        val trips = listOf(
            TripEntity(id = 1, startTimestampMs = 1000L, category = TripCategory.CAR_POOLING, estimatedFuelLitres = 0.85, fuelPricePerLitre = 300.0, fuelExpensePkr = 0.85 * 300.0, isCompleted = true),
            TripEntity(id = 2, startTimestampMs = 2000L, category = TripCategory.CAR_POOLING, estimatedFuelLitres = 1.10, fuelPricePerLitre = 300.0, fuelExpensePkr = 1.10 * 300.0, isCompleted = true),
            TripEntity(id = 3, startTimestampMs = 3000L, category = TripCategory.OFFICE_SELF, estimatedFuelLitres = 0.60, fuelPricePerLitre = 300.0, fuelExpensePkr = 0.60 * 300.0, isCompleted = true),
            TripEntity(id = 4, startTimestampMs = 4000L, category = TripCategory.PERSONAL, estimatedFuelLitres = 0.40, fuelPricePerLitre = 300.0, fuelExpensePkr = 0.40 * 300.0, isCompleted = true)
        )

        val summary = AccountingEngine.calculateSummary(trips)
        assertEquals(1.95, summary.carPoolingLitres, 1e-6)
        assertEquals(585.0, summary.carPoolingExpensePkr, 1e-2)
        assertEquals(292.50, summary.friendSharePkr, 1e-2)
        assertEquals(0.60, summary.officeSelfLitres, 1e-6)
        assertEquals(180.0, summary.officeSelfExpensePkr, 1e-2)
        assertEquals(0.40, summary.personalLitres, 1e-6)
        assertEquals(120.0, summary.personalExpensePkr, 1e-2)
        // Owner pays 292.50 (50% car pool) + 180.00 (office self) + 120.00 (personal) = 592.50
        assertEquals(592.50, summary.ownerTotalExpensePkr, 1e-2)
    }

    @Test
    fun `calibration rejects single short fill-up and calibrates across multiple full tanks`() = runTest {
        val calDao = mockk<CalibrationDao>(relaxed = true)
        val tripDao = mockk<TripDao>(relaxed = true)
        val baseProfile = CalibrationProfileEntity(id = 1, version = 1, createdAtMs = 0L, calibrationFactor = 1.0, isCalibrated = false)

        coEvery { calDao.getLatestProfile() } returns baseProfile
        coEvery { calDao.getAllFillUps() } returns emptyList()
        coEvery { calDao.insertFillUp(any()) } returns 1L

        val manager = CalibrationManager(calDao, tripDao)

        val shortRes = manager.recordFullTankFillUp(odometerKm = 45010.0, actualLitresPurchased = 2.0, obdEstimatedLitres = 1.8, pricePerLitrePkr = 300.0)
        assertFalse(shortRes.accepted)
        assertFalse(shortRes.newProfile.isCalibrated)

        coEvery { calDao.getAllFillUps() } returns listOf(
            FillUpRecordEntity(id = 2, timestampMs = 1000L, odometerKm = 45300.0, actualLitresPurchased = 20.0, obdEstimatedLitresSinceLastFull = 18.0, pricePerLitrePkr = 300.0, ratioActualToEstimated = 20.0 / 18.0, includedInCalibration = true)
        )
        val fullRes = manager.recordFullTankFillUp(odometerKm = 45600.0, actualLitresPurchased = 18.0, obdEstimatedLitres = 16.0, pricePerLitrePkr = 300.0)
        assertTrue(fullRes.accepted)
        assertTrue(fullRes.newProfile.isCalibrated)
        assertEquals(38.0 / 34.0, fullRes.newProfile.calibrationFactor, 0.001)
        coVerify { calDao.insertProfile(any()) }
    }
}
