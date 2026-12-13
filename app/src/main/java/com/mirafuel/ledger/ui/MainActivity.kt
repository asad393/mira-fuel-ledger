package com.mirafuel.ledger.ui

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.mirafuel.ledger.ui.screens.DashboardScreen
import com.mirafuel.ledger.ui.screens.DiagnosticsScreen
import com.mirafuel.ledger.ui.screens.FinancialsScreen
import com.mirafuel.ledger.ui.screens.PredictiveMaintenanceScreen
import com.mirafuel.ledger.ui.screens.SensorsDataScreen
import com.mirafuel.ledger.ui.screens.TripsScreen
import com.mirafuel.ledger.ui.theme.MiraFuelTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestRequiredPermissions()

        setContent {
            MiraFuelTheme {
                MiraFuelRoot()
            }
        }
    }

    private fun requestRequiredPermissions() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
            perms.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(perms.toTypedArray())
    }
}

@Composable
fun MiraFuelRoot(viewModel: MainViewModel = hiltViewModel()) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val connectionState by viewModel.connectionState.collectAsState()
    val ecuStatus by viewModel.ecuStatus.collectAsState()
    val liveSensors by viewModel.liveSensors.collectAsState()
    val activeTrip by viewModel.activeTrip.collectAsState()
    val trips by viewModel.trips.collectAsState()
    val summary by viewModel.ledgerSummary.collectAsState()
    val latestPrice by viewModel.latestFuelPrice.collectAsState()
    val settlements by viewModel.settlements.collectAsState()
    val pairedAdapters by viewModel.pairedAdapters.collectAsState()
    val supportedSensors by viewModel.supportedSensors.collectAsState()
    val probedSensors by viewModel.probedSensors.collectAsState()
    val loggedReadingsCount by viewModel.loggedReadingsCount.collectAsState()
    val recentReadings by viewModel.recentReadings.collectAsState()
    val dtcResult by viewModel.dtcResult.collectAsState()
    val maintenanceSnapshots by viewModel.maintenanceSnapshots.collectAsState()
    val calProfile by viewModel.calibrationProfile.collectAsState()
    val fillUps by viewModel.fillUps.collectAsState()
    val banner by viewModel.statusBanner.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(banner) {
        banner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.DirectionsCar, contentDescription = "Dashboard") },
                    label = { Text("Drive") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.History, contentDescription = "Trips") },
                    label = { Text("Trips") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.ShowChart, contentDescription = "Sensors Data") },
                    label = { Text("Sensors") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Ledger") },
                    label = { Text("50/50") }
                )
                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Build, contentDescription = "OBD") },
                    label = { Text("OBD/Cal") }
                )
                NavigationBarItem(
                    selected = selectedTab == 5,
                    onClick = { selectedTab = 5 },
                    icon = { Icon(Icons.Default.HealthAndSafety, contentDescription = "Predictive Maintenance") },
                    label = { Text("Maint.") }
                )
            }
        }
    ) { innerPadding ->
        Surface(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardScreen(
                    connectionState = connectionState,
                    ecuStatus = ecuStatus,
                    sensors = liveSensors,
                    activeTrip = activeTrip,
                    petrolPricePkr = latestPrice?.pricePerLitrePkr ?: 300.0,
                    onStartTrip = viewModel::startTrip,
                    onPauseTrip = viewModel::pauseTrip,
                    onResumeTrip = viewModel::resumeTrip,
                    onEndTrip = viewModel::endTrip,
                    onEmergencyCorrect = viewModel::correctTrip
                )
                1 -> TripsScreen(
                    trips = trips,
                    onEditTrip = viewModel::correctTrip,
                    onSplitTrip = viewModel::splitTrip,
                    onMergeTrips = viewModel::mergeTrips
                )
                2 -> SensorsDataScreen(
                    recentReadings = recentReadings,
                    onPollAllSensorsNow = viewModel::runFullSensorDiscovery
                )
                3 -> FinancialsScreen(
                    summary = summary,
                    currentPetrolPricePkr = latestPrice?.pricePerLitrePkr ?: 300.0,
                    settlements = settlements,
                    onUpdatePetrolPrice = viewModel::updatePetrolPrice,
                    onSettleCurrentMonth = viewModel::settleCurrentMonth,
                    buildReport = viewModel::buildReport,
                    onExportReport = viewModel::exportAndShareReport
                )
                4 -> DiagnosticsScreen(
                    pairedAdapters = pairedAdapters,
                    supportedSensors = supportedSensors,
                    probedSensors = probedSensors,
                    loggedReadingsCount = loggedReadingsCount,
                    dtcResult = dtcResult,
                    calibrationProfile = calProfile,
                    fillUps = fillUps,
                    onRefreshAdapters = viewModel::refreshPairedAdapters,
                    onConnectAdapter = viewModel::connectAdapter,
                    onConnectSimulator = viewModel::connectSimulator,
                    onDisconnect = viewModel::disconnectObd,
                    onRunFullSensorDiscovery = viewModel::runFullSensorDiscovery,
                    onExportRawSensorLog = viewModel::exportRawSensorLog,
                    onReadDtcs = viewModel::readDtcs,
                    onRecordFillUp = viewModel::recordFillUp
                )
                5 -> PredictiveMaintenanceScreen(
                    snapshots = maintenanceSnapshots,
                    onAnalyzeNow = viewModel::analyzeMaintenanceNow,
                    onExportMaintenanceCsv = viewModel::exportMaintenanceCsv
                )
            }
        }
    }
}
