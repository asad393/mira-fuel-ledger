package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.obd.ObdPid
import kotlin.math.max
import kotlin.math.min

private enum class SensorFilterGroup(val label: String) {
    ALL("All"),
    FUEL_AIR("Fuel & Air"),
    ENGINE_O2("Engine & O2"),
    THROTTLE("Throttle/Pedal")
}

private data class SensorSeries(
    val pidCode: String,
    val title: String,
    val unit: String,
    val values: List<Double>,
    val lowerBound: Double,
    val upperBound: Double,
    val observedMin: Double,
    val observedMax: Double,
    val latestValue: Double
)

@Composable
fun SensorsDataScreen(
    recentReadings: List<SensorReadingEntity>,
    onPollAllSensorsNow: () -> Unit
) {
    var selectedGroup by remember { mutableStateOf(SensorFilterGroup.ALL) }

    val groupedSeries = remember(recentReadings, selectedGroup) {
        recentReadings
            .filter { it.parsedValue != null }
            .groupBy { it.pid }
            .mapNotNull { (pidCode, list) ->
                val obdPid = ObdPid.fromCode(pidCode)
                if (obdPid?.isSupportBitmap == true) return@mapNotNull null

                val chronological = list.sortedBy { it.timestampMs }.takeLast(60)
                val vals = chronological.mapNotNull { it.parsedValue }
                if (vals.isEmpty()) return@mapNotNull null

                val obsMin = vals.minOrNull() ?: 0.0
                val obsMax = vals.maxOrNull() ?: 0.0
                val lower = obdPid?.normalLower ?: (obsMin - max(1.0, kotlin.math.abs(obsMin) * 0.1))
                val upper = obdPid?.normalUpper ?: (obsMax + max(1.0, kotlin.math.abs(obsMax) * 0.1))

                SensorSeries(
                    pidCode = pidCode,
                    title = obdPid?.displayName ?: "Sensor $pidCode",
                    unit = obdPid?.unit ?: chronological.last().unit,
                    values = vals,
                    lowerBound = lower,
                    upperBound = upper,
                    observedMin = obsMin,
                    observedMax = obsMax,
                    latestValue = vals.last()
                )
            }
            .filter { series ->
                when (selectedGroup) {
                    SensorFilterGroup.ALL -> true
                    SensorFilterGroup.FUEL_AIR -> series.pidCode in setOf("0110", "010B", "0106", "0107", "010F", "0133", "0144", "015E", "012E", "012C", "012D")
                    SensorFilterGroup.ENGINE_O2 -> series.pidCode in setOf("010C", "0104", "0105", "010D", "010E", "0114", "0115", "0142", "011F")
                    SensorFilterGroup.THROTTLE -> series.pidCode in setOf("0111", "0145", "0147", "0149", "014A", "014C")
                }
            }
            .sortedBy { it.pidCode }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Sensors Data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Button(onClick = onPollAllSensorsNow) {
                Text("Sample All")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SensorFilterGroup.entries.forEach { group ->
                FilterChip(
                    selected = selectedGroup == group,
                    onClick = { selectedGroup = group },
                    label = { Text(group.label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        if (groupedSeries.isEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("No sensor graphs yet", fontWeight = FontWeight.Bold)
                    Text(
                        "Connect to your ELM327 (or Simulator) and tap 'Sample All' above or 'Discover & Log All' in OBD/Cal to plot every sensor against its lower and upper limits.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(groupedSeries, key = { it.pidCode }) { series ->
                    SensorGraphCard(series)
                }
            }
        }
    }
}

@Composable
private fun SensorGraphCard(series: SensorSeries) {
    val outOfRange = series.latestValue < series.lowerBound || series.latestValue > series.upperBound
    val lineColor = if (outOfRange) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val upperColor = Color(0xFFFFB74D)
    val lowerColor = Color(0xFF4FC3F7)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "${series.pidCode} • ${series.title}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${"%.2f".format(series.latestValue)} ${series.unit}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = lineColor
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Lower: ${"%.1f".format(series.lowerBound)} ${series.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = lowerColor
                )
                Text(
                    "Obs: ${"%.1f".format(series.observedMin)}–${"%.1f".format(series.observedMax)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Upper: ${"%.1f".format(series.upperBound)} ${series.unit}",
                    style = MaterialTheme.typography.labelSmall,
                    color = upperColor
                )
            }

            // Graph Canvas plotted against Lower & Upper Bounds
            val chartMin = min(series.lowerBound, series.observedMin)
            val chartMax = max(series.upperBound, series.observedMax)
            val span = max(0.001, chartMax - chartMin)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .padding(vertical = 4.dp)
            ) {
                val w = size.width
                val h = size.height
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)

                fun yFor(v: Double): Float {
                    val norm = ((v - chartMin) / span).toFloat().coerceIn(0f, 1f)
                    return h - (norm * h)
                }

                // Upper bound reference line
                val yUpper = yFor(series.upperBound)
                drawLine(
                    color = upperColor.copy(alpha = 0.7f),
                    start = Offset(0f, yUpper),
                    end = Offset(w, yUpper),
                    strokeWidth = 2f,
                    pathEffect = dash
                )

                // Lower bound reference line
                val yLower = yFor(series.lowerBound)
                drawLine(
                    color = lowerColor.copy(alpha = 0.7f),
                    start = Offset(0f, yLower),
                    end = Offset(w, yLower),
                    strokeWidth = 2f,
                    pathEffect = dash
                )

                // Data polyline
                val pts = series.values
                if (pts.size == 1) {
                    val y = yFor(pts[0])
                    drawCircle(color = lineColor, radius = 6f, center = Offset(w / 2f, y))
                } else {
                    val path = Path()
                    val stepX = w / (pts.size - 1).toFloat()
                    pts.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = yFor(v)
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                    // Highlight out-of-range points or latest point
                    pts.forEachIndexed { idx, v ->
                        val x = idx * stepX
                        val y = yFor(v)
                        if (v < series.lowerBound || v > series.upperBound) {
                            drawCircle(color = Color(0xFFFF6B6B), radius = 5f, center = Offset(x, y))
                        } else if (idx == pts.lastIndex) {
                            drawCircle(color = lineColor, radius = 5f, center = Offset(x, y))
                        }
                    }
                }
            }
        }
    }
}
