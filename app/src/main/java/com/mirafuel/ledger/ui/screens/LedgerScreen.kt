package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.accounting.AccountingEngine
import com.mirafuel.ledger.database.entity.FuelPriceEntity
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.reports.ReportPeriod
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.MonthKey
import com.mirafuel.ledger.ui.MonthLedger
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.BarChart
import com.mirafuel.ledger.ui.components.ConfirmDialog
import com.mirafuel.ledger.ui.components.LabeledRow
import com.mirafuel.ledger.ui.components.LegendDot
import com.mirafuel.ledger.ui.components.SectionTitle
import com.mirafuel.ledger.ui.components.StackedBar
import com.mirafuel.ledger.ui.components.StatusPill
import com.mirafuel.ledger.ui.theme.MiraColors
import com.mirafuel.ledger.ui.theme.NumberStyle
import com.mirafuel.ledger.database.entity.HealthStatus
import java.util.Calendar

@Composable
fun LedgerScreen(
    month: MonthLedger?,
    monthKey: MonthKey,
    allTrips: List<TripEntity>,
    friendName: String,
    currentPrice: Double,
    priceHistory: List<FuelPriceEntity>,
    settlements: List<MonthlySettlementEntity>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onRecordPayment: (Double) -> Unit,
    onResetPayments: () -> Unit,
    onShare: () -> Unit,
    onUpdatePrice: (Double) -> Unit,
    onExport: (ReportPeriod, Boolean) -> Unit
) {
    var showPay by remember { mutableStateOf(false) }
    var showPrice by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var period by remember { mutableStateOf(ReportPeriod.MONTHLY) }
    val s = month?.summary
    val isCurrentMonth = monthKey == MonthKey.now()
    val balance = month?.balance ?: 0.0

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Ledger", style = MaterialTheme.typography.headlineSmall)
                Text("Car-pool 50/50 · office & personal 100% yours", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevMonth) { Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month") }
            Text(Fmt.monthYear(monthKey.year, monthKey.month), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            IconButton(onClick = onNextMonth, enabled = !isCurrentMonth) { Icon(Icons.Filled.ChevronRight, contentDescription = "Next month") }
        }

        // Hero: what the friend owes
        AppCard(containerColor = MiraColors.CarPool.copy(alpha = 0.14f)) {
            Text(if (balance < -0.5) "You owe $friendName" else "$friendName owes you", style = MaterialTheme.typography.labelLarge, color = MiraColors.CarPool)
            Text(Fmt.rs(kotlin.math.abs(balance)), style = MaterialTheme.typography.displaySmall.merge(NumberStyle))
            Text(
                "50% of ${Fmt.rs(s?.carPoolingExpensePkr ?: 0.0)} car-pool fuel · ${s?.carPoolingTripsCount ?: 0} trips · ${Fmt.km(s?.carPoolingDistanceKm ?: 0.0)}",
                style = MaterialTheme.typography.bodySmall
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Paid so far ${Fmt.rs(month?.paid ?: 0.0)} of ${Fmt.rs(s?.friendSharePkr ?: 0.0)}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                val settled = (s?.friendSharePkr ?: 0.0) > 0 && balance <= 0.5
                if ((s?.friendSharePkr ?: 0.0) > 0) StatusPill(if (settled) HealthStatus.HEALTHY else HealthStatus.WATCH, if (settled) "Settled" else "Pending")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showPay = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Payments, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Record payment")
                }
                FilledTonalButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Share, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Send summary")
                }
            }
            if ((month?.paid ?: 0.0) > 0) TextButton(onClick = { confirmReset = true }) { Text("Reset payments for this month") }
        }

        // Breakdown
        SectionTitle("Where the money went")
        AppCard {
            val cp = s?.carPoolingExpensePkr ?: 0.0
            val of = s?.officeSelfExpensePkr ?: 0.0
            val pe = s?.personalExpensePkr ?: 0.0
            StackedBar(listOf(cp to MiraColors.CarPool, of to MiraColors.OfficeSelf, pe to MiraColors.Personal))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LegendDot(MiraColors.CarPool, "Car pool")
                LegendDot(MiraColors.OfficeSelf, "Office")
                LegendDot(MiraColors.Personal, "Personal")
            }
            LabeledRow("Car pool (my half)", "${Fmt.rs(s?.ownerShareOfCarPoolingPkr ?: 0.0)} of ${Fmt.rs(cp)}")
            LabeledRow("Office solo (${s?.officeSelfTripsCount ?: 0} trips)", Fmt.rs(of))
            LabeledRow("Personal (${s?.personalTripsCount ?: 0} trips)", Fmt.rs(pe))
            LabeledRow("My total this month", Fmt.rs(s?.ownerTotalExpensePkr ?: 0.0), MaterialTheme.colorScheme.primary)
            val litres = s?.totalLitres ?: 0.0
            val km = s?.totalDistanceKm ?: 0.0
            LabeledRow("Fuel · distance · economy", "${Fmt.litres(litres)} · ${Fmt.km(km)} · ${Fmt.kmpl(if (litres > 0) km / litres else null)}")
            LabeledRow("Cost per km", if (km > 0) Fmt.rs((s?.totalExpensePkr ?: 0.0) / km, true) else "–")
        }

        // 6-month history of my spend
        val history = remember(allTrips) { lastMonths(allTrips, 6) }
        if (history.any { it.second > 0 }) {
            SectionTitle("My spend, last 6 months")
            AppCard {
                BarChart(history.map { it.second }, history.map { it.first }, MaterialTheme.colorScheme.primary)
            }
        }

        // Petrol price
        SectionTitle("Petrol price")
        AppCard(onClick = { showPrice = true }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${Fmt.rs(currentPrice, true)} / L", style = MaterialTheme.typography.titleLarge.merge(NumberStyle))
                    Text("New trips use this price. Past trips keep the price of their day.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedButton(onClick = { showPrice = true }) { Text("Change") }
            }
            priceHistory.drop(1).take(4).forEach { p ->
                LabeledRow("from ${Fmt.date(p.effectiveFromMs)}", "${Fmt.rs(p.pricePerLitrePkr, true)}/L", MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Settlement history
        if (settlements.isNotEmpty()) {
            SectionTitle("Settlement history")
            AppCard {
                settlements.take(12).forEach { st ->
                    val bal = AccountingEngine.roundPkr(st.friendSharePkr - st.amountPaidByFriendPkr)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Fmt.monthYear(st.year, st.month), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${Fmt.rs(st.amountPaidByFriendPkr)} / ${Fmt.rs(st.friendSharePkr)}", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.width(8.dp))
                        StatusPill(if (bal <= 0.5) HealthStatus.HEALTHY else HealthStatus.WATCH, if (bal <= 0.5) "Settled" else Fmt.rs(bal))
                    }
                }
            }
        }

        // Exports
        SectionTitle("Reports")
        AppCard {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(ReportPeriod.DAILY to "Day", ReportPeriod.WEEKLY to "Week", ReportPeriod.MONTHLY to "30 days", ReportPeriod.ALL_TIME to "All").forEach { (p, l) ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(l) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { onExport(period, false) }, modifier = Modifier.weight(1f)) { Text("CSV") }
                Button(onClick = { onExport(period, true) }, modifier = Modifier.weight(1f)) { Text("Excel (.xlsx)") }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (showPay) {
        var amount by remember { mutableStateOf(if (balance > 0) "%.0f".format(java.util.Locale.US, balance) else "") }
        AlertDialog(
            onDismissRequest = { showPay = false },
            title = { Text("Payment from $friendName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Adds to what was already paid for ${Fmt.monthYear(monthKey.year, monthKey.month)}.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = amount, onValueChange = { amount = it }, label = { Text("Amount (Rs)") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                Button(onClick = { amount.toDoubleOrNull()?.takeIf { it > 0 }?.let(onRecordPayment); showPay = false }) { Text("Record") }
            },
            dismissButton = { TextButton(onClick = { showPay = false }) { Text("Cancel") } }
        )
    }

    if (showPrice) {
        var input by remember { mutableStateOf("%.2f".format(java.util.Locale.US, currentPrice)) }
        AlertDialog(
            onDismissRequest = { showPrice = false },
            title = { Text("Petrol price") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Set when OGRA changes the price (usually on the 1st and 16th).", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = input, onValueChange = { input = it }, label = { Text("Rs per litre") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = { Button(onClick = { input.toDoubleOrNull()?.let(onUpdatePrice); showPrice = false }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { showPrice = false }) { Text("Cancel") } }
        )
    }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset payments?",
            text = "Sets the amount $friendName paid for this month back to Rs 0.",
            confirmLabel = "Reset",
            destructive = true,
            onConfirm = onResetPayments,
            onDismiss = { confirmReset = false }
        )
    }
}

/** (label, my spend) for the last [n] calendar months, oldest first. */
private fun lastMonths(trips: List<TripEntity>, n: Int): List<Pair<String, Double>> {
    val cal = Calendar.getInstance()
    val keys = (0 until n).map {
        val c = cal.clone() as Calendar
        c.add(Calendar.MONTH, -it)
        c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
    }.reversed()
    val byMonth = trips.filter { it.isCompleted }.groupBy {
        val c = Calendar.getInstance().apply { timeInMillis = it.startTimestampMs }
        c.get(Calendar.YEAR) * 12 + c.get(Calendar.MONTH)
    }
    val names = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    return keys.map { k ->
        val list = byMonth[k].orEmpty()
        val mine = list.sumOf { t -> if (t.category == TripCategory.CAR_POOLING) t.fuelExpensePkr / 2 else t.fuelExpensePkr }
        names[k % 12] to mine
    }
}
