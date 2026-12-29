package com.monoinfinito.precofacil.core.constants

object PricingConstants {
    const val DEFAULT_ENTITY_NAME: String = "MONO INFINITO"
    const val DEFAULT_NIF: String = "000000000"
    const val DEFAULT_DT_RATE: Double = 0.20
    const val DEFAULT_MARGIN_RATE: Double = 0.20
    const val DEFAULT_SECOND_MARGIN_RATE: Double = 0.20
    const val OPTIONAL_SECOND_MARGIN_RATE: Double = 0.25
    val AVAILABLE_MARGINS: List<Double> =
        listOf(DEFAULT_SECOND_MARGIN_RATE, OPTIONAL_SECOND_MARGIN_RATE)

    fun formatKz(value: Double): String {
        if (!value.isFinite()) return "0,00"
        val neg = value < 0.0
        val absVal = kotlin.math.abs(value)
        val cents = kotlin.math.round(absVal * 100.0).toLong()
        val intPart = cents / 100L
        val decPart = (cents % 100L).toString().padStart(2, '0')
        val intGrouped = intPart.toString().reversed().chunked(3).joinToString(".").reversed()
        return (if (neg) "-" else "") + "$intGrouped,$decPart"
    }
}
