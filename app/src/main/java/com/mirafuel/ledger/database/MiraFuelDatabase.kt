package com.mirafuel.ledger.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.DriveFeatureDao
import com.mirafuel.ledger.database.dao.Mode06Dao
import com.mirafuel.ledger.database.dao.ServiceRecordDao
import com.mirafuel.ledger.database.dao.FuelCalculationDao
import com.mirafuel.ledger.database.dao.FuelPriceDao
import com.mirafuel.ledger.database.dao.MaintenanceSnapshotDao
import com.mirafuel.ledger.database.dao.MonthlySettlementDao
import com.mirafuel.ledger.database.dao.ObdAdapterDao
import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.dao.TripSegmentDao
import com.mirafuel.ledger.database.dao.VehicleDao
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
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.database.entity.TripSegmentEntity
import com.mirafuel.ledger.database.entity.VehicleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        VehicleEntity::class,
        OBDAdapterEntity::class,
        SupportedSensorEntity::class,
        SensorReadingEntity::class,
        TripEntity::class,
        TripSegmentEntity::class,
        FuelCalculationEntity::class,
        FuelPriceEntity::class,
        MonthlySettlementEntity::class,
        CalibrationProfileEntity::class,
        FillUpRecordEntity::class,
        MaintenanceSnapshotEntity::class,
        DriveFeatureEntity::class,
        ServiceRecordEntity::class,
        Mode06ResultEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(MiraConverters::class)
