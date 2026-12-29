package com.monoinfinito.precofacil.core.validation

import com.monoinfinito.precofacil.core.constants.PricingConstants

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()
}

data class ProductInput(
    val invoiceNumber: String,
    val description: String,
    val quantity: Double,
    val weightKg: Double,
    val units: Int,
    val purchasePrice: Double,
    val exchangeRate: Double,
    val freight: Double,
    val marginRate: Double,
    val secondMarginRate: Double = PricingConstants.DEFAULT_SECOND_MARGIN_RATE
)

object Validators {
    private fun Double.isFiniteNonNegative(): Boolean = isFinite() && this >= 0.0
    private fun Double.isFinitePositive(): Boolean = isFinite() && this > 0.0

    fun validateProduct(input: ProductInput): ValidationResult {
        if (input.description.isBlank()) {
            return ValidationResult.Invalid("Informe a descrição da mercadoria.")
        }
        if (!input.quantity.isFinitePositive()) {
            return ValidationResult.Invalid("A quantidade (QTD) deve ser um número finito maior que zero.")
        }
        if (!input.weightKg.isFiniteNonNegative()) {
            return ValidationResult.Invalid("O peso (KG) deve ser um número finito maior ou igual a zero.")
        }
        if (input.units <= 0) {
            return ValidationResult.Invalid("As unidades (UNID) devem ser maiores que zero.")
        }
        if (!input.purchasePrice.isFiniteNonNegative()) {
            return ValidationResult.Invalid("O preço de compra deve ser um número finito não negativo.")
        }
        if (!input.exchangeRate.isFinitePositive()) {
            return ValidationResult.Invalid("O câmbio deve ser um número finito maior que zero.")
        }
        if (!input.freight.isFiniteNonNegative()) {
            return ValidationResult.Invalid("O frete deve ser um número finito não negativo.")
        }
        if (!input.marginRate.isFinite() || input.marginRate < 0.0 || input.marginRate >= 1.0) {
            return ValidationResult.Invalid("A margem deve ser finita e estar entre 0% e 99%.")
        }
        val diff20 = kotlin.math.abs(input.secondMarginRate - PricingConstants.DEFAULT_SECOND_MARGIN_RATE)
        val diff25 = kotlin.math.abs(input.secondMarginRate - PricingConstants.OPTIONAL_SECOND_MARGIN_RATE)
        if (!input.secondMarginRate.isFinite() || (diff20 >= 1e-6 && diff25 >= 1e-6)) {
            return ValidationResult.Invalid("A 2.ª margem deve ser 20% ou 25%.")
        }
        return ValidationResult.Valid
    }

    fun validateNif(nif: String): ValidationResult {
        val clean = nif.trim()
        if (clean.length < 9 || !clean.all { it.isDigit() }) {
            return ValidationResult.Invalid("NIF inválido: use pelo menos 9 dígitos numéricos.")
        }
        return ValidationResult.Valid
    }
}


