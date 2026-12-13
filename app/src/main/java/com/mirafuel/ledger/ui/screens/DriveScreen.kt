package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.maintenance.engine.VehicleHealthReport
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import com.mirafuel.ledger.trips.ActiveTripState
import com.mirafuel.ledger.trips.EngineOperationalState
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.MonthLedger
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.ArcGauge
import com.mirafuel.ledger.ui.components.ConnectionPill
import com.mirafuel.ledger.ui.components.KpiTile
import com.mirafuel.ledger.ui.components.ScreenHeader
import com.mirafuel.ledger.ui.components.SectionTitle
import com.mirafuel.ledger.ui.components.Tag
import com.mirafuel.ledger.ui.components.categoryColor
import com.mirafuel.ledger.ui.components.categoryShort
import com.mirafuel.ledger.ui.components.connectionUi
import com.mirafuel.ledger.ui.components.statusColor
import com.mirafuel.ledger.ui.theme.MiraColors
import com.mirafuel.ledger.ui.theme.NumberStyle

@Composable
fun DriveScreen(
    connectionState: BluetoothConnectionState,
    ecuStatus: EcuStatus,
    sensors: LiveSensorSnapshot,
    activeTrip: ActiveTripState,
    friendName: String,
    odometerKm: Double?,
    petrolPricePkr: Double,
    monthLedger: MonthLedger?,
    health: VehicleHealthReport,
    lastTrip: TripEntity?,
    permissionsMissing: Boolean,
    batteryOptimized: Boolean,
    onRequestPermissions: () -> Unit,
    onRequestBatteryExemption: () -> Unit,
    onConnectionClick: () -> Unit,
    onStartTrip: (TripCategory) -> Unit,
    onPauseTrip: () -> Unit,
    onResumeTrip: () -> Unit,
    onEndTrip: () -> Unit,
    onCorrectTrip: (Long, TripCategory, Double?, Double?, String) -> Unit,
    onOpenTrip: (Long) -> Unit,
    onOpenHealth: () -> Unit,
    onOpenLedger: () -> Unit
) {
    var confirmEnd by remember { mutableStateOf(false) }
    var showCorrection by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenHeader(
            title = "Mira e:S",
            subtitle = if (odometerKm != null) "Odometer ${Fmt.odometer(odometerKm)} · Petrol ${Fmt.rs(petrolPricePkr, true)}/L" else "Petrol ${Fmt.rs(petrolPricePkr, true)}/L"
        ) {
            ConnectionPill(connectionState, ecuStatus, onConnectionClick)
        }

        if (permissionsMissing || batteryOptimized) {
            SetupCard(permissionsMissing, batteryOptimized, onRequestPermissions, onRequestBatteryExemption)
        }

        if (activeTrip.isRecording) {
            ActiveTripPanel(activeTrip, sensors, connectionState, ecuStatus, onPauseTrip, onResumeTrip, { confirmEnd = true }, { showCorrection = true })
        } else {
            IdlePanel(friendName, monthLedger, health, lastTrip, sensors, ecuStatus, onStartTrip, onOpenTrip, onOpenHealth, onOpenLedger)
        }
    }

    if (confirmEnd) {
        AlertDialog(
            onDismissRequest = { confirmEnd = false },
            title = { Text("End this trip?") },
            text = { Text("${Fmt.km(activeTrip.distanceKm)} · ${Fmt.litres(activeTrip.fuelConsumedLitres)} · ${Fmt.rs(activeTrip.costPkr)} will be saved as ${activeTrip.category.displayName}.") },
            confirmButton = {
                Button(onClick = { confirmEnd = false; onEndTrip() }, colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)) { Text("End trip") }
            },
            dismissButton = { TextButton(onClick = { confirmEnd = false }) { Text("Keep recording") } }
        )
    }

    if (showCorrection && activeTrip.tripId != null) {
        var fuelInput by remember { mutableStateOf("%.3f".format(java.util.Locale.US, activeTrip.fuelConsumedLitres)) }
        var distInput by remember { mutableStateOf("%.2f".format(java.util.Locale.US, activeTrip.distanceKm)) }
        var noteInput by remember { mutableStateOf("") }
        var selectedCat by remember { mutableStateOf(activeTrip.category) }
        AlertDialog(
            onDismissRequest = { showCorrection = false },
            title = { Text("Correct this trip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Use if the category is wrong or the adapter dropped out.", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripCategory.entries.forEach { cat ->
                            FilterChip(selected = selectedCat == cat, onClick = { selectedCat = cat }, label = { Text(categoryShort(cat)) })
                        }
                    }
                    OutlinedTextField(value = fuelInput, onValueChange = { fuelInput = it }, label = { Text("Fuel (L)") }, singleLine = true)
                    OutlinedTextField(value = distInput, onValueChange = { distInput = it }, label = { Text("Distance (km)") }, singleLine = true)
                    OutlinedTextField(value = noteInput, onValueChange = { noteInput = it }, label = { Text("Reason (audit trail)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCorrectTrip(activeTrip.tripId, selectedCat, fuelInput.toDoubleOrNull(), distInput.toDoubleOrNull(), noteInput.ifBlank { "Manual correction during trip" })
                    showCorrection = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCorrection = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SetupCard(permissionsMissing: Boolean, batteryOptimized: Boolean, onPerms: () -> Unit, onBattery: () -> Unit) {
    AppCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Warning, contentDescription = null, tint = MiraColors.Amber)
            Spacer(Modifier.width(10.dp))
            Text("Finish setup for reliable trips", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
        }
        if (permissionsMissing) {
            Text("Location, Bluetooth and notifications are needed to record distance and talk to the adapter.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
            Button(onClick = onPerms) { Text("Grant permissions") }
        }
        if (batteryOptimized) {
            Text("Android may stop recording in the background during long Karachi commutes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
            OutlinedButton(onClick = onBattery) { Text("Allow background recording") }
        }
    }
}

@Composable
private fun IdlePanel(
    friendName: String,
    month: MonthLedger?,
    health: VehicleHealthReport,
    lastTrip: TripEntity?,
    sensors: LiveSensorSnapshot,
    ecuStatus: EcuStatus,
    onStartTrip: (TripCategory) -> Unit,
    onOpenTrip: (Long) -> Unit,
    onOpenHealth: () -> Unit,
    onOpenLedger: () -> Unit
) {
    SectionTitle("Start a trip")
    StartTile(
        title = "Car pooling",
        subtitle = "Split 50/50 with $friendName",
        icon = Icons.Filled.Group,
        color = MiraColors.CarPool,
        primary = true,
        onClick = { onStartTrip(TripCategory.CAR_POOLING) }
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StartTile("Office (solo)", "100% mine", Icons.Filled.Work, MiraColors.OfficeSelf, false, Modifier.weight(1f)) { onStartTrip(TripCategory.OFFICE_SELF) }
        StartTile("Personal", "100% mine", Icons.Filled.Person, MiraColors.Personal, false, Modifier.weight(1f)) { onStartTrip(TripCategory.PERSONAL) }
    }

    SectionTitle("This month")
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiTile(
            label = "My fuel spend",
            value = Fmt.rs(month?.summary?.ownerTotalExpensePkr ?: 0.0),
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpenLedger),
            icon = Icons.Filled.LocalGasStation,
            caption = "${month?.summary?.let { it.carPoolingTripsCount + it.officeSelfTripsCount + it.personalTripsCount } ?: 0} trips · ${Fmt.km(month?.summary?.totalDistanceKm ?: 0.0)}"
        )
        KpiTile(
            label = "$friendName owes",
            value = Fmt.rs((month?.balance ?: 0.0).coerceAtLeast(0.0)),
            modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpenLedger),
            icon = Icons.Filled.Group,
            accent = MiraColors.CarPool,
            caption = "of ${Fmt.rs(month?.summary?.friendSharePkr ?: 0.0)} share"
        )
    }
    HealthStrip(health, onOpenHealth)

    if (ecuStatus is EcuStatus.Ready && sensors.communicationHealthy) {
        SectionTitle("Live engine")
        LiveGrid(sensors)
    }

    if (lastTrip != null && lastTrip.isCompleted) {
        SectionTitle("Last trip")
        AppCard(onClick = { onOpenTrip(lastTrip.id) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(categoryColor(lastTrip.category)))
                Spacer(Modifier.width(8.dp))
                Text("${categoryShort(lastTrip.category)} · ${Fmt.dayHeader(lastTrip.startTimestampMs)} ${Fmt.time(lastTrip.startTimestampMs)}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                MiniStat("Distance", Fmt.km(lastTrip.distanceKm))
                MiniStat("Fuel", Fmt.litres(lastTrip.estimatedFuelLitres))
                MiniStat("Economy", Fmt.kmpl(if (lastTrip.estimatedFuelLitres > 0) lastTrip.distanceKm / lastTrip.estimatedFuelLitres else null))
                MiniStat("Cost", Fmt.rs(lastTrip.fuelExpensePkr))
            }
        }
    }
}

@Composable
private fun HealthStrip(health: VehicleHealthReport, onOpenHealth: () -> Unit) {
    val attention = health.attention
    val predicted = health.predicted.firstOrNull()
    val color = statusColor(health.overallStatus)
    AppCard(onClick = onOpenHealth) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = color)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                val title = when {
                    health.overallStatus == HealthStatus.INSUFFICIENT_DATA -> "Health: learning your car"
                    attention.isNotEmpty() -> "${attention.size} item${if (attention.size > 1) "s" else ""} to check"
                    else -> "Car health ${health.overallScore}/100"
                }
                Text(title, style = MaterialTheme.typography.titleSmall)
                val sub = when {
                    health.overallStatus == HealthStatus.INSUFFICIENT_DATA -> "Drive a few warm trips with the adapter connected."
                    attention.isNotEmpty() -> attention.first().let { "${it.component.shortName}: ${it.headline}" }
                    predicted?.kmToAttention != null -> "${predicted.component.shortName} trending — ${predicted.headline.lowercase()}"
                    else -> "All monitored systems look normal"
                }
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (health.overallStatus != HealthStatus.INSUFFICIENT_DATA) {
                Text("${health.overallScore}", style = MaterialTheme.typography.headlineSmall.merge(NumberStyle), color = color)
            }
        }
    }
}