abstract class MiraFuelDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun obdAdapterDao(): ObdAdapterDao
    abstract fun supportedSensorDao(): SupportedSensorDao
    abstract fun sensorReadingDao(): SensorReadingDao
    abstract fun tripDao(): TripDao
    abstract fun tripSegmentDao(): TripSegmentDao
    abstract fun fuelCalculationDao(): FuelCalculationDao
    abstract fun fuelPriceDao(): FuelPriceDao
    abstract fun monthlySettlementDao(): MonthlySettlementDao
    abstract fun calibrationDao(): CalibrationDao
    abstract fun maintenanceSnapshotDao(): MaintenanceSnapshotDao
    abstract fun driveFeatureDao(): DriveFeatureDao
    abstract fun serviceRecordDao(): ServiceRecordDao
    abstract fun mode06Dao(): Mode06Dao

    companion object {
        const val DATABASE_NAME = "mira_fuel_ledger.db"

        /**
         * Example forward migration template to preserve all trip history and raw sensor
         * readings across schema updates. Add MIGRATION_1_2, etc. here when schema evolves.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS maintenance_snapshots (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        tripId INTEGER,
                        timestampMs INTEGER NOT NULL,
                        overallHealthScore INTEGER NOT NULL,
                        overallStatus TEXT NOT NULL,
                        mafVsSdDivergencePct REAL,
                        avgLtftPct REAL,
                        mafVacuumStatus TEXT NOT NULL,
                        o2UpstreamAmpV REAL,
                        o2DownstreamAmpV REAL,
                        catEfficiencyRatio REAL,
                        catO2Status TEXT NOT NULL,
                        avgEgrErrorPct REAL,
                        peakEgrErrorPct REAL,
                        egrStatus TEXT NOT NULL,
                        minRestartVoltageV REAL,
                        avgChargingVoltageV REAL,
                        batteryAlternatorStatus TEXT NOT NULL,
                        ecoDrivingScore INTEGER NOT NULL,
                        ecoIdleSavedPkr REAL NOT NULL,
                        stationaryIdleBurnedPkr REAL NOT NULL,
                        hardPedalEvents INTEGER NOT NULL,
                        activeWarnings TEXT NOT NULL,
                        summaryNote TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_maintenance_snapshots_timestampMs ON maintenance_snapshots(timestampMs)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_maintenance_snapshots_tripId ON maintenance_snapshots(tripId)")
            }
        }

        /**
         * v1.4.0: adds per-trip drive features (cross-trip predictive maintenance),
         * the service log and Mode 06 monitor history. Existing trips, raw readings,
         * settlements and calibration are untouched. SQL generated from the entities
         * and validated against SQLite.
         */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `drive_features` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`tripId` INTEGER NOT NULL, " +
                        "`timestampMs` INTEGER NOT NULL, " +
                        "`odometerKm` REAL, " +
                        "`distanceKm` REAL NOT NULL, " +
                        "`durationSec` INTEGER NOT NULL, " +
                        "`fuelLitres` REAL NOT NULL, " +
                        "`kmPerL` REAL, " +
                        "`sampleCount` INTEGER NOT NULL, " +
                        "`warmMinutes` REAL NOT NULL, " +
                        "`coldStart` INTEGER NOT NULL, " +
                        "`idleRpmMean` REAL, " +
                        "`idleRpmStd` REAL, " +
                        "`idleMapKpa` REAL, " +
                        "`idleThrottlePct` REAL, " +
                        "`idleLoadPct` REAL, " +
                        "`ltftMean` REAL, " +
                        "`stftIdleMean` REAL, " +
                        "`stftCruiseMean` REAL, " +
                        "`trimIdleTotal` REAL, " +
                        "`trimCruiseTotal` REAL, " +
                        "`trimHighLoadTotal` REAL, " +
                        "`mafSdDivergencePct` REAL, " +
                        "`timingIdleDeg` REAL, " +
                        "`timingCruiseDeg` REAL, " +
                        "`timingHighLoadDeg` REAL, " +
                        "`o2UpActivity` REAL, " +
                        "`o2UpAmplitudeV` REAL, " +
                        "`o2DownActivity` REAL, " +
                        "`o2DownMeanV` REAL, " +
                        "`catIndex` REAL, " +
                        "`coolantMaxC` REAL, " +
                        "`coolantCruiseC` REAL, " +
                        "`coolantIdleMaxC` REAL, " +
                        "`warmupRateCPerMin` REAL, " +
                        "`minutesAbove105` REAL, " +
                        "`chargingIdleV` REAL, " +
                        "`chargingCruiseV` REAL, " +
                        "`voltageStdRunning` REAL, " +
                        "`engineOffMinV` REAL, " +
                        "`restartDipMinV` REAL, " +
                        "`wotMapDeficitKpa` REAL, " +
                        "`iatRiseC` REAL, " +
                        "`egrErrAbsMean` REAL, " +
                        "`harshAccelCount` INTEGER NOT NULL, " +
                        "`harshBrakeCount` INTEGER NOT NULL, " +
                        "`overRevSeconds` REAL NOT NULL, " +
                        "`idlePct` REAL, " +
                        "`highLoadPct` REAL, " +
                        "`avgMovingSpeedKmh` REAL, " +
                        "`maxSpeedKmh` REAL, " +
                        "`maxRpm` REAL, " +
                        "`ecoScore` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `service_records` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`itemKey` TEXT NOT NULL, " +
                        "`timestampMs` INTEGER NOT NULL, " +
                        "`odometerKm` REAL, " +
                        "`costPkr` REAL, " +
                        "`notes` TEXT)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `mode06_results` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`timestampMs` INTEGER NOT NULL, " +
                        "`odometerKm` REAL, " +
                        "`mid` INTEGER NOT NULL, " +
                        "`tid` INTEGER NOT NULL, " +
                        "`uasid` INTEGER NOT NULL, " +
                        "`testValue` REAL NOT NULL, " +
                        "`minLimit` REAL NOT NULL, " +
                        "`maxLimit` REAL NOT NULL, " +
                        "`unit` TEXT NOT NULL, " +
                        "`passed` INTEGER NOT NULL, " +
                        "`limitUsage` REAL, " +
                        "`ecuAddress` TEXT NOT NULL)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_drive_features_tripId` ON `drive_features` (`tripId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_drive_features_timestampMs` ON `drive_features` (`timestampMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_service_records_itemKey_timestampMs` ON `service_records` (`itemKey`, `timestampMs`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_mode06_results_mid_tid_timestampMs` ON `mode06_results` (`mid`, `tid`, `timestampMs`)")
            }
        }

        fun build(context: Context): MiraFuelDatabase {
            lateinit var instance: MiraFuelDatabase
            instance = Room.databaseBuilder(
                context.applicationContext,
                MiraFuelDatabase::class.java,
                DATABASE_NAME
            )
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedDefaults(instance)
                        }
                    }
                })
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
            return instance
        }

        suspend fun seedDefaults(db: MiraFuelDatabase) {
            if (db.vehicleDao().getActiveVehicle() == null) {
                db.vehicleDao().insert(VehicleEntity())
            }
            if (db.fuelPriceDao().getLatestPrice() == null) {
                db.fuelPriceDao().insert(
                    FuelPriceEntity(
                        pricePerLitrePkr = 300.0,
                        effectiveFromMs = System.currentTimeMillis(),
                        note = "Initial default petrol price (editable)"
                    )
                )
            }
            if (db.calibrationDao().getLatestProfile() == null) {
                db.calibrationDao().insertProfile(
                    CalibrationProfileEntity(
                        version = 1,
                        vehicleId = 1L,
                        createdAtMs = System.currentTimeMillis(),
                        volumetricEfficiencyBase = 0.82,
                        petrolDensityGPerL = 745.0,
                        stoichiometricAfr = 14.7,
                        calibrationFactor = 1.0,
                        isCalibrated = false,
                        notes = "Uncalibrated baseline for 2014 Daihatsu Mira e:S 658cc"
                    )
                )
            }
        }
    }
}
