package com.mirafuel.ledger.reports;

import android.content.Context;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class ReportGenerator_Factory implements Factory<ReportGenerator> {
  private final Provider<Context> contextProvider;

  public ReportGenerator_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public ReportGenerator get() {
    return newInstance(contextProvider.get());
  }

  public static ReportGenerator_Factory create(Provider<Context> contextProvider) {
    return new ReportGenerator_Factory(contextProvider);
  }

  public static ReportGenerator newInstance(Context context) {
    return new ReportGenerator(context);
  }
}
