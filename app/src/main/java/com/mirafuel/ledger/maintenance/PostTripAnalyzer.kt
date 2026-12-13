package com.mirafuel.ledger.maintenance

import android.util.Log
import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.DriveFeatureDao
import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.di.ApplicationScope
import com.mirafuel.ledger.garage.GarageRepository
import com.mirafuel.ledger.maintenance.engine.DriveFeatureExtractor
import com.mirafuel.ledger.notifications.MaintenanceNotifier
import com.mirafuel.ledger.sensors.SensorRepository
import com.mirafuel.ledger.settings.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Everything that happens after a trip is saved, off the UI path:
 *  1. distil the raw sensor log into a [DriveFeatureEntity] (kept forever);
 *  2. run the per-trip rule checks (legacy snapshot, eco coach);
 *  3. read the ECU's Mode 06 self-test results while still connected;
 *  4. prune old raw readings (features are already extracted);
 *  5. re-run the cross-trip model and notify only if something got worse.
 */
@Singleton
class PostTripAnalyzer @Inject constructor(
    private val tripDao: TripDao,
    private val sensorReadingDao: SensorReadingDao,
    private val driveFeatureDao: DriveFeatureDao,
    private val calibrationDao: CalibrationDao,
    private val maintenanceRepository: MaintenanceRepository,
    private val healthRepository: HealthRepository,
    private val sensorRepository: SensorRepository,
    private val garageRepository: GarageRepository,
    private val notifier: MaintenanceNotifier,
    private val settings: AppSettings,
    @ApplicationScope private val scope: CoroutineScope
) {
    fun onTripCompleted(tripId: Long) {
        scope.launch {
            try {
                analyzeTrip(tripId, readMonitors = true)
                sensorRepository.pruneOldReadings(settings.current.rawRetentionDays)
                if (settings.current.maintenanceAlerts) {
                    val health = healthRepository.computeNow()
                    if (!health.fromSimulator) {
                        val services = garageRepository.observeServiceStatus().first()
                        notifier.notifyIfChanged(health.report, services)
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Post-trip analysis failed for trip $tripId", e)
            }
        }
    }

    /** (Re)builds the feature row for one trip. Safe to call repeatedly. */
    suspend fun analyzeTrip(tripId: Long, readMonitors: Boolean = false): DriveFeatureEntity? {
        val trip = tripDao.getById(tripId) ?: return null
        val readings = sensorReadingDao.getReadingsForTrip(tripId)
        if (readings.isEmpty()) return null
        val cal = calibrationDao.getLatestProfile()
        val features = DriveFeatureExtractor(
            displacementCc = 658,
            baseVolumetricEfficiency = cal?.volumetricEfficiencyBase ?: 0.82
        ).extract(
            tripId = tripId,
            timestampMs = trip.startTimestampMs,
            readings = readings,
            distanceKm = trip.distanceKm,
            durationSec = trip.durationSeconds,
            fuelLitres = trip.estimatedFuelLitres,
            odometerKm = garageRepository.currentOdometer()
        )
        driveFeatureDao.upsert(features)
        try { maintenanceRepository.evaluateAndSaveForTrip(tripId) } catch (_: Exception) {}
        if (readMonitors) {
            healthRepository.readAndStoreMode06(features.odometerKm)
        }
        return features
    }

    /** Rebuilds features for trips that still have raw data (e.g. after upgrading from v1.3). */
    suspend fun backfillMissing(): Int {
        var n = 0
        val trips = tripDao.getTripsInRange(0L, Long.MAX_VALUE).filter { it.isCompleted }
        for (t in trips) {
            if (driveFeatureDao.getForTrip(t.id) == null && sensorReadingDao.countForTrip(t.id) > 0) {
                if (analyzeTrip(t.id) != null) n++
            }
        }
        return n
    }

    private companion object {
        const val TAG = "PostTripAnalyzer"
    }
}
