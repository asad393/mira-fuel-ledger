package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.accounting.LedgerSummary
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity
import com.mirafuel.ledger.reports.GeneratedReport
import com.mirafuel.ledger.reports.ReportPeriod

@Composable
fun FinancialsScreen(
    summary: LedgerSummary,
    currentPetrolPricePkr: Double,
    settlements: List<MonthlySettlementEntity>,
    onUpdatePetrolPrice: (Double) -> Unit,
    onSettleCurrentMonth: (Double) -> Unit,
    buildReport: (ReportPeriod) -> GeneratedReport,
    onExportReport: (ReportPeriod, Boolean) -> Unit
) {
    var priceInput by remember(currentPetrolPricePkr) { mutableStateOf("%.2f".format(currentPetrolPricePkr)) }
    var paidInput by remember { mutableStateOf("") }
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    val report = remember(selectedPeriod, summary) { buildReport(selectedPeriod) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Fuel Ledger & 50/50 Split", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

        // Car Pooling (Shared 50/50)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Car Pooling (Shared 50/50)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("Trips: ${summary.carPoolingTripsCount} • Distance: ${"%.1f".format(summary.carPoolingDistanceKm)} km")
                Text("Fuel: ${"%.3f".format(summary.carPoolingLitres)} L • Total Expense: Rs. ${"%.2f".format(summary.carPoolingExpensePkr)}")
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Friend's 50% Contribution: Rs. ${"%.2f".format(summary.friendSharePkr)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("My 50% Car Pooling Share: Rs. ${"%.2f".format(summary.ownerShareOfCarPoolingPkr)}")
            }
        }

        // Office Self (100% Owner)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Office Self (Solo — Excluded from Settlement)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                Text("Trips: ${summary.officeSelfTripsCount} • Distance: ${"%.1f".format(summary.officeSelfDistanceKm)} km")
                Text("Fuel: ${"%.3f".format(summary.officeSelfLitres)} L • Expense: Rs. ${"%.2f".format(summary.officeSelfExpensePkr)}")
            }
        }

        // Personal (100% Owner)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Personal (Excluded from Settlement)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                Text("Trips: ${summary.personalTripsCount} • Distance: ${"%.1f".format(summary.personalDistanceKm)} km")
                Text("Fuel: ${"%.3f".format(summary.personalLitres)} L • Expense: Rs. ${"%.2f".format(summary.personalExpensePkr)}")
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("My Grand Total (50% Car Pool + Office Self + Personal): Rs. ${"%.2f".format(summary.ownerTotalExpensePkr)}", fontWeight = FontWeight.SemiBold)
            }
        }

        // Petrol Price Editor
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Petrol Price (PKR/L)", fontWeight = FontWeight.Bold)
                Text("Historical trips retain the price active when they occurred.", style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceInput,
                        onValueChange = { priceInput = it },
                        label = { Text("Price (Rs./L)") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { priceInput.toDoubleOrNull()?.let(onUpdatePetrolPrice) }) {
                        Text("Update")
                    }
                }
            }
        }

        // Monthly Settlement
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Monthly Settlement", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = paidInput,
                        onValueChange = { paidInput = it },
                        label = { Text("Friend Paid (Rs.)") },
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = { onSettleCurrentMonth(paidInput.toDoubleOrNull() ?: 0.0) }) {
                        Text("Record")
                    }
                }
                settlements.forEach { s ->
                    val balance = s.friendSharePkr - s.amountPaidByFriendPkr
                    Text(
                        "${s.year}-${"%02d".format(s.month)}: Share Rs.${"%.2f".format(s.friendSharePkr)} | Paid Rs.${"%.2f".format(s.amountPaidByFriendPkr)} | Bal Rs.${"%.2f".format(balance)} (${if (s.isSettled) "Settled" else "Pending"})",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Reports & Export
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Reports & Export", fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ReportPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(period.name.take(5)) }
                        )
                    }
                }
                Text("Avg Economy: ${"%.2f".format(report.averageFuelEconomyKmPerL)} km/L • Total Dist: ${"%.1f".format(report.summary.totalDistanceKm)} km")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onExportReport(selectedPeriod, false) }, modifier = Modifier.weight(1f)) {
                        Text("Export CSV")
                    }
                    Button(onClick = { onExportReport(selectedPeriod, true) }, modifier = Modifier.weight(1f)) {
                        Text("Export Excel (.xlsx)")
                    }
                }
            }
        }
    }
}
