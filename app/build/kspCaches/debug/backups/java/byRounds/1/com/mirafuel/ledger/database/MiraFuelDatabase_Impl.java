package com.mirafuel.ledger.database;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import com.mirafuel.ledger.database.dao.CalibrationDao;
import com.mirafuel.ledger.database.dao.CalibrationDao_Impl;
import com.mirafuel.ledger.database.dao.FuelCalculationDao;
import com.mirafuel.ledger.database.dao.FuelCalculationDao_Impl;
import com.mirafuel.ledger.database.dao.FuelPriceDao;
import com.mirafuel.ledger.database.dao.FuelPriceDao_Impl;
import com.mirafuel.ledger.database.dao.MonthlySettlementDao;
import com.mirafuel.ledger.database.dao.MonthlySettlementDao_Impl;
import com.mirafuel.ledger.database.dao.ObdAdapterDao;
import com.mirafuel.ledger.database.dao.ObdAdapterDao_Impl;
import com.mirafuel.ledger.database.dao.SensorReadingDao;
import com.mirafuel.ledger.database.dao.SensorReadingDao_Impl;
import com.mirafuel.ledger.database.dao.SupportedSensorDao;
import com.mirafuel.ledger.database.dao.SupportedSensorDao_Impl;
import com.mirafuel.ledger.database.dao.TripDao;
import com.mirafuel.ledger.database.dao.TripDao_Impl;
import com.mirafuel.ledger.database.dao.TripSegmentDao;
import com.mirafuel.ledger.database.dao.TripSegmentDao_Impl;
import com.mirafuel.ledger.database.dao.VehicleDao;
import com.mirafuel.ledger.database.dao.VehicleDao_Impl;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class MiraFuelDatabase_Impl extends MiraFuelDatabase {
  private volatile VehicleDao _vehicleDao;

  private volatile ObdAdapterDao _obdAdapterDao;

  private volatile SupportedSensorDao _supportedSensorDao;

  private volatile SensorReadingDao _sensorReadingDao;

  private volatile TripDao _tripDao;

  private volatile TripSegmentDao _tripSegmentDao;

  private volatile FuelCalculationDao _fuelCalculationDao;

  private volatile FuelPriceDao _fuelPriceDao;

  private volatile MonthlySettlementDao _monthlySettlementDao;

  private volatile CalibrationDao _calibrationDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(1) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `vehicles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `manufacturer` TEXT NOT NULL, `model` TEXT NOT NULL, `modelYear` INTEGER NOT NULL, `chassisCode` TEXT NOT NULL, `displacementCc` INTEGER NOT NULL, `fuelType` TEXT NOT NULL, `calibrationId` TEXT NOT NULL, `cvn` TEXT NOT NULL, `expectedProtocol` TEXT NOT NULL, `preferredEcuAddress` TEXT NOT NULL, `isActive` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `obd_adapters` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `macAddress` TEXT NOT NULL, `transportType` TEXT NOT NULL, `detectedProtocol` TEXT, `ecuResponseAddress` TEXT NOT NULL, `timeoutMs` INTEGER NOT NULL, `retryCount` INTEGER NOT NULL, `lastConnectedAtMs` INTEGER, `isDefault` INTEGER NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `supported_sensors` (`vehicleId` INTEGER NOT NULL, `pid` TEXT NOT NULL, `name` TEXT NOT NULL, `unit` TEXT NOT NULL, `status` TEXT NOT NULL, `lastTestedAtMs` INTEGER NOT NULL, `ecuSourceAddress` TEXT NOT NULL, PRIMARY KEY(`vehicleId`, `pid`), FOREIGN KEY(`vehicleId`) REFERENCES `vehicles`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE TABLE IF NOT EXISTS `sensor_readings` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tripId` INTEGER, `timestampMs` INTEGER NOT NULL, `pid` TEXT NOT NULL, `rawResponse` TEXT NOT NULL, `parsedValue` REAL, `unit` TEXT NOT NULL, `dataQuality` TEXT NOT NULL, `sourceEcuAddress` TEXT NOT NULL)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sensor_readings_tripId_timestampMs` ON `sensor_readings` (`tripId`, `timestampMs`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_sensor_readings_pid_timestampMs` ON `sensor_readings` (`pid`, `timestampMs`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `trips` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `vehicleId` INTEGER NOT NULL, `startTimestampMs` INTEGER NOT NULL, `endTimestampMs` INTEGER, `category` TEXT NOT NULL, `classificationConfirmed` INTEGER NOT NULL, `distanceKm` REAL NOT NULL, `durationSeconds` INTEGER NOT NULL, `ecoIdleStoppedSeconds` INTEGER NOT NULL, `stationaryIdleSeconds` INTEGER NOT NULL, `estimatedFuelLitres` REAL NOT NULL, `calculationMethod` TEXT NOT NULL, `fuelPricePerLitre` REAL NOT NULL, `fuelExpensePkr` REAL NOT NULL, `confidenceLevel` TEXT NOT NULL, `calibrationVersion` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `hasIncompleteData` INTEGER NOT NULL, `incompleteReason` TEXT, `manualCorrectionNote` TEXT, `correctedAtMs` INTEGER, `parentMergedFromIds` TEXT, `notes` TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_startTimestampMs` ON `trips` (`startTimestampMs`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trips_category_startTimestampMs` ON `trips` (`category`, `startTimestampMs`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `trip_segments` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tripId` INTEGER NOT NULL, `startTimestampMs` INTEGER NOT NULL, `endTimestampMs` INTEGER, `segmentType` TEXT NOT NULL, `distanceKm` REAL NOT NULL, `fuelLitres` REAL NOT NULL, `avgRpm` REAL, `avgSpeedKmh` REAL, `startLat` REAL, `startLon` REAL, `endLat` REAL, `endLon` REAL, FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_segments_tripId_startTimestampMs` ON `trip_segments` (`tripId`, `startTimestampMs`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `fuel_calculations` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `tripId` INTEGER NOT NULL, `timestampMs` INTEGER NOT NULL, `deltaSeconds` REAL NOT NULL, `methodUsed` TEXT NOT NULL, `instantaneousFuelRateLph` REAL NOT NULL, `fuelConsumedLitres` REAL NOT NULL, `calibrationFactorApplied` REAL NOT NULL, `confidenceLevel` TEXT NOT NULL, `detailsJson` TEXT, FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fuel_calculations_tripId_timestampMs` ON `fuel_calculations` (`tripId`, `timestampMs`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `fuel_prices` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `pricePerLitrePkr` REAL NOT NULL, `effectiveFromMs` INTEGER NOT NULL, `note` TEXT)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_fuel_prices_effectiveFromMs` ON `fuel_prices` (`effectiveFromMs`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `monthly_settlements` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `year` INTEGER NOT NULL, `month` INTEGER NOT NULL, `totalOfficeLitres` REAL NOT NULL, `totalOfficeExpensePkr` REAL NOT NULL, `friendSharePkr` REAL NOT NULL, `ownerSharePkr` REAL NOT NULL, `totalPersonalLitres` REAL NOT NULL, `totalPersonalExpensePkr` REAL NOT NULL, `amountPaidByFriendPkr` REAL NOT NULL, `isSettled` INTEGER NOT NULL, `settledAtMs` INTEGER, `notes` TEXT)");
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_monthly_settlements_year_month` ON `monthly_settlements` (`year`, `month`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `calibration_profiles` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `version` INTEGER NOT NULL, `vehicleId` INTEGER NOT NULL, `createdAtMs` INTEGER NOT NULL, `volumetricEfficiencyBase` REAL NOT NULL, `petrolDensityGPerL` REAL NOT NULL, `stoichiometricAfr` REAL NOT NULL, `calibrationFactor` REAL NOT NULL, `totalActualLitresSampled` REAL NOT NULL, `totalEstimatedLitresSampled` REAL NOT NULL, `fillUpCount` INTEGER NOT NULL, `isCalibrated` INTEGER NOT NULL, `notes` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `fill_up_records` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `vehicleId` INTEGER NOT NULL, `timestampMs` INTEGER NOT NULL, `odometerKm` REAL NOT NULL, `isFullTank` INTEGER NOT NULL, `actualLitresPurchased` REAL NOT NULL, `obdEstimatedLitresSinceLastFull` REAL NOT NULL, `pricePerLitrePkr` REAL NOT NULL, `ratioActualToEstimated` REAL NOT NULL, `includedInCalibration` INTEGER NOT NULL, `notes` TEXT)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'ad14bc51b50d33068744b69e0da82d26')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `vehicles`");
        db.execSQL("DROP TABLE IF EXISTS `obd_adapters`");
        db.execSQL("DROP TABLE IF EXISTS `supported_sensors`");
        db.execSQL("DROP TABLE IF EXISTS `sensor_readings`");
        db.execSQL("DROP TABLE IF EXISTS `trips`");
        db.execSQL("DROP TABLE IF EXISTS `trip_segments`");
        db.execSQL("DROP TABLE IF EXISTS `fuel_calculations`");
        db.execSQL("DROP TABLE IF EXISTS `fuel_prices`");
        db.execSQL("DROP TABLE IF EXISTS `monthly_settlements`");
        db.execSQL("DROP TABLE IF EXISTS `calibration_profiles`");
        db.execSQL("DROP TABLE IF EXISTS `fill_up_records`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsVehicles = new HashMap<String, TableInfo.Column>(12);
        _columnsVehicles.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("manufacturer", new TableInfo.Column("manufacturer", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("model", new TableInfo.Column("model", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("modelYear", new TableInfo.Column("modelYear", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("chassisCode", new TableInfo.Column("chassisCode", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("displacementCc", new TableInfo.Column("displacementCc", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("fuelType", new TableInfo.Column("fuelType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("calibrationId", new TableInfo.Column("calibrationId", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("cvn", new TableInfo.Column("cvn", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("expectedProtocol", new TableInfo.Column("expectedProtocol", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("preferredEcuAddress", new TableInfo.Column("preferredEcuAddress", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsVehicles.put("isActive", new TableInfo.Column("isActive", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysVehicles = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesVehicles = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoVehicles = new TableInfo("vehicles", _columnsVehicles, _foreignKeysVehicles, _indicesVehicles);
        final TableInfo _existingVehicles = TableInfo.read(db, "vehicles");
        if (!_infoVehicles.equals(_existingVehicles)) {
          return new RoomOpenHelper.ValidationResult(false, "vehicles(com.mirafuel.ledger.database.entity.VehicleEntity).\n"
                  + " Expected:\n" + _infoVehicles + "\n"
                  + " Found:\n" + _existingVehicles);
        }
        final HashMap<String, TableInfo.Column> _columnsObdAdapters = new HashMap<String, TableInfo.Column>(10);
        _columnsObdAdapters.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("macAddress", new TableInfo.Column("macAddress", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("transportType", new TableInfo.Column("transportType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("detectedProtocol", new TableInfo.Column("detectedProtocol", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("ecuResponseAddress", new TableInfo.Column("ecuResponseAddress", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("timeoutMs", new TableInfo.Column("timeoutMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("retryCount", new TableInfo.Column("retryCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("lastConnectedAtMs", new TableInfo.Column("lastConnectedAtMs", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsObdAdapters.put("isDefault", new TableInfo.Column("isDefault", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysObdAdapters = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesObdAdapters = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoObdAdapters = new TableInfo("obd_adapters", _columnsObdAdapters, _foreignKeysObdAdapters, _indicesObdAdapters);
        final TableInfo _existingObdAdapters = TableInfo.read(db, "obd_adapters");
        if (!_infoObdAdapters.equals(_existingObdAdapters)) {
          return new RoomOpenHelper.ValidationResult(false, "obd_adapters(com.mirafuel.ledger.database.entity.OBDAdapterEntity).\n"
                  + " Expected:\n" + _infoObdAdapters + "\n"
                  + " Found:\n" + _existingObdAdapters);
        }
        final HashMap<String, TableInfo.Column> _columnsSupportedSensors = new HashMap<String, TableInfo.Column>(7);
        _columnsSupportedSensors.put("vehicleId", new TableInfo.Column("vehicleId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSupportedSensors.put("pid", new TableInfo.Column("pid", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSupportedSensors.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSupportedSensors.put("unit", new TableInfo.Column("unit", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSupportedSensors.put("status", new TableInfo.Column("status", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSupportedSensors.put("lastTestedAtMs", new TableInfo.Column("lastTestedAtMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSupportedSensors.put("ecuSourceAddress", new TableInfo.Column("ecuSourceAddress", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSupportedSensors = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysSupportedSensors.add(new TableInfo.ForeignKey("vehicles", "CASCADE", "NO ACTION", Arrays.asList("vehicleId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesSupportedSensors = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoSupportedSensors = new TableInfo("supported_sensors", _columnsSupportedSensors, _foreignKeysSupportedSensors, _indicesSupportedSensors);
        final TableInfo _existingSupportedSensors = TableInfo.read(db, "supported_sensors");
        if (!_infoSupportedSensors.equals(_existingSupportedSensors)) {
          return new RoomOpenHelper.ValidationResult(false, "supported_sensors(com.mirafuel.ledger.database.entity.SupportedSensorEntity).\n"
                  + " Expected:\n" + _infoSupportedSensors + "\n"
                  + " Found:\n" + _existingSupportedSensors);
        }
        final HashMap<String, TableInfo.Column> _columnsSensorReadings = new HashMap<String, TableInfo.Column>(9);
        _columnsSensorReadings.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("tripId", new TableInfo.Column("tripId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("timestampMs", new TableInfo.Column("timestampMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("pid", new TableInfo.Column("pid", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("rawResponse", new TableInfo.Column("rawResponse", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("parsedValue", new TableInfo.Column("parsedValue", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("unit", new TableInfo.Column("unit", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("dataQuality", new TableInfo.Column("dataQuality", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsSensorReadings.put("sourceEcuAddress", new TableInfo.Column("sourceEcuAddress", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysSensorReadings = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesSensorReadings = new HashSet<TableInfo.Index>(2);
        _indicesSensorReadings.add(new TableInfo.Index("index_sensor_readings_tripId_timestampMs", false, Arrays.asList("tripId", "timestampMs"), Arrays.asList("ASC", "ASC")));
        _indicesSensorReadings.add(new TableInfo.Index("index_sensor_readings_pid_timestampMs", false, Arrays.asList("pid", "timestampMs"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoSensorReadings = new TableInfo("sensor_readings", _columnsSensorReadings, _foreignKeysSensorReadings, _indicesSensorReadings);
        final TableInfo _existingSensorReadings = TableInfo.read(db, "sensor_readings");
        if (!_infoSensorReadings.equals(_existingSensorReadings)) {
          return new RoomOpenHelper.ValidationResult(false, "sensor_readings(com.mirafuel.ledger.database.entity.SensorReadingEntity).\n"
                  + " Expected:\n" + _infoSensorReadings + "\n"
                  + " Found:\n" + _existingSensorReadings);
        }
        final HashMap<String, TableInfo.Column> _columnsTrips = new HashMap<String, TableInfo.Column>(23);
        _columnsTrips.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("vehicleId", new TableInfo.Column("vehicleId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("startTimestampMs", new TableInfo.Column("startTimestampMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("endTimestampMs", new TableInfo.Column("endTimestampMs", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("category", new TableInfo.Column("category", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("classificationConfirmed", new TableInfo.Column("classificationConfirmed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("distanceKm", new TableInfo.Column("distanceKm", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("durationSeconds", new TableInfo.Column("durationSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("ecoIdleStoppedSeconds", new TableInfo.Column("ecoIdleStoppedSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("stationaryIdleSeconds", new TableInfo.Column("stationaryIdleSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("estimatedFuelLitres", new TableInfo.Column("estimatedFuelLitres", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("calculationMethod", new TableInfo.Column("calculationMethod", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("fuelPricePerLitre", new TableInfo.Column("fuelPricePerLitre", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("fuelExpensePkr", new TableInfo.Column("fuelExpensePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("confidenceLevel", new TableInfo.Column("confidenceLevel", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("calibrationVersion", new TableInfo.Column("calibrationVersion", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("isCompleted", new TableInfo.Column("isCompleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("hasIncompleteData", new TableInfo.Column("hasIncompleteData", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("incompleteReason", new TableInfo.Column("incompleteReason", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("manualCorrectionNote", new TableInfo.Column("manualCorrectionNote", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("correctedAtMs", new TableInfo.Column("correctedAtMs", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("parentMergedFromIds", new TableInfo.Column("parentMergedFromIds", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTrips.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTrips = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTrips = new HashSet<TableInfo.Index>(2);
        _indicesTrips.add(new TableInfo.Index("index_trips_startTimestampMs", false, Arrays.asList("startTimestampMs"), Arrays.asList("ASC")));
        _indicesTrips.add(new TableInfo.Index("index_trips_category_startTimestampMs", false, Arrays.asList("category", "startTimestampMs"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoTrips = new TableInfo("trips", _columnsTrips, _foreignKeysTrips, _indicesTrips);
        final TableInfo _existingTrips = TableInfo.read(db, "trips");
        if (!_infoTrips.equals(_existingTrips)) {
          return new RoomOpenHelper.ValidationResult(false, "trips(com.mirafuel.ledger.database.entity.TripEntity).\n"
                  + " Expected:\n" + _infoTrips + "\n"
                  + " Found:\n" + _existingTrips);
        }
        final HashMap<String, TableInfo.Column> _columnsTripSegments = new HashMap<String, TableInfo.Column>(13);
        _columnsTripSegments.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("tripId", new TableInfo.Column("tripId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("startTimestampMs", new TableInfo.Column("startTimestampMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("endTimestampMs", new TableInfo.Column("endTimestampMs", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("segmentType", new TableInfo.Column("segmentType", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("distanceKm", new TableInfo.Column("distanceKm", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("fuelLitres", new TableInfo.Column("fuelLitres", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("avgRpm", new TableInfo.Column("avgRpm", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("avgSpeedKmh", new TableInfo.Column("avgSpeedKmh", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("startLat", new TableInfo.Column("startLat", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("startLon", new TableInfo.Column("startLon", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("endLat", new TableInfo.Column("endLat", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTripSegments.put("endLon", new TableInfo.Column("endLon", "REAL", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTripSegments = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysTripSegments.add(new TableInfo.ForeignKey("trips", "CASCADE", "NO ACTION", Arrays.asList("tripId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesTripSegments = new HashSet<TableInfo.Index>(1);
        _indicesTripSegments.add(new TableInfo.Index("index_trip_segments_tripId_startTimestampMs", false, Arrays.asList("tripId", "startTimestampMs"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoTripSegments = new TableInfo("trip_segments", _columnsTripSegments, _foreignKeysTripSegments, _indicesTripSegments);
        final TableInfo _existingTripSegments = TableInfo.read(db, "trip_segments");
        if (!_infoTripSegments.equals(_existingTripSegments)) {
          return new RoomOpenHelper.ValidationResult(false, "trip_segments(com.mirafuel.ledger.database.entity.TripSegmentEntity).\n"
                  + " Expected:\n" + _infoTripSegments + "\n"
                  + " Found:\n" + _existingTripSegments);
        }
        final HashMap<String, TableInfo.Column> _columnsFuelCalculations = new HashMap<String, TableInfo.Column>(10);
        _columnsFuelCalculations.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("tripId", new TableInfo.Column("tripId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("timestampMs", new TableInfo.Column("timestampMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("deltaSeconds", new TableInfo.Column("deltaSeconds", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("methodUsed", new TableInfo.Column("methodUsed", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("instantaneousFuelRateLph", new TableInfo.Column("instantaneousFuelRateLph", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("fuelConsumedLitres", new TableInfo.Column("fuelConsumedLitres", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("calibrationFactorApplied", new TableInfo.Column("calibrationFactorApplied", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("confidenceLevel", new TableInfo.Column("confidenceLevel", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelCalculations.put("detailsJson", new TableInfo.Column("detailsJson", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFuelCalculations = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysFuelCalculations.add(new TableInfo.ForeignKey("trips", "CASCADE", "NO ACTION", Arrays.asList("tripId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesFuelCalculations = new HashSet<TableInfo.Index>(1);
        _indicesFuelCalculations.add(new TableInfo.Index("index_fuel_calculations_tripId_timestampMs", false, Arrays.asList("tripId", "timestampMs"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoFuelCalculations = new TableInfo("fuel_calculations", _columnsFuelCalculations, _foreignKeysFuelCalculations, _indicesFuelCalculations);
        final TableInfo _existingFuelCalculations = TableInfo.read(db, "fuel_calculations");
        if (!_infoFuelCalculations.equals(_existingFuelCalculations)) {
          return new RoomOpenHelper.ValidationResult(false, "fuel_calculations(com.mirafuel.ledger.database.entity.FuelCalculationEntity).\n"
                  + " Expected:\n" + _infoFuelCalculations + "\n"
                  + " Found:\n" + _existingFuelCalculations);
        }
        final HashMap<String, TableInfo.Column> _columnsFuelPrices = new HashMap<String, TableInfo.Column>(4);
        _columnsFuelPrices.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelPrices.put("pricePerLitrePkr", new TableInfo.Column("pricePerLitrePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelPrices.put("effectiveFromMs", new TableInfo.Column("effectiveFromMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFuelPrices.put("note", new TableInfo.Column("note", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFuelPrices = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesFuelPrices = new HashSet<TableInfo.Index>(1);
        _indicesFuelPrices.add(new TableInfo.Index("index_fuel_prices_effectiveFromMs", false, Arrays.asList("effectiveFromMs"), Arrays.asList("ASC")));
        final TableInfo _infoFuelPrices = new TableInfo("fuel_prices", _columnsFuelPrices, _foreignKeysFuelPrices, _indicesFuelPrices);
        final TableInfo _existingFuelPrices = TableInfo.read(db, "fuel_prices");
        if (!_infoFuelPrices.equals(_existingFuelPrices)) {
          return new RoomOpenHelper.ValidationResult(false, "fuel_prices(com.mirafuel.ledger.database.entity.FuelPriceEntity).\n"
                  + " Expected:\n" + _infoFuelPrices + "\n"
                  + " Found:\n" + _existingFuelPrices);
        }
        final HashMap<String, TableInfo.Column> _columnsMonthlySettlements = new HashMap<String, TableInfo.Column>(13);
        _columnsMonthlySettlements.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("year", new TableInfo.Column("year", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("month", new TableInfo.Column("month", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("totalOfficeLitres", new TableInfo.Column("totalOfficeLitres", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("totalOfficeExpensePkr", new TableInfo.Column("totalOfficeExpensePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("friendSharePkr", new TableInfo.Column("friendSharePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("ownerSharePkr", new TableInfo.Column("ownerSharePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("totalPersonalLitres", new TableInfo.Column("totalPersonalLitres", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("totalPersonalExpensePkr", new TableInfo.Column("totalPersonalExpensePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("amountPaidByFriendPkr", new TableInfo.Column("amountPaidByFriendPkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("isSettled", new TableInfo.Column("isSettled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("settledAtMs", new TableInfo.Column("settledAtMs", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsMonthlySettlements.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysMonthlySettlements = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesMonthlySettlements = new HashSet<TableInfo.Index>(1);
        _indicesMonthlySettlements.add(new TableInfo.Index("index_monthly_settlements_year_month", true, Arrays.asList("year", "month"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoMonthlySettlements = new TableInfo("monthly_settlements", _columnsMonthlySettlements, _foreignKeysMonthlySettlements, _indicesMonthlySettlements);
        final TableInfo _existingMonthlySettlements = TableInfo.read(db, "monthly_settlements");
        if (!_infoMonthlySettlements.equals(_existingMonthlySettlements)) {
          return new RoomOpenHelper.ValidationResult(false, "monthly_settlements(com.mirafuel.ledger.database.entity.MonthlySettlementEntity).\n"
                  + " Expected:\n" + _infoMonthlySettlements + "\n"
                  + " Found:\n" + _existingMonthlySettlements);
        }
        final HashMap<String, TableInfo.Column> _columnsCalibrationProfiles = new HashMap<String, TableInfo.Column>(13);
        _columnsCalibrationProfiles.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("version", new TableInfo.Column("version", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("vehicleId", new TableInfo.Column("vehicleId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("createdAtMs", new TableInfo.Column("createdAtMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("volumetricEfficiencyBase", new TableInfo.Column("volumetricEfficiencyBase", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("petrolDensityGPerL", new TableInfo.Column("petrolDensityGPerL", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("stoichiometricAfr", new TableInfo.Column("stoichiometricAfr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("calibrationFactor", new TableInfo.Column("calibrationFactor", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("totalActualLitresSampled", new TableInfo.Column("totalActualLitresSampled", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("totalEstimatedLitresSampled", new TableInfo.Column("totalEstimatedLitresSampled", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("fillUpCount", new TableInfo.Column("fillUpCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("isCalibrated", new TableInfo.Column("isCalibrated", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsCalibrationProfiles.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysCalibrationProfiles = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesCalibrationProfiles = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoCalibrationProfiles = new TableInfo("calibration_profiles", _columnsCalibrationProfiles, _foreignKeysCalibrationProfiles, _indicesCalibrationProfiles);
        final TableInfo _existingCalibrationProfiles = TableInfo.read(db, "calibration_profiles");
        if (!_infoCalibrationProfiles.equals(_existingCalibrationProfiles)) {
          return new RoomOpenHelper.ValidationResult(false, "calibration_profiles(com.mirafuel.ledger.database.entity.CalibrationProfileEntity).\n"
                  + " Expected:\n" + _infoCalibrationProfiles + "\n"
                  + " Found:\n" + _existingCalibrationProfiles);
        }
        final HashMap<String, TableInfo.Column> _columnsFillUpRecords = new HashMap<String, TableInfo.Column>(11);
        _columnsFillUpRecords.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("vehicleId", new TableInfo.Column("vehicleId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("timestampMs", new TableInfo.Column("timestampMs", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("odometerKm", new TableInfo.Column("odometerKm", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("isFullTank", new TableInfo.Column("isFullTank", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("actualLitresPurchased", new TableInfo.Column("actualLitresPurchased", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("obdEstimatedLitresSinceLastFull", new TableInfo.Column("obdEstimatedLitresSinceLastFull", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("pricePerLitrePkr", new TableInfo.Column("pricePerLitrePkr", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("ratioActualToEstimated", new TableInfo.Column("ratioActualToEstimated", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("includedInCalibration", new TableInfo.Column("includedInCalibration", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsFillUpRecords.put("notes", new TableInfo.Column("notes", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysFillUpRecords = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesFillUpRecords = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoFillUpRecords = new TableInfo("fill_up_records", _columnsFillUpRecords, _foreignKeysFillUpRecords, _indicesFillUpRecords);
        final TableInfo _existingFillUpRecords = TableInfo.read(db, "fill_up_records");
        if (!_infoFillUpRecords.equals(_existingFillUpRecords)) {
          return new RoomOpenHelper.ValidationResult(false, "fill_up_records(com.mirafuel.ledger.database.entity.FillUpRecordEntity).\n"
                  + " Expected:\n" + _infoFillUpRecords + "\n"
                  + " Found:\n" + _existingFillUpRecords);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "ad14bc51b50d33068744b69e0da82d26", "e06195d2751cb8c78e29e33e597d59e7");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "vehicles","obd_adapters","supported_sensors","sensor_readings","trips","trip_segments","fuel_calculations","fuel_prices","monthly_settlements","calibration_profiles","fill_up_records");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `vehicles`");
      _db.execSQL("DELETE FROM `obd_adapters`");
      _db.execSQL("DELETE FROM `supported_sensors`");
      _db.execSQL("DELETE FROM `sensor_readings`");
      _db.execSQL("DELETE FROM `trips`");
      _db.execSQL("DELETE FROM `trip_segments`");
      _db.execSQL("DELETE FROM `fuel_calculations`");
      _db.execSQL("DELETE FROM `fuel_prices`");
      _db.execSQL("DELETE FROM `monthly_settlements`");
      _db.execSQL("DELETE FROM `calibration_profiles`");
      _db.execSQL("DELETE FROM `fill_up_records`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(VehicleDao.class, VehicleDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ObdAdapterDao.class, ObdAdapterDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SupportedSensorDao.class, SupportedSensorDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(SensorReadingDao.class, SensorReadingDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TripDao.class, TripDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TripSegmentDao.class, TripSegmentDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(FuelCalculationDao.class, FuelCalculationDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(FuelPriceDao.class, FuelPriceDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(MonthlySettlementDao.class, MonthlySettlementDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(CalibrationDao.class, CalibrationDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public VehicleDao vehicleDao() {
    if (_vehicleDao != null) {
      return _vehicleDao;
    } else {
      synchronized(this) {
        if(_vehicleDao == null) {
          _vehicleDao = new VehicleDao_Impl(this);
        }
        return _vehicleDao;
      }
    }
  }

  @Override
  public ObdAdapterDao obdAdapterDao() {
    if (_obdAdapterDao != null) {
      return _obdAdapterDao;
    } else {
      synchronized(this) {
        if(_obdAdapterDao == null) {
          _obdAdapterDao = new ObdAdapterDao_Impl(this);
        }
        return _obdAdapterDao;
      }
    }
  }

  @Override
  public SupportedSensorDao supportedSensorDao() {
    if (_supportedSensorDao != null) {
      return _supportedSensorDao;
    } else {
      synchronized(this) {
        if(_supportedSensorDao == null) {
          _supportedSensorDao = new SupportedSensorDao_Impl(this);
        }
        return _supportedSensorDao;
      }
    }
  }

  @Override
  public SensorReadingDao sensorReadingDao() {
    if (_sensorReadingDao != null) {
      return _sensorReadingDao;
    } else {
      synchronized(this) {
        if(_sensorReadingDao == null) {
          _sensorReadingDao = new SensorReadingDao_Impl(this);
        }
        return _sensorReadingDao;
      }
    }
  }

  @Override
  public TripDao tripDao() {
    if (_tripDao != null) {
      return _tripDao;
    } else {
      synchronized(this) {
        if(_tripDao == null) {
          _tripDao = new TripDao_Impl(this);
        }
        return _tripDao;
      }
    }
  }

  @Override
  public TripSegmentDao tripSegmentDao() {
    if (_tripSegmentDao != null) {
      return _tripSegmentDao;
    } else {
      synchronized(this) {
        if(_tripSegmentDao == null) {
          _tripSegmentDao = new TripSegmentDao_Impl(this);
        }
        return _tripSegmentDao;
      }
    }
  }

  @Override
  public FuelCalculationDao fuelCalculationDao() {
    if (_fuelCalculationDao != null) {
      return _fuelCalculationDao;
    } else {
      synchronized(this) {
        if(_fuelCalculationDao == null) {
          _fuelCalculationDao = new FuelCalculationDao_Impl(this);
        }
        return _fuelCalculationDao;
      }
    }
  }

  @Override
  public FuelPriceDao fuelPriceDao() {
    if (_fuelPriceDao != null) {
      return _fuelPriceDao;
    } else {
      synchronized(this) {
        if(_fuelPriceDao == null) {
          _fuelPriceDao = new FuelPriceDao_Impl(this);
        }
        return _fuelPriceDao;
      }
    }
  }

  @Override
  public MonthlySettlementDao monthlySettlementDao() {
    if (_monthlySettlementDao != null) {
      return _monthlySettlementDao;
    } else {
      synchronized(this) {
        if(_monthlySettlementDao == null) {
          _monthlySettlementDao = new MonthlySettlementDao_Impl(this);
        }
        return _monthlySettlementDao;
      }
    }
  }

  @Override
  public CalibrationDao calibrationDao() {
    if (_calibrationDao != null) {
      return _calibrationDao;
    } else {
      synchronized(this) {
        if(_calibrationDao == null) {
          _calibrationDao = new CalibrationDao_Impl(this);
        }
        return _calibrationDao;
      }
    }
  }
}
