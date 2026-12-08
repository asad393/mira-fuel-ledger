package com.mirafuel.ledger.accounting

import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import kotlin.math.roundToLong

data class LedgerSummary(
    val officeTripsCount: Int,
    val personalTripsCount: Int,
    val officeLitres: Double,
    val personalLitres: Double,
    val officeDistanceKm: Double,
    val personalDistanceKm: Double,
    val officeExpensePkr: Double,
    val personalExpensePkr: Double,
    val friendSharePkr: Double,
    val ownerShareOfOfficePkr: Double,
    val ownerTotalExpensePkr: Double
) {
    val totalLitres: Double get() = officeLitres + personalLitres
    val totalDistanceKm: Double get() = officeDistanceKm + personalDistanceKm
    val totalExpensePkr: Double get() = officeExpensePkr + personalExpensePkr
}

/**
 * Pure, independently testable 50/50 fuel accounting engine.
 * Personal journeys are strictly excluded from the friend's settlement.
 */
object AccountingEngine {

    fun calculateSummary(trips: List<TripEntity>): LedgerSummary {
        var officeCount = 0
        var personalCount = 0
        var officeLitres = 0.0
        var personalLitres = 0.0
        var officeDist = 0.0
        var personalDist = 0.0
        var officeExpense = 0.0
        var personalExpense = 0.0

        for (trip in trips) {
            val expense = if (trip.fuelExpensePkr > 0.0) {
                trip.fuelExpensePkr
            } else {
                trip.estimatedFuelLitres * trip.fuelPricePerLitre
            }
            when (trip.category) {
                TripCategory.OFFICE -> {
                    officeCount++
                    officeLitres += trip.estimatedFuelLitres
                    officeDist += trip.distanceKm
                    officeExpense += expense
                }
                TripCategory.PERSONAL -> {
                    personalCount++
                    personalLitres += trip.estimatedFuelLitres
                    personalDist += trip.distanceKm
                    personalExpense += expense
                }
            }
        }

        val friendShare = roundPkr(officeExpense * 0.5)
        val ownerOfficeShare = roundPkr(officeExpense - friendShare)
        val ownerTotal = roundPkr(ownerOfficeShare + personalExpense)

        return LedgerSummary(
            officeTripsCount = officeCount,
            personalTripsCount = personalCount,
            officeLitres = officeLitres,
            personalLitres = personalLitres,
            officeDistanceKm = officeDist,
            personalDistanceKm = personalDist,
            officeExpensePkr = roundPkr(officeExpense),
            personalExpensePkr = roundPkr(personalExpense),
            friendSharePkr = friendShare,
            ownerShareOfOfficePkr = ownerOfficeShare,
            ownerTotalExpensePkr = ownerTotal
        )
    }

    fun roundPkr(amount: Double): Double = (amount * 100.0).roundToLong() / 100.0
}
