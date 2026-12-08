package com.mirafuel.ledger.bluetooth;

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
public final class BluetoothAdapterManager_Factory implements Factory<BluetoothAdapterManager> {
  private final Provider<Context> contextProvider;

  public BluetoothAdapterManager_Factory(Provider<Context> contextProvider) {
    this.contextProvider = contextProvider;
  }

  @Override
  public BluetoothAdapterManager get() {
    return newInstance(contextProvider.get());
  }

  public static BluetoothAdapterManager_Factory create(Provider<Context> contextProvider) {
    return new BluetoothAdapterManager_Factory(contextProvider);
  }

  public static BluetoothAdapterManager newInstance(Context context) {
    return new BluetoothAdapterManager(context);
  }
}
