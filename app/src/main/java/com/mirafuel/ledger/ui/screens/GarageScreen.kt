package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.BuildConfig
import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.bluetooth.DiscoveredAdapter
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import com.mirafuel.ledger.database.entity.ServiceRecordEntity
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.maintenance.engine.ServiceItem
import com.mirafuel.ledger.maintenance.engine.ServiceStatus
import com.mirafuel.ledger.obd.ProbedSensorRecord
import com.mirafuel.ledger.obd.SimulatedElm327Transport
import com.mirafuel.ledger.settings.Settings
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.ConfirmDialog
import com.mirafuel.ledger.ui.components.LabeledRow
import com.mirafuel.ledger.ui.components.ScreenHeader
import com.mirafuel.ledger.ui.components.SectionTitle
import com.mirafuel.ledger.ui.components.SegmentedTabs
import com.mirafuel.ledger.ui.components.StatusPill
import com.mirafuel.ledger.ui.components.UsageBar
import com.mirafuel.ledger.ui.components.connectionUi
import com.mirafuel.ledger.ui.components.statusColor
import com.mirafuel.ledger.ui.theme.MiraColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GarageActions(
    val refreshAdapters: () -> Unit,
    val connectAdapter: (DiscoveredAdapter) -> Unit,
    val connectSimulator: (SimulatedElm327Transport.Scenario) -> Unit,
    val disconnect: () -> Unit,
    val reconnect: () -> Unit,
    val probeAll: () -> Unit,
    val exportRawLog: () -> Unit,
    val setOdometer: (Double) -> Unit,
    val addService: (ServiceItem, Long, Double?, Double?, String?) -> Unit,
    val deleteService: (Long) -> Unit,
    val setInterval: (ServiceItem, Int?, Int?) -> Unit,
    val recordFillUp: (Double?, Double, Double, Double?) -> Unit,
    val updateSettings: ((Settings) -> Settings) -> Unit,
    val backup: () -> Unit,
    val restore: () -> Unit,
    val exportHealth: () -> Unit,
    val exportChecks: () -> Unit,
    val rebuildHealth: () -> Unit,
    val deleteSimTrips: () -> Unit
)

