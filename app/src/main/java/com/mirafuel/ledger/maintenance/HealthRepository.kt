package com.mirafuel.ledger.maintenance

import com.mirafuel.ledger.database.dao.DriveFeatureDao
import com.mirafuel.ledger.database.dao.Mode06Dao
import com.mirafuel.ledger.database.dao.ServiceRecordDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.Mode06ResultEntity
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.maintenance.engine.DtcSummary
import com.mirafuel.ledger.maintenance.engine.HealthTrendAnalyzer
import com.mirafuel.ledger.maintenance.engine.MonitorResult
import com.mirafuel.ledger.maintenance.engine.ServiceSchedule
import com.mirafuel.ledger.maintenance.engine.VehicleHealthReport
import com.mirafuel.ledger.obd.DtcReadResult
import com.mirafuel.ledger.obd.Mode06Decoder
import com.mirafuel.ledger.obd.Mode06Test
import com.mirafuel.ledger.sensors.SensorRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

/** Report plus whether it is built from simulator trips only (demo mode). */
data class HealthState(val report: VehicleHealthReport, val fromSimulator: Boolean, val features: List<DriveFeatureEntity>)

/**
 * Builds the live [VehicleHealthReport] from every stored trip feature row, the service log
 * (baseline resets), the latest Mode 06 monitor results and the last DTC read.
 */
@Singleton
class HealthRepository @Inject constructor(
    private val driveFeatureDao: DriveFeatureDao,
    private val serviceRecordDao: ServiceRecordDao,
    private val mode06Dao: Mode06Dao,
    private val tripDao: TripDao,
    private val sensorRepository: SensorRepository
) {
    private val analyzer = HealthTrendAnalyzer()

    private val _lastDtc = MutableStateFlow<DtcReadResult?>(null)
    val lastDtc: StateFlow<DtcReadResult?> = _lastDtc.asStateFlow()

    fun observeHealth(): Flow<HealthState> = combine(
        driveFeatureDao.observeAll().distinctUntilChanged(),
        // Trips update every second while recording; only the set of simulator trips matters here.
        tripDao.observeAllTrips()
            .map { list -> list.filter { it.notes?.startsWith(SIM_TAG) == true }.map { it.id }.toSet() }
            .distinctUntilChanged(),
        serviceRecordDao.observeAll().distinctUntilChanged(),
        mode06Dao.observeLatest().distinctUntilChanged(),
        _lastDtc
    ) { features, simIds, services, mode06, dtc ->
        build(features, simIds, services, mode06, dtc)
    }.flowOn(Dispatchers.Default)

    suspend fun computeNow(): HealthState = build(
        driveFeatureDao.getAll(),
        null,
        serviceRecordDao.getAll(),
        mode06Dao.getLatest(),
        _lastDtc.value
    )

    private suspend fun build(
        features: List<DriveFeatureEntity>,
        knownSimIds: Set<Long>?,
        services: List<ServiceRecordEntity>,
        mode06: List<Mode06ResultEntity>,
        dtc: DtcReadResult?
    ): HealthState {
        val simIds = knownSimIds ?: tripDao.getSimulatedTripIds().toSet()
        val real = features.filter { it.tripId !in simIds }
        val useSim = real.isEmpty() && features.isNotEmpty()
        val used = if (useSim) features else real
        val monitors = mode06.map { MonitorResult(it.mid, it.tid, Mode06Decoder.monitorName(it.mid), it.testValue, it.passed, it.limitUsage) }
        val dtcSummary = dtc?.let {
            DtcSummary(it.confirmed.map { c -> c.code }, it.pending.map { c -> c.code }, it.permanent.map { c -> c.code }, it.milOn)
        }
        val report = analyzer.analyze(
            features = used,
            resetPoints = ServiceSchedule.resetPoints(services),
            monitors = monitors,
            dtcs = dtcSummary
        )
        return HealthState(report, useSim, used)
    }

    suspend fun readDtcs(): Result<DtcReadResult> =
        sensorRepository.readDtcs().onSuccess { _lastDtc.value = it }

    suspend fun clearDtcs(): Result<Unit> = sensorRepository.clearDtcs().onSuccess {
        sensorRepository.readDtcs().onSuccess { _lastDtc.value = it }
    }

    /** Reads Mode 06 and stores the results so margins can be trended over time. */
    suspend fun readAndStoreMode06(odometerKm: Double?): Result<List<Mode06Test>> =
        sensorRepository.readMode06().onSuccess { tests ->
            if (tests.isNotEmpty()) {
                val now = System.currentTimeMillis()
                mode06Dao.insertAll(tests.map {
                    Mode06ResultEntity(
                        timestampMs = now, odometerKm = odometerKm, mid = it.mid, tid = it.tid, uasid = it.uasid,
                        testValue = it.value, minLimit = it.min, maxLimit = it.max, unit = it.unit,
                        passed = it.passed, limitUsage = it.limitUsage, ecuAddress = it.ecuAddress
                    )
                })
            }
        }

    fun observeLatestMode06(): Flow<List<Mode06ResultEntity>> = mode06Dao.observeLatest()

    companion object {
        /** Trips recorded against the simulator carry this prefix in `notes`. */
        const val SIM_TAG = "SIM"
    }
}
