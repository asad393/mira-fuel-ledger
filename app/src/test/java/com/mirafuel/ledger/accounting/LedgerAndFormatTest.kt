package com.mirafuel.ledger.accounting

import com.mirafuel.ledger.database.entity.TripCategory
import com.mirafuel.ledger.database.entity.TripEntity
import com.mirafuel.ledger.ledger.SettlementText
import com.mirafuel.ledger.ui.Fmt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerAndFormatTest {

    private fun trip(cat: TripCategory, litres: Double, km: Double, price: Double = 300.0) = TripEntity(
        startTimestampMs = 1_765_000_000_000L, endTimestampMs = 1_765_000_900_000L, category = cat,
        distanceKm = km, estimatedFuelLitres = litres, fuelPricePerLitre = price,
        fuelExpensePkr = litres * price, isCompleted = true
    )

    @Test
    fun `settlement message only bills car-pool trips and shows the balance`() {
        val trips = listOf(
            trip(TripCategory.CAR_POOLING, 1.0, 20.0),
            trip(TripCategory.CAR_POOLING, 2.0, 40.0),
            trip(TripCategory.PERSONAL, 5.0, 90.0)
        )
        val msg = SettlementText.build("Ali", "December 2026", trips, amountPaidPkr = 200.0)
        assertTrue(msg, msg.contains("Shared trips: 2"))
        assertTrue(msg, msg.contains("Total fuel cost: Rs 900"))
        assertTrue(msg, msg.contains("Your 50% share: Rs 450"))
        assertTrue(msg, msg.contains("Balance due: Rs 250"))
        assertFalse("personal trip must not be listed", msg.contains("90.0 km"))
    }

    @Test
    fun `formatting helpers`() {
        assertEquals("Rs 1,235", Fmt.rs(1234.6))
        assertEquals("Rs 56.40", Fmt.rs(56.4))
        assertEquals("3.25 km", Fmt.km(3.25))
        assertEquals("12.5 km", Fmt.km(12.53))
        assertEquals("– km/L", Fmt.kmpl(null))
        assertEquals("1h 5m", Fmt.duration(3900))
        assertEquals("05:07", Fmt.clock(307))
        assertEquals("61,234 km", Fmt.odometer(61234.4))
    }
}
