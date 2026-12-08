package com.mirafuel.ledger.sensors;

import com.mirafuel.ledger.database.dao.SensorReadingDao;
import com.mirafuel.ledger.database.dao.SupportedSensorDao;
import com.mirafuel.ledger.ecu.EcuSessionManager;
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
public final class SensorRepository_Factory implements Factory<SensorRepository> {
  private final Provider<EcuSessionManager> ecuSessionManagerProvider;

  private final Provider<SensorReadingDao> sensorReadingDaoProvider;

  private final Provider<SupportedSensorDao> supportedSensorDaoProvider;

  public SensorRepository_Factory(Provider<EcuSessionManager> ecuSessionManagerProvider,
      Provider<SensorReadingDao> sensorReadingDaoProvider,
      Provider<SupportedSensorDao> supportedSensorDaoProvider) {
    this.ecuSessionManagerProvider = ecuSessionManagerProvider;
    this.sensorReadingDaoProvider = sensorReadingDaoProvider;
    this.supportedSensorDaoProvider = supportedSensorDaoProvider;
  }

  @Override
  public SensorRepository get() {
    return newInstance(ecuSessionManagerProvider.get(), sensorReadingDaoProvider.get(), supportedSensorDaoProvider.get());
  }

  public static SensorRepository_Factory create(
      Provider<EcuSessionManager> ecuSessionManagerProvider,
      Provider<SensorReadingDao> sensorReadingDaoProvider,
      Provider<SupportedSensorDao> supportedSensorDaoProvider) {
    return new SensorRepository_Factory(ecuSessionManagerProvider, sensorReadingDaoProvider, supportedSensorDaoProvider);
  }

  public static SensorRepository newInstance(EcuSessionManager ecuSessionManager,
      SensorReadingDao sensorReadingDao, SupportedSensorDao supportedSensorDao) {
    return new SensorRepository(ecuSessionManager, sensorReadingDao, supportedSensorDao);
  }
}
