package com.mirafuel.ledger.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.obd.ObdPid
import com.mirafuel.ledger.sensors.LivePoint
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.ChartLine
import com.mirafuel.ledger.ui.components.ChartRef
import com.mirafuel.ledger.ui.components.EmptyState
import com.mirafuel.ledger.ui.components.LineChart
import com.mirafuel.ledger.ui.components.Tag
import com.mirafuel.ledger.ui.theme.MiraColors
import kotlin.math.abs
import kotlin.math.max

private enum class SensorGroup(val label: String, val pids: Set<String>?) {
    ALL("All", null),
    FUEL_AIR("Fuel & air", setOf("0110", "010B", "0106", "0107", "010F", "0133", "0144", "015E", "012E", "0104", "0103")),
    ENGINE("Engine", setOf("010C", "0105", "010D", "010E", "0142", "011F", "0146", "012F")),
    O2_EGR("O2 & EGR", setOf("0114", "0115", "0134", "0135", "012C", "012D")),
    THROTTLE("Throttle", setOf("0111", "0145", "0147", "0149", "014A", "014C"))
}

private data class SensorSeries(
    val pidCode: String,
    val title: String,
    val unit: String,
    val values: List<Double>,
    val lower: Double?,
    val upper: Double?,
    val latest: Double
) {
    val outOfRange: Boolean get() = (lower != null && latest < lower) || (upper != null && latest > upper)
}

/**
 * Real-time sensor charts. While connected it plots the in-memory live buffer (no database
 * churn); otherwise it shows the most recent logged readings.
 */
@Composable
fun SensorsPanel(
    liveHistory: Map<String, List<LivePoint>>,
    recentReadings: List<SensorReadingEntity>,
    onSampleAll: () -> Unit,
    connected: Boolean,
    onConnect: () -> Unit
) {
    var group by rememberSaveable { mutableStateOf(SensorGroup.ALL) }
    val live = liveHistory.isNotEmpty()

    val series = remember(liveHistory, recentReadings, group) {
        val raw: Map<String, List<Double>> = if (live) {
            liveHistory.mapValues { (_, pts) -> pts.map { it.value } }
        } else {
            recentReadings.filter { it.parsedValue != null }
                .groupBy { it.pid }
                .mapValues { (_, l) -> l.sortedBy { it.timestampMs }.takeLast(90).mapNotNull { it.parsedValue } }
        }
        val allowed = group.pids
        raw.mapNotNull { (code, vals) ->
            val pid = ObdPid.fromCode(code)
            if (pid?.isSupportBitmap == true || vals.isEmpty()) return@mapNotNull null
            if (allowed != null && code !in allowed) return@mapNotNull null
            SensorSeries(code, pid?.displayName ?: "PID $code", pid?.unit ?: "", vals, pid?.normalLower, pid?.normalUpper, vals.last())
        }.sortedWith(compareByDescending<SensorSeries> { it.outOfRange }.thenBy { it.pidCode })
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (live) "Live · ${series.size} sensors" else "Last logged readings",
                style = MaterialTheme.typography.labelLarge,
                color = if (live) MiraColors.Teal else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (connected) OutlinedButton(onClick = onSampleAll) { Text("Probe all PIDs") }
            else OutlinedButton(onClick = onConnect) { Text("Connect") }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SensorGroup.entries.forEach { g ->
                FilterChip(selected = group == g, onClick = { group = g }, label = { Text(g.label) })
            }
        }
        if (series.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.Timeline,
                title = "No sensor data yet",
                body = "Connect the ELM327 (or the simulator in Garage). Every supported PID is polled automatically — fast ones every second, slower ones every 3–10 s."
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(series, key = { it.pidCode }) { SensorCard(it) }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}

@Composable
private fun SensorCard(s: SensorSeries) {
    val color = if (s.outOfRange) MiraColors.Red else MaterialTheme.colorScheme.primary
    AppCard(contentPadding = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(s.title, style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s.pidCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (s.lower != null && s.upper != null) {
                        Text("normal ${Fmt.num(s.lower, 1)}–${Fmt.num(s.upper, 1)} ${s.unit}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (s.outOfRange) Tag("OUT OF RANGE", MiraColors.Red)
                }
            }
            val decimals = if (abs(s.latest) >= 100) 0 else if (abs(s.latest) >= 10) 1 else 2
            Text("${Fmt.num(s.latest, decimals)} ${s.unit}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = color)
        }
        val lo = listOfNotNull(s.lower, s.values.minOrNull()).minOrNull()
        val hi = listOfNotNull(s.upper, s.values.maxOrNull()).maxOrNull()
        LineChart(
            lines = listOf(ChartLine(s.values, color)),
            height = 70.dp,
            refs = listOfNotNull(s.upper?.let { ChartRef(it, MiraColors.Amber) }, s.lower?.let { ChartRef(it, MiraColors.Sky) }),
            minY = lo?.let { it - max(0.5, abs(it) * 0.05) },
            maxY = hi?.let { it + max(0.5, abs(it) * 0.05) }
        )
    }
}
