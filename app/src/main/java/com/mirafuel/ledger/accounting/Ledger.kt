package com.mirafuel.ledger.accounting
import java.math.BigDecimal
import java.math.RoundingMode
enum class Category { OFFICE, PERSONAL }
data class Entry(val category: Category,val litres: Double,val price: Double,val complete: Boolean)
data class Totals(val officeL: Double,val personalL: Double,val officeCost: BigDecimal,val personalCost: BigDecimal,val friend: BigDecimal,val myOffice: BigDecimal,val excluded: Int)
object Ledger {
 fun total(entries: List<Entry>): Totals { val valid=entries.filter { it.complete }; val office=valid.filter { it.category==Category.OFFICE }; val personal=valid.filter { it.category==Category.PERSONAL }; fun cost(e: List<Entry>): BigDecimal =e.fold(BigDecimal.ZERO){ a,b -> a+BigDecimal.valueOf(b.litres)*BigDecimal.valueOf(b.price) }.setScale(2,RoundingMode.HALF_UP)
 val o=cost(office); val p=cost(personal); val f=o.divide(BigDecimal(2),2,RoundingMode.HALF_UP); return Totals(office.sumOf{it.litres},personal.sumOf{it.litres},o,p,f,o-f,entries.size-valid.size) }
}
