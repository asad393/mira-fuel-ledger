package com.mirafuel.ledger.calibration
object Calibration {
 data class Interval(val actual: Double,val estimated: Double,val km: Double,val complete: Boolean)
 fun factor(records: List<Interval>): Double? { val r=records.filter { it.complete && it.actual>0 && it.estimated>0 && it.km>0 }; if(r.size<2 || r.sumOf{it.km}<200 || r.sumOf{it.actual}<10) return null; return (r.sumOf{it.actual}/r.sumOf{it.estimated}).takeIf { it in 0.3..3.0 } }
}
