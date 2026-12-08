package com.mirafuel.ledger.di;

import com.mirafuel.ledger.database.MiraFuelDatabase;
import com.mirafuel.ledger.database.dao.SensorReadingDao;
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
public final class AppModule_ProvideSensorReadingDaoFactory implements Factory<SensorReadingDao> {
  private final Provider<MiraFuelDatabase> dbProvider;

  public AppModule_ProvideSensorReadingDaoFactory(Provider<MiraFuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public SensorReadingDao get() {
    return provideSensorReadingDao(dbProvider.get());
  }

  public static AppModule_ProvideSensorReadingDaoFactory create(
      Provider<MiraFuelDatabase> dbProvider) {
    return new AppModule_ProvideSensorReadingDaoFactory(dbProvider);
  }

  public static SensorReadingDao provideSensorReadingDao(MiraFuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideSensorReadingDao(db));
  }
}
