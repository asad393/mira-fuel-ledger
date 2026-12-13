package com.mirafuel.ledger.accounting

import com.mirafuel.ledger.database.dao.FuelPriceDao
import com.mirafuel.ledger.database.dao.MonthlySettlementDao
import com.mirafuel.ledger.database.dao.TripDao
import com.mirafuel.ledger.database.entity.FuelPriceEntity
import com.mirafuel.ledger.database.entity.MonthlySettlementEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountingRepository @Inject constructor(
    private val tripDao: TripDao,
    private val fuelPriceDao: FuelPriceDao,
    private val settlementDao: MonthlySettlementDao
) {
    fun observeAllTimeSummary(): Flow<LedgerSummary> =
        tripDao.observeAllTrips().map { trips ->
            AccountingEngine.calculateSummary(trips.filter { it.isCompleted })
        }

    fun observeLatestFuelPrice(): Flow<FuelPriceEntity?> = fuelPriceDao.observeLatestPrice()

    fun observeSettlements(): Flow<List<MonthlySettlementEntity>> = settlementDao.observeAll()

    suspend fun updatePetrolPrice(newPricePkr: Double, note: String? = null) {
        require(newPricePkr > 0.0) { "Fuel price must be positive" }
        fuelPriceDao.insert(
            FuelPriceEntity(
                pricePerLitrePkr = newPricePkr,
                effectiveFromMs = System.currentTimeMillis(),
                note = note
            )
        )
    }

    suspend fun computeAndSaveMonthlySettlement(
        year: Int,
        month: Int,
        friendPaidPkr: Double? = null,
        notes: String? = null
    ): MonthlySettlementEntity {
        val (startMs, endMs) = monthBoundsMs(year, month)
        val trips = tripDao.getTripsInRange(startMs, endMs).filter { it.isCompleted }
        val summary = AccountingEngine.calculateSummary(trips)
        val existing = settlementDao.getForMonth(year, month)
        val paid = friendPaidPkr ?: existing?.amountPaidByFriendPkr ?: 0.0
        val settled = paid >= summary.friendSharePkr - 0.5 && summary.friendSharePkr > 0.0

        val entity = MonthlySettlementEntity(
            id = existing?.id ?: 0,
            year = year,
            month = month,
            totalCarPoolingLitres = summary.carPoolingLitres,
            totalCarPoolingExpensePkr = summary.carPoolingExpensePkr,
            friendSharePkr = summary.friendSharePkr,
            ownerSharePkr = summary.ownerShareOfCarPoolingPkr,
            totalOfficeSelfLitres = summary.officeSelfLitres,
            totalOfficeSelfExpensePkr = summary.officeSelfExpensePkr,
            totalPersonalLitres = summary.personalLitres,
            totalPersonalExpensePkr = summary.personalExpensePkr,
            amountPaidByFriendPkr = paid,
            isSettled = settled,
            settledAtMs = if (settled) System.currentTimeMillis() else null,
            notes = notes ?: existing?.notes
        )
        settlementDao.upsert(entity)
        return entity
    }

    private fun monthBoundsMs(year: Int, month: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val end = cal.timeInMillis
        return start to end
    }
}
