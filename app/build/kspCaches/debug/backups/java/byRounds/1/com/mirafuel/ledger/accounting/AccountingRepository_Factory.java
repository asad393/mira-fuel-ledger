package com.mirafuel.ledger.accounting;

import com.mirafuel.ledger.database.dao.FuelPriceDao;
import com.mirafuel.ledger.database.dao.MonthlySettlementDao;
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
public final class AccountingRepository_Factory implements Factory<AccountingRepository> {
  private final Provider<TripDao> tripDaoProvider;

  private final Provider<FuelPriceDao> fuelPriceDaoProvider;

  private final Provider<MonthlySettlementDao> settlementDaoProvider;

  public AccountingRepository_Factory(Provider<TripDao> tripDaoProvider,
      Provider<FuelPriceDao> fuelPriceDaoProvider,
      Provider<MonthlySettlementDao> settlementDaoProvider) {
    this.tripDaoProvider = tripDaoProvider;
    this.fuelPriceDaoProvider = fuelPriceDaoProvider;
    this.settlementDaoProvider = settlementDaoProvider;
  }

  @Override
  public AccountingRepository get() {
    return newInstance(tripDaoProvider.get(), fuelPriceDaoProvider.get(), settlementDaoProvider.get());
  }

  public static AccountingRepository_Factory create(Provider<TripDao> tripDaoProvider,
      Provider<FuelPriceDao> fuelPriceDaoProvider,
      Provider<MonthlySettlementDao> settlementDaoProvider) {
    return new AccountingRepository_Factory(tripDaoProvider, fuelPriceDaoProvider, settlementDaoProvider);
  }

  public static AccountingRepository newInstance(TripDao tripDao, FuelPriceDao fuelPriceDao,
      MonthlySettlementDao settlementDao) {
    return new AccountingRepository(tripDao, fuelPriceDao, settlementDao);
  }
}
