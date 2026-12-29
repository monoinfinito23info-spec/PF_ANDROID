package com.monoinfinito.precofacil.core.constants

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object PricingConstants {
    const val DEFAULT_DT_RATE: Double = 0.20
    const val DEFAULT_MARGIN_RATE: Double = 0.25
    val AVAILABLE_MARGINS: List<Double> = listOf(0.20, 0.25)

    const val DEFAULT_ENTITY_NAME: String = "MONO INFINITO LDA"
    const val DEFAULT_NIF: String = "5002755890"

    fun formatKz(value: Double): String {
        val symbols = DecimalFormatSymbols(Locale("pt", "AO")).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        return DecimalFormat("#,##0.00", symbols).format(value)
    }
}
