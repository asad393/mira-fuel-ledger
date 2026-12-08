package com.mirafuel.ledger.di;

import com.mirafuel.ledger.database.MiraFuelDatabase;
import com.mirafuel.ledger.database.dao.MonthlySettlementDao;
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
public final class AppModule_ProvideMonthlySettlementDaoFactory implements Factory<MonthlySettlementDao> {
  private final Provider<MiraFuelDatabase> dbProvider;

  public AppModule_ProvideMonthlySettlementDaoFactory(Provider<MiraFuelDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public MonthlySettlementDao get() {
    return provideMonthlySettlementDao(dbProvider.get());
  }

  public static AppModule_ProvideMonthlySettlementDaoFactory create(
      Provider<MiraFuelDatabase> dbProvider) {
    return new AppModule_ProvideMonthlySettlementDaoFactory(dbProvider);
  }

  public static MonthlySettlementDao provideMonthlySettlementDao(MiraFuelDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideMonthlySettlementDao(db));
  }
}
