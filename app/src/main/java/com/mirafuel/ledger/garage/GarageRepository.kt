package com.mirafuel.ledger.garage

import com.mirafuel.ledger.database.dao.DriveFeatureDao
import com.mirafuel.ledger.database.dao.ServiceRecordDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import com.mirafuel.ledger.maintenance.engine.ServiceInterval
import com.mirafuel.ledger.maintenance.engine.ServiceItem
import com.mirafuel.ledger.maintenance.engine.ServiceSchedule
import com.mirafuel.ledger.maintenance.engine.ServiceStatus
import com.mirafuel.ledger.settings.AppSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Odometer tracking and the service log / schedule. */
@Singleton
class GarageRepository @Inject constructor(
    private val tripDao: TripDao,
    private val serviceRecordDao: ServiceRecordDao,
    private val driveFeatureDao: DriveFeatureDao,
    private val settings: AppSettings
) {
    /** Odometer = last value the owner entered + km of every trip recorded since then. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeOdometer(): Flow<Double?> = settings.state.flatMapLatest { s ->
        val base = s.odometerBaseKm
        if (base == null) flowOf(null) else tripDao.observeDistanceSince(s.odometerBaseMs).map { base + it }.distinctUntilChanged()
    }

    suspend fun currentOdometer(): Double? {
        val s = settings.current
        val base = s.odometerBaseKm ?: return null
        return base + tripDao.distanceSince(s.odometerBaseMs)
    }

    fun setOdometer(km: Double) = settings.setOdometer(km)

    fun observeServiceRecords(): Flow<List<ServiceRecordEntity>> = serviceRecordDao.observeAll()

    suspend fun addServiceRecord(item: ServiceItem, timestampMs: Long, odometerKm: Double?, costPkr: Double?, notes: String?) {
        serviceRecordDao.insert(
            ServiceRecordEntity(itemKey = item.name, timestampMs = timestampMs, odometerKm = odometerKm, costPkr = costPkr, notes = notes)
        )
        // A fresh odometer reading becomes the new base if it is the newest one we have.
        if (odometerKm != null && timestampMs >= settings.current.odometerBaseMs) {
            settings.setOdometer(odometerKm, timestampMs)
        }
    }

    suspend fun deleteServiceRecord(id: Long) = serviceRecordDao.deleteById(id)

    fun setServiceInterval(item: ServiceItem, interval: ServiceInterval?) = settings.update { s ->
        val m = s.serviceOverrides.toMutableMap()
        if (interval == null) m.remove(item) else m[item] = interval
        s.copy(serviceOverrides = m)
    }

    fun observeServiceStatus(): Flow<List<ServiceStatus>> = combine(
        serviceRecordDao.observeAll(),
        observeOdometer(),
        settings.state,
        driveFeatureDao.observeAll()
    ) { records, odo, s, features ->
        val kmPerDay = if (features.size >= 2) {
            val days = (features.last().timestampMs - features.first().timestampMs) / 86_400_000.0
            if (days >= 3) features.sumOf { it.distanceKm } / days else null
        } else null
        ServiceSchedule.evaluate(records, odo, System.currentTimeMillis(), s.serviceOverrides, kmPerDay)
    }
}