@Composable
private fun StartTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (primary) color.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = if (primary) 20.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(if (primary) 48.dp else 40.dp).clip(CircleShape).background(color.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) { Icon(icon, contentDescription = null, tint = color) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = if (primary) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (primary) Icon(Icons.Filled.PlayArrow, contentDescription = "Start", tint = color, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun ActiveTripPanel(
    trip: ActiveTripState,
    sensors: LiveSensorSnapshot,
    connectionState: BluetoothConnectionState,
    ecuStatus: EcuStatus,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onEnd: () -> Unit,
    onCorrect: () -> Unit
) {
    val catColor = categoryColor(trip.category)
    val conn = connectionUi(connectionState, ecuStatus)
    AppCard(borderColor = catColor.copy(alpha = 0.5f)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (trip.isPaused) MiraColors.Amber else MiraColors.Red))
            Spacer(Modifier.width(8.dp))
            Text(if (trip.isPaused) "PAUSED" else "RECORDING", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Tag(trip.category.displayName, catColor)
            if (trip.simulated) { Spacer(Modifier.width(6.dp)); Tag("SIM", MiraColors.Violet) }
            Spacer(Modifier.weight(1f))
            Text(Fmt.clock(trip.durationSeconds), style = MaterialTheme.typography.titleMedium.merge(NumberStyle))
        }
        if (trip.engineState == EngineOperationalState.ECO_IDLE_AUTO_STOP) {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MiraColors.Teal.copy(alpha = 0.15f)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.Eco, contentDescription = null, tint = MiraColors.Teal, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Eco Idle stop — engine off, no fuel used", style = MaterialTheme.typography.labelLarge, color = MiraColors.Teal)
            }
        }
        if (!conn.connected) {
            Text("OBD not connected — distance from GPS only. Reconnecting automatically…", style = MaterialTheme.typography.bodySmall, color = MiraColors.Amber)
        }
    }

    // Speed gauge + economy
    Row(verticalAlignment = Alignment.CenterVertically) {
        ArcGauge(
            value = sensors.speedKmh,
            max = 120.0,
            label = "Speed",
            unit = "km/h",
            size = 190.dp,
            color = catColor
        )
        Spacer(Modifier.width(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            val inst = if (trip.currentFuelRateLph > 0.05 && (sensors.speedKmh ?: 0.0) > 3) (sensors.speedKmh ?: 0.0) / trip.currentFuelRateLph else null
            KpiTile("Right now", Fmt.num(inst, 1), unit = "km/L", modifier = Modifier.fillMaxWidth(), icon = Icons.Filled.Speed, caption = "${Fmt.num(trip.currentFuelRateLph, 2)} L/h")
            KpiTile("Trip average", Fmt.num(trip.kmPerLitre, 1), unit = "km/L", modifier = Modifier.fillMaxWidth(), icon = Icons.Filled.LocalGasStation)
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiTile("Distance", Fmt.num(trip.distanceKm, 2), unit = "km", modifier = Modifier.weight(1f))
        KpiTile("Fuel", Fmt.num(trip.fuelConsumedLitres, 3), unit = "L", modifier = Modifier.weight(1f))
        KpiTile("Cost", Fmt.rs(trip.costPkr), modifier = Modifier.weight(1f), accent = catColor)
    }
    LiveGrid(sensors, extra = trip)

    Text(
        "${trip.statusMessage} · ${methodLabel(trip.calculationMethod.name)} · confidence ${trip.confidenceLevel.name.lowercase()}" +
            if (trip.hasIncompleteData) " · data gap flagged" else "",
        style = MaterialTheme.typography.bodySmall,
        color = if (trip.hasIncompleteData) MiraColors.Amber else MaterialTheme.colorScheme.onSurfaceVariant
    )

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        if (trip.isPaused) {
            Button(onClick = onResume, modifier = Modifier.weight(1f).height(56.dp)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Resume")
            }
        } else {
            OutlinedButton(onClick = onPause, modifier = Modifier.weight(1f).height(56.dp)) {
                Icon(Icons.Filled.Pause, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Pause")
            }
        }
        Button(
            onClick = onEnd,
            modifier = Modifier.weight(1.4f).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
        ) {
            Icon(Icons.Filled.Stop, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("End trip")
        }
    }
    TextButton(onClick = onCorrect, modifier = Modifier.fillMaxWidth()) { Text("Wrong category or bad data? Correct this trip") }
}

private fun methodLabel(name: String) = when (name) {
    "DIRECT_ECU" -> "ECU fuel rate"
    "MAF_ESTIMATED" -> "MAF model"
    "MAP_ESTIMATED" -> "Speed-density model"
    "CALIBRATED_MODEL" -> "Calibrated model"
    else -> name
}

@Composable
private fun LiveGrid(s: LiveSensorSnapshot, extra: ActiveTripState? = null) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        KpiTile("RPM", Fmt.num(s.rpm, 0), modifier = Modifier.weight(1f), icon = Icons.Filled.Speed)
        KpiTile("Coolant", Fmt.num(s.coolantTempC, 0), unit = "°C", modifier = Modifier.weight(1f), icon = Icons.Filled.Thermostat,
            accent = when { (s.coolantTempC ?: 0.0) > 104 -> MiraColors.Red; (s.coolantTempC ?: 90.0) < 70 -> MiraColors.Sky; else -> MiraColors.Teal })
        KpiTile("Battery", Fmt.num(s.moduleVoltageV, 1), unit = "V", modifier = Modifier.weight(1f), icon = Icons.Filled.BatteryChargingFull,
            accent = if ((s.moduleVoltageV ?: 14.0) < 12.0) MiraColors.Red else MiraColors.Teal)
    }
    if (extra != null) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile("Eco Idle off", Fmt.duration(extra.ecoIdleStoppedSeconds), modifier = Modifier.weight(1f), icon = Icons.Filled.Eco, caption = "engine stopped")
            KpiTile("Idling", Fmt.duration(extra.stationaryIdleSeconds), modifier = Modifier.weight(1f), caption = "engine on, still")
            KpiTile("Load", Fmt.num(s.calculatedLoadPct, 0), unit = "%", modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}
