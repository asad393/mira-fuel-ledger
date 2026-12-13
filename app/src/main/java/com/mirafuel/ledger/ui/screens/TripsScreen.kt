package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TripsScreen(
    trips: List<TripEntity>,
    onEditTrip: (Long, TripCategory, Double?, Double?, String) -> Unit,
    onSplitTrip: (Long, Double, TripCategory) -> Unit,
    onMergeTrips: (Long, Long, TripCategory) -> Unit
) {
    var editingTrip by remember { mutableStateOf<TripEntity?>(null) }
    var splittingTrip by remember { mutableStateOf<TripEntity?>(null) }
    var mergeCandidateId by remember { mutableStateOf<Long?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.US) }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Trip History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (mergeCandidateId != null) {
            Text(
                "Select a second trip to merge with #$mergeCandidateId",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(8.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(trips, key = { it.id }) { trip ->
                val econ = if (trip.estimatedFuelLitres > 0) trip.distanceKm / trip.estimatedFuelLitres else 0.0
                val startStr = timeFmt.format(Date(trip.startTimestampMs))
                val endStr = trip.endTimestampMs?.let { timeFmt.format(Date(it)) } ?: "Active"
                val catColor = when (trip.category) {
                    TripCategory.CAR_POOLING -> MaterialTheme.colorScheme.primary
                    TripCategory.OFFICE_SELF -> MaterialTheme.colorScheme.tertiary
                    TripCategory.PERSONAL -> MaterialTheme.colorScheme.secondary
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                "#${trip.id} • ${trip.category.displayName}",
                                fontWeight = FontWeight.Bold,
                                color = catColor
                            )
                            Text("${dateFmt.format(Date(trip.startTimestampMs))} ($startStr–$endStr)", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Dist: ${"%.2f".format(trip.distanceKm)} km • Dur: ${trip.durationSeconds / 60}m • Eco Idle: ${trip.ecoIdleStoppedSeconds}s",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Fuel: ${"%.3f".format(trip.estimatedFuelLitres)} L (${"%.1f".format(econ)} km/L) • Rs. ${"%.2f".format(trip.fuelExpensePkr)} @ Rs. ${"%.0f".format(trip.fuelPricePerLitre)}/L",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            "Method: ${trip.calculationMethod.name} • Confidence: ${trip.confidenceLevel.name}" +
                                if (trip.hasIncompleteData) " • INCOMPLETE DATA" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (trip.hasIncompleteData) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        trip.manualCorrectionNote?.let {
                            Text("Audit: $it", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { editingTrip = trip }) { Text("Edit") }
                            TextButton(onClick = { splittingTrip = trip }) { Text("Split") }
                            TextButton(onClick = {
                                val first = mergeCandidateId
                                if (first == null) {
                                    mergeCandidateId = trip.id
                                } else if (first != trip.id) {
                                    onMergeTrips(first, trip.id, trip.category)
                                    mergeCandidateId = null
                                } else {
                                    mergeCandidateId = null
                                }
                            }) {
                                Text(if (mergeCandidateId == trip.id) "Cancel Merge" else "Merge")
                            }
                        }
                    }
                }
            }
        }
    }

    editingTrip?.let { trip ->
        var cat by remember { mutableStateOf(trip.category) }
        var fuel by remember { mutableStateOf("%.3f".format(trip.estimatedFuelLitres)) }
        var dist by remember { mutableStateOf("%.2f".format(trip.distanceKm)) }
        var note by remember { mutableStateOf(trip.manualCorrectionNote ?: "Reclassified / adjusted") }
        AlertDialog(
            onDismissRequest = { editingTrip = null },
            title = { Text("Edit Trip #${trip.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripCategory.entries.forEach { c ->
                            FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.displayName) })
                        }
                    }
                    OutlinedTextField(value = fuel, onValueChange = { fuel = it }, label = { Text("Fuel (L)") })
                    OutlinedTextField(value = dist, onValueChange = { dist = it }, label = { Text("Distance (km)") })
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Audit Note") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditTrip(trip.id, cat, fuel.toDoubleOrNull(), dist.toDoubleOrNull(), note)
                    editingTrip = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingTrip = null }) { Text("Cancel") } }
        )
    }

    splittingTrip?.let { trip ->
        var pct by remember { mutableStateOf("50") }
        var secondCat by remember { mutableStateOf(TripCategory.PERSONAL) }
        AlertDialog(
            onDismissRequest = { splittingTrip = null },
            title = { Text("Split Trip #${trip.id}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = pct, onValueChange = { pct = it }, label = { Text("First part % (10-90)") })
                    Text("Second part category:")
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TripCategory.entries.forEach { c ->
                            FilterChip(selected = secondCat == c, onClick = { secondCat = c }, label = { Text(c.displayName) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val frac = (pct.toDoubleOrNull() ?: 50.0) / 100.0
                    onSplitTrip(trip.id, frac, secondCat)
                    splittingTrip = null
                }) { Text("Split") }
            },
            dismissButton = { TextButton(onClick = { splittingTrip = null }) { Text("Cancel") } }
        )
    }
}
