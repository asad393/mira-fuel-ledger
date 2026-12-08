package com.mirafuel.ledger.calibration;

import com.mirafuel.ledger.database.dao.CalibrationDao;
import com.mirafuel.ledger.database.dao.TripDao;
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
public final class CalibrationManager_Factory implements Factory<CalibrationManager> {
  private final Provider<CalibrationDao> calibrationDaoProvider;

  private final Provider<TripDao> tripDaoProvider;

  public CalibrationManager_Factory(Provider<CalibrationDao> calibrationDaoProvider,
      Provider<TripDao> tripDaoProvider) {
    this.calibrationDaoProvider = calibrationDaoProvider;
    this.tripDaoProvider = tripDaoProvider;
  }

  @Override
  public CalibrationManager get() {
    return newInstance(calibrationDaoProvider.get(), tripDaoProvider.get());
  }

  public static CalibrationManager_Factory create(Provider<CalibrationDao> calibrationDaoProvider,
      Provider<TripDao> tripDaoProvider) {
    return new CalibrationManager_Factory(calibrationDaoProvider, tripDaoProvider);
  }

  public static CalibrationManager newInstance(CalibrationDao calibrationDao, TripDao tripDao) {
    return new CalibrationManager(calibrationDao, tripDao);
  }
}
