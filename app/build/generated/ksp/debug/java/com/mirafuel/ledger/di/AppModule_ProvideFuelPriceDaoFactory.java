package com.mirafuel.ledger.di;

import com.mirafuel.ledger.database.MiraFuelDatabase;
import com.mirafuel.ledger.database.dao.FuelPriceDao;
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
public final class AppModule_ProvideFuelPriceDaoFactory implements Factory<FuelPriceDao> {
  private final Provider<MiraFuelDatabase> dbProvider;

  public AppModule_ProvideFuelPriceDaoFactory(Provider<MiraFuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public FuelPriceDao get() {
    return provideFuelPriceDao(dbProvider.get());
  }

  public static AppModule_ProvideFuelPriceDaoFactory create(Provider<MiraFuelDatabase> dbProvider) {
    return new AppModule_ProvideFuelPriceDaoFactory(dbProvider);
  }

  public static FuelPriceDao provideFuelPriceDao(MiraFuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideFuelPriceDao(db));
  }
}
