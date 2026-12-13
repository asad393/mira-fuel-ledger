package com.mirafuel.ledger.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mirafuel.ledger.bluetooth.BluetoothConnectionState
import com.mirafuel.ledger.database.entity.HealthStatus
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.ecu.EcuStatus
import com.mirafuel.ledger.ui.theme.MiraColors
import com.mirafuel.ledger.ui.theme.NumberStyle
import kotlin.math.max
import kotlin.math.min

// ------------------------------------------------------------------ colours & labels

fun statusColor(status: HealthStatus): Color = when (status) {
    HealthStatus.HEALTHY -> MiraColors.Healthy
    HealthStatus.WATCH -> MiraColors.Watch
    HealthStatus.WARNING -> MiraColors.Warning
    HealthStatus.INSUFFICIENT_DATA -> MiraColors.NoData
}

fun statusLabel(status: HealthStatus): String = when (status) {
    HealthStatus.HEALTHY -> "Good"
    HealthStatus.WATCH -> "Watch"
    HealthStatus.WARNING -> "Attention"
    HealthStatus.INSUFFICIENT_DATA -> "Learning"
}

fun categoryColor(c: TripCategory): Color = when (c) {
    TripCategory.CAR_POOLING -> MiraColors.CarPool
    TripCategory.OFFICE_SELF -> MiraColors.OfficeSelf
    TripCategory.PERSONAL -> MiraColors.Personal
}

fun categoryShort(c: TripCategory): String = when (c) {
    TripCategory.CAR_POOLING -> "Car pool"
    TripCategory.OFFICE_SELF -> "Office"
    TripCategory.PERSONAL -> "Personal"
}

// ------------------------------------------------------------------ layout primitives

@Composable
fun ScreenHeader(title: String, subtitle: String? = null, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        trailing()
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Row(modifier = modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            modifier = Modifier.weight(1f)
        )
        action?.invoke()
    }
}

