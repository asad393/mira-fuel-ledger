package com.mirafuel.ledger.accounting

import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import kotlin.math.roundToLong

data class LedgerSummary(
    val carPoolingTripsCount: Int,
    val officeSelfTripsCount: Int,
    val personalTripsCount: Int,
    val carPoolingLitres: Double,
    val officeSelfLitres: Double,
    val personalLitres: Double,
    val carPoolingDistanceKm: Double,
    val officeSelfDistanceKm: Double,
    val personalDistanceKm: Double,
    val carPoolingExpensePkr: Double,
    val officeSelfExpensePkr: Double,
    val personalExpensePkr: Double,
    val friendSharePkr: Double,
    val ownerShareOfCarPoolingPkr: Double,
    val ownerTotalExpensePkr: Double
) {
    val totalLitres: Double get() = carPoolingLitres + officeSelfLitres + personalLitres
    val totalDistanceKm: Double get() = carPoolingDistanceKm + officeSelfDistanceKm + personalDistanceKm
    val totalExpensePkr: Double get() = carPoolingExpensePkr + officeSelfExpensePkr + personalExpensePkr
}

/**
 * Pure, independently testable fuel accounting engine for 3 journey categories:
 *  - CAR_POOLING: Shared 50/50 with friend
 *  - OFFICE_SELF: 100% owner (solo office commute)
 *  - PERSONAL: 100% owner (personal trips)
 */
object AccountingEngine {

    fun calculateSummary(trips: List<TripEntity>): LedgerSummary {
        var cpCount = 0
        var osCount = 0
        var pCount = 0
        var cpLitres = 0.0
        var osLitres = 0.0
        var pLitres = 0.0
        var cpDist = 0.0
        var osDist = 0.0
        var pDist = 0.0
        var cpExpense = 0.0
        var osExpense = 0.0
        var pExpense = 0.0

        for (trip in trips) {
            val expense = if (trip.fuelExpensePkr > 0.0) {
                trip.fuelExpensePkr
            } else {
                trip.estimatedFuelLitres * trip.fuelPricePerLitre
            }
            when (trip.category) {
                TripCategory.CAR_POOLING -> {
                    cpCount++
                    cpLitres += trip.estimatedFuelLitres
                    cpDist += trip.distanceKm
                    cpExpense += expense
                }
                TripCategory.OFFICE_SELF -> {
                    osCount++
                    osLitres += trip.estimatedFuelLitres
                    osDist += trip.distanceKm
                    osExpense += expense
                }
                TripCategory.PERSONAL -> {
                    pCount++
                    pLitres += trip.estimatedFuelLitres
                    pDist += trip.distanceKm
                    pExpense += expense
                }
            }
        }

        val friendShare = roundPkr(cpExpense * 0.5)
        val ownerCarPoolShare = roundPkr(cpExpense - friendShare)
        val ownerTotal = roundPkr(ownerCarPoolShare + osExpense + pExpense)

        return LedgerSummary(
            carPoolingTripsCount = cpCount,
            officeSelfTripsCount = osCount,
            personalTripsCount = pCount,
            carPoolingLitres = cpLitres,
            officeSelfLitres = osLitres,
            personalLitres = pLitres,
            carPoolingDistanceKm = cpDist,
            officeSelfDistanceKm = osDist,
            personalDistanceKm = pDist,
            carPoolingExpensePkr = roundPkr(cpExpense),
            officeSelfExpensePkr = roundPkr(osExpense),
            personalExpensePkr = roundPkr(pExpense),
            friendSharePkr = friendShare,
            ownerShareOfCarPoolingPkr = ownerCarPoolShare,
            ownerTotalExpensePkr = ownerTotal
        )
    }

    fun roundPkr(amount: Double): Double = (amount * 100.0).roundToLong() / 100.0
}
