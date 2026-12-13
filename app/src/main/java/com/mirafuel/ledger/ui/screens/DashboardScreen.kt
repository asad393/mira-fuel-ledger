package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.sensors.LiveSensorSnapshot
import com.mirafuel.ledger.trips.ActiveTripState
import com.mirafuel.ledger.trips.EngineOperationalState

@Composable
fun DashboardScreen(
    connectionState: BluetoothConnectionState,
    ecuStatus: EcuStatus,
    sensors: LiveSensorSnapshot,
    activeTrip: ActiveTripState,
    petrolPricePkr: Double,
    onStartTrip: (TripCategory) -> Unit,
    onPauseTrip: () -> Unit,
    onResumeTrip: () -> Unit,
    onEndTrip: () -> Unit,
    onEmergencyCorrect: (Long, TripCategory, Double?, Double?, String) -> Unit
) {
    var showEmergencyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Connection & ECU Status Card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("2014 Daihatsu Mira e:S (658cc)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val btText = when (connectionState) {
                    is BluetoothConnectionState.Connected -> "BT: Connected (${connectionState.deviceName} • ${connectionState.transportType.name})"
                    is BluetoothConnectionState.Connecting -> "BT: Connecting to ${connectionState.deviceName}..."
                    is BluetoothConnectionState.Error -> "BT Error: ${connectionState.message}"
                    BluetoothConnectionState.Disconnected -> "BT: Disconnected"
                }
                val ecuText = when (ecuStatus) {
                    is EcuStatus.Ready -> "ECU: ${ecuStatus.initResult.protocolDescription} @ ${ecuStatus.initResult.detectedEcuAddress}"
                    EcuStatus.Initializing -> "ECU: Initializing ELM327 & discovering PIDs..."
                    is EcuStatus.CommunicationError -> "ECU Error: ${ecuStatus.message}"
                    EcuStatus.Idle -> "ECU: Idle"
                }
                Text(btText, style = MaterialTheme.typography.bodySmall)
                Text(ecuText, style = MaterialTheme.typography.bodySmall)
                Text("Petrol Price: Rs. ${"%.2f".format(petrolPricePkr)} / L", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        // Live Telemetry Grid
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("RPM", sensors.rpm?.let { "%.0f".format(it) } ?: "--", "rpm", Modifier.weight(1f))
            MetricCard("Speed", sensors.speedKmh?.let { "%.0f".format(it) } ?: "--", "km/h", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("MAP", sensors.mapKpa?.let { "%.0f".format(it) } ?: "--", "kPa", Modifier.weight(1f))
            MetricCard("Fuel Rate", "%.2f".format(activeTrip.currentFuelRateLph), "L/h", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricCard("Coolant", sensors.coolantTempC?.let { "%.0f".format(it) } ?: "--", "°C", Modifier.weight(1f))
            MetricCard("Voltage", sensors.moduleVoltageV?.let { "%.1f".format(it) } ?: "--", "V", Modifier.weight(1f))
        }

        // Active Trip Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (activeTrip.isRecording) "ACTIVE: ${activeTrip.category.displayName.uppercase()}" else "NO ACTIVE TRIP",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (activeTrip.isRecording) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activeTrip.engineState == EngineOperationalState.ECO_IDLE_AUTO_STOP) {
                        AssistChip(onClick = {}, label = { Text("ECO IDLE STOP") })
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Distance", style = MaterialTheme.typography.labelSmall)
                        Text("${"%.2f".format(activeTrip.distanceKm)} km", style = MaterialTheme.typography.titleLarge)
                    }
                    Column {
                        Text("Duration", style = MaterialTheme.typography.labelSmall)
                        val mins = activeTrip.durationSeconds / 60
                        val secs = activeTrip.durationSeconds % 60
                        Text("%02d:%02d".format(mins, secs), style = MaterialTheme.typography.titleLarge)
                    }
                    Column {
                        Text("Fuel Used", style = MaterialTheme.typography.labelSmall)
                        Text("${"%.3f".format(activeTrip.fuelConsumedLitres)} L", style = MaterialTheme.typography.titleLarge)
                    }
                }

                Text(
                    "Method: ${activeTrip.calculationMethod.name} • Confidence: ${activeTrip.confidenceLevel.name}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "State: ${activeTrip.statusMessage}" + if (activeTrip.hasIncompleteData) " (Incomplete data gap flagged)" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (activeTrip.hasIncompleteData) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 3 Prominent Journey Buttons: Personal, Office Self, Car Pooling
        if (!activeTrip.isRecording) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onStartTrip(TripCategory.PERSONAL) },
                    modifier = Modifier.weight(1f).height(64.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text("PERSONAL\n(100% Mine)", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = { onStartTrip(TripCategory.OFFICE_SELF) },
                    modifier = Modifier.weight(1f).height(64.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text("OFFICE SELF\n(100% Mine)", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = { onStartTrip(TripCategory.CAR_POOLING) },
                    modifier = Modifier.weight(1f).height(64.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text("CAR POOLING\n(50/50 Split)", fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium)
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (activeTrip.isPaused) {
                    Button(onClick = onResumeTrip, modifier = Modifier.weight(1f)) { Text("Resume") }
                } else {
                    OutlinedButton(onClick = onPauseTrip, modifier = Modifier.weight(1f)) { Text("Pause") }
                }
                Button(
                    onClick = onEndTrip,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("End Trip")
                }
            }
            TextButton(
                onClick = { showEmergencyDialog = true },
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Emergency Manual Correction")
            }
        }
    }

    if (showEmergencyDialog && activeTrip.tripId != null) {
        var fuelInput by remember { mutableStateOf("%.3f".format(activeTrip.fuelConsumedLitres)) }
        var distInput by remember { mutableStateOf("%.2f".format(activeTrip.distanceKm)) }
        var noteInput by remember { mutableStateOf("Emergency manual correction") }
        var selectedCat by remember { mutableStateOf(activeTrip.category) }

        AlertDialog(
            onDismissRequest = { showEmergencyDialog = false },
            title = { Text("Emergency Trip Correction") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCat == cat,
                                onClick = { selectedCat = cat },
                                label = { Text(cat.displayName) }
                            )
                        }
                    }
                    OutlinedTextField(value = fuelInput, onValueChange = { fuelInput = it }, label = { Text("Fuel (L)") })
                    OutlinedTextField(value = distInput, onValueChange = { distInput = it }, label = { Text("Distance (km)") })
                    OutlinedTextField(value = noteInput, onValueChange = { noteInput = it }, label = { Text("Audit Reason") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEmergencyCorrect(
                        activeTrip.tripId,
                        selectedCat,
                        fuelInput.toDoubleOrNull(),
                        distInput.toDoubleOrNull(),
                        noteInput
                    )
                    showEmergencyDialog = false
                }) { Text("Save Audit") }
            },
            dismissButton = {
                TextButton(onClick = { showEmergencyDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricCard(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
