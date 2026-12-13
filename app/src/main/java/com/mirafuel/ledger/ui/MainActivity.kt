package com.mirafuel.ledger.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings as AndroidSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.content.ContextCompat
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.ui.screens.DriveScreen
import com.mirafuel.ledger.ui.screens.GarageActions
import com.mirafuel.ledger.ui.screens.GarageScreen
import com.mirafuel.ledger.ui.screens.HealthScreen
import com.mirafuel.ledger.ui.screens.LedgerScreen
import com.mirafuel.ledger.ui.screens.TripDetailScreen
import com.mirafuel.ledger.ui.screens.TripsScreen
import com.mirafuel.ledger.ui.theme.MiraFuelTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /** Re-evaluated on every resume (user may grant/revoke in system settings). */
    private val permissionsMissing = mutableStateOf(false)
    private val batteryOptimized = mutableStateOf(false)
    private val requestedTab = mutableStateOf<Int?>(null)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshSystemState()
        viewModel.refreshPairedAdapters()
    }

    private val restoreLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.restoreBackup(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        refreshSystemState()
        if (permissionsMissing.value && savedInstanceState == null) requestRequiredPermissions()

        setContent {
            MiraFuelTheme {
                MiraFuelRoot(
                    viewModel = viewModel,
                    permissionsMissing = permissionsMissing.value,
                    batteryOptimized = batteryOptimized.value,
                    requestedTab = requestedTab,
                    onRequestPermissions = ::requestRequiredPermissions,
                    onRequestBatteryExemption = ::requestBatteryExemption,
                    onRestore = { restoreLauncher.launch(arrayOf("*/*")) }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        refreshSystemState()
    }

    private fun handleIntent(intent: Intent?) {
        val tab = intent?.getIntExtra(EXTRA_OPEN_TAB, -1) ?: -1
        if (tab >= 0) requestedTab.value = tab
    }

    private fun requiredPermissions(): List<String> {
        val perms = mutableListOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return perms
    }

    private fun refreshSystemState() {
        permissionsMissing.value = requiredPermissions().any {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        batteryOptimized.value = !pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun requestRequiredPermissions() {
        permissionLauncher.launch(requiredPermissions().toTypedArray())
    }

    private fun requestBatteryExemption() {
        try {
            startActivity(Intent(AndroidSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
        } catch (_: Exception) {
            startActivity(Intent(AndroidSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    companion object {
        const val EXTRA_OPEN_TAB = "open_tab"
        const val TAB_DRIVE = 0
        const val TAB_TRIPS = 1
        const val TAB_HEALTH = 2
        const val TAB_LEDGER = 3
        const val TAB_GARAGE = 4
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MiraFuelRoot(
    viewModel: MainViewModel,
    permissionsMissing: Boolean,
    batteryOptimized: Boolean,
    requestedTab: MutableState<Int?>,
    onRequestPermissions: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onRestore: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainActivity.TAB_DRIVE) }
    var garageTab by rememberSaveable { mutableStateOf(0) }
    var mergeSource by remember { mutableStateOf<TripEntity?>(null) }

    val connectionState by viewModel.connectionState.collectAsState()
    val ecuStatus by viewModel.ecuStatus.collectAsState()
    val liveSensors by viewModel.liveSensors.collectAsState()
    val liveHistory by viewModel.liveHistory.collectAsState()
    val activeTrip by viewModel.activeTrip.collectAsState()
    val trips by viewModel.trips.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val latestPrice by viewModel.latestFuelPrice.collectAsState()
    val priceHistory by viewModel.priceHistory.collectAsState()
    val settlements by viewModel.settlements.collectAsState()
    val monthLedger by viewModel.monthLedger.collectAsState()
    val ledgerMonth by viewModel.ledgerMonth.collectAsState()
    val health by viewModel.health.collectAsState()
    val lastDtc by viewModel.lastDtc.collectAsState()
    val mode06 by viewModel.mode06.collectAsState()
    val recentReadings by viewModel.recentReadings.collectAsState()
    val odometer by viewModel.odometer.collectAsState()
    val serviceStatus by viewModel.serviceStatus.collectAsState()
    val serviceRecords by viewModel.serviceRecords.collectAsState()
    val pairedAdapters by viewModel.pairedAdapters.collectAsState()
    val supportedSensors by viewModel.supportedSensors.collectAsState()
    val probedSensors by viewModel.probedSensors.collectAsState()
    val loggedReadingsCount by viewModel.loggedReadingsCount.collectAsState()
    val calProfile by viewModel.calibrationProfile.collectAsState()
    val fillUps by viewModel.fillUps.collectAsState()
    val obdLitresSinceFill by viewModel.obdLitresSinceFill.collectAsState()
    val tripDetail by viewModel.tripDetail.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val banner by viewModel.statusBanner.collectAsState()

    val price = latestPrice?.pricePerLitrePkr ?: 300.0
    val connected = ecuStatus is EcuStatus.Ready

    // Deep link from a notification.
    LaunchedEffect(requestedTab.value) {
        requestedTab.value?.let { selectedTab = it; requestedTab.value = null }
    }

    // Keep the display awake on a dashboard mount while recording.
    val view = LocalView.current
    val keepOn = settings.keepScreenOn && activeTrip.isRecording
    DisposableEffect(keepOn) {
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(selectedTab) {
        if (selectedTab == MainActivity.TAB_GARAGE) viewModel.refreshObdLitresSinceFill()
    }

    // Live gauges / sensor charts outside of trips (the trip service polls during trips).
    val wantsLive = connected && !activeTrip.isRecording && tripDetail == null &&
        (selectedTab == MainActivity.TAB_DRIVE || selectedTab == MainActivity.TAB_HEALTH)
    DisposableEffect(wantsLive) {
        viewModel.setLivePolling(wantsLive)
        onDispose { viewModel.setLivePolling(false) }
    }

    BackHandler(enabled = tripDetail != null) { viewModel.closeTrip() }
    BackHandler(enabled = tripDetail == null && mergeSource != null) { mergeSource = null }
    BackHandler(enabled = tripDetail == null && mergeSource == null && selectedTab != MainActivity.TAB_DRIVE) { selectedTab = MainActivity.TAB_DRIVE }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    val goGarageConnect = { garageTab = 0; selectedTab = MainActivity.TAB_GARAGE }
    val healthBadge = health.report.components.count { it.status == HealthStatus.WARNING } +
        serviceStatus.count { it.status == HealthStatus.WARNING }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == MainActivity.TAB_DRIVE,
                    onClick = { selectedTab = MainActivity.TAB_DRIVE; viewModel.closeTrip() },
                    icon = { Icon(Icons.Filled.DirectionsCar, contentDescription = null) },
                    label = { Text("Drive") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainActivity.TAB_TRIPS,
                    onClick = { selectedTab = MainActivity.TAB_TRIPS },
                    icon = { Icon(Icons.Filled.History, contentDescription = null) },
                    label = { Text("Trips") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainActivity.TAB_HEALTH,
                    onClick = { selectedTab = MainActivity.TAB_HEALTH; viewModel.closeTrip() },
                    icon = {
                        BadgedBox(badge = { if (healthBadge > 0) Badge { Text("$healthBadge") } }) {
                            Icon(Icons.Filled.HealthAndSafety, contentDescription = null)
                        }
                    },
                    label = { Text("Health") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainActivity.TAB_LEDGER,
                    onClick = { selectedTab = MainActivity.TAB_LEDGER; viewModel.closeTrip() },
                    icon = { Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null) },
                    label = { Text("Ledger") }
                )
                NavigationBarItem(
                    selected = selectedTab == MainActivity.TAB_GARAGE,
                    onClick = { selectedTab = MainActivity.TAB_GARAGE; viewModel.closeTrip() },
                    icon = { Icon(Icons.Filled.Build, contentDescription = null) },
                    label = { Text("Garage") }
                )
            }
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding).fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(Modifier.fillMaxSize()) {
                val detail = tripDetail
                if (detail != null) {
                    TripDetailScreen(
                        detail = detail,
                        onBack = { viewModel.closeTrip() },
                        onEdit = { id, cat, fuel, dist, note -> viewModel.correctTrip(id, cat, fuel, dist, note) },
                        onSplit = { id, frac, cat -> viewModel.splitTrip(id, frac, cat) },
                        onStartMerge = { mergeSource = detail.trip; viewModel.closeTrip(); selectedTab = MainActivity.TAB_TRIPS },
                        onDelete = { viewModel.deleteTrip(it) },
                        onReanalyze = { viewModel.reanalyzeTrip(it) }
                    )
                } else when (selectedTab) {
                    MainActivity.TAB_DRIVE -> DriveScreen(
                        connectionState = connectionState,
                        ecuStatus = ecuStatus,
                        sensors = liveSensors,
                        activeTrip = activeTrip,
                        friendName = settings.friendName,
                        odometerKm = odometer,
                        petrolPricePkr = price,
                        monthLedger = monthLedger,
                        health = health.report,
                        lastTrip = trips.firstOrNull { it.isCompleted },
                        permissionsMissing = permissionsMissing,
                        batteryOptimized = batteryOptimized,
                        onRequestPermissions = onRequestPermissions,
                        onRequestBatteryExemption = onRequestBatteryExemption,
                        onConnectionClick = goGarageConnect,
                        onStartTrip = { viewModel.startTrip(it) },
                        onPauseTrip = { viewModel.pauseTrip() },
                        onResumeTrip = { viewModel.resumeTrip() },
                        onEndTrip = { viewModel.endTrip() },
                        onCorrectTrip = { id, cat, fuel, dist, note -> viewModel.correctTrip(id, cat, fuel, dist, note) },
                        onOpenTrip = { viewModel.openTrip(it) },
                        onOpenHealth = { selectedTab = MainActivity.TAB_HEALTH },
                        onOpenLedger = { selectedTab = MainActivity.TAB_LEDGER }
                    )
                    MainActivity.TAB_TRIPS -> TripsScreen(
                        trips = trips,
                        mergeSource = mergeSource,
                        onOpenTrip = { viewModel.openTrip(it) },
                        onCancelMerge = { mergeSource = null },
                        onMergeInto = { a, b -> viewModel.mergeTrips(a.id, b.id, a.category); mergeSource = null }
                    )
                    MainActivity.TAB_HEALTH -> HealthScreen(
                        health = health,
                        services = serviceStatus,
                        dtc = lastDtc,
                        mode06 = mode06,
                        liveHistory = liveHistory,
                        recentReadings = recentReadings,
                        connected = connected,
                        onReadDtcs = { viewModel.readDtcs() },
                        onClearDtcs = { viewModel.clearDtcs() },
                        onReadMode06 = { viewModel.readMode06() },
                        onSampleAll = { viewModel.runFullSensorDiscovery() },
                        onOpenGarageService = { garageTab = 1; selectedTab = MainActivity.TAB_GARAGE },
                        onConnect = goGarageConnect
                    )
                    MainActivity.TAB_LEDGER -> LedgerScreen(
                        month = monthLedger,
                        monthKey = ledgerMonth,
                        allTrips = trips,
                        friendName = settings.friendName,
                        currentPrice = price,
                        priceHistory = priceHistory,
                        settlements = settlements,
                        onPrevMonth = { viewModel.previousMonth() },
                        onNextMonth = { viewModel.nextMonth() },
                        onRecordPayment = { viewModel.recordFriendPayment(it) },
                        onResetPayments = { viewModel.resetFriendPayments() },
                        onShare = { viewModel.shareSettlement() },
                        onUpdatePrice = { viewModel.updatePetrolPrice(it) },
                        onExport = { p, xlsx -> viewModel.exportAndShareReport(p, xlsx) }
                    )
                    else -> GarageScreen(
                        initialTab = garageTab,
                        connectionState = connectionState,
                        ecuStatus = ecuStatus,
                        pairedAdapters = pairedAdapters,
                        supportedSensors = supportedSensors,
                        probedSensors = probedSensors,
                        loggedReadingsCount = loggedReadingsCount,
                        odometer = odometer,
                        services = serviceStatus,
                        serviceRecords = serviceRecords,
                        calibration = calProfile,
                        fillUps = fillUps,
                        obdLitresSinceFill = obdLitresSinceFill,
                        currentPrice = price,
                        settings = settings,
                        actions = remember(viewModel) {
                            GarageActions(
                                refreshAdapters = { viewModel.refreshPairedAdapters() },
                                connectAdapter = { viewModel.connectAdapter(it) },
                                connectSimulator = { viewModel.connectSimulator(it) },
                                disconnect = { viewModel.disconnectObd() },
                                reconnect = { viewModel.reconnectLast() },
                                probeAll = { viewModel.runFullSensorDiscovery() },
                                exportRawLog = { viewModel.exportRawSensorLog() },
                                setOdometer = { viewModel.setOdometer(it) },
                                addService = { item, ts, odo, cost, notes -> viewModel.addServiceRecord(item, ts, odo, cost, notes) },
                                deleteService = { viewModel.deleteServiceRecord(it) },
                                setInterval = { item, km, months -> viewModel.setServiceInterval(item, km, months) },
                                recordFillUp = { odo, litres, obd, p -> viewModel.recordFillUp(odo, litres, obd, p) },
                                updateSettings = { block -> viewModel.updateSettings(block) },
                                backup = { viewModel.createBackup() },
                                restore = onRestore,
                                exportHealth = { viewModel.exportHealthFeatures() },
                                exportChecks = { viewModel.exportMaintenanceCsv() },
                                rebuildHealth = { viewModel.rebuildHealthHistory() },
                                deleteSimTrips = { viewModel.deleteSimulatedTrips() }
                            )
                        }
                    )
                }

                if (busy != null) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter))
                }
            }
        }
    }
}
