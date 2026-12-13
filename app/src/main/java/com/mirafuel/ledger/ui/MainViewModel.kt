package com.mirafuel.ledger.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mirafuel.ledger.accounting.AccountingRepository
import com.mirafuel.ledger.accounting.LedgerSummary
import com.mirafuel.ledger.bluetooth.BluetoothAdapterManager
import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.bluetooth.DiscoveredAdapter
import com.mirafuel.ledger.calibration.CalibrationManager
import com.mirafuel.ledger.database.dao.SupportedSensorDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.dao.VehicleDao
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.database.entity.VehicleEntity
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import com.mirafuel.ledger.ecu.EcuSessionManager
import com.mirafuel.ledger.maintenance.MaintenanceRepository
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.obd.DtcReadResult
import com.mirafuel.ledger.obd.ProbedSensorRecord
import com.mirafuel.ledger.obd.SimulatedElm327Transport
import com.mirafuel.ledger.reports.GeneratedReport
import com.mirafuel.ledger.reports.ReportGenerator
import com.mirafuel.ledger.reports.ReportPeriod
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import com.mirafuel.ledger.sensors.SensorRepository
import com.mirafuel.ledger.trips.ActiveTripState
import com.mirafuel.ledger.trips.TripManager
import com.mirafuel.ledger.trips.TripTrackingService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val bluetoothManager: BluetoothAdapterManager,
    private val ecuSessionManager: EcuSessionManager,
    private val sensorRepository: SensorRepository,
    private val tripManager: TripManager,
    private val accountingRepository: AccountingRepository,
    private val calibrationManager: CalibrationManager,
    private val reportGenerator: ReportGenerator,
    private val maintenanceRepository: MaintenanceRepository,
    private val tripDao: TripDao,
    private val supportedSensorDao: SupportedSensorDao,
    private val vehicleDao: VehicleDao
) : ViewModel() {

    val connectionState: StateFlow<BluetoothConnectionState> = bluetoothManager.connectionState
    val ecuStatus: StateFlow<EcuStatus> = ecuSessionManager.ecuStatus
    val liveSensors: StateFlow<LiveSensorSnapshot> = sensorRepository.liveSnapshot
    val activeTrip: StateFlow<ActiveTripState> = tripManager.activeState

    val trips: StateFlow<List<TripEntity>> = tripDao.observeAllTrips()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ledgerSummary: StateFlow<LedgerSummary> = accountingRepository.observeAllTimeSummary()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            LedgerSummary(0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0)
        )

    val latestFuelPrice = accountingRepository.observeLatestFuelPrice()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val settlements: StateFlow<List<MonthlySettlementEntity>> = accountingRepository.observeSettlements()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val supportedSensors: StateFlow<List<SupportedSensorEntity>> = supportedSensorDao.observeForVehicle(1L)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loggedReadingsCount: StateFlow<Int> = sensorRepository.observeLoggedReadingsCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val recentReadings: StateFlow<List<SensorReadingEntity>> = sensorRepository.observeRecentNumericReadings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calibrationProfile: StateFlow<CalibrationProfileEntity?> = calibrationManager.observeLatestProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val fillUps: StateFlow<List<FillUpRecordEntity>> = calibrationManager.observeFillUps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val maintenanceSnapshots: StateFlow<List<MaintenanceSnapshotEntity>> = maintenanceRepository.observeSnapshots()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeVehicle: StateFlow<VehicleEntity?> = vehicleDao.observeActiveVehicle()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _pairedAdapters = MutableStateFlow<List<DiscoveredAdapter>>(emptyList())
    val pairedAdapters: StateFlow<List<DiscoveredAdapter>> = _pairedAdapters.asStateFlow()

    private val _dtcResult = MutableStateFlow<DtcReadResult?>(null)
    val dtcResult: StateFlow<DtcReadResult?> = _dtcResult.asStateFlow()

    private val _probedSensors = MutableStateFlow<List<ProbedSensorRecord>>(emptyList())
    val probedSensors: StateFlow<List<ProbedSensorRecord>> = _probedSensors.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        viewModelScope.launch {
            tripManager.recoverActiveTripIfAny()
            refreshPairedAdapters()
        }
    }

    fun refreshPairedAdapters() {
        _pairedAdapters.value = bluetoothManager.listPairedObdCandidates()
    }

    fun connectAdapter(adapter: DiscoveredAdapter) {
        viewModelScope.launch {
            _statusBanner.value = "Connecting to ${adapter.name}..."
            val res = bluetoothManager.connectToDevice(adapter.macAddress, adapter.transportType)
            if (res.isSuccess) {
                val ecuRes = ecuSessionManager.initializeSession()
                _statusBanner.value = if (ecuRes.isSuccess) {
                    "ECU ready (${(ecuStatus.value as? EcuStatus.Ready)?.initResult?.detectedEcuAddress ?: "7E8"})"
                } else {
                    "ECU init failed: ${ecuRes.exceptionOrNull()?.message}"
                }
            } else {
                _statusBanner.value = "Bluetooth error: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun connectSimulator(scenario: SimulatedElm327Transport.Scenario = SimulatedElm327Transport.Scenario.KARACHI_COMMUTE) {
        viewModelScope.launch {
            _statusBanner.value = "Starting Mira e:S OBD simulator..."
            bluetoothManager.connectSimulator(scenario)
            val ecuRes = ecuSessionManager.initializeSession()
            _statusBanner.value = if (ecuRes.isSuccess) {
                "Simulator ECU ready (7E8)"
            } else {
                "Simulator init error: ${ecuRes.exceptionOrNull()?.message}"
            }
        }
    }

    fun disconnectObd() {
        viewModelScope.launch {
            bluetoothManager.disconnect()
            ecuSessionManager.reset()
            _statusBanner.value = "OBD disconnected"
        }
    }

    fun runFullSensorDiscovery() {
        viewModelScope.launch {
            _statusBanner.value = "Probing all ECU Mode 01 PIDs & logging raw data..."
            val res = sensorRepository.runFullSensorDiscoveryAndLog()
            if (res.isSuccess) {
                val list = res.getOrThrow()
                _probedSensors.value = list
                val okCount = list.count { it.success }
                _statusBanner.value = "Discovered & logged $okCount/${list.size} transmitted PIDs"
            } else {
                _statusBanner.value = "Discovery failed: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun exportRawSensorLog() {
        viewModelScope.launch {
            val readings = sensorRepository.getLoggedReadings()
            if (readings.isEmpty()) {
                _statusBanner.value = "No raw sensor readings logged yet. Run Sensor Discovery or a trip first."
                return@launch
            }
            val file = reportGenerator.exportRawSensorLogCsv(readings, supportedSensors.value)
            shareFile(file, "text/csv", "Export ELM327 Sensor Research Log")
        }
    }

    fun analyzeMaintenanceNow() {
        viewModelScope.launch {
            val snap = maintenanceRepository.evaluateAndSaveFromRecentReadings()
            _statusBanner.value = "Health Score: ${snap.overallHealthScore}/100 (${snap.overallStatus.name})"
        }
    }

    fun exportMaintenanceCsv() {
        viewModelScope.launch {
            val list = maintenanceRepository.getAllSnapshots()
            if (list.isEmpty()) {
                _statusBanner.value = "No maintenance snapshots yet. Tap Analyze Data Now first."
                return@launch
            }
            val file = reportGenerator.exportMaintenanceCsv(list)
            shareFile(file, "text/csv", "Export Predictive Maintenance Log")
        }
    }

    fun readDtcs() {
        viewModelScope.launch {
            _statusBanner.value = "Reading DTCs (Modes 03, 07, 0A)..."
            val res = sensorRepository.readDtcs()
            if (res.isSuccess) {
                val dtcs = res.getOrThrow()
                _dtcResult.value = dtcs
                _statusBanner.value = if (dtcs.allCodes.isEmpty()) {
                    "No DTCs found (MIL ${if (dtcs.milOn) "ON" else "OFF"})"
                } else {
                    "Found ${dtcs.allCodes.size} DTC(s)"
                }
            } else {
                _statusBanner.value = "DTC read failed: ${res.exceptionOrNull()?.message}"
            }
        }
    }

    fun startTrip(category: TripCategory) {
        viewModelScope.launch {
            tripManager.startTrip(category)
            TripTrackingService.startService(appContext)
        }
    }

    fun pauseTrip() {
        viewModelScope.launch { tripManager.pauseTrip() }
    }

    fun resumeTrip() {
        viewModelScope.launch { tripManager.resumeTrip() }
    }

    fun endTrip() {
        viewModelScope.launch {
            tripManager.endTrip("Ended by user")
            TripTrackingService.stopService(appContext)
        }
    }

    fun updatePetrolPrice(pricePkr: Double) {
        viewModelScope.launch {
            accountingRepository.updatePetrolPrice(pricePkr, "Manual update")
            _statusBanner.value = "Petrol price updated to Rs. ${"%.2f".format(pricePkr)}/L"
        }
    }

    fun correctTrip(tripId: Long, category: TripCategory, fuelL: Double?, distKm: Double?, note: String) {
        viewModelScope.launch {
            tripManager.updateTripClassificationAndCorrection(tripId, category, fuelL, distKm, note)
            _statusBanner.value = "Trip #$tripId updated"
        }
    }

    fun splitTrip(tripId: Long, fraction: Double, secondCategory: TripCategory) {
        viewModelScope.launch {
            tripManager.splitTrip(tripId, fraction, secondCategory)
            _statusBanner.value = "Trip #$tripId split"
        }
    }

    fun mergeTrips(id1: Long, id2: Long, category: TripCategory) {
        viewModelScope.launch {
            tripManager.mergeTrips(id1, id2, category)
            _statusBanner.value = "Merged trips #$id1 & #$id2"
        }
    }

    fun settleCurrentMonth(friendPaidPkr: Double) {
        viewModelScope.launch {
            val cal = Calendar.getInstance()
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            accountingRepository.computeAndSaveMonthlySettlement(y, m, friendPaidPkr)
            _statusBanner.value = "Monthly settlement updated"
        }
    }

    fun recordFillUp(odometerKm: Double, actualLitres: Double, obdEstimatedLitres: Double) {
        viewModelScope.launch {
            val price = latestFuelPrice.value?.pricePerLitrePkr ?: 300.0
            val res = calibrationManager.recordFullTankFillUp(
                odometerKm = odometerKm,
                actualLitresPurchased = actualLitres,
                obdEstimatedLitres = obdEstimatedLitres,
                pricePerLitrePkr = price
            )
            _statusBanner.value = res.message
        }
    }

    fun buildReport(period: ReportPeriod): GeneratedReport =
        reportGenerator.buildReport(period, trips.value)

    fun exportAndShareReport(period: ReportPeriod, asExcel: Boolean) {
        val report = buildReport(period)
        val file: File = if (asExcel) {
            reportGenerator.exportXlsx(report)
        } else {
            reportGenerator.exportCsv(report)
        }
        val mime = if (asExcel) {
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        } else {
            "text/csv"
        }
        shareFile(file, mime, "Export Mira Fuel Report")
    }

    private fun shareFile(file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(Intent.createChooser(shareIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun clearBanner() {
        _statusBanner.value = null
    }
}
