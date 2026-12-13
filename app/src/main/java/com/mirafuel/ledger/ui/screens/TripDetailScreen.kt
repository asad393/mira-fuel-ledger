package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.database.entity.SegmentType
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.maintenance.HealthRepository
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.TripDetail
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.ChartLine
import com.mirafuel.ledger.ui.components.ChartRef
import com.mirafuel.ledger.ui.components.ConfirmDialog
import com.mirafuel.ledger.ui.components.KpiTile
import com.mirafuel.ledger.ui.components.LabeledRow
import com.mirafuel.ledger.ui.components.LegendDot
import com.mirafuel.ledger.ui.components.LineChart
import com.mirafuel.ledger.ui.components.SectionTitle
import com.mirafuel.ledger.ui.components.StackedBar
import com.mirafuel.ledger.ui.components.Tag
import com.mirafuel.ledger.ui.components.categoryColor
import com.mirafuel.ledger.ui.components.categoryShort
import com.mirafuel.ledger.ui.theme.MiraColors

@Composable
fun TripDetailScreen(
    detail: TripDetail,
    onBack: () -> Unit,
    onEdit: (Long, TripCategory, Double?, Double?, String) -> Unit,
    onSplit: (Long, Double, TripCategory) -> Unit,
    onStartMerge: () -> Unit,
    onDelete: (Long) -> Unit,
    onReanalyze: (Long) -> Unit
) {
    val t = detail.trip
    val f = detail.features
    var showEdit by remember { mutableStateOf(false) }
    var showSplit by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val catColor = categoryColor(t.category)
    val kmpl = if (t.estimatedFuelLitres > 0.02) t.distanceKm / t.estimatedFuelLitres else null

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            Column(Modifier.weight(1f)) {
                Text("${Fmt.dayHeader(t.startTimestampMs)}, ${Fmt.time(t.startTimestampMs)}–${t.endTimestampMs?.let { Fmt.time(it) } ?: "…"}", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Tag(t.category.displayName, catColor)
                    if (t.notes?.startsWith(HealthRepository.SIM_TAG) == true) Tag("SIMULATOR", MiraColors.Violet)
                    if (t.hasIncompleteData) Tag("DATA GAP", MiraColors.Amber)
                }
            }
            IconButton(onClick = { showEdit = true }) { Icon(Icons.Filled.Edit, contentDescription = "Edit") }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile("Distance", Fmt.num(t.distanceKm, 2), unit = "km", modifier = Modifier.weight(1f))
            KpiTile("Fuel", Fmt.num(t.estimatedFuelLitres, 3), unit = "L", modifier = Modifier.weight(1f))
            KpiTile("Cost", Fmt.rs(t.fuelExpensePkr), modifier = Modifier.weight(1f), accent = catColor)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KpiTile("Economy", Fmt.num(kmpl, 1), unit = "km/L", modifier = Modifier.weight(1f))
            KpiTile("Duration", Fmt.duration(t.durationSeconds), modifier = Modifier.weight(1f))
            KpiTile("Eco score", f?.ecoScore?.toString() ?: "–", unit = "/100", modifier = Modifier.weight(1f))
        }

        // Time split
        val driving = detail.segments.filter { it.segmentType == SegmentType.DRIVING }.sumOf { seg -> ((seg.endTimestampMs ?: seg.startTimestampMs) - seg.startTimestampMs) / 1000.0 }
        AppCard {
            Text("Where the time went", style = MaterialTheme.typography.titleSmall)
            StackedBar(listOf(driving to catColor, t.stationaryIdleSeconds.toDouble() to MiraColors.Amber, t.ecoIdleStoppedSeconds.toDouble() to MiraColors.Teal.copy(alpha = 0.5f)))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(catColor, "Driving ${Fmt.duration(driving.toLong())}")
                LegendDot(MiraColors.Amber, "Idling ${Fmt.duration(t.stationaryIdleSeconds)}")
                LegendDot(MiraColors.Teal.copy(alpha = 0.5f), "Eco Idle ${Fmt.duration(t.ecoIdleStoppedSeconds)}")
            }
            val idleCost = t.stationaryIdleSeconds / 3600.0 * 0.55 * t.fuelPricePerLitre
            val ecoSaved = t.ecoIdleStoppedSeconds / 3600.0 * 0.55 * t.fuelPricePerLitre
            Text("Idling cost ≈ ${Fmt.rs(idleCost)} · Eco Idle saved ≈ ${Fmt.rs(ecoSaved)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        if (detail.speed.isNotEmpty() || detail.fuelRate.isNotEmpty()) {
            SectionTitle("Drive trace")
            AppCard {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    LegendDot(catColor, "Speed km/h")
                    LegendDot(MiraColors.Amber, "RPM ÷ 50")
                }
                LineChart(
                    lines = listOf(ChartLine(detail.speed, catColor), ChartLine(detail.rpm.map { it / 50.0 }, MiraColors.Amber)),
                    height = 140.dp,
                    minY = 0.0
                )
                if (detail.fuelRate.isNotEmpty()) {
                    LegendDot(MiraColors.Red, "Fuel rate L/h")
                    LineChart(lines = listOf(ChartLine(detail.fuelRate, MiraColors.Red)), height = 90.dp, minY = 0.0)
                }
            }
            if (detail.coolant.isNotEmpty() || detail.voltage.isNotEmpty()) {
                AppCard {
                    if (detail.coolant.isNotEmpty()) {
                        LegendDot(MiraColors.Sky, "Coolant °C")
                        LineChart(lines = listOf(ChartLine(detail.coolant, MiraColors.Sky)), height = 80.dp, refs = listOf(ChartRef(105.0, MiraColors.Red)))
                    }
                    if (detail.voltage.isNotEmpty()) {
                        LegendDot(MiraColors.Teal, "Battery / charging V")
                        LineChart(lines = listOf(ChartLine(detail.voltage, MiraColors.Teal)), height = 80.dp, refs = listOf(ChartRef(13.2, MiraColors.Amber), ChartRef(12.2, MiraColors.Red)))
                    }
                }
            }
        }

        if (f != null) {
            SectionTitle("Engine health snapshot")
            AppCard {
                LabeledRow("Warm idle RPM", "${Fmt.num(f.idleRpmMean, 0)} ± ${Fmt.num(f.idleRpmStd, 0)}")
                LabeledRow("Warm idle MAP / throttle", "${Fmt.num(f.idleMapKpa, 0)} kPa / ${Fmt.num(f.idleThrottlePct, 1)} %")
                LabeledRow("Fuel trim idle / cruise", "${Fmt.num(f.trimIdleTotal, 1)} % / ${Fmt.num(f.trimCruiseTotal, 1)} %")
                LabeledRow("Charging idle / cruise", "${Fmt.num(f.chargingIdleV, 2)} V / ${Fmt.num(f.chargingCruiseV, 2)} V")
                LabeledRow("Eco Idle battery (min)", "${Fmt.num(f.engineOffMinV, 2)} V")
                LabeledRow("Coolant cruise / peak", "${Fmt.num(f.coolantCruiseC, 0)} / ${Fmt.num(f.coolantMaxC, 0)} °C")
                LabeledRow("Catalyst index", Fmt.num(f.catIndex, 2))
                LabeledRow("Harsh accel / brake", "${f.harshAccelCount} / ${f.harshBrakeCount}")
                LabeledRow("Max speed / RPM", "${Fmt.num(f.maxSpeedKmh, 0)} km/h / ${Fmt.num(f.maxRpm, 0)}")
            }
        }

        SectionTitle("Fuel calculation")
        AppCard {
            LabeledRow("Method", t.calculationMethod.name.replace('_', ' ').lowercase())
            LabeledRow("Confidence", t.confidenceLevel.name.lowercase())
            LabeledRow("Petrol price used", "${Fmt.rs(t.fuelPricePerLitre, true)}/L")
            LabeledRow("Calibration version", "v${t.calibrationVersion}")
            t.manualCorrectionNote?.let { LabeledRow("Audit note", it) }
            t.incompleteReason?.let { LabeledRow("Data gap", it, MiraColors.Amber) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { showSplit = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.ContentCut, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Split")
            }
            OutlinedButton(onClick = onStartMerge, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.MergeType, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Merge")
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { onReanalyze(t.id) }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Refresh, contentDescription = null); Spacer(Modifier.width(4.dp)); Text("Re-analyse")
            }
            OutlinedButton(onClick = { confirmDelete = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error); Spacer(Modifier.width(4.dp)); Text("Delete", color = MaterialTheme.colorScheme.error)
            }
        }
        Spacer(Modifier.padding(8.dp))
    }

    if (showEdit) {
        var cat by remember { mutableStateOf(t.category) }
        var fuel by remember { mutableStateOf("%.3f".format(java.util.Locale.US, t.estimatedFuelLitres)) }
        var dist by remember { mutableStateOf("%.2f".format(java.util.Locale.US, t.distanceKm)) }
        var note by remember { mutableStateOf(t.manualCorrectionNote ?: "") }
        AlertDialog(
            onDismissRequest = { showEdit = false },
            title = { Text("Edit trip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripCategory.entries.forEach { c -> FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(categoryShort(c)) }) }
                    }
                    OutlinedTextField(value = fuel, onValueChange = { fuel = it }, label = { Text("Fuel (L)") }, singleLine = true)
                    OutlinedTextField(value = dist, onValueChange = { dist = it }, label = { Text("Distance (km)") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Reason (audit trail)") })
                    Text("Cost is recalculated at this trip's original petrol price.", style = MaterialTheme.typography.labelSmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEdit(t.id, cat, fuel.toDoubleOrNull(), dist.toDoubleOrNull(), note.ifBlank { "Edited" })
                    showEdit = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEdit = false }) { Text("Cancel") } }
        )
    }

    if (showSplit) {
        var pct by remember { mutableFloatStateOf(50f) }
        var secondCat by remember { mutableStateOf(TripCategory.PERSONAL) }
        AlertDialog(
            onDismissRequest = { showSplit = false },
            title = { Text("Split trip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Use when one drive was partly car-pool and partly personal (e.g. dropped your friend, then ran an errand).", style = MaterialTheme.typography.bodySmall)
                    Text("First part: ${pct.toInt()}% (${Fmt.km(t.distanceKm * pct / 100)}) stays ${categoryShort(t.category)}")
                    Slider(value = pct, onValueChange = { pct = it }, valueRange = 10f..90f, steps = 15)
                    Text("Second part (${Fmt.km(t.distanceKm * (100 - pct) / 100)}) becomes:")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripCategory.entries.forEach { c -> FilterChip(selected = secondCat == c, onClick = { secondCat = c }, label = { Text(categoryShort(c)) }) }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { onSplit(t.id, pct / 100.0, secondCat); showSplit = false }) { Text("Split") }
            },
            dismissButton = { TextButton(onClick = { showSplit = false }) { Text("Cancel") } }
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete this trip?",
            text = "Removes the trip, its fuel cost from the ledger and its health data. This cannot be undone.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { onDelete(t.id) },
            onDismiss = { confirmDelete = false }
        )
    }
}
