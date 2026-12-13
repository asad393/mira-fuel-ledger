package com.mirafuel.ledger.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mirafuel.ledger.accounting.AccountingEngine
import com.mirafuel.ledger.accounting.AccountingRepository
import com.mirafuel.ledger.accounting.LedgerSummary
import com.mirafuel.ledger.backup.BackupManager
import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.bluetooth.DiscoveredAdapter
import com.mirafuel.ledger.bluetooth.ObdConnectionManager
import com.mirafuel.ledger.calibration.CalibrationManager
import com.mirafuel.ledger.database.dao.DriveFeatureDao
import com.mirafuel.ledger.database.dao.FuelCalculationDao
import com.mirafuel.ledger.database.dao.SensorReadingDao
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.dao.TripSegmentDao
import com.mirafuel.ledger.database.entity.BluetoothTransportType
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.FuelPriceEntity
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import com.mirafuel.ledger.database.entity.Mode06ResultEntity
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.database.entity.TripSegmentEntity
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.garage.GarageRepository
import com.mirafuel.ledger.ledger.SettlementText
import com.mirafuel.ledger.maintenance.HealthRepository
import com.mirafuel.ledger.maintenance.HealthState
import com.mirafuel.ledger.maintenance.MaintenanceRepository
import com.mirafuel.ledger.maintenance.PostTripAnalyzer
import com.mirafuel.ledger.maintenance.engine.ServiceInterval
import com.mirafuel.ledger.maintenance.engine.ServiceItem
import com.mirafuel.ledger.maintenance.engine.ServiceStatus
import com.mirafuel.ledger.maintenance.engine.VehicleHealthReport
import com.mirafuel.ledger.obd.DtcReadResult
import com.mirafuel.ledger.obd.ProbedSensorRecord
import com.mirafuel.ledger.obd.SimulatedElm327Transport
import com.mirafuel.ledger.reports.GeneratedReport
import com.mirafuel.ledger.reports.ReportGenerator
import com.mirafuel.ledger.reports.ReportPeriod
import com.mirafuel.ledger.sensors.LivePoint
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import com.mirafuel.ledger.sensors.SensorRepository
import com.mirafuel.ledger.settings.AppSettings
import com.mirafuel.ledger.settings.Settings
import com.mirafuel.ledger.trips.ActiveTripState
import com.mirafuel.ledger.trips.TripManager
import com.mirafuel.ledger.trips.TripTrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Calendar
import javax.inject.Inject

/** Everything the trip-detail screen shows, loaded on demand. */
data class TripDetail(
    val trip: TripEntity,
    val segments: List<TripSegmentEntity>,
    val features: DriveFeatureEntity?,
    val speed: List<Double>,
    val rpm: List<Double>,
    val fuelRate: List<Double>,
    val coolant: List<Double>,
    val voltage: List<Double>
)

data class MonthKey(val year: Int, val month: Int) {
    fun prev() = if (month == 1) MonthKey(year - 1, 12) else MonthKey(year, month - 1)
    fun next() = if (month == 12) MonthKey(year + 1, 1) else MonthKey(year, month + 1)

    companion object {
        fun now(): MonthKey = Calendar.getInstance().let { MonthKey(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1) }
    }
}

