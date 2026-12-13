package com.mirafuel.ledger.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.Mode06ResultEntity
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.FuelCalculationEntity
import com.mirafuel.ledger.database.entity.FuelPriceEntity
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity
import com.mirafuel.ledger.database.entity.OBDAdapterEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.database.entity.TripSegmentEntity
import com.mirafuel.ledger.database.entity.VehicleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VehicleDao {
    @Query("SELECT * FROM vehicles WHERE isActive = 1 LIMIT 1")
    fun observeActiveVehicle(): Flow<VehicleEntity?>

    @Query("SELECT * FROM vehicles WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveVehicle(): VehicleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(vehicle: VehicleEntity): Long

    @Update
    suspend fun update(vehicle: VehicleEntity)
}

@Dao
interface ObdAdapterDao {
    @Query("SELECT * FROM obd_adapters ORDER BY lastConnectedAtMs DESC")
    fun observeAll(): Flow<List<OBDAdapterEntity>>

    @Query("SELECT * FROM obd_adapters WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultAdapter(): OBDAdapterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(adapter: OBDAdapterEntity): Long

    @Query("UPDATE obd_adapters SET isDefault = 0")
    suspend fun clearDefault()
}

@Dao
interface SupportedSensorDao {
    @Query("SELECT * FROM supported_sensors WHERE vehicleId = :vehicleId ORDER BY pid ASC")
    fun observeForVehicle(vehicleId: Long): Flow<List<SupportedSensorEntity>>

    @Query("SELECT * FROM supported_sensors WHERE vehicleId = :vehicleId")
    suspend fun getForVehicle(vehicleId: Long): List<SupportedSensorEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sensors: List<SupportedSensorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(sensor: SupportedSensorEntity)
}

@Dao
interface SensorReadingDao {
    @Insert
    suspend fun insert(reading: SensorReadingEntity): Long

    @Insert
    suspend fun insertAll(readings: List<SensorReadingEntity>)

    @Query("SELECT * FROM sensor_readings WHERE tripId = :tripId ORDER BY timestampMs ASC")
    suspend fun getReadingsForTrip(tripId: Long): List<SensorReadingEntity>

    @Query("SELECT COUNT(*) FROM sensor_readings WHERE tripId = :tripId")
    suspend fun countForTrip(tripId: Long): Int

    @Query("SELECT * FROM sensor_readings ORDER BY timestampMs DESC LIMIT :limit")
    suspend fun getAllReadings(limit: Int = 50000): List<SensorReadingEntity>

    @Query("SELECT COUNT(*) FROM sensor_readings")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT * FROM sensor_readings WHERE parsedValue IS NOT NULL ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentNumericReadings(limit: Int = 3000): Flow<List<SensorReadingEntity>>

    @Query("SELECT * FROM sensor_readings WHERE tripId = :tripId AND pid IN (:pids) AND parsedValue IS NOT NULL ORDER BY timestampMs ASC")
    suspend fun getTripSeries(tripId: Long, pids: List<String>): List<SensorReadingEntity>

    @Query("DELETE FROM sensor_readings WHERE timestampMs < :cutoffMs")
    suspend fun deleteOlderThan(cutoffMs: Long): Int

    @Query("DELETE FROM sensor_readings WHERE tripId = :tripId")
    suspend fun deleteForTrip(tripId: Long)
}

@Dao
interface TripDao {
    @Query("SELECT * FROM trips ORDER BY startTimestampMs DESC")
    fun observeAllTrips(): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE category = :category ORDER BY startTimestampMs DESC")
    fun observeTripsByCategory(category: TripCategory): Flow<List<TripEntity>>

    @Query("SELECT * FROM trips WHERE isCompleted = 0 ORDER BY startTimestampMs DESC LIMIT 1")
    suspend fun getActiveUnfinishedTrip(): TripEntity?

    @Query("SELECT * FROM trips WHERE id = :tripId")
    suspend fun getById(tripId: Long): TripEntity?

    @Query("SELECT * FROM trips WHERE id = :tripId")
    fun observeById(tripId: Long): Flow<TripEntity?>

    @Query("SELECT id FROM trips WHERE notes LIKE 'SIM%'")
    suspend fun getSimulatedTripIds(): List<Long>

    @Query("SELECT * FROM trips WHERE startTimestampMs BETWEEN :fromMs AND :toMs ORDER BY startTimestampMs DESC")
    suspend fun getTripsInRange(fromMs: Long, toMs: Long): List<TripEntity>

    @Query("SELECT * FROM trips WHERE startTimestampMs BETWEEN :fromMs AND :toMs ORDER BY startTimestampMs DESC")
    fun observeTripsInRange(fromMs: Long, toMs: Long): Flow<List<TripEntity>>

    @Insert
    suspend fun insert(trip: TripEntity): Long

    @Update
    suspend fun update(trip: TripEntity)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteById(tripId: Long)

    @Query("SELECT COALESCE(SUM(distanceKm), 0) FROM trips WHERE isCompleted = 1 AND startTimestampMs >= :fromMs")
    fun observeDistanceSince(fromMs: Long): Flow<Double>

    @Query("SELECT COALESCE(SUM(distanceKm), 0) FROM trips WHERE isCompleted = 1 AND startTimestampMs >= :fromMs")
    suspend fun distanceSince(fromMs: Long): Double
}

@Dao
interface TripSegmentDao {
    @Insert
    suspend fun insert(segment: TripSegmentEntity): Long

    @Update
    suspend fun update(segment: TripSegmentEntity)

    @Query("SELECT * FROM trip_segments WHERE tripId = :tripId ORDER BY startTimestampMs ASC")
    suspend fun getSegmentsForTrip(tripId: Long): List<TripSegmentEntity>

    @Query("SELECT * FROM trip_segments WHERE tripId = :tripId ORDER BY startTimestampMs ASC")
    fun observeSegmentsForTrip(tripId: Long): Flow<List<TripSegmentEntity>>
}

@Dao
interface FuelCalculationDao {
    @Insert
    suspend fun insert(calc: FuelCalculationEntity): Long

    @Query("DELETE FROM fuel_calculations WHERE tripId = :tripId")
    suspend fun deleteForTrip(tripId: Long)

    @Query("SELECT * FROM fuel_calculations WHERE tripId = :tripId ORDER BY timestampMs ASC")
    suspend fun getForTrip(tripId: Long): List<FuelCalculationEntity>
}

@Dao
interface FuelPriceDao {
    @Query("SELECT * FROM fuel_prices ORDER BY effectiveFromMs DESC LIMIT 1")
    fun observeLatestPrice(): Flow<FuelPriceEntity?>

    @Query("SELECT * FROM fuel_prices ORDER BY effectiveFromMs DESC LIMIT 1")
    suspend fun getLatestPrice(): FuelPriceEntity?

    @Query("SELECT * FROM fuel_prices ORDER BY effectiveFromMs DESC")
    fun observeHistory(): Flow<List<FuelPriceEntity>>

    @Insert
    suspend fun insert(price: FuelPriceEntity): Long
}

@Dao
interface MonthlySettlementDao {
    @Query("SELECT * FROM monthly_settlements ORDER BY year DESC, month DESC")
    fun observeAll(): Flow<List<MonthlySettlementEntity>>

    @Query("SELECT * FROM monthly_settlements WHERE year = :year AND month = :month LIMIT 1")
    suspend fun getForMonth(year: Int, month: Int): MonthlySettlementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settlement: MonthlySettlementEntity): Long
}

@Dao
interface CalibrationDao {
    @Query("SELECT * FROM calibration_profiles ORDER BY version DESC LIMIT 1")
    fun observeLatestProfile(): Flow<CalibrationProfileEntity?>

    @Query("SELECT * FROM calibration_profiles ORDER BY version DESC LIMIT 1")
    suspend fun getLatestProfile(): CalibrationProfileEntity?

    @Insert
    suspend fun insertProfile(profile: CalibrationProfileEntity): Long

    @Query("SELECT * FROM fill_up_records ORDER BY timestampMs DESC")
    fun observeFillUps(): Flow<List<FillUpRecordEntity>>

    @Query("SELECT * FROM fill_up_records ORDER BY timestampMs DESC")
    suspend fun getAllFillUps(): List<FillUpRecordEntity>

    @Insert
    suspend fun insertFillUp(record: FillUpRecordEntity): Long

    @Update
    suspend fun updateFillUp(record: FillUpRecordEntity)
}


@Dao
interface MaintenanceSnapshotDao {
    @Query("SELECT * FROM maintenance_snapshots ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<MaintenanceSnapshotEntity>>

    @Query("SELECT * FROM maintenance_snapshots ORDER BY timestampMs DESC")
    suspend fun getAll(): List<MaintenanceSnapshotEntity>

    @Insert
    suspend fun insert(snapshot: MaintenanceSnapshotEntity): Long
}


@Dao
interface DriveFeatureDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(features: DriveFeatureEntity): Long

    @Query("SELECT * FROM drive_features ORDER BY timestampMs ASC")
    fun observeAll(): Flow<List<DriveFeatureEntity>>

    @Query("SELECT * FROM drive_features ORDER BY timestampMs ASC")
    suspend fun getAll(): List<DriveFeatureEntity>

    @Query("SELECT * FROM drive_features WHERE tripId = :tripId LIMIT 1")
    suspend fun getForTrip(tripId: Long): DriveFeatureEntity?

    @Query("DELETE FROM drive_features WHERE tripId = :tripId")
    suspend fun deleteForTrip(tripId: Long)
}

@Dao
interface ServiceRecordDao {
    @Query("SELECT * FROM service_records ORDER BY timestampMs DESC")
    fun observeAll(): Flow<List<ServiceRecordEntity>>

    @Query("SELECT * FROM service_records ORDER BY timestampMs DESC")
    suspend fun getAll(): List<ServiceRecordEntity>

    @Insert
    suspend fun insert(record: ServiceRecordEntity): Long

    @Query("DELETE FROM service_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface Mode06Dao {
    @Insert
    suspend fun insertAll(results: List<Mode06ResultEntity>)

    @Query("SELECT * FROM mode06_results WHERE timestampMs = (SELECT MAX(timestampMs) FROM mode06_results) ORDER BY mid, tid")
    fun observeLatest(): Flow<List<Mode06ResultEntity>>

    @Query("SELECT * FROM mode06_results WHERE timestampMs = (SELECT MAX(timestampMs) FROM mode06_results) ORDER BY mid, tid")
    suspend fun getLatest(): List<Mode06ResultEntity>

    @Query("SELECT * FROM mode06_results WHERE mid = :mid AND tid = :tid ORDER BY timestampMs ASC")
    suspend fun getHistory(mid: Int, tid: Int): List<Mode06ResultEntity>
}
