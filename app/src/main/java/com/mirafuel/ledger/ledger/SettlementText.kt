package com.mirafuel.ledger.ledger

import com.mirafuel.ledger.accounting.AccountingEngine
import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.ui.Fmt

/** Builds the WhatsApp-friendly settlement message for the car-pool friend. */
object SettlementText {

    fun build(
        friendName: String,
        monthLabel: String,
        trips: List<TripEntity>,
        amountPaidPkr: Double,
        includeTripList: Boolean = true
    ): String {
        val pooled = trips.filter { it.isCompleted && it.category == TripCategory.CAR_POOLING }
            .sortedBy { it.startTimestampMs }
        val s = AccountingEngine.calculateSummary(pooled)
        val avgPrice = if (s.carPoolingLitres > 0) s.carPoolingExpensePkr / s.carPoolingLitres else 0.0
        val balance = AccountingEngine.roundPkr(s.friendSharePkr - amountPaidPkr)
        val sb = StringBuilder()
        sb.appendLine("Car-pool fuel – $monthLabel")
        sb.appendLine("Hi $friendName, here is this month's 50/50 petrol split:")
        sb.appendLine()
        sb.appendLine("• Shared trips: ${s.carPoolingTripsCount} (${Fmt.km(s.carPoolingDistanceKm)})")
        sb.appendLine("• Petrol used: ${Fmt.litres(s.carPoolingLitres)} at avg ${Fmt.rs(avgPrice, true)}/L")
        sb.appendLine("• Total fuel cost: ${Fmt.rs(s.carPoolingExpensePkr)}")
        sb.appendLine("• Your 50% share: ${Fmt.rs(s.friendSharePkr)}")
        if (amountPaidPkr > 0) sb.appendLine("• Already paid: ${Fmt.rs(amountPaidPkr)}")
        sb.appendLine()
        sb.appendLine(
            when {
                balance > 0.5 -> "Balance due: ${Fmt.rs(balance)}"
                balance < -0.5 -> "You overpaid by ${Fmt.rs(-balance)} – I'll carry it forward."
                else -> "All settled – thank you!"
            }
        )
        if (includeTripList && pooled.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Trips:")
            pooled.forEach { t ->
                val cost = if (t.fuelExpensePkr > 0) t.fuelExpensePkr else t.estimatedFuelLitres * t.fuelPricePerLitre
                sb.appendLine("${Fmt.dateShort(t.startTimestampMs)} ${Fmt.time(t.startTimestampMs)} – ${Fmt.km(t.distanceKm)}, ${Fmt.rs(cost)}")
            }
        }
        sb.appendLine()
        sb.append("Measured by OBD-II fuel logging (Mira Fuel Ledger).")
        return sb.toString()
    }
}
