package com.mirafuel.ledger.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mirafuel.ledger.database.dao.CalibrationDao
import com.mirafuel.ledger.database.dao.FuelCalculationDao
import com.mirafuel.ledger.database.dao.FuelPriceDao
import com.mirafuel.ledger.database.dao.MonthlySettlementDao
import com.mirafuel.ledger.database.dao.ObdAdapterDao
import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.dao.TripSegmentDao
import com.mirafuel.ledger.database.dao.VehicleDao
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.FuelCalculationEntity
import com.mirafuel.ledger.database.entity.FuelPriceEntity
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
        FillUpRecordEntity::class
    ],
    version = 1,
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

    companion object {
        const val DATABASE_NAME = "mira_fuel_ledger.db"

        /**
         * Example forward migration template to preserve all trip history and raw sensor
         * readings across schema updates. Add MIGRATION_1_2, etc. here when schema evolves.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reserved for future non-destructive schema additions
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
