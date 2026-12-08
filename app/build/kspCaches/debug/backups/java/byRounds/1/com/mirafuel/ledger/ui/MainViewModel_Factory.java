package com.mirafuel.ledger.ui;

import android.content.Context;
import com.mirafuel.ledger.accounting.AccountingRepository;
import com.mirafuel.ledger.bluetooth.BluetoothAdapterManager;
import com.mirafuel.ledger.calibration.CalibrationManager;
import com.mirafuel.ledger.database.dao.SupportedSensorDao;
import com.mirafuel.ledger.database.dao.TripDao;
import com.mirafuel.ledger.database.dao.VehicleDao;
import com.mirafuel.ledger.ecu.EcuSessionManager;
import com.mirafuel.ledger.reports.ReportGenerator;
import com.mirafuel.ledger.sensors.SensorRepository;
import com.mirafuel.ledger.trips.TripManager;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava",
    "cast",
    "deprecation"
})
public final class MainViewModel_Factory implements Factory<MainViewModel> {
  private final Provider<Context> appContextProvider;

  private final Provider<BluetoothAdapterManager> bluetoothManagerProvider;

  private final Provider<EcuSessionManager> ecuSessionManagerProvider;

  private final Provider<SensorRepository> sensorRepositoryProvider;

  private final Provider<TripManager> tripManagerProvider;

  private final Provider<AccountingRepository> accountingRepositoryProvider;

  private final Provider<CalibrationManager> calibrationManagerProvider;

  private final Provider<ReportGenerator> reportGeneratorProvider;

  private final Provider<TripDao> tripDaoProvider;

  private final Provider<SupportedSensorDao> supportedSensorDaoProvider;

  private final Provider<VehicleDao> vehicleDaoProvider;

  public MainViewModel_Factory(Provider<Context> appContextProvider,
      Provider<BluetoothAdapterManager> bluetoothManagerProvider,
      Provider<EcuSessionManager> ecuSessionManagerProvider,
      Provider<SensorRepository> sensorRepositoryProvider,
      Provider<TripManager> tripManagerProvider,
      Provider<AccountingRepository> accountingRepositoryProvider,
      Provider<CalibrationManager> calibrationManagerProvider,
      Provider<ReportGenerator> reportGeneratorProvider, Provider<TripDao> tripDaoProvider,
      Provider<SupportedSensorDao> supportedSensorDaoProvider,
      Provider<VehicleDao> vehicleDaoProvider) {
    this.appContextProvider = appContextProvider;
    this.bluetoothManagerProvider = bluetoothManagerProvider;
    this.ecuSessionManagerProvider = ecuSessionManagerProvider;
    this.sensorRepositoryProvider = sensorRepositoryProvider;
    this.tripManagerProvider = tripManagerProvider;
    this.accountingRepositoryProvider = accountingRepositoryProvider;
    this.calibrationManagerProvider = calibrationManagerProvider;
    this.reportGeneratorProvider = reportGeneratorProvider;
    this.tripDaoProvider = tripDaoProvider;
    this.supportedSensorDaoProvider = supportedSensorDaoProvider;
    this.vehicleDaoProvider = vehicleDaoProvider;
  }

  @Override
  public MainViewModel get() {
    return newInstance(appContextProvider.get(), bluetoothManagerProvider.get(), ecuSessionManagerProvider.get(), sensorRepositoryProvider.get(), tripManagerProvider.get(), accountingRepositoryProvider.get(), calibrationManagerProvider.get(), reportGeneratorProvider.get(), tripDaoProvider.get(), supportedSensorDaoProvider.get(), vehicleDaoProvider.get());
  }

  public static MainViewModel_Factory create(Provider<Context> appContextProvider,
      Provider<BluetoothAdapterManager> bluetoothManagerProvider,
      Provider<EcuSessionManager> ecuSessionManagerProvider,
      Provider<SensorRepository> sensorRepositoryProvider,
      Provider<TripManager> tripManagerProvider,
      Provider<AccountingRepository> accountingRepositoryProvider,
      Provider<CalibrationManager> calibrationManagerProvider,
      Provider<ReportGenerator> reportGeneratorProvider, Provider<TripDao> tripDaoProvider,
      Provider<SupportedSensorDao> supportedSensorDaoProvider,
      Provider<VehicleDao> vehicleDaoProvider) {
    return new MainViewModel_Factory(appContextProvider, bluetoothManagerProvider, ecuSessionManagerProvider, sensorRepositoryProvider, tripManagerProvider, accountingRepositoryProvider, calibrationManagerProvider, reportGeneratorProvider, tripDaoProvider, supportedSensorDaoProvider, vehicleDaoProvider);
  }

  public static MainViewModel newInstance(Context appContext,
      BluetoothAdapterManager bluetoothManager, EcuSessionManager ecuSessionManager,
      SensorRepository sensorRepository, TripManager tripManager,
      AccountingRepository accountingRepository, CalibrationManager calibrationManager,
      ReportGenerator reportGenerator, TripDao tripDao, SupportedSensorDao supportedSensorDao,
      VehicleDao vehicleDao) {
    return new MainViewModel(appContext, bluetoothManager, ecuSessionManager, sensorRepository, tripManager, accountingRepository, calibrationManager, reportGenerator, tripDao, supportedSensorDao, vehicleDao);
  }
}
