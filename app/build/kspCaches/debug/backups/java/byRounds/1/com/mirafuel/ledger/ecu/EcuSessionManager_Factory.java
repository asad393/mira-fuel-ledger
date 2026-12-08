package com.mirafuel.ledger.ecu;

import com.mirafuel.ledger.bluetooth.BluetoothAdapterManager;
import com.mirafuel.ledger.database.dao.SupportedSensorDao;
import com.mirafuel.ledger.database.dao.VehicleDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata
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
public final class EcuSessionManager_Factory implements Factory<EcuSessionManager> {
  private final Provider<BluetoothAdapterManager> bluetoothManagerProvider;

  private final Provider<VehicleDao> vehicleDaoProvider;

  private final Provider<SupportedSensorDao> supportedSensorDaoProvider;

  public EcuSessionManager_Factory(Provider<BluetoothAdapterManager> bluetoothManagerProvider,
      Provider<VehicleDao> vehicleDaoProvider,
      Provider<SupportedSensorDao> supportedSensorDaoProvider) {
    this.bluetoothManagerProvider = bluetoothManagerProvider;
    this.vehicleDaoProvider = vehicleDaoProvider;
    this.supportedSensorDaoProvider = supportedSensorDaoProvider;
  }

  @Override
  public EcuSessionManager get() {
    return newInstance(bluetoothManagerProvider.get(), vehicleDaoProvider.get(), supportedSensorDaoProvider.get());
  }

  public static EcuSessionManager_Factory create(
      Provider<BluetoothAdapterManager> bluetoothManagerProvider,
      Provider<VehicleDao> vehicleDaoProvider,
      Provider<SupportedSensorDao> supportedSensorDaoProvider) {
    return new EcuSessionManager_Factory(bluetoothManagerProvider, vehicleDaoProvider, supportedSensorDaoProvider);
  }

  public static EcuSessionManager newInstance(BluetoothAdapterManager bluetoothManager,
      VehicleDao vehicleDao, SupportedSensorDao supportedSensorDao) {
    return new EcuSessionManager(bluetoothManager, vehicleDao, supportedSensorDao);
  }
}
