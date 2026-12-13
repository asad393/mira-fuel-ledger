package com.mirafuel.ledger.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mirafuel.ledger.database.entity.DriveFeatureEntity
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.Mode06ResultEntity
import com.mirafuel.ledger.database.entity.SensorReadingEntity
import com.mirafuel.ledger.maintenance.HealthState
import com.mirafuel.ledger.maintenance.engine.ComponentHealth
import com.mirafuel.ledger.maintenance.engine.MetricAssessment
import com.mirafuel.ledger.maintenance.engine.Narratives
import com.mirafuel.ledger.maintenance.engine.ServiceStatus
import com.mirafuel.ledger.maintenance.engine.ThresholdMode
import com.mirafuel.ledger.obd.DtcReadResult
import com.mirafuel.ledger.obd.Mode06Decoder
import com.mirafuel.ledger.sensors.LivePoint
import com.mirafuel.ledger.ui.Fmt
import com.mirafuel.ledger.ui.components.AppCard
import com.mirafuel.ledger.ui.components.ChartLine
import com.mirafuel.ledger.ui.components.ChartRef
import com.mirafuel.ledger.ui.components.ConfirmDialog
import com.mirafuel.ledger.ui.components.EmptyState
import com.mirafuel.ledger.ui.components.LabeledRow
import com.mirafuel.ledger.ui.components.LineChart
import com.mirafuel.ledger.ui.components.ScoreRing
import com.mirafuel.ledger.ui.components.ScreenHeader
import com.mirafuel.ledger.ui.components.SectionTitle
import com.mirafuel.ledger.ui.components.SegmentedTabs
import com.mirafuel.ledger.ui.components.StatusPill
import com.mirafuel.ledger.ui.components.Tag
import com.mirafuel.ledger.ui.components.UsageBar
import com.mirafuel.ledger.ui.components.statusColor
import com.mirafuel.ledger.ui.theme.MiraColors
import com.mirafuel.ledger.ui.theme.NumberStyle

@Composable
fun HealthScreen(
    health: HealthState,
    services: List<ServiceStatus>,
    dtc: DtcReadResult?,
    mode06: List<Mode06ResultEntity>,
    liveHistory: Map<String, List<LivePoint>>,
    recentReadings: List<SensorReadingEntity>,
    connected: Boolean,
    onReadDtcs: () -> Unit,
    onClearDtcs: () -> Unit,
    onReadMode06: () -> Unit,
    onSampleAll: () -> Unit,
    onOpenGarageService: () -> Unit,
    onConnect: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(12.dp))
        ScreenHeader("Health", "Predictive maintenance from every sensor")
        Spacer(Modifier.height(8.dp))
        SegmentedTabs(listOf("Overview", "Trends", "Sensors", "Codes"), tab, { tab = it })
        Spacer(Modifier.height(10.dp))
        when (tab) {
            0 -> OverviewTab(health, services, onOpenGarageService, onReadMode06, connected)
            1 -> TrendsTab(health)
            2 -> SensorsPanel(liveHistory, recentReadings, onSampleAll, connected, onConnect)
            else -> CodesTab(dtc, mode06, connected, onReadDtcs, onClearDtcs, onReadMode06, onConnect)
        }
    }
}

// ------------------------------------------------------------------ overview