@Composable
fun GarageScreen(
    initialTab: Int,
    connectionState: BluetoothConnectionState,
    ecuStatus: EcuStatus,
    pairedAdapters: List<DiscoveredAdapter>,
    supportedSensors: List<SupportedSensorEntity>,
    probedSensors: List<ProbedSensorRecord>,
    loggedReadingsCount: Int,
    odometer: Double?,
    services: List<ServiceStatus>,
    serviceRecords: List<ServiceRecordEntity>,
    calibration: CalibrationProfileEntity?,
    fillUps: List<FillUpRecordEntity>,
    obdLitresSinceFill: Double,
    currentPrice: Double,
    settings: Settings,
    actions: GarageActions
) {
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Garage", "2014 Daihatsu Mira e:S · KF-VE 658 cc")
        Spacer(Modifier.height(8.dp))
        SegmentedTabs(listOf("Connect", "Service", "Fuel", "Settings"), tab, { tab = it })
        Spacer(Modifier.height(10.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (tab) {
                0 -> ConnectTab(connectionState, ecuStatus, pairedAdapters, supportedSensors, probedSensors, loggedReadingsCount, settings, actions)
                1 -> ServiceTab(odometer, services, serviceRecords, actions)
                2 -> FuelTab(odometer, calibration, fillUps, obdLitresSinceFill, currentPrice, settings, actions)
                else -> SettingsTab(settings, actions)
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

// ------------------------------------------------------------------ connect

@Composable
private fun ConnectTab(
    conn: BluetoothConnectionState,
    ecu: EcuStatus,
    adapters: List<DiscoveredAdapter>,
    sensors: List<SupportedSensorEntity>,
    probed: List<ProbedSensorRecord>,
    loggedCount: Int,
    settings: Settings,
    a: GarageActions
) {
    val ui = connectionUi(conn, ecu)
    AppCard(borderColor = ui.color.copy(alpha = 0.5f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ui.icon, contentDescription = null, tint = ui.color)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(ui.label, style = MaterialTheme.typography.titleMedium, color = ui.color)
                val sub = when {
                    conn is BluetoothConnectionState.Connected -> conn.deviceName
                    conn is BluetoothConnectionState.Error -> conn.message
                    ecu is EcuStatus.CommunicationError -> ecu.message
                    settings.lastAdapterName != null -> "Last used: ${settings.lastAdapterName}"
                    else -> "Pair your ELM327 in Android Bluetooth settings (PIN 1234 or 0000)"
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (ecu is EcuStatus.Ready) {
            LabeledRow("Protocol", ecu.initResult.protocolDescription)
            LabeledRow("ECU address", ecu.initResult.detectedEcuAddress)
            ecu.initResult.calibrationId?.let { LabeledRow("Calibration ID", it) }
            LabeledRow("Supported PIDs", "${ecu.supportedPids.size} decoded + ${ecu.extraPidNumbers.size} raw")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (ui.connected) {
                OutlinedButton(onClick = a.disconnect, modifier = Modifier.weight(1f)) { Text("Disconnect") }
            } else if (settings.lastAdapterMac != null) {
                Button(onClick = a.reconnect, modifier = Modifier.weight(1f)) { Text("Reconnect last") }
            }
        }
    }

    SectionTitle("Paired adapters", action = { IconButton(onClick = a.refreshAdapters) { Icon(Icons.Filled.Refresh, contentDescription = "Refresh") } })
    if (adapters.isEmpty()) {
        AppCard { Text("No paired Bluetooth devices found. Pair the adapter in Android settings, grant Bluetooth permission, then tap refresh.", style = MaterialTheme.typography.bodySmall) }
    } else {
        adapters.forEach { ad ->
            AppCard(onClick = { a.connectAdapter(ad) }, contentPadding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Bluetooth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(ad.name, style = MaterialTheme.typography.titleSmall)
                        Text("${ad.macAddress} · ${ad.transportType.name.replace('_', ' ')}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (ad.macAddress == settings.lastAdapterMac) StatusPill(HealthStatus.HEALTHY, "Last used")
                }
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Auto-connect when a trip starts", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = settings.autoConnect, onCheckedChange = { v -> a.updateSettings { it.copy(autoConnect = v) } })
    }

    SectionTitle("Simulator (no car needed)")
    AppCard {
        Text("Try every screen at your desk. Simulator trips are tagged SIM and never mix into your real car's health baseline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SimulatedElm327Transport.Scenario.entries.forEach { sc ->
            OutlinedButton(onClick = { a.connectSimulator(sc) }, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Memory, contentDescription = null, tint = MiraColors.Violet, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(sc.label, modifier = Modifier.weight(1f))
            }
        }
    }

    SectionTitle("Sensors & research log")
    var showSensors by remember { mutableStateOf(false) }
    AppCard {
        val supported = sensors.count { it.status == SensorAvailabilityStatus.SUPPORTED }
        LabeledRow("ECU sensors supported", if (sensors.isEmpty()) "Connect to discover" else "$supported of ${sensors.size}")
        LabeledRow("Raw readings logged", "%,d".format(Locale.US, loggedCount))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = a.probeAll, enabled = ecu is EcuStatus.Ready, modifier = Modifier.weight(1f)) { Text("Probe all PIDs") }
            OutlinedButton(onClick = a.exportRawLog, modifier = Modifier.weight(1f)) { Text("Export log") }
        }
        if (sensors.isNotEmpty()) {
            TextButton(onClick = { showSensors = !showSensors }) {
                Text(if (showSensors) "Hide sensor list" else "Show sensor list")
                Icon(if (showSensors) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
            }
            if (showSensors) {
                sensors.sortedBy { it.status.ordinal }.forEach { s ->
                    val c = when (s.status) {
                        SensorAvailabilityStatus.SUPPORTED -> MiraColors.Teal
                        SensorAvailabilityStatus.COMMUNICATION_ERROR -> MiraColors.Red
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val probe = probed.firstOrNull { it.pidCode == s.pid }
                    LabeledRow("${s.pid} ${s.name}", probe?.parsedValue?.let { "%.2f %s".format(Locale.US, it, probe.unit) } ?: s.status.name.lowercase().replace('_', ' '), c)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ service

@Composable
private fun ServiceTab(odometer: Double?, services: List<ServiceStatus>, records: List<ServiceRecordEntity>, a: GarageActions) {
    var showOdo by remember { mutableStateOf(false) }
    var logItem by remember { mutableStateOf<ServiceItem?>(null) }
    var intervalItem by remember { mutableStateOf<ServiceStatus?>(null) }
    var deleteRecord by remember { mutableStateOf<ServiceRecordEntity?>(null) }

    AppCard(onClick = { showOdo = true }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Odometer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(Fmt.odometer(odometer), style = MaterialTheme.typography.headlineSmall)
                Text(if (odometer == null) "Set it once — trips are added automatically" else "Updated automatically from your trips", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { showOdo = true }) { Text(if (odometer == null) "Set" else "Correct") }
        }
    }

    SectionTitle("Schedule")
    services.forEach { s ->
        AppCard(onClick = { logItem = s.item }, contentPadding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(s.item.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(s.interval.km?.let { "every ${"%,d".format(Locale.US, it)} km" }, s.interval.months?.let { "$it months" }).joinToString(" / "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (s.neverRecorded) {
                    TextButton(onClick = { logItem = s.item }) { Text("Log last") }
                } else {
                    StatusPill(s.status, when (s.status) { HealthStatus.WARNING -> "Overdue"; HealthStatus.WATCH -> "Due soon"; else -> "OK" })
                }
            }
            if (!s.neverRecorded) {
                UsageBar((s.usedFraction ?: 0.0).toFloat(), statusColor(s.status))
                Row {
                    Text(
                        listOfNotNull(
                            s.remainingKm?.let { if (it >= 0) "${"%,d".format(Locale.US, it.toLong())} km left" else "${"%,d".format(Locale.US, (-it).toLong())} km overdue" },
                            Fmt.relativeDays(s.remainingDays).ifBlank { null }?.let { "due $it" }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Text("last ${s.lastDoneMs?.let { Fmt.dateShort(it) } ?: "–"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            TextButton(onClick = { intervalItem = s }, modifier = Modifier.padding(0.dp)) { Text("Change interval", style = MaterialTheme.typography.labelSmall) }
        }
    }

    if (records.isNotEmpty()) {
        SectionTitle("History")
        AppCard {
            records.take(30).forEach { r ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(ServiceItem.fromKey(r.itemKey)?.displayName ?: r.itemKey, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            listOfNotNull(Fmt.date(r.timestampMs), r.odometerKm?.let { Fmt.odometer(it) }, r.costPkr?.let { Fmt.rs(it) }, r.notes).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { deleteRecord = r }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
    }

    if (showOdo) {
        var v by remember { mutableStateOf(odometer?.let { "%.0f".format(Locale.US, it) } ?: "") }
        NumberDialog("Odometer reading", "Read it from the instrument cluster.", "km", v, { v = it }, onDismiss = { showOdo = false }) {
            v.toDoubleOrNull()?.let(a.setOdometer)
        }
    }

    logItem?.let { item ->
        val df = remember { SimpleDateFormat("d/M/yyyy", Locale.US) }
        var date by remember { mutableStateOf(df.format(Date())) }
        var odo by remember { mutableStateOf(odometer?.let { "%.0f".format(Locale.US, it) } ?: "") }
        var cost by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { logItem = null },
            title = { Text("Log: ${item.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(item.note, style = MaterialTheme.typography.bodySmall)
                    if (item.resets.isNotEmpty()) Text("The health model will re-learn this part's normal after you log it.", style = MaterialTheme.typography.labelSmall, color = MiraColors.Sky)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (d/m/yyyy)") }, singleLine = true)
                    OutlinedTextField(value = odo, onValueChange = { odo = it }, label = { Text("Odometer (km)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = cost, onValueChange = { cost = it }, label = { Text("Cost (Rs, optional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (brand, workshop…)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ts = runCatching { df.parse(date.trim())?.time }.getOrNull() ?: System.currentTimeMillis()
                    a.addService(item, ts, odo.toDoubleOrNull(), cost.toDoubleOrNull(), notes.ifBlank { null })
                    logItem = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { logItem = null }) { Text("Cancel") } }
        )
    }

    intervalItem?.let { st ->
        var km by remember { mutableStateOf(st.interval.km?.toString() ?: "") }
        var months by remember { mutableStateOf(st.interval.months?.toString() ?: "") }
        AlertDialog(
            onDismissRequest = { intervalItem = null },
            title = { Text("${st.item.displayName} interval") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Default: ${st.item.defaultKm?.let { "%,d km".format(Locale.US, it) } ?: "—"} / ${st.item.defaultMonths?.let { "$it months" } ?: "—"}. Leave a field empty to ignore it.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = km, onValueChange = { km = it }, label = { Text("Every … km") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = months, onValueChange = { months = it }, label = { Text("Every … months") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            },
            confirmButton = {
                Button(onClick = { a.setInterval(st.item, km.toIntOrNull(), months.toIntOrNull()); intervalItem = null }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { a.setInterval(st.item, st.item.defaultKm, st.item.defaultMonths); intervalItem = null }) { Text("Reset to default") }
            }
        )
    }

    deleteRecord?.let { r ->
        ConfirmDialog(
            title = "Delete this entry?",
            text = "${ServiceItem.fromKey(r.itemKey)?.displayName ?: r.itemKey} on ${Fmt.date(r.timestampMs)}",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { a.deleteService(r.id) },
            onDismiss = { deleteRecord = null }
        )
    }
}

// ------------------------------------------------------------------ fuel

@Composable
private fun FuelTab(
    odometer: Double?,
    cal: CalibrationProfileEntity?,
    fillUps: List<FillUpRecordEntity>,
    obdLitres: Double,
    currentPrice: Double,
    settings: Settings,
    a: GarageActions
) {
    var odo by remember(odometer) { mutableStateOf(odometer?.let { "%.0f".format(Locale.US, it) } ?: "") }
    var litres by remember { mutableStateOf("") }
    var price by remember(currentPrice) { mutableStateOf("%.2f".format(Locale.US, currentPrice)) }

    AppCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocalGasStation, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text("Record a full-tank fill-up", style = MaterialTheme.typography.titleSmall)
        }
        Text("Fill to the auto-cut-off every time. Comparing what the pump says with what the app measured calibrates the fuel model to your car.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(value = odo, onValueChange = { odo = it }, label = { Text("Odometer (km)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = litres, onValueChange = { litres = it }, label = { Text("Litres filled") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Rs / L") }, singleLine = true, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        }
        LabeledRow("App measured since last full tank", Fmt.litres(obdLitres))
        val l = litres.toDoubleOrNull()
        if (l != null && l > settings.tankCapacityL * 1.05) {
            Text("That is more than the ${Fmt.num(settings.tankCapacityL, 0)} L tank — check the number.", style = MaterialTheme.typography.labelSmall, color = MiraColors.Amber)
        }
        if (l != null && obdLitres > 0.5) {
            Text("Measured ÷ pump = ${"%.2f".format(Locale.US, obdLitres / l)} (1.00 = perfect)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Button(onClick = {
            val lv = litres.toDoubleOrNull() ?: return@Button
            a.recordFillUp(odo.toDoubleOrNull(), lv, obdLitres, price.toDoubleOrNull())
            litres = ""
        }, enabled = (litres.toDoubleOrNull() ?: 0.0) > 0, modifier = Modifier.fillMaxWidth()) { Text("Save fill-up") }
    }

    SectionTitle("Calibration")
    AppCard {
        val calibrated = cal?.isCalibrated == true
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (calibrated) "Calibrated" else "Not calibrated yet", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            StatusPill(if (calibrated) HealthStatus.HEALTHY else HealthStatus.INSUFFICIENT_DATA, if (calibrated) "v${cal?.version}" else "Need 2 fills")
        }
        LabeledRow("Correction factor", "%.3f".format(Locale.US, cal?.calibrationFactor ?: 1.0))
        LabeledRow("Fill-ups used", "${cal?.fillUpCount ?: 0} (${Fmt.litres(cal?.totalActualLitresSampled ?: 0.0)})")
        LabeledRow("Volumetric efficiency base", "%.2f".format(Locale.US, cal?.volumetricEfficiencyBase ?: 0.82))
        cal?.notes?.let { Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }

    if (fillUps.isNotEmpty()) {
        SectionTitle("Fill-up history")
        AppCard {
            val sorted = fillUps.sortedBy { it.timestampMs }
            sorted.reversed().take(12).forEach { f ->
                val idx = sorted.indexOf(f)
                val prev = sorted.getOrNull(idx - 1)
                val realKmpl = if (prev != null && f.odometerKm > prev.odometerKm && f.actualLitresPurchased > 0) (f.odometerKm - prev.odometerKm) / f.actualLitresPurchased else null
                Column {
                    Row {
                        Text(Fmt.date(f.timestampMs), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(Fmt.rs(f.actualLitresPurchased * f.pricePerLitrePkr), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(
                        "${Fmt.litres(f.actualLitresPurchased)} pump · ${Fmt.litres(f.obdEstimatedLitresSinceLastFull)} measured" +
                            (realKmpl?.let { " · real ${Fmt.kmpl(it)}" } ?: "") +
                            (if (f.includedInCalibration) "" else " · not used for calibration"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

// ------------------------------------------------------------------ settings

@Composable
private fun SettingsTab(s: Settings, a: GarageActions) {
    var editFriend by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    var confirmDeleteSim by remember { mutableStateOf(false) }

    SectionTitle("Ledger")
    AppCard(onClick = { editFriend = true }) {
        LabeledRow("Car-pool friend's name", s.friendName)
    }

    SectionTitle("Trips")
    AppCard {
        var autoEnd by remember(s.autoEndDelaySec) { mutableFloatStateOf(s.autoEndDelaySec / 60f) }
        LabeledRow("Auto-end after engine off", "${autoEnd.toInt()} min")
        Slider(value = autoEnd, onValueChange = { autoEnd = it }, valueRange = 2f..15f, steps = 12,
            onValueChangeFinished = { a.updateSettings { it.copy(autoEndDelaySec = autoEnd.toLong() * 60L) } })
        ToggleRow("Keep screen on while recording", s.keepScreenOn) { v -> a.updateSettings { it.copy(keepScreenOn = v) } }
        var tank by remember(s.tankCapacityL) { mutableFloatStateOf(s.tankCapacityL.toFloat()) }
        LabeledRow("Fuel tank size", "${tank.toInt()} L")
        Slider(value = tank, onValueChange = { tank = it }, valueRange = 20f..45f, steps = 24,
            onValueChangeFinished = { a.updateSettings { it.copy(tankCapacityL = tank.toDouble()) } })
    }

    SectionTitle("Health")
    AppCard {
        ToggleRow("Maintenance alerts after trips", s.maintenanceAlerts) { v -> a.updateSettings { it.copy(maintenanceAlerts = v) } }
        var keep by remember(s.rawRetentionDays) { mutableFloatStateOf(s.rawRetentionDays.toFloat()) }
        LabeledRow("Keep raw sensor logs for", "${keep.toInt()} days")
        Slider(value = keep, onValueChange = { keep = it }, valueRange = 7f..365f,
            onValueChangeFinished = { a.updateSettings { it.copy(rawRetentionDays = keep.toInt()) } })
        Text("Trip health summaries are kept forever; only the second-by-second raw log is pruned to save space.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = a.rebuildHealth, modifier = Modifier.fillMaxWidth()) { Text("Rebuild health history from raw logs") }
    }

    SectionTitle("Data")
    AppCard {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = a.backup, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Backup, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Backup") }
            OutlinedButton(onClick = { confirmRestore = true }, modifier = Modifier.weight(1f)) { Icon(Icons.Filled.Restore, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Restore") }
        }
        Text("Backup saves every trip, payment, fill-up, service and health record in one file (save it to Google Drive or WhatsApp yourself).", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick = a.exportHealth, modifier = Modifier.fillMaxWidth()) { Text("Export trip health data (CSV)") }
        OutlinedButton(onClick = a.exportChecks, modifier = Modifier.fillMaxWidth()) { Text("Export per-trip health checks (CSV)") }
        TextButton(onClick = { confirmDeleteSim = true }) { Text("Delete all simulator trips", color = MaterialTheme.colorScheme.error) }
    }

    AppCard {
        LabeledRow("Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        Text("Built for the 2014 Daihatsu Mira e:S (LA300S, KF-VE). Fuel figures are estimates from OBD-II data; calibrate with full-tank fill-ups for best accuracy.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }

    if (editFriend) {
        var name by remember { mutableStateOf(s.friendName) }
        AlertDialog(
            onDismissRequest = { editFriend = false },
            title = { Text("Car-pool friend") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = { Button(onClick = { a.updateSettings { it.copy(friendName = name.trim().ifBlank { "Friend" }) }; editFriend = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editFriend = false }) { Text("Cancel") } }
        )
    }
    if (confirmRestore) {
        ConfirmDialog(
            title = "Restore a backup?",
            text = "Everything currently in the app is replaced by the backup file, then the app restarts. Make a backup first if unsure.",
            confirmLabel = "Choose file",
            destructive = true,
            onConfirm = a.restore,
            onDismiss = { confirmRestore = false }
        )
    }
    if (confirmDeleteSim) {
        ConfirmDialog(
            title = "Delete simulator trips?",
            text = "Removes every trip tagged SIM together with its ledger amounts and health data.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = a.deleteSimTrips,
            onDismiss = { confirmDeleteSim = false }
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun NumberDialog(
    title: String,
    body: String,
    unit: String,
    value: String,
    onValue: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(body, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = value, onValueChange = onValue, label = { Text(unit) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            }
        },
        confirmButton = { Button(onClick = { onSave(); onDismiss() }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
