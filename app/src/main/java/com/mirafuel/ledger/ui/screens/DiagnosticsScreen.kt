package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.bluetooth.DiscoveredAdapter
import com.mirafuel.ledger.database.entity.CalibrationProfileEntity
import com.mirafuel.ledger.database.entity.FillUpRecordEntity
import com.mirafuel.ledger.database.entity.SensorAvailabilityStatus
import com.mirafuel.ledger.database.entity.SupportedSensorEntity
import com.mirafuel.ledger.obd.DtcReadResult
import com.mirafuel.ledger.obd.ProbedSensorRecord
import com.mirafuel.ledger.obd.SimulatedElm327Transport

@Composable
fun DiagnosticsScreen(
    pairedAdapters: List<DiscoveredAdapter>,
    supportedSensors: List<SupportedSensorEntity>,
    probedSensors: List<ProbedSensorRecord>,
    loggedReadingsCount: Int,
    dtcResult: DtcReadResult?,
    calibrationProfile: CalibrationProfileEntity?,
    fillUps: List<FillUpRecordEntity>,
    onRefreshAdapters: () -> Unit,
    onConnectAdapter: (DiscoveredAdapter) -> Unit,
    onConnectSimulator: (SimulatedElm327Transport.Scenario) -> Unit,
    onDisconnect: () -> Unit,
    onRunFullSensorDiscovery: () -> Unit,
    onExportRawSensorLog: () -> Unit,
    onReadDtcs: () -> Unit,
    onRecordFillUp: (Double, Double, Double) -> Unit
) {
    var odoInput by remember { mutableStateOf("") }
    var actualLitresInput by remember { mutableStateOf("") }
    var obdLitresInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("OBD-II, DTC & Research", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // Bluetooth Adapter Selection + Simulator
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ELM327 Adapters", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onRefreshAdapters) { Text("Refresh") }
                        TextButton(onClick = onDisconnect) { Text("Disconnect") }
                    }
                }
                pairedAdapters.forEach { adapter ->
                    OutlinedButton(
                        onClick = { onConnectAdapter(adapter) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${adapter.name} (${adapter.transportType.name})")
                    }
                }
                Button(
                    onClick = { onConnectSimulator(SimulatedElm327Transport.Scenario.KARACHI_COMMUTE) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Connect Mira e:S Simulator (Karachi Eco Idle)")
                }
            }
        }

        // DTC Code Read Card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Diagnostic Trouble Codes (DTC)", fontWeight = FontWeight.Bold)
                    Button(onClick = onReadDtcs) {
                        Text("Read DTCs")
                    }
                }
                if (dtcResult == null) {
                    Text("Tap Read DTCs while connected to check Mode 03 (Confirmed), 07 (Pending), and 0A (Permanent) codes.", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text(
                        "MIL: ${if (dtcResult.milOn) "ON" else "OFF"} • ECU Count: ${dtcResult.ecuReportedCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (dtcResult.milOn) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    if (dtcResult.allCodes.isEmpty()) {
                        Text("No trouble codes stored.", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        dtcResult.allCodes.forEach { dtc ->
                            Text(
                                "${dtc.code} [${dtc.category.label}] (${dtc.ecuAddress}): ${dtc.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // Full Sensor Discovery & Raw Data Export Card
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Sensor Discovery & Research Log", fontWeight = FontWeight.Bold)
                Text(
                    "Probes all ECU-transmitted Mode 01 PIDs (0100–01C0), logs raw ELM327 hex frames to SQLite, and exports CSV for research. Logged readings: $loggedReadingsCount",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onRunFullSensorDiscovery, modifier = Modifier.weight(1f)) {
                        Text("Discover & Log All")
                    }
                    OutlinedButton(onClick = onExportRawSensorLog, modifier = Modifier.weight(1f)) {
                        Text("Export Log CSV")
                    }
                }
                if (probedSensors.isNotEmpty()) {
                    Text("Latest Discovery Probe (${probedSensors.size} PIDs):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    probedSensors.forEach { rec ->
                        val valText = rec.parsedValue?.let { "%.2f %s".format(it, rec.unit) } ?: "Raw: ${rec.rawResponse.take(28)}"
                        Text(
                            "${rec.pidCode} ${rec.name} -> $valText",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (rec.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }

        // Fuel Calibration Workflow
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Full-Tank Calibration", fontWeight = FontWeight.Bold)
                val statusLabel = if (calibrationProfile?.isCalibrated == true) {
                    "CALIBRATED (Factor: ${"%.3f".format(calibrationProfile.calibrationFactor)} across ${calibrationProfile.fillUpCount} fill-ups)"
                } else {
                    "UNCALIBRATED (Baseline VE=${"%.2f".format(calibrationProfile?.volumetricEfficiencyBase ?: 0.82)})"
                }
                Text(statusLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                OutlinedTextField(value = odoInput, onValueChange = { odoInput = it }, label = { Text("Odometer (km)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = actualLitresInput, onValueChange = { actualLitresInput = it }, label = { Text("Actual Litres Purchased") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = obdLitresInput, onValueChange = { obdLitresInput = it }, label = { Text("OBD-Estimated Litres Since Last Full") }, modifier = Modifier.fillMaxWidth())
                Button(onClick = {
                    val odo = odoInput.toDoubleOrNull() ?: return@Button
                    val act = actualLitresInput.toDoubleOrNull() ?: return@Button
                    val obd = obdLitresInput.toDoubleOrNull() ?: return@Button
                    onRecordFillUp(odo, act, obd)
                    odoInput = ""; actualLitresInput = ""; obdLitresInput = ""
                }) {
                    Text("Save Full-Tank Fill-Up")
                }
                fillUps.take(3).forEach { f ->
                    Text(
                        "Odo ${"%.0f".format(f.odometerKm)} km: Actual ${"%.2f".format(f.actualLitresPurchased)} L vs OBD ${"%.2f".format(f.obdEstimatedLitresSinceLastFull)} L (ratio ${"%.3f".format(f.ratioActualToEstimated)})",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // Sensor Availability Screen
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("ECU Sensor Availability", fontWeight = FontWeight.Bold)
                if (supportedSensors.isEmpty()) {
                    Text("Connect to ECU or Simulator to run dynamic Mode 01 PID discovery.", style = MaterialTheme.typography.bodySmall)
                } else {
                    supportedSensors.forEach { s ->
                        val color = when (s.status) {
                            SensorAvailabilityStatus.SUPPORTED -> MaterialTheme.colorScheme.primary
                            SensorAvailabilityStatus.COMMUNICATION_ERROR -> MaterialTheme.colorScheme.error
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${s.pid} ${s.name}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(s.status.name, style = MaterialTheme.typography.labelSmall, color = color)
                        }
                    }
                }
            }
        }
    }
}
