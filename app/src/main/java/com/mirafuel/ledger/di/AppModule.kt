package com.mirafuel.ledger.di

import android.content.Context
import com.mirafuel.ledger.database.MiraFuelDatabase
import com.mirafuel.ledger.database.dao.CalibrationDao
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
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MiraFuelDatabase =
        MiraFuelDatabase.build(context)

    @Provides fun provideVehicleDao(db: MiraFuelDatabase): VehicleDao = db.vehicleDao()
    @Provides fun provideObdAdapterDao(db: MiraFuelDatabase): ObdAdapterDao = db.obdAdapterDao()
    @Provides fun provideSupportedSensorDao(db: MiraFuelDatabase): SupportedSensorDao = db.supportedSensorDao()
    @Provides fun provideSensorReadingDao(db: MiraFuelDatabase): SensorReadingDao = db.sensorReadingDao()
    @Provides fun provideTripDao(db: MiraFuelDatabase): TripDao = db.tripDao()
    @Provides fun provideTripSegmentDao(db: MiraFuelDatabase): TripSegmentDao = db.tripSegmentDao()
    @Provides fun provideFuelCalculationDao(db: MiraFuelDatabase): FuelCalculationDao = db.fuelCalculationDao()
    @Provides fun provideFuelPriceDao(db: MiraFuelDatabase): FuelPriceDao = db.fuelPriceDao()
    @Provides fun provideMonthlySettlementDao(db: MiraFuelDatabase): MonthlySettlementDao = db.monthlySettlementDao()
    @Provides fun provideCalibrationDao(db: MiraFuelDatabase): CalibrationDao = db.calibrationDao()
    @Provides fun provideMaintenanceSnapshotDao(db: MiraFuelDatabase): MaintenanceSnapshotDao = db.maintenanceSnapshotDao()
}
