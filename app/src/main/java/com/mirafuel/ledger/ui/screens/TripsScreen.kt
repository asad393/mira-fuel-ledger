package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.accounting.AccountingEngine
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.maintenance.HealthRepository
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.EmptyState
import com.mirafuel.ledger.ui.components.ScreenHeader
import com.mirafuel.ledger.ui.components.Tag
import com.mirafuel.ledger.ui.components.categoryColor
import com.mirafuel.ledger.ui.components.categoryShort
import com.mirafuel.ledger.ui.theme.MiraColors
import com.mirafuel.ledger.ui.theme.NumberStyle

@Composable
fun TripsScreen(
    trips: List<TripEntity>,
    mergeSource: TripEntity?,
    onOpenTrip: (Long) -> Unit,
    onCancelMerge: () -> Unit,
    onMergeInto: (TripEntity, TripEntity) -> Unit
) {
    var filter by remember { mutableStateOf<TripCategory?>(null) }
    val mergeFirst = mergeSource

    val shown = remember(trips, filter) {
        trips.filter { it.isCompleted && (filter == null || it.category == filter) }
    }
    val summary = remember(shown) { AccountingEngine.calculateSummary(shown) }
    val grouped = remember(shown) { shown.groupBy { Fmt.dayIndex(it.startTimestampMs) }.toList() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Spacer(Modifier.height(12.dp))
            ScreenHeader("Trips", "${shown.size} trips · ${Fmt.km(summary.totalDistanceKm)} · ${Fmt.litres(summary.totalLitres)} · ${Fmt.rs(summary.totalExpensePkr)}")
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All") })
                TripCategory.entries.forEach { c ->
                    FilterChip(selected = filter == c, onClick = { filter = if (filter == c) null else c }, label = { Text(categoryShort(c)) })
                }
            }
        }
        if (mergeFirst != null) {
            item {
                AppCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.MergeType, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Tap the trip to merge with the ${Fmt.dateShort(mergeFirst.startTimestampMs)} ${Fmt.time(mergeFirst.startTimestampMs)} trip", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onCancelMerge) { Text("Cancel") }
                    }
                }
            }
        }
        if (shown.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.DirectionsCar,
                    title = if (filter == null) "No trips yet" else "No ${categoryShort(filter!!).lowercase()} trips",
                    body = "Start a trip from the Drive tab. Each one records distance, fuel and cost, and feeds the health model."
                )
            }
        }
        grouped.forEach { (_, dayTrips) ->
            item(key = "h${dayTrips.first().startTimestampMs}") {
                val dayCost = dayTrips.sumOf { it.fuelExpensePkr }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 2.dp)) {
                    Text(Fmt.dayHeader(dayTrips.first().startTimestampMs), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Text("${Fmt.km(dayTrips.sumOf { it.distanceKm })} · ${Fmt.rs(dayCost)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(dayTrips, key = { it.id }) { trip ->
                TripRow(
                    trip = trip,
                    selectedForMerge = mergeFirst?.id == trip.id,
                    onClick = {
                        when {
                            mergeFirst == null -> onOpenTrip(trip.id)
                            mergeFirst.id == trip.id -> onCancelMerge()
                            else -> onMergeInto(mergeFirst, trip)
                        }
                    }
                )
            }
        }
        item {
            Text(
                "Tip: tap a trip for details, edits, split and delete. Use “Merge” in a trip's details to join two trips.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun TripRow(trip: TripEntity, selectedForMerge: Boolean, onClick: () -> Unit) {
    val c = categoryColor(trip.category)
    val kmpl = if (trip.estimatedFuelLitres > 0.02) trip.distanceKm / trip.estimatedFuelLitres else null
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(76.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(if (selectedForMerge) Modifier.border(2.dp, MiraColors.Sky, shape) else Modifier)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(5.dp).fillMaxHeight().background(c))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${Fmt.time(trip.startTimestampMs)}–${trip.endTimestampMs?.let { Fmt.time(it) } ?: "…"}",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(Modifier.width(8.dp))
                Tag(categoryShort(trip.category), c)
                if (trip.notes?.startsWith(HealthRepository.SIM_TAG) == true) { Spacer(Modifier.width(4.dp)); Tag("SIM", MiraColors.Violet) }
                if (trip.hasIncompleteData) { Spacer(Modifier.width(4.dp)); Tag("GAP", MiraColors.Amber) }
                if (trip.manualCorrectionNote != null) { Spacer(Modifier.width(4.dp)); Tag("EDITED", MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Text(
                "${Fmt.km(trip.distanceKm)} · ${Fmt.duration(trip.durationSeconds)} · ${Fmt.kmpl(kmpl)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(end = 14.dp)) {
            Text(Fmt.rs(trip.fuelExpensePkr), style = MaterialTheme.typography.titleMedium.merge(NumberStyle), fontWeight = FontWeight.Bold)
            Text(Fmt.litres(trip.estimatedFuelLitres), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