@Composable
private fun OverviewTab(
    health: HealthState,
    services: List<ServiceStatus>,
    onOpenGarageService: () -> Unit,
    onReadMode06: () -> Unit,
    connected: Boolean
) {
    val r = health.report
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (health.fromSimulator) {
            AppCard(containerColor = MiraColors.Violet.copy(alpha = 0.15f)) {
                Text("Demo mode: built from simulator trips. Your real car's data replaces this automatically after the first real trip.", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (r.tripsAnalyzed == 0 && r.components.isEmpty()) {
            EmptyState(
                icon = Icons.Filled.HealthAndSafety,
                title = "Learning your Mira",
                body = "After each trip the app distils every sensor reading into warm-idle, cruise and full-throttle health indicators, learns your car's normal, and warns you before something drifts out of range. Two or three warm trips are enough to start."
            )
        } else {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScoreRing(r.overallScore, statusColor(r.overallStatus))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(r.overallStatus)
                        Text(
                            when (r.overallStatus) {
                                HealthStatus.WARNING -> "Something needs checking soon"
                                HealthStatus.WATCH -> "Mostly fine — a few things to watch"
                                HealthStatus.HEALTHY -> "Everything within this car's normal range"
                                HealthStatus.INSUFFICIENT_DATA -> "Still learning"
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            "${r.tripsAnalyzed} trips · ${Fmt.km(r.kmAnalyzed)} analysed" + (r.kmPerDay?.let { " · ~${Fmt.num(it, 0)} km/day" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val predicted = r.predicted
            if (predicted.isNotEmpty()) {
                SectionTitle("Coming up (predicted)")
                predicted.take(3).forEach { c ->
                    AppCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Insights, contentDescription = null, tint = MiraColors.Sky)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(c.component.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Reaches its limit in ${c.kmToAttention?.let { Narratives.distanceText(it) } ?: "?"}" +
                                        (c.daysToAttention?.let { " (${Narratives.daysText(it)})" } ?: ""),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            SectionTitle("Components")
            r.components.forEach { ComponentCard(it) }
        }

        val due = services.filter { it.status == HealthStatus.WARNING || it.status == HealthStatus.WATCH }
        SectionTitle("Service", action = { TextButton(onClick = onOpenGarageService) { Text("Open service log") } })
        if (due.isEmpty()) {
            AppCard(onClick = onOpenGarageService) {
                val never = services.count { it.neverRecorded }
                Text(if (never == services.size) "Log your last oil change, air filter etc. to get reminders." else "Nothing due. Next: ${services.firstOrNull { !it.neverRecorded }?.let { "${it.item.displayName} ${Fmt.relativeDays(it.remainingDays)}" } ?: "—"}", style = MaterialTheme.typography.bodySmall)
            }
        } else {
            due.forEach { s ->
                AppCard(onClick = onOpenGarageService) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(s.item.displayName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill(s.status, if (s.isOverdue) "Overdue" else "Due soon")
                    }
                    UsageBar((s.usedFraction ?: 0.0).toFloat(), statusColor(s.status))
                    Text(
                        listOfNotNull(
                            s.remainingKm?.let { if (it >= 0) "${Fmt.num(it, 0)} km left" else "${Fmt.num(-it, 0)} km over" },
                            Fmt.relativeDays(s.remainingDays).ifBlank { null }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    "Health scores compare your car with its own history (Theil–Sen trends, Mira e:S limits) and the ECU's own Mode 06 self-tests. They are early-warning hints, not a mechanic's diagnosis.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (connected) OutlinedButton(onClick = onReadMode06) { Text("Read ECU self-tests now") }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ComponentCard(c: ComponentHealth) {
    var expanded by rememberSaveable(c.component.name) { mutableStateOf(c.status == HealthStatus.WARNING) }
    val color = statusColor(c.status)
    AppCard(onClick = { expanded = !expanded }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(color.copy(alpha = 0.16f)), contentAlignment = Alignment.Center) {
                Text("${c.score}", style = MaterialTheme.typography.labelLarge.merge(NumberStyle), color = color)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(c.component.displayName, style = MaterialTheme.typography.titleSmall)
                Text(c.headline, style = MaterialTheme.typography.bodySmall, color = if (c.status == HealthStatus.HEALTHY) MaterialTheme.colorScheme.onSurfaceVariant else color, maxLines = if (expanded) 3 else 1, overflow = TextOverflow.Ellipsis)
            }
            if (c.relearningSinceMs != null) { Tag("RE-LEARNING", MiraColors.Sky); Spacer(Modifier.width(4.dp)) }
            Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (c.detail.isNotBlank()) Text(c.detail, style = MaterialTheme.typography.bodySmall)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp)
                ) {
                    Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(c.recommendation, style = MaterialTheme.typography.bodySmall)
                }
                c.metrics.forEach { m -> MetricRow(m) }
                Text("What this watches: ${c.component.what}. Confidence ${(c.confidence * 100).toInt()}%.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun MetricRow(m: MetricAssessment) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(m.def.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(Narratives.valueWithUnit(m, m.current), style = MaterialTheme.typography.labelLarge, color = statusColor(m.status), fontWeight = FontWeight.Bold)
        }
        if (m.points.size >= 2) {
            LineChart(
                lines = listOf(ChartLine(m.points.map { it.value }, statusColor(m.status))),
                height = 56.dp,
                refs = limitRefs(m),
                fill = false
            )
        }
        val parts = mutableListOf<String>()
        m.baseline?.let { parts.add("baseline ${Narratives.valueWithUnit(m, it)}") }
        parts.add("${m.points.size} trips")
        m.kmToWarn?.let { parts.add("limit in ${Narratives.distanceText(it)}") }
        if (m.def.healthyHint.isNotBlank()) parts.add(m.def.healthyHint)
        Text(parts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun limitRefs(m: MetricAssessment): List<ChartRef> {
    val d = m.def
    fun conv(v: Double?): Double? = when (d.mode) {
        ThresholdMode.ABSOLUTE -> v
        ThresholdMode.DELTA -> if (v != null && m.baseline != null) m.baseline + v else null
        ThresholdMode.RELATIVE_PCT -> if (v != null && m.baseline != null) m.baseline * (1 + v / 100.0) else null
    }
    return listOfNotNull(
        conv(d.warnHigh)?.let { ChartRef(it, MiraColors.Red) },
        conv(d.watchHigh)?.let { ChartRef(it, MiraColors.Amber) },
        conv(d.watchLow)?.let { ChartRef(it, MiraColors.Amber) },
        conv(d.warnLow)?.let { ChartRef(it, MiraColors.Red) }
    )
}

// ------------------------------------------------------------------ trends

private data class TrendSpec(val label: String, val unit: String, val decimals: Int, val pick: (DriveFeatureEntity) -> Double?)

@Composable
private fun TrendsTab(health: HealthState) {
    val f = health.features
    val specs = remember {
        listOf(
            TrendSpec("Fuel economy", "km/L", 1) { it.kmPerL?.takeIf { _ -> it.distanceKm >= 3 } },
            TrendSpec("Eco-driving score", "/100", 0) { it.ecoScore.toDouble().takeIf { s -> s > 0 } },
            TrendSpec("Charging voltage (cruise)", "V", 2) { it.chargingCruiseV },
            TrendSpec("Eco Idle battery voltage", "V", 2) { it.engineOffMinV },
            TrendSpec("Long-term fuel trim", "%", 1) { it.ltftMean },
            TrendSpec("Idle throttle opening", "%", 1) { it.idleThrottlePct },
            TrendSpec("Idle roughness", "rpm", 0) { it.idleRpmStd },
            TrendSpec("Coolant at cruise", "°C", 0) { it.coolantCruiseC },
            TrendSpec("Catalyst index", "", 2) { it.catIndex },
            TrendSpec("Idle share of drive time", "%", 0) { it.idlePct?.times(100) }
        )
    }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (f.isEmpty()) {
            EmptyState(Icons.Filled.Timeline, "No trends yet", "Trends appear after a few trips with the adapter connected.")
        } else {
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                specs.forEachIndexed { i, s -> FilterChip(selected = selected == i, onClick = { selected = i }, label = { Text(s.label) }) }
            }
            val spec = specs[selected]
            val pts = f.mapNotNull { fe -> spec.pick(fe)?.let { fe.timestampMs to it } }
            AppCard {
                Text(spec.label, style = MaterialTheme.typography.titleMedium)
                if (pts.isEmpty()) {
                    Text("Your ECU or trips don't provide this yet.", style = MaterialTheme.typography.bodySmall)
                } else {
                    val vals = pts.map { it.second }
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(Fmt.num(vals.last(), spec.decimals), style = MaterialTheme.typography.headlineMedium.merge(NumberStyle))
                        Spacer(Modifier.width(4.dp))
                        Text(spec.unit, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                        Spacer(Modifier.weight(1f))
                        Text("avg ${Fmt.num(vals.average(), spec.decimals)} · ${pts.size} trips", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    LineChart(lines = listOf(ChartLine(vals, MaterialTheme.colorScheme.primary)), height = 180.dp, refs = listOf(ChartRef(vals.average(), MaterialTheme.colorScheme.onSurfaceVariant)))
                    Row {
                        Text(Fmt.dateShort(pts.first().first), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Fmt.dateShort(pts.last().first), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            // Driving behaviour summary of last 10 trips
            val last = f.takeLast(10)
            AppCard {
                Text("Last ${last.size} trips — driving style", style = MaterialTheme.typography.titleSmall)
                LabeledRow("Harsh accelerations", "${last.sumOf { it.harshAccelCount }}")
                LabeledRow("Harsh braking", "${last.sumOf { it.harshBrakeCount }}")
                LabeledRow("Time above 4,500 rpm", Fmt.duration(last.sumOf { it.overRevSeconds }.toLong()))
                LabeledRow("Average eco score", Fmt.num(last.map { it.ecoScore.toDouble() }.average(), 0))
                Text("Smooth pull-aways and anticipating Karachi signals (let Eco Idle do its job) are the biggest savers in a 658 cc car.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

// ------------------------------------------------------------------ codes

@Composable
private fun CodesTab(
    dtc: DtcReadResult?,
    mode06: List<Mode06ResultEntity>,
    connected: Boolean,
    onRead: () -> Unit,
    onClear: () -> Unit,
    onReadMode06: () -> Unit,
    onConnect: () -> Unit
) {
    var confirmClear by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (!connected) {
            AppCard(containerColor = MaterialTheme.colorScheme.tertiaryContainer) {
                Text("Connect the OBD adapter (ignition ON) to read codes and self-tests.", style = MaterialTheme.typography.bodySmall)
                Button(onClick = onConnect) { Text("Connect") }
            }
        }
        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.BugReport, contentDescription = null, tint = if (dtc?.milOn == true) MiraColors.Red else MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Trouble codes", style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (dtc == null) "Not read yet" else "Check-engine light ${if (dtc.milOn) "ON" else "off"} · read ${Fmt.time(dtc.readAtMs)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onRead, enabled = connected) { Text("Read") }
            }
            if (dtc != null) {
                if (dtc.allCodes.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MiraColors.Teal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("No stored, pending or permanent codes", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    dtc.allCodes.forEach { code ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(code.code, style = MaterialTheme.typography.titleMedium.merge(NumberStyle), color = MiraColors.Red)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(code.description, style = MaterialTheme.typography.bodySmall)
                                Text(code.category.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    TextButton(onClick = { confirmClear = true }, enabled = connected) { Text("Clear codes…", color = MaterialTheme.colorScheme.error) }
                }
                if (dtc.readiness.isNotEmpty()) {
                    HorizontalRule()
                    Text("Readiness monitors", style = MaterialTheme.typography.labelLarge)
                    dtc.readiness.forEach { m ->
                        LabeledRow(m.name, if (m.complete) "Complete" else "Not yet run", if (m.complete) MiraColors.Teal else MiraColors.Amber)
                    }
                }
            }
        }

        AppCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Science, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("ECU self-tests (Mode 06)", style = MaterialTheme.typography.titleSmall)
                    Text("Catalyst, O2 and per-cylinder misfire tests with the ECU's own pass/fail limits", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Button(onClick = onReadMode06, enabled = connected) { Text("Read") }
            }
            if (mode06.isEmpty()) {
                Text("No results stored. They are read automatically at the end of each trip if your ECU supports them.", style = MaterialTheme.typography.bodySmall)
            } else {
                Text("Last read ${Fmt.date(mode06.first().timestampMs)} ${Fmt.time(mode06.first().timestampMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                mode06.groupBy { it.mid }.forEach { (mid, tests) ->
                    Text(Mode06Decoder.monitorName(mid), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                    tests.forEach { t ->
                        val usage = t.limitUsage
                        val c = when {
                            !t.passed -> MiraColors.Red
                            (usage ?: 0.0) >= 0.8 -> MiraColors.Amber
                            else -> MiraColors.Teal
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(Mode06Decoder.testName(t.mid, t.tid), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text("${Fmt.num(t.testValue, if (t.unit == "counts") 0 else 3)} ${t.unit}", style = MaterialTheme.typography.bodySmall, color = c, fontWeight = FontWeight.SemiBold)
                        }
                        if (usage != null) {
                            UsageBar(usage.toFloat(), c)
                            Text("${(usage * 100).toInt()}% of limit · ${if (t.passed) "pass" else "FAIL"}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "Clear trouble codes?",
            text = "Clearing turns off the check-engine light and erases freeze-frame data, and resets readiness monitors (your car may fail an emissions check until they re-run). Fix the cause first — the code will come back otherwise.",
            confirmLabel = "Clear codes",
            destructive = true,
            onConfirm = onClear,
            onDismiss = { confirmClear = false }
        )
    }
}

@Composable
private fun HorizontalRule() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}
