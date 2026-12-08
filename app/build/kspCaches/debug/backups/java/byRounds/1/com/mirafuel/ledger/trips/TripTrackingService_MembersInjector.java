package com.mirafuel.ledger.trips;

import com.mirafuel.ledger.gps.GpsTracker;
import com.mirafuel.ledger.sensors.SensorRepository;
import dagger.MembersInjector;
import dagger.internal.DaggerGenerated;
import dagger.internal.InjectedFieldSignature;
import dagger.internal.QualifierMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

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
public final class TripTrackingService_MembersInjector implements MembersInjector<TripTrackingService> {
  private final Provider<TripManager> tripManagerProvider;

  private final Provider<SensorRepository> sensorRepositoryProvider;

  private final Provider<GpsTracker> gpsTrackerProvider;

  public TripTrackingService_MembersInjector(Provider<TripManager> tripManagerProvider,
      Provider<SensorRepository> sensorRepositoryProvider,
      Provider<GpsTracker> gpsTrackerProvider) {
    this.tripManagerProvider = tripManagerProvider;
    this.sensorRepositoryProvider = sensorRepositoryProvider;
    this.gpsTrackerProvider = gpsTrackerProvider;
  }

  public static MembersInjector<TripTrackingService> create(
      Provider<TripManager> tripManagerProvider,
      Provider<SensorRepository> sensorRepositoryProvider,
      Provider<GpsTracker> gpsTrackerProvider) {
    return new TripTrackingService_MembersInjector(tripManagerProvider, sensorRepositoryProvider, gpsTrackerProvider);
  }

  @Override
  public void injectMembers(TripTrackingService instance) {
    injectTripManager(instance, tripManagerProvider.get());
    injectSensorRepository(instance, sensorRepositoryProvider.get());
    injectGpsTracker(instance, gpsTrackerProvider.get());
  }

  @InjectedFieldSignature("com.mirafuel.ledger.trips.TripTrackingService.tripManager")
  public static void injectTripManager(TripTrackingService instance, TripManager tripManager) {
    instance.tripManager = tripManager;
  }

  @InjectedFieldSignature("com.mirafuel.ledger.trips.TripTrackingService.sensorRepository")
  public static void injectSensorRepository(TripTrackingService instance,
      SensorRepository sensorRepository) {
    instance.sensorRepository = sensorRepository;
  }

  @InjectedFieldSignature("com.mirafuel.ledger.trips.TripTrackingService.gpsTracker")
  public static void injectGpsTracker(TripTrackingService instance, GpsTracker gpsTracker) {
    instance.gpsTracker = gpsTracker;
  }
}
