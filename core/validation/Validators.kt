package com.monoinfinito.precofacil.core.validation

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
    val marginRate: Double
)

object Validators {
    fun validateProduct(input: ProductInput): ValidationResult {
        if (input.description.isBlank()) {
            return ValidationResult.Invalid("Informe a descrição da mercadoria.")
        }
        if (input.quantity <= 0.0) {
            return ValidationResult.Invalid("A quantidade (QTD) deve ser maior que zero.")
        }
        if (input.units <= 0) {
            return ValidationResult.Invalid("As unidades (UNID) devem ser maiores que zero.")
        }
        if (input.purchasePrice < 0.0) {
            return ValidationResult.Invalid("O preço de compra não pode ser negativo.")
        }
        if (input.exchangeRate <= 0.0) {
            return ValidationResult.Invalid("O câmbio deve ser maior que zero.")
        }
        if (input.freight < 0.0) {
            return ValidationResult.Invalid("O frete não pode ser negativo.")
        }
        if (input.marginRate < 0.0 || input.marginRate >= 1.0) {
            return ValidationResult.Invalid("A margem deve estar entre 0% e 99%.")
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
