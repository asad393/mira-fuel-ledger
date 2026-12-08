package com.mirafuel.ledger.di;

import com.mirafuel.ledger.database.MiraFuelDatabase;
import com.mirafuel.ledger.database.dao.TripSegmentDao;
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
public final class AppModule_ProvideTripSegmentDaoFactory implements Factory<TripSegmentDao> {
  private final Provider<MiraFuelDatabase> dbProvider;

  public AppModule_ProvideTripSegmentDaoFactory(Provider<MiraFuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public TripSegmentDao get() {
    return provideTripSegmentDao(dbProvider.get());
  }

  public static AppModule_ProvideTripSegmentDaoFactory create(
      Provider<MiraFuelDatabase> dbProvider) {
    return new AppModule_ProvideTripSegmentDaoFactory(dbProvider);
  }

  public static TripSegmentDao provideTripSegmentDao(MiraFuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideTripSegmentDao(db));
  }
}