/** Standard card. Pass [onClick] to make the whole card tappable. */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    var m = modifier.fillMaxWidth().clip(shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    if (borderColor != null) m = m.border(1.dp, borderColor, shape)
    Card(
        modifier = m,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(contentPadding), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun StatusPill(status: HealthStatus, text: String = statusLabel(status)) {
    val c = statusColor(status)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(c.copy(alpha = 0.15f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(7.dp).clip(CircleShape).background(c))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = c, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Tag(text: String, color: Color) {
    Text(
        text,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        style = MaterialTheme.typography.labelSmall,
        color = color,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
fun KpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
    icon: ImageVector? = null,
    accent: Color = MaterialTheme.colorScheme.primary,
    caption: String? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(value, style = MaterialTheme.typography.titleLarge.merge(NumberStyle), maxLines = 1)
                if (unit != null) {
                    Spacer(Modifier.width(4.dp))
                    Text(unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 3.dp))
                }
            }
            if (caption != null) {
                Text(caption, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun LabeledRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor, textAlign = TextAlign.End)
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    AppCard {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(56.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                Button(onClick = onAction) { Text(actionLabel) }
            }
        }
    }
}

/** Pill-shaped segmented control (no experimental APIs). */
@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sel) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = false
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                colors = if (destructive) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors()
            ) { Text(confirmLabel) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ------------------------------------------------------------------ connection pill

data class ConnectionUi(val label: String, val color: Color, val icon: ImageVector, val connected: Boolean)

fun connectionUi(conn: BluetoothConnectionState, ecu: EcuStatus): ConnectionUi = when {
    ecu is EcuStatus.Ready && conn is BluetoothConnectionState.Connected ->
        ConnectionUi(
            if (conn.transportType.name == "SIMULATED") "Simulator" else "OBD connected",
            if (conn.transportType.name == "SIMULATED") MiraColors.Violet else MiraColors.Teal,
            if (conn.transportType.name == "SIMULATED") Icons.Filled.Memory else Icons.Filled.BluetoothConnected,
            true
        )
    ecu is EcuStatus.Initializing || conn is BluetoothConnectionState.Connecting ->
        ConnectionUi("Connecting…", MiraColors.Amber, Icons.Filled.Bluetooth, false)
    ecu is EcuStatus.CommunicationError -> ConnectionUi("OBD error", MiraColors.Red, Icons.Filled.BluetoothDisabled, false)
    conn is BluetoothConnectionState.Error -> ConnectionUi("BT error", MiraColors.Red, Icons.Filled.BluetoothDisabled, false)
    else -> ConnectionUi("Not connected", MiraColors.NoData, Icons.Filled.BluetoothDisabled, false)
}

@Composable
fun ConnectionPill(conn: BluetoothConnectionState, ecu: EcuStatus, onClick: () -> Unit) {
    val ui = connectionUi(conn, ecu)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ui.color.copy(alpha = 0.14f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(ui.icon, contentDescription = null, tint = ui.color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(ui.label, style = MaterialTheme.typography.labelLarge, color = ui.color, fontWeight = FontWeight.SemiBold)
    }
}

// ------------------------------------------------------------------ gauges & charts

/** 240° arc gauge with the value written in the middle. */
@Composable
fun ArcGauge(
    value: Double?,
    max: Double,
    label: String,
    unit: String,
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    color: Color = MiraColors.Teal,
    decimals: Int = 0,
    caption: String? = null
) {
    val target = ((value ?: 0.0) / max).coerceIn(0.0, 1.0).toFloat()
    val fraction by animateFloatAsState(targetValue = target, label = "gauge")
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.075f
            val inset = stroke / 2 + 4f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            drawArc(track, 150f, 240f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
            if (fraction > 0.001f) {
                drawArc(
                    brush = Brush.sweepGradient(listOf(color.copy(alpha = 0.55f), color, color.copy(alpha = 0.55f))),
                    startAngle = 150f, sweepAngle = 240f * fraction, useCenter = false,
                    topLeft = Offset(inset, inset), size = arcSize, style = Stroke(stroke, cap = StrokeCap.Round)
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (value == null) "--" else "%.${decimals}f".format(java.util.Locale.US, value),
                style = MaterialTheme.typography.displaySmall.merge(NumberStyle),
                fontSize = (size.value * 0.24f).sp
            )
            Text(unit, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (caption != null) Text(caption, style = MaterialTheme.typography.labelSmall, color = color)
        }
    }
}

/** Full-circle score ring (0–100). */
@Composable
fun ScoreRing(score: Int, color: Color, modifier: Modifier = Modifier, size: Dp = 112.dp, label: String = "Health") {
    val fraction by animateFloatAsState(targetValue = (score / 100f).coerceIn(0f, 1f), label = "score")
    val track = MaterialTheme.colorScheme.surfaceVariant
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = this.size.minDimension * 0.09f
            val inset = stroke / 2
            val s = Size(this.size.width - stroke, this.size.height - stroke)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), s, style = Stroke(stroke))
            drawArc(color, -90f, 360f * fraction, false, Offset(inset, inset), s, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", style = MaterialTheme.typography.headlineMedium.merge(NumberStyle), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Thin progress bar with rounded ends; [fraction] may exceed 1 (shown full, red). */
@Composable
fun UsageBar(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
        val r = size.height / 2
        drawRoundRect(track, cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r))
        val w = size.width * fraction.coerceIn(0f, 1f)
        if (w > 0f) drawRoundRect(color, size = Size(w, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r, r))
    }
}

data class ChartLine(val values: List<Double>, val color: Color)
data class ChartRef(val value: Double, val color: Color)

/**
 * Minimal line chart: one or more series over a shared index axis, with dashed
 * reference lines (limits / baseline) and a soft fill under the first series.
 */
@Composable
fun LineChart(
    lines: List<ChartLine>,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp,
    refs: List<ChartRef> = emptyList(),
    minY: Double? = null,
    maxY: Double? = null,
    fill: Boolean = true
) {
    val all = lines.flatMap { it.values } + refs.map { it.value }
    if (all.isEmpty()) {
        Box(modifier.fillMaxWidth().height(height), contentAlignment = Alignment.Center) {
            Text("No data yet", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    val lo0 = minY ?: all.min()
    val hi0 = maxY ?: all.max()
    val pad = max(1e-6, (hi0 - lo0) * 0.08)
    val lo = if (minY != null) lo0 else lo0 - pad
    val hi = if (maxY != null) hi0 else hi0 + pad
    val span = max(1e-9, hi - lo)
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val w = size.width
        val h = size.height
        fun y(v: Double) = (h - ((v - lo) / span * h)).toFloat().coerceIn(0f, h)
        for (k in 1..3) {
            val gy = h * k / 4f
            drawLine(grid, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
        }
        val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        refs.forEach { r -> drawLine(r.color.copy(alpha = 0.8f), Offset(0f, y(r.value)), Offset(w, y(r.value)), strokeWidth = 2f, pathEffect = dash) }
        lines.forEachIndexed { li, line ->
            val pts = line.values
            if (pts.isEmpty()) return@forEachIndexed
            if (pts.size == 1) {
                drawCircle(line.color, 5f, Offset(w / 2f, y(pts[0])))
                return@forEachIndexed
            }
            val stepX = w / (pts.size - 1).toFloat()
            val path = Path()
            pts.forEachIndexed { i, v -> if (i == 0) path.moveTo(0f, y(v)) else path.lineTo(i * stepX, y(v)) }
            if (fill && li == 0) {
                val area = Path().apply {
                    addPath(path)
                    lineTo((pts.size - 1) * stepX, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(area, Brush.verticalGradient(listOf(line.color.copy(alpha = 0.25f), Color.Transparent)))
            }
            drawPath(path, line.color, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            drawCircle(line.color, 5f, Offset((pts.size - 1) * stepX, y(pts.last())))
        }
    }
}

/** Simple vertical bar chart with labels underneath. */
@Composable
fun BarChart(values: List<Double>, labels: List<String>, color: Color, modifier: Modifier = Modifier, height: Dp = 110.dp, highlightLast: Boolean = true) {
    val maxV = max(1e-9, values.maxOrNull() ?: 0.0)
    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(height)) {
            val n = max(1, values.size)
            val slot = size.width / n
            val bw = min(slot * 0.62f, 42f)
            values.forEachIndexed { i, v ->
                val bh = (v / maxV * size.height).toFloat()
                val x = i * slot + (slot - bw) / 2
                val c = if (highlightLast && i == values.lastIndex) color else color.copy(alpha = 0.45f)
                drawRoundRect(c, topLeft = Offset(x, size.height - bh), size = Size(bw, bh), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f, 6f))
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEach { l ->
                Text(l, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

/** Horizontal stacked bar for shares (e.g. driving / idle / Eco Idle time). */
@Composable
fun StackedBar(parts: List<Pair<Double, Color>>, modifier: Modifier = Modifier) {
    val total = parts.sumOf { it.first }
    Canvas(modifier = modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp))) {
        if (total <= 0) {
            drawRect(Color.DarkGray)
            return@Canvas
        }
        var x = 0f
        parts.forEach { (v, c) ->
            val w = (v / total * size.width).toFloat()
            drawRect(c, topLeft = Offset(x, 0f), size = Size(w, size.height))
            x += w
        }
    }
}

@Composable
fun LegendDot(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