data class MonthLedger(
    val key: MonthKey,
    val summary: LedgerSummary,
    val trips: List<TripEntity>,
    val settlement: MonthlySettlementEntity?
) {
    val paid: Double get() = settlement?.amountPaidByFriendPkr ?: 0.0
    val balance: Double get() = AccountingEngine.roundPkr(summary.friendSharePkr - paid)
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val connection: ObdConnectionManager,
    private val sensorRepository: SensorRepository,
    private val tripManager: TripManager,
    private val accountingRepository: AccountingRepository,
    private val calibrationManager: CalibrationManager,
    private val reportGenerator: ReportGenerator,
    private val maintenanceRepository: MaintenanceRepository,
    private val healthRepository: HealthRepository,
    private val postTripAnalyzer: PostTripAnalyzer,
    private val garageRepository: GarageRepository,
    private val backupManager: BackupManager,
    private val appSettings: AppSettings,
    private val tripDao: TripDao,
    private val segmentDao: TripSegmentDao,
    private val fuelCalcDao: FuelCalculationDao,
    private val sensorReadingDao: SensorReadingDao,
    private val driveFeatureDao: DriveFeatureDao,
    private val supportedSensorDao: SupportedSensorDao
) : ViewModel() {

    private fun <T> kotlinx.coroutines.flow.Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    // ---------------------------------------------------------------- live
    val connectionState: StateFlow<BluetoothConnectionState> = connection.connectionState
    val ecuStatus: StateFlow<EcuStatus> = connection.ecuStatus
    val liveSensors: StateFlow<LiveSensorSnapshot> = sensorRepository.liveSnapshot
    val liveHistory: StateFlow<Map<String, List<LivePoint>>> = sensorRepository.liveHistory
    val activeTrip: StateFlow<ActiveTripState> = tripManager.activeState
    val settings: StateFlow<Settings> = appSettings.state

    // ---------------------------------------------------------------- data
    val trips: StateFlow<List<TripEntity>> = tripDao.observeAllTrips().state(emptyList())
    val latestFuelPrice: StateFlow<FuelPriceEntity?> = accountingRepository.observeLatestFuelPrice().state(null)
    val priceHistory: StateFlow<List<FuelPriceEntity>> = accountingRepository.observePriceHistory().state(emptyList())
    val settlements: StateFlow<List<MonthlySettlementEntity>> = accountingRepository.observeSettlements().state(emptyList())
    val supportedSensors: StateFlow<List<SupportedSensorEntity>> = supportedSensorDao.observeForVehicle(1L).state(emptyList())
    val loggedReadingsCount: StateFlow<Int> = sensorRepository.observeLoggedReadingsCount().state(0)
    val recentReadings: StateFlow<List<SensorReadingEntity>> = sensorRepository.observeRecentNumericReadings(2000).state(emptyList())
    val calibrationProfile: StateFlow<CalibrationProfileEntity?> = calibrationManager.observeLatestProfile().state(null)
    val fillUps: StateFlow<List<FillUpRecordEntity>> = calibrationManager.observeFillUps().state(emptyList())
    val maintenanceSnapshots: StateFlow<List<MaintenanceSnapshotEntity>> = maintenanceRepository.observeSnapshots().state(emptyList())
    val health: StateFlow<HealthState> = healthRepository.observeHealth()
        .state(HealthState(VehicleHealthReport.empty(), false, emptyList()))
    val lastDtc: StateFlow<DtcReadResult?> = healthRepository.lastDtc
    val mode06: StateFlow<List<Mode06ResultEntity>> = healthRepository.observeLatestMode06().state(emptyList())
    val odometer: StateFlow<Double?> = garageRepository.observeOdometer().state(null)
    val serviceStatus: StateFlow<List<ServiceStatus>> = garageRepository.observeServiceStatus().state(emptyList())
    val serviceRecords: StateFlow<List<ServiceRecordEntity>> = garageRepository.observeServiceRecords().state(emptyList())

    // ---------------------------------------------------------------- ledger month
    private val _ledgerMonth = MutableStateFlow(MonthKey.now())
    val ledgerMonth: StateFlow<MonthKey> = _ledgerMonth.asStateFlow()
    private val settlementRefresh = MutableStateFlow(0)

    val monthLedger: StateFlow<MonthLedger?> = combine(_ledgerMonth, settlements, settlementRefresh) { k, s, _ -> k to s }
        .flatMapLatest { (key, all) ->
            accountingRepository.observeMonthTrips(key.year, key.month).map { list ->
                MonthLedger(key, AccountingEngine.calculateSummary(list), list, all.firstOrNull { it.year == key.year && it.month == key.month })
            }
        }.state(null)

    fun previousMonth() { _ledgerMonth.value = _ledgerMonth.value.prev() }
    fun nextMonth() { _ledgerMonth.value = _ledgerMonth.value.next() }

    // ---------------------------------------------------------------- misc UI state
    private val _pairedAdapters = MutableStateFlow<List<DiscoveredAdapter>>(emptyList())
    val pairedAdapters: StateFlow<List<DiscoveredAdapter>> = _pairedAdapters.asStateFlow()

    private val _probedSensors = MutableStateFlow<List<ProbedSensorRecord>>(emptyList())
    val probedSensors: StateFlow<List<ProbedSensorRecord>> = _probedSensors.asStateFlow()

    private val _tripDetail = MutableStateFlow<TripDetail?>(null)
    val tripDetail: StateFlow<TripDetail?> = _tripDetail.asStateFlow()

    private val _obdLitresSinceFill = MutableStateFlow(0.0)
    val obdLitresSinceFill: StateFlow<Double> = _obdLitresSinceFill.asStateFlow()

    private val _busy = MutableStateFlow<String?>(null)
    val busy: StateFlow<String?> = _busy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            tripManager.recoverActiveTripIfAny()
            refreshPairedAdapters()
            refreshObdLitresSinceFill()
            // One-off after upgrading from v1.3: build health features from existing raw logs.
            withContext(Dispatchers.IO) {
                if (driveFeatureDao.getAll().isEmpty()) {
                    val n = postTripAnalyzer.backfillMissing()
                    if (n > 0) _statusBanner.value = "Analysed $n past trips for predictive maintenance"
                }
            }
        }
    }

    // ---------------------------------------------------------------- live polling outside trips
    private var livePollJob: kotlinx.coroutines.Job? = null

    /**
     * While a screen that shows live data is visible and no trip is recording (the trip
     * service polls during trips), poll the ECU here so gauges and sensor charts stay live.
     */
    fun setLivePolling(wanted: Boolean) {
        if (!wanted) { livePollJob?.cancel(); livePollJob = null; return }
        if (livePollJob?.isActive == true) return
        livePollJob = viewModelScope.launch(Dispatchers.IO) {
            while (true) {
                if (!activeTrip.value.isRecording && ecuStatus.value is EcuStatus.Ready) {
                    try { sensorRepository.pollOnce(tripId = null) } catch (_: Exception) {}
                }
                kotlinx.coroutines.delay(1500L)
            }
        }
    }

    private fun banner(msg: String) { _statusBanner.value = msg }
    fun clearBanner() { _statusBanner.value = null }

    private fun busy(label: String?, block: suspend () -> Unit) {
        viewModelScope.launch {
            _busy.value = label
            try { block() } finally { _busy.value = null }
        }
    }

    // ---------------------------------------------------------------- connection
    fun refreshPairedAdapters() {
        _pairedAdapters.value = connection.listPaired()
    }

    fun connectAdapter(adapter: DiscoveredAdapter) = busy("Connecting to ${adapter.name}…") {
        val r = connection.connect(adapter)
        banner(r.fold({ it }, { "Connection failed: ${it.message}" }))
    }

    fun connectSimulator(scenario: SimulatedElm327Transport.Scenario) = busy("Starting simulator…") {
        val r = connection.connectSimulator(scenario)
        banner(r.fold({ it }, { "Simulator error: ${it.message}" }))
    }

    fun disconnectObd() = viewModelScope.launch {
        connection.disconnect()
        banner("OBD disconnected")
    }

    fun reconnectLast() = busy("Reconnecting…") {
        val ok = connection.ensureConnected(minIntervalMs = 0L)
        banner(if (ok) "Reconnected" else "Could not reach the adapter. Is the ignition on?")
    }

    // ---------------------------------------------------------------- trips
    fun startTrip(category: TripCategory) = viewModelScope.launch {
        val simulated = (connectionState.value as? BluetoothConnectionState.Connected)?.transportType == BluetoothTransportType.SIMULATED
        tripManager.startTrip(category, tripEndDelaySeconds = appSettings.current.autoEndDelaySec, simulated = simulated)
        TripTrackingService.startService(appContext)
        if (ecuStatus.value !is EcuStatus.Ready) {
            banner(if (appSettings.current.lastAdapterMac != null) "Trip started — reconnecting to OBD in the background" else "Trip started with GPS only. Connect the OBD adapter in Garage for fuel data.")
        }
    }

    fun pauseTrip() = viewModelScope.launch { tripManager.pauseTrip() }
    fun resumeTrip() = viewModelScope.launch { tripManager.resumeTrip() }

    fun endTrip() = viewModelScope.launch {
        val saved = tripManager.endTrip("Ended by user")
        TripTrackingService.stopService(appContext)
        banner(if (saved != null) "Trip saved: ${Fmt.km(saved.distanceKm)} · ${Fmt.rs(saved.fuelExpensePkr)}" else tripManager.activeState.value.statusMessage)
    }

    fun correctTrip(tripId: Long, category: TripCategory, fuelL: Double?, distKm: Double?, note: String) = viewModelScope.launch {
        tripManager.updateTripClassificationAndCorrection(tripId, category, fuelL, distKm, note)
        if (_tripDetail.value?.trip?.id == tripId) openTrip(tripId)
        banner("Trip updated")
    }

    fun splitTrip(tripId: Long, fraction: Double, secondCategory: TripCategory) = viewModelScope.launch {
        tripManager.splitTrip(tripId, fraction, secondCategory)
        closeTrip()
        banner("Trip split in two")
    }

    fun mergeTrips(id1: Long, id2: Long, category: TripCategory) = viewModelScope.launch {
        tripManager.mergeTrips(id1, id2, category)
        banner("Trips merged")
    }

    fun deleteTrip(tripId: Long) = viewModelScope.launch {
        tripManager.deleteTrip(tripId)
        closeTrip()
        banner("Trip deleted")
    }

    fun deleteSimulatedTrips() = viewModelScope.launch {
        val n = tripManager.deleteSimulatedTrips()
        banner(if (n == 0) "No simulator trips to delete" else "Deleted $n simulator trip(s)")
    }

    fun openTrip(tripId: Long) = viewModelScope.launch {
        val trip = tripDao.getById(tripId) ?: return@launch
        val detail = withContext(Dispatchers.IO) {
            val series = sensorReadingDao.getTripSeries(tripId, listOf("010D", "010C", "0105", "0142"))
            fun pick(pid: String) = downsample(series.filter { it.pid == pid }.mapNotNull { it.parsedValue }, 240)
            TripDetail(
                trip = trip,
                segments = segmentDao.getSegmentsForTrip(tripId),
                features = driveFeatureDao.getForTrip(tripId),
                speed = pick("010D"),
                rpm = pick("010C"),
                fuelRate = downsample(fuelCalcDao.getForTrip(tripId).map { it.instantaneousFuelRateLph }, 240),
                coolant = pick("0105"),
                voltage = pick("0142")
            )
        }
        _tripDetail.value = detail
    }

    fun closeTrip() { _tripDetail.value = null }

    private fun downsample(xs: List<Double>, maxPoints: Int): List<Double> {
        if (xs.size <= maxPoints) return xs
        val bucket = xs.size.toDouble() / maxPoints
        return (0 until maxPoints).map { i ->
            val from = (i * bucket).toInt()
            val to = ((i + 1) * bucket).toInt().coerceAtMost(xs.size).coerceAtLeast(from + 1)
            xs.subList(from, to).average()
        }
    }

    fun reanalyzeTrip(tripId: Long) = busy("Re-analysing trip…") {
        val f = withContext(Dispatchers.IO) { postTripAnalyzer.analyzeTrip(tripId) }
        banner(if (f != null) "Health features rebuilt" else "No raw sensor data kept for this trip")
        if (_tripDetail.value?.trip?.id == tripId) openTrip(tripId)
    }

    // ---------------------------------------------------------------- ledger
    fun updatePetrolPrice(pricePkr: Double) = viewModelScope.launch {
        if (pricePkr <= 0) return@launch
        accountingRepository.updatePetrolPrice(pricePkr, "Manual update")
        banner("Petrol price set to ${Fmt.rs(pricePkr, true)}/L — applies to new trips")
    }

    fun recordFriendPayment(amountPkr: Double) = viewModelScope.launch {
        val k = _ledgerMonth.value
        val existing = accountingRepository.settlementFor(k.year, k.month)?.amountPaidByFriendPkr ?: 0.0
        accountingRepository.computeAndSaveMonthlySettlement(k.year, k.month, existing + amountPkr)
        settlementRefresh.value++
        banner("Recorded ${Fmt.rs(amountPkr)} from ${appSettings.current.friendName}")
    }

    fun resetFriendPayments() = viewModelScope.launch {
        val k = _ledgerMonth.value
        accountingRepository.computeAndSaveMonthlySettlement(k.year, k.month, 0.0)
        settlementRefresh.value++
    }

    fun shareSettlement() {
        val m = monthLedger.value ?: return
        val text = SettlementText.build(appSettings.current.friendName, Fmt.monthYear(m.key.year, m.key.month), m.trips, m.paid)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        appContext.startActivity(Intent.createChooser(send, "Send settlement").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun buildReport(period: ReportPeriod): GeneratedReport = reportGenerator.buildReport(period, trips.value)

    fun exportAndShareReport(period: ReportPeriod, asExcel: Boolean) = busy("Preparing export…") {
        val report = buildReport(period)
        val file = withContext(Dispatchers.IO) { if (asExcel) reportGenerator.exportXlsx(report) else reportGenerator.exportCsv(report) }
        shareFile(file, if (asExcel) "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" else "text/csv", "Export Mira Fuel Report")
    }

    // ---------------------------------------------------------------- health & diagnostics
    fun readDtcs() = busy("Reading trouble codes…") {
        healthRepository.readDtcs().fold(
            { banner(if (it.allCodes.isEmpty()) "No trouble codes (MIL ${if (it.milOn) "ON" else "off"})" else "Found ${it.allCodes.size} code(s)") },
            { banner("DTC read failed: ${it.message}") }
        )
    }

    fun clearDtcs() = busy("Clearing codes…") {
        healthRepository.clearDtcs().fold({ banner("Codes cleared. Readiness monitors will re-run over the next drives.") }, { banner("Clear failed: ${it.message}") })
    }

    fun readMode06() = busy("Reading ECU self-tests (Mode 06)…") {
        healthRepository.readAndStoreMode06(odometer.value).fold(
            { banner(if (it.isEmpty()) "ECU returned no Mode 06 results" else "Read ${it.size} ECU self-test results") },
            { banner(it.message ?: "Mode 06 not available") }
        )
    }

    fun runFullSensorDiscovery() = busy("Probing every ECU sensor…") {
        sensorRepository.runFullSensorDiscoveryAndLog().fold(
            { list -> _probedSensors.value = list; banner("Discovered ${list.count { it.success }}/${list.size} sensors") },
            { banner("Discovery failed: ${it.message}") }
        )
    }

    fun rebuildHealthHistory() = busy("Rebuilding health history…") {
        val n = withContext(Dispatchers.IO) { postTripAnalyzer.backfillMissing() }
        banner(if (n == 0) "Health history is up to date" else "Analysed $n trip(s)")
    }

    fun analyzeMaintenanceNow() = busy("Analysing recent data…") {
        val snap = withContext(Dispatchers.IO) { maintenanceRepository.evaluateAndSaveFromRecentReadings() }
        banner("Quick scan: ${snap.overallHealthScore}/100")
    }

    fun exportRawSensorLog() = busy("Exporting sensor log…") {
        val readings = withContext(Dispatchers.IO) { sensorRepository.getLoggedReadings() }
        if (readings.isEmpty()) { banner("No raw sensor readings logged yet"); return@busy }
        val file = withContext(Dispatchers.IO) { reportGenerator.exportRawSensorLogCsv(readings, supportedSensors.value) }
        shareFile(file, "text/csv", "Export ELM327 Sensor Research Log")
    }

    fun exportHealthFeatures() = busy("Exporting trip health data…") {
        val list = withContext(Dispatchers.IO) { driveFeatureDao.getAll() }
        if (list.isEmpty()) { banner("No trip health data yet"); return@busy }
        val file = withContext(Dispatchers.IO) { reportGenerator.exportDriveFeaturesCsv(list) }
        shareFile(file, "text/csv", "Export trip health features")
    }

    fun exportMaintenanceCsv() = busy("Exporting…") {
        val list = withContext(Dispatchers.IO) { maintenanceRepository.getAllSnapshots() }
        if (list.isEmpty()) { banner("No per-trip health checks yet"); return@busy }
        val file = withContext(Dispatchers.IO) { reportGenerator.exportMaintenanceCsv(list) }
        shareFile(file, "text/csv", "Export Predictive Maintenance Log")
    }

    // ---------------------------------------------------------------- garage
    fun refreshObdLitresSinceFill() = viewModelScope.launch {
        _obdLitresSinceFill.value = withContext(Dispatchers.IO) { calibrationManager.getObdEstimatedLitresSinceLastFillUp() }
    }

    fun recordFillUp(odometerKm: Double?, actualLitres: Double, obdEstimatedLitres: Double, pricePerLitre: Double?) = viewModelScope.launch {
        if (actualLitres <= 0.0) { banner("Enter the litres you filled"); return@launch }
        val price = pricePerLitre ?: latestFuelPrice.value?.pricePerLitrePkr ?: 300.0
        if (pricePerLitre != null && pricePerLitre != latestFuelPrice.value?.pricePerLitrePkr) {
            accountingRepository.updatePetrolPrice(pricePerLitre, "From fill-up")
        }
        val res = calibrationManager.recordFullTankFillUp(
            odometerKm = odometerKm ?: odometer.value ?: 0.0,
            actualLitresPurchased = actualLitres,
            obdEstimatedLitres = obdEstimatedLitres,
            pricePerLitrePkr = price
        )
        if (odometerKm != null) garageRepository.setOdometer(odometerKm)
        refreshObdLitresSinceFill()
        banner(res.message)
    }

    fun setOdometer(km: Double) {
        garageRepository.setOdometer(km)
        banner("Odometer set to ${Fmt.odometer(km)}")
    }

    fun addServiceRecord(item: ServiceItem, timestampMs: Long, odometerKm: Double?, cost: Double?, notes: String?) = viewModelScope.launch {
        garageRepository.addServiceRecord(item, timestampMs, odometerKm, cost, notes)
        banner(if (item.resets.isNotEmpty()) "${item.displayName} logged — health baseline will re-learn" else "${item.displayName} logged")
    }

    fun deleteServiceRecord(id: Long) = viewModelScope.launch { garageRepository.deleteServiceRecord(id) }

    fun setServiceInterval(item: ServiceItem, km: Int?, months: Int?) {
        val default = ServiceInterval(item.defaultKm, item.defaultMonths)
        val v = ServiceInterval(km, months)
        garageRepository.setServiceInterval(item, if (v == default) null else v)
    }

    fun updateSettings(block: (Settings) -> Settings) = appSettings.update(block)

    fun completeOnboarding() = appSettings.update { it.copy(onboardingDone = true) }

    fun createBackup() = busy("Creating backup…") {
        val f = backupManager.createBackup()
        shareFile(f, "application/octet-stream", "Save Mira Fuel Ledger backup")
    }

    fun restoreBackup(uri: Uri) = busy("Restoring…") {
        backupManager.restoreBackup(uri).fold(
            { backupManager.restartApp() },
            { banner("Restore failed: ${it.message}") }
        )
    }

    private fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
