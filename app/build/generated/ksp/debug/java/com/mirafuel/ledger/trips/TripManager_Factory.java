package com.mirafuel.ledger.trips;

import com.mirafuel.ledger.database.dao.CalibrationDao;
import com.mirafuel.ledger.database.dao.FuelCalculationDao;
import com.mirafuel.ledger.database.dao.FuelPriceDao;
import com.mirafuel.ledger.database.dao.TripDao;
import com.mirafuel.ledger.database.dao.TripSegmentDao;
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
public final class TripManager_Factory implements Factory<TripManager> {
  private final Provider<TripDao> tripDaoProvider;

  private final Provider<TripSegmentDao> segmentDaoProvider;

  private final Provider<FuelCalculationDao> fuelCalcDaoProvider;

  private final Provider<FuelPriceDao> fuelPriceDaoProvider;

  private final Provider<CalibrationDao> calibrationDaoProvider;

  public TripManager_Factory(Provider<TripDao> tripDaoProvider,
      Provider<TripSegmentDao> segmentDaoProvider, Provider<FuelCalculationDao> fuelCalcDaoProvider,
      Provider<FuelPriceDao> fuelPriceDaoProvider,
      Provider<CalibrationDao> calibrationDaoProvider) {
    this.tripDaoProvider = tripDaoProvider;
    this.segmentDaoProvider = segmentDaoProvider;
    this.fuelCalcDaoProvider = fuelCalcDaoProvider;
    this.fuelPriceDaoProvider = fuelPriceDaoProvider;
    this.calibrationDaoProvider = calibrationDaoProvider;
  }

  @Override
  public TripManager get() {
    return newInstance(tripDaoProvider.get(), segmentDaoProvider.get(), fuelCalcDaoProvider.get(), fuelPriceDaoProvider.get(), calibrationDaoProvider.get());
  }

  public static TripManager_Factory create(Provider<TripDao> tripDaoProvider,
      Provider<TripSegmentDao> segmentDaoProvider, Provider<FuelCalculationDao> fuelCalcDaoProvider,
      Provider<FuelPriceDao> fuelPriceDaoProvider,
      Provider<CalibrationDao> calibrationDaoProvider) {
    return new TripManager_Factory(tripDaoProvider, segmentDaoProvider, fuelCalcDaoProvider, fuelPriceDaoProvider, calibrationDaoProvider);
  }

  public static TripManager newInstance(TripDao tripDao, TripSegmentDao segmentDao,
      FuelCalculationDao fuelCalcDao, FuelPriceDao fuelPriceDao, CalibrationDao calibrationDao) {
    return new TripManager(tripDao, segmentDao, fuelCalcDao, fuelPriceDao, calibrationDao);
  }
}
