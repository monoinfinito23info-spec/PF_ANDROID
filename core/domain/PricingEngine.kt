package com.monoinfinito.precofacil.core.domain

import com.monoinfinito.precofacil.core.constants.PricingConstants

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
    fun calculateLine(line: ProductLine): CalculatedLine {
        val purchaseTotal = line.purchasePrice * line.exchangeRate * line.quantity
        val dtAmount = purchaseTotal * line.dtRate
        val generalCosts = purchaseTotal + dtAmount + line.freight
        val marginAmount = generalCosts * line.marginRate
        val totalValue = generalCosts + marginAmount
        val pvg = if (line.quantity > 0.0) totalValue / line.quantity else 0.0
        val pvr = if (line.units > 0) pvg / line.units else 0.0

        return CalculatedLine(
            line = line,
            purchaseTotal = purchaseTotal,
            dtAmount = dtAmount,
            generalCosts = generalCosts,
            marginAmount = marginAmount,
            totalValue = totalValue,
            pvg = pvg,
            pvr = pvr
        )
    }

    fun summarize(lines: List<ProductLine>): SheetSummary {
        val calculated = lines.map(::calculateLine)
        return SheetSummary(
            itemCount = calculated.size,
            totalPurchase = calculated.sumOf { it.purchaseTotal },
            totalDt = calculated.sumOf { it.dtAmount },
            totalGeneralCosts = calculated.sumOf { it.generalCosts },
            totalMargin = calculated.sumOf { it.marginAmount },
            totalPvg = calculated.sumOf { it.totalValue }
        )
    }
}

