package com.mirafuel.ledger.di;

import com.mirafuel.ledger.database.MiraFuelDatabase;
import com.mirafuel.ledger.database.dao.FuelCalculationDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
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
public final class AppModule_ProvideFuelCalculationDaoFactory implements Factory<FuelCalculationDao> {
  private final Provider<MiraFuelDatabase> dbProvider;

  public AppModule_ProvideFuelCalculationDaoFactory(Provider<MiraFuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public FuelCalculationDao get() {
    return provideFuelCalculationDao(dbProvider.get());
  }

  public static AppModule_ProvideFuelCalculationDaoFactory create(
      Provider<MiraFuelDatabase> dbProvider) {
    return new AppModule_ProvideFuelCalculationDaoFactory(dbProvider);
  }

  public static FuelCalculationDao provideFuelCalculationDao(MiraFuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideFuelCalculationDao(db));
  }
}
