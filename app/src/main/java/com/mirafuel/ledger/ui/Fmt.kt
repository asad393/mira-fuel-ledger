package com.mirafuel.ledger.ui

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/** Consistent number / currency / date formatting across the app (pure, unit-tested). */
object Fmt {
    private val sym = DecimalFormatSymbols(Locale.US)
    private val rs0 = DecimalFormat("#,##0", sym)
    private val rs2 = DecimalFormat("#,##0.00", sym)

    /** "Rs 1,234" (≥ 100) or "Rs 56.40" (small amounts keep paisa). */
    fun rs(amount: Double, forceDecimals: Boolean = false): String {
        val sign = if (amount < 0) "−" else ""
        val a = abs(amount)
        return if (!forceDecimals && a >= 100) "${sign}Rs ${rs0.format(a.roundToLong())}" else "${sign}Rs ${rs2.format(a)}"
    }

    fun km(v: Double): String = if (v < 10) "%.2f km".format(Locale.US, v) else "%.1f km".format(Locale.US, v)
    fun litres(v: Double): String = if (v < 10) "%.2f L".format(Locale.US, v) else "%.1f L".format(Locale.US, v)
    fun kmpl(v: Double?): String = if (v == null || v <= 0 || !v.isFinite()) "– km/L" else "%.1f km/L".format(Locale.US, v)
    fun num(v: Double?, decimals: Int = 1): String = when {
        v == null || !v.isFinite() -> "–"
        decimals == 0 -> "%,d".format(Locale.US, v.roundToLong())
        else -> "%.${decimals}f".format(Locale.US, v)
    }
    fun odometer(v: Double?): String = if (v == null) "Not set" else "${"%,d".format(Locale.US, v.roundToLong())} km"

    fun duration(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return when {
            h > 0 -> "${h}h ${m}m"
            m > 0 -> "${m}m ${"%02d".format(s)}s"
            else -> "${s}s"
        }
    }

    fun clock(seconds: Long): String {
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
    }

    fun time(ms: Long): String = SimpleDateFormat("HH:mm", Locale.US).format(Date(ms))
    fun date(ms: Long): String = SimpleDateFormat("d MMM yyyy", Locale.US).format(Date(ms))
    fun dateShort(ms: Long): String = SimpleDateFormat("d MMM", Locale.US).format(Date(ms))
    fun monthYear(year: Int, month: Int): String {
        val c = Calendar.getInstance().apply { set(year, month - 1, 1) }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(c.time)
    }

    /** "Today", "Yesterday", or "Mon, 9 Dec" — used for trip list day headers. */
    fun dayHeader(ms: Long, nowMs: Long = System.currentTimeMillis()): String {
        val day = dayIndex(ms)
        val today = dayIndex(nowMs)
        return when (today - day) {
            0L -> "Today"
            1L -> "Yesterday"
            else -> SimpleDateFormat("EEE, d MMM", Locale.US).format(Date(ms))
        }
    }

    fun dayIndex(ms: Long): Long {
        val c = Calendar.getInstance().apply { timeInMillis = ms }
        return c.get(Calendar.YEAR) * 400L + c.get(Calendar.DAY_OF_YEAR)
    }

    fun relativeDays(days: Double?): String = when {
        days == null -> ""
        days < 0 -> "${(-days).toLong()} days overdue"
        days < 1 -> "today"
        days < 2 -> "tomorrow"
        days < 45 -> "in ${days.toLong()} days"
        else -> "in ~${(days / 30).toLong()} months"
    }
}
