package com.mirafuel.ledger.maintenance

import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.FuelPriceDao
import com.mirafuel.ledger.database.dao.MaintenanceSnapshotDao
import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MaintenanceRepository @Inject constructor(
    private val maintenanceDao: MaintenanceSnapshotDao,
    private val sensorReadingDao: SensorReadingDao,
    private val tripDao: TripDao,
    private val fuelPriceDao: FuelPriceDao,
    private val calibrationDao: CalibrationDao
) {
    fun observeSnapshots(): Flow<List<MaintenanceSnapshotEntity>> = maintenanceDao.observeAll()

    suspend fun getAllSnapshots(): List<MaintenanceSnapshotEntity> = maintenanceDao.getAll()

    suspend fun evaluateAndSaveForTrip(tripId: Long): MaintenanceSnapshotEntity? {
        val trip = tripDao.getById(tripId) ?: return null
        val readings = sensorReadingDao.getReadingsForTrip(tripId)
        val cal = calibrationDao.getLatestProfile()
        val engine = PredictiveMaintenanceEngine(
            displacementCc = 658,
            baseVolumetricEfficiency = cal?.volumetricEfficiencyBase ?: 0.82
        )
        val snapshot = engine.analyzeDrive(
            tripId = tripId,
            readings = readings,
            ecoIdleStoppedSeconds = trip.ecoIdleStoppedSeconds,
            stationaryIdleSeconds = trip.stationaryIdleSeconds,
            petrolPricePerLitrePkr = trip.fuelPricePerLitre
        )
        maintenanceDao.insert(snapshot)
        return snapshot
    }

    suspend fun evaluateAndSaveFromRecentReadings(): MaintenanceSnapshotEntity {
        val readings = sensorReadingDao.getAllReadings(limit = 3000)
        val price = fuelPriceDao.getLatestPrice()?.pricePerLitrePkr ?: 300.0
        val cal = calibrationDao.getLatestProfile()
        val engine = PredictiveMaintenanceEngine(
            displacementCc = 658,
            baseVolumetricEfficiency = cal?.volumetricEfficiencyBase ?: 0.82
        )
        val snapshot = engine.analyzeDrive(
            tripId = null,
            readings = readings,
            ecoIdleStoppedSeconds = 0L,
            stationaryIdleSeconds = 0L,
            petrolPricePerLitrePkr = price
        )
        maintenanceDao.insert(snapshot)
        return snapshot
    }
}
