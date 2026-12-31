package com.monoinfinito.precofacil.core.domain
import com.monoinfinito.precofacil.core.constants.PricingConstants
import java.math.BigDecimal
import java.math.RoundingMode
data class ProductLine(val id: Long = 0L, val invoiceNumber: String, val description: String, val quantity: Double, val weightKg: Double, val units: Int, val purchasePrice: Double, val exchangeRate: Double, val freight: Double, val marginRate: Double, val secondMarginRate: Double = PricingConstants.DEFAULT_SECOND_MARGIN_RATE, val dtRate: Double = PricingConstants.DEFAULT_DT_RATE)
data class CalculatedLine(val line: ProductLine, val purchaseTotal: Double, val dtAmount: Double, val generalCosts: Double, val marginAmount: Double, val totalValue: Double, val pvg: Double, val pvr: Double)
data class SheetSummary(val itemCount: Int, val totalPurchase: Double, val totalDt: Double, val totalGeneralCosts: Double, val totalMargin: Double, val totalPvg: Double)
object PricingEngine {
private val rm = RoundingMode.HALF_UP
private fun bd(v: Double) = if (v.isFinite()) BigDecimal.valueOf(v).coerceAtLeast(BigDecimal.ZERO) else BigDecimal.ZERO
private fun m(v: BigDecimal) = v.setScale(2, rm)
fun calculateLine(line: ProductLine): CalculatedLine {
    val compra = m(bd(line.purchasePrice) * bd(line.exchangeRate) * bd(line.quantity))
    val dt = m(compra * bd(line.dtRate))
    val encargos = m(dt + bd(line.freight))
    val pca = m(compra + encargos)
    val margem = m(pca * bd(line.marginRate))
    val total = m(pca + margem)
    val pvr = if (line.units > 0) total.divide(BigDecimal.valueOf(line.units.toLong()), 2, rm) else BigDecimal.ZERO
    return CalculatedLine(line, compra.toDouble(), dt.toDouble(), pca.toDouble(), margem.toDouble(), total.toDouble(), total.toDouble(), pvr.toDouble())
}
fun chargesForLine(line: ProductLine): Double { val c = calculateLine(line); return m((bd(c.generalCosts) - bd(c.purchaseTotal)).coerceAtLeast(BigDecimal.ZERO)).toDouble() }
fun summarize(lines: List<ProductLine>): SheetSummary {
    val calc = lines.map(::calculateLine)
    return SheetSummary(calc.size, m(calc.fold(BigDecimal.ZERO) { a, c -> a + bd(c.purchaseTotal) }).toDouble(), m(calc.fold(BigDecimal.ZERO) { a, c -> a + bd(c.dtAmount) }).toDouble(), m(calc.fold(BigDecimal.ZERO) { a, c -> a + bd(c.generalCosts) }).toDouble(), m(calc.fold(BigDecimal.ZERO) { a, c -> a + bd(c.marginAmount) }).toDouble(), m(calc.fold(BigDecimal.ZERO) { a, c -> a + bd(c.totalValue) }).toDouble())
}
}
