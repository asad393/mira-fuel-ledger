package com.mirafuel.ledger.maintenance.engine

import kotlin.math.abs
import kotlin.math.sqrt

/** Small, allocation-light statistics helpers used by the maintenance engines. */
object Stats {
    fun mean(xs: List<Double>): Double? = if (xs.isEmpty()) null else xs.sum() / xs.size

    fun median(xs: List<Double>): Double? {
        if (xs.isEmpty()) return null
        val s = xs.sorted()
        val m = s.size / 2
        return if (s.size % 2 == 1) s[m] else (s[m - 1] + s[m]) / 2.0
    }

    fun std(xs: List<Double>): Double? {
        if (xs.size < 2) return null
        val m = xs.sum() / xs.size
        return sqrt(xs.sumOf { (it - m) * (it - m) } / (xs.size - 1))
    }

    fun percentile(xs: List<Double>, p: Double): Double? {
        if (xs.isEmpty()) return null
        val s = xs.sorted()
        val idx = (p.coerceIn(0.0, 1.0) * (s.size - 1))
        val lo = idx.toInt()
        val hi = minOf(lo + 1, s.size - 1)
        val f = idx - lo
        return s[lo] * (1 - f) + s[hi] * f
    }

    /** Median absolute deviation scaled to be comparable with a standard deviation. */
    fun mad(xs: List<Double>): Double? {
        val med = median(xs) ?: return null
        return median(xs.map { abs(it - med) })?.times(1.4826)
    }

    /** Exponentially weighted moving average, newest value last. */
    fun ewma(xs: List<Double>, alpha: Double = 0.35): Double? {
        if (xs.isEmpty()) return null
        var e = xs.first()
        for (i in 1 until xs.size) e = alpha * xs[i] + (1 - alpha) * e
        return e
    }

    data class TrendFit(val slope: Double, val intercept: Double, val kendallTau: Double, val n: Int)

    /**
     * Theil–Sen robust slope (median of pairwise slopes) plus Kendall's tau as a
     * significance measure. Robust to the odd outlier trip (e.g. a hot day, a traffic jam).
     */
    fun theilSen(x: List<Double>, y: List<Double>): TrendFit? {
        val n = minOf(x.size, y.size)
        if (n < 3) return null
        val slopes = ArrayList<Double>(n * (n - 1) / 2)
        var concordant = 0
        var discordant = 0
        for (i in 0 until n) {
            for (j in i + 1 until n) {
                val dx = x[j] - x[i]
                val dy = y[j] - y[i]
                if (abs(dx) > 1e-9) slopes.add(dy / dx)
                val sgn = Math.signum(dx) * Math.signum(dy)
                if (sgn > 0) concordant++ else if (sgn < 0) discordant++
            }
        }
        if (slopes.isEmpty()) return null
        val slope = median(slopes) ?: return null
        val intercept = median((0 until n).map { y[it] - slope * x[it] }) ?: 0.0
        val pairs = n * (n - 1) / 2.0
        val tau = (concordant - discordant) / pairs
        return TrendFit(slope, intercept, tau, n)
    }
}
