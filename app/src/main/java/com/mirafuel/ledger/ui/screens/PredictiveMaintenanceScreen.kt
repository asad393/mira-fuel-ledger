package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.MaintenanceSnapshotEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PredictiveMaintenanceScreen(
    snapshots: List<MaintenanceSnapshotEntity>,
    onAnalyzeNow: () -> Unit,
    onExportMaintenanceCsv: () -> Unit
) {
    val latest = snapshots.firstOrNull()
    val fmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Predictive Maintenance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onAnalyzeNow, modifier = Modifier.weight(1f)) {
                Text("Analyze Data Now")
            }
            OutlinedButton(onClick = onExportMaintenanceCsv, modifier = Modifier.weight(1f)) {
                Text("Export Health CSV")
            }
        }

        if (latest == null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("No health analysis logged yet", fontWeight = FontWeight.Bold)
                    Text(
                        "Predictive Maintenance runs automatically at the end of each drive, or tap 'Analyze Data Now' above after polling/discovering sensors.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            // Overall Health Score Card
            val overallColor = statusColor(latest.overallStatus)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Vehicle Health Score", style = MaterialTheme.typography.labelSmall)
                            Text("${latest.overallHealthScore} / 100", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = overallColor)
                        }
                        AssistChip(
                            onClick = {},
                            label = { Text(latest.overallStatus.name, fontWeight = FontWeight.Bold, color = overallColor) }
                        )
                    }
                    Text(
                        "Evaluated: ${fmt.format(Date(latest.timestampMs))}" + (latest.tripId?.let { " (Trip #$it)" } ?: " (On-demand scan)"),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Active Warnings Alert Banner
            if (latest.activeWarnings.isNotBlank()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Attention Needed", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        Text(latest.activeWarnings, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            // 1. Vacuum Leak & Dirty MAF Detector
            SubsystemCard(
                title = "1. Vacuum Leak & Dirty MAF",
                status = latest.mafVacuumStatus,
                metrics = listOf(
                    "MAF vs Speed-Density: ${latest.mafVsSdDivergencePct?.let { "%+.1f%%".format(it) } ?: "N/A"}",
                    "Avg Long-Term Fuel Trim: ${latest.avgLtftPct?.let { "%+.2f%%".format(it) } ?: "N/A"}"
                ),
                hint = "Flags >15% MAF/MAP divergence or LTFT > ±8%."
            )

            // 2. Catalytic Converter & O2 Sensor Health
            SubsystemCard(
                title = "2. Catalyst & O2 Sensors (0114/0115)",
                status = latest.catO2Status,
                metrics = listOf(
                    "Upstream O2 Swing: ${latest.o2UpstreamAmpV?.let { "%.3f V".format(it) } ?: "N/A"}",
                    "Downstream O2 Swing: ${latest.o2DownstreamAmpV?.let { "%.3f V".format(it) } ?: "N/A"}",
                    "Cat Dampening Ratio: ${latest.catEfficiencyRatio?.let { "%.0f%%".format(it * 100) } ?: "N/A"}"
                ),
                hint = "Healthy catalyst keeps downstream O2 much steadier than upstream."
            )

            // 3. EGR Valve Sticking Detector
            SubsystemCard(
                title = "3. EGR Valve Sticking (012C/012D)",
                status = latest.egrStatus,
                metrics = listOf(
                    "Avg EGR Error: ${latest.avgEgrErrorPct?.let { "%.2f%%".format(it) } ?: "N/A"}",
                    "Peak EGR Error: ${latest.peakEgrErrorPct?.let { "%.2f%%".format(it) } ?: "N/A"}"
                ),
                hint = "Sustained error > 15% when EGR is commanded signals carbon buildup."
            )

            // 4. Eco Idle Battery & Alternator Monitor
            SubsystemCard(
                title = "4. Eco Idle Battery & Alternator (0142)",
                status = latest.batteryAlternatorStatus,
                metrics = listOf(
                    "Min Restart/Idle Voltage: ${latest.minRestartVoltageV?.let { "%.2f V".format(it) } ?: "N/A"}",
                    "Avg Charging Voltage: ${latest.avgChargingVoltageV?.let { "%.2f V".format(it) } ?: "N/A"}"
                ),
                hint = "Healthy alternator: 13.5–14.9 V; Eco Idle restart dip >= 10.8 V."
            )

            // 5. Karachi Eco-Driving & Rupee Savings Coach
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("5. Karachi Eco-Driving Coach", fontWeight = FontWeight.Bold)
                        Text("${latest.ecoDrivingScore}/100", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Eco Idle Saved: Rs. ${"%.2f".format(latest.ecoIdleSavedPkr)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Stationary Idling Burned: Rs. ${"%.2f".format(latest.stationaryIdleBurnedPkr)}", style = MaterialTheme.typography.bodySmall)
                    Text("Hard-Pedal Launches (>55%): ${latest.hardPedalEvents}", style = MaterialTheme.typography.bodySmall)
                }
            }

            // Logged Drive History
            if (snapshots.size > 1) {
                Text("Logged Maintenance History (${snapshots.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                snapshots.take(10).forEach { snap ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    (snap.tripId?.let { "Trip #$it" } ?: "Scan") + " • Score ${snap.overallHealthScore}/100",
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Text(snap.overallStatus.name, color = statusColor(snap.overallStatus), style = MaterialTheme.typography.labelSmall)
                            }
                            Text(fmt.format(Date(snap.timestampMs)) + " • Eco ${snap.ecoDrivingScore}/100 • Saved Rs.${"%.1f".format(snap.ecoIdleSavedPkr)}", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubsystemCard(
    title: String,
    status: HealthStatus,
    metrics: List<String>,
    hint: String
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text(status.name, fontWeight = FontWeight.Bold, color = statusColor(status), style = MaterialTheme.typography.labelSmall)
            }
            metrics.forEach { m ->
                Text(m, style = MaterialTheme.typography.bodySmall)
            }
            Text(hint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun statusColor(status: HealthStatus): Color = when (status) {
    HealthStatus.HEALTHY -> MaterialTheme.colorScheme.primary
    HealthStatus.WATCH -> Color(0xFFFFB74D)
    HealthStatus.WARNING -> MaterialTheme.colorScheme.error
    HealthStatus.INSUFFICIENT_DATA -> MaterialTheme.colorScheme.onSurfaceVariant
}
