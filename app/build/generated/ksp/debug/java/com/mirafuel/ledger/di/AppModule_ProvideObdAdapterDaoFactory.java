package com.mirafuel.ledger.di;

import com.mirafuel.ledger.database.MiraFuelDatabase;
import com.mirafuel.ledger.database.dao.ObdAdapterDao;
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
public final class AppModule_ProvideObdAdapterDaoFactory implements Factory<ObdAdapterDao> {
  private final Provider<MiraFuelDatabase> dbProvider;

  public AppModule_ProvideObdAdapterDaoFactory(Provider<MiraFuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public ObdAdapterDao get() {
    return provideObdAdapterDao(dbProvider.get());
  }

  public static AppModule_ProvideObdAdapterDaoFactory create(
      Provider<MiraFuelDatabase> dbProvider) {
    return new AppModule_ProvideObdAdapterDaoFactory(dbProvider);
  }

  public static ObdAdapterDao provideObdAdapterDao(MiraFuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideObdAdapterDao(db));
  }
}
