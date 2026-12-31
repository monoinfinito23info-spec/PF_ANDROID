package com.monoinfinito.precofacil.core.domain

import com.monoinfinito.precofacil.core.constants.PricingConstants
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

data class ProductLine(
    val id: Long = 0L,
    val invoiceNumber: String,
    val description: String,
    val quantity: Double,
    val weightKg: Double,
    val units: Int,
    val purchasePrice: Double,
    val exchangeRate: Double,
    val freight: Double,
    val marginRate: Double,
    val secondMarginRate: Double = PricingConstants.DEFAULT_SECOND_MARGIN_RATE,
    val dtRate: Double = PricingConstants.DEFAULT_DT_RATE
)

data class CalculatedLine(
    val line: ProductLine,
    val purchaseTotal: Double,
    val dtAmount: Double,
    val generalCosts: Double,
    val marginAmount: Double,
    val totalValue: Double,
    val pvg: Double,
    val pvr: Double
)

data class SheetSummary(
    val itemCount: Int,
    val totalPurchase: Double,
    val totalDt: Double,
    val totalGeneralCosts: Double,
    val totalMargin: Double,
    val totalPvg: Double
)

object PricingEngine {
    private val rm = RoundingMode.HALF_UP
    private val mc = MathContext(12, rm)

    private fun bd(value: Double): BigDecimal =
        if (value.isFinite()) BigDecimal.valueOf(value).max(BigDecimal.ZERO) else BigDecimal.ZERO

    private fun money(value: BigDecimal): BigDecimal =
        value.setScale(2, rm)

    fun calculateLine(line: ProductLine): CalculatedLine {
        val compra = money(
            bd(line.purchasePrice)
                .multiply(bd(line.exchangeRate), mc)
                .multiply(bd(line.quantity), mc)
        )
        val dtAmount = money(compra.multiply(bd(line.dtRate), mc))
        val freight = bd(line.freight)
        val charges = money(dtAmount.add(freight, mc))
        val pca = money(compra.add(charges, mc))
        val marginAmount = money(pca.multiply(bd(line.marginRate), mc))
        val totalValue = money(pca.add(marginAmount, mc))
        val pvr = if (line.units > 0) {
            totalValue.divide(BigDecimal.valueOf(line.units.toLong()), 2, rm)
        } else {
            BigDecimal.ZERO.setScale(2, rm)
        }

        return CalculatedLine(
            line = line,
            purchaseTotal = compra.toDouble(),
            dtAmount = dtAmount.toDouble(),
            generalCosts = pca.toDouble(),
            marginAmount = marginAmount.toDouble(),
            totalValue = totalValue.toDouble(),
            pvg = totalValue.toDouble(),
            pvr = pvr.toDouble()
        )
    }

    fun chargesForLine(line: ProductLine): Double {
        val calc = calculateLine(line)
        val diff = bd(calc.generalCosts).subtract(bd(calc.purchaseTotal), mc).max(BigDecimal.ZERO)
        return money(diff).toDouble()
    }

    fun summarize(lines: List<ProductLine>): SheetSummary {
        val calculated = lines.map(::calculateLine)
        var totalCompra = BigDecimal.ZERO
        var totalDt = BigDecimal.ZERO
        var totalCharges = BigDecimal.ZERO
        var totalMargin = BigDecimal.ZERO
        var totalPvg = BigDecimal.ZERO

        for (c in calculated) {
            totalCompra = totalCompra.add(bd(c.purchaseTotal), mc)
            totalDt = totalDt.add(bd(c.dtAmount), mc)
            totalCharges = totalCharges.add(bd(c.line.freight).add(bd(c.dtAmount), mc), mc)
            totalMargin = totalMargin.add(bd(c.marginAmount), mc)
            totalPvg = totalPvg.add(bd(c.totalValue), mc)
        }

        return SheetSummary(
            itemCount = calculated.size,
            totalPurchase = money(totalCompra).toDouble(),
            totalDt = money(totalDt).toDouble(),
            totalGeneralCosts = money(totalCharges).toDouble(),
            totalMargin = money(totalMargin).toDouble(),
            totalPvg = money(totalPvg).toDouble()
        )
    }

    fun formatAngola(value: Double): String {
        val scaled = money(bd(value)).toPlainString()
        val parts = scaled.split(".")
        val intPart = parts[0]
        val decPart = parts.getOrElse(1) { "00" }
        val sign = if (intPart.startsWith("-")) "-" else ""
        val digits = intPart.removePrefix("-")
        val grouped = digits.reversed().chunked(3).joinToString(".").reversed()
        return "$sign$grouped,$decPart"
    }
}