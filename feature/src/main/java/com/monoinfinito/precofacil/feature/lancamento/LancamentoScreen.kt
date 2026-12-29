package com.monoinfinito.precofacil.feature.lancamento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.validation.ProductInput
import com.monoinfinito.precofacil.core.validation.ValidationResult
import com.monoinfinito.precofacil.core.validation.Validators

@Composable
fun LancamentoScreen(
    defaultExchangeRate: Double,
    defaultMarginRate: Double,
    onSaveLine: (invoiceNumber: String, line: ProductLine, onResult: (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var invoiceNumber by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var quantityText by remember { mutableStateOf("1") }
    var weightText by remember { mutableStateOf("0") }
    var unitsText by remember { mutableStateOf("1") }
    var purchasePriceText by remember { mutableStateOf("0") }
    var exchangeRateText by remember(defaultExchangeRate) { mutableStateOf(defaultExchangeRate.toString()) }
    var freightText by remember { mutableStateOf("0") }
    var marginPercentText by remember(defaultMarginRate) { mutableStateOf((defaultMarginRate * 100.0).toString()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val parsedLine = remember(
        description, quantityText, weightText, unitsText,
        purchasePriceText, exchangeRateText, freightText, marginPercentText
    ) {
        ProductLine(
            id = 0L,
            description = description.trim(),
            quantity = quantityText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            weightKg = weightText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            units = unitsText.toIntOrNull() ?: 0,
            purchasePrice = purchasePriceText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            exchangeRate = exchangeRateText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            freight = freightText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            marginRate = ((marginPercentText.replace(',', '.').toDoubleOrNull() ?: Double.NaN) / 100.0)
        )
    }

    val previewCalc = remember(parsedLine) {
        val valid = Validators.validateProduct(
            ProductInput(
                invoiceNumber = invoiceNumber,
                description = parsedLine.description,
                quantity = parsedLine.quantity,
                weightKg = parsedLine.weightKg,
                units = parsedLine.units,
                purchasePrice = parsedLine.purchasePrice,
                exchangeRate = parsedLine.exchangeRate,
                freight = parsedLine.freight,
                marginRate = parsedLine.marginRate
            )
        )
        if (valid is ValidationResult.Valid) PricingEngine.calculateLine(parsedLine) else null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Lançamento e Cálculo", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = invoiceNumber,
            onValueChange = { invoiceNumber = it },
            label = { Text("Nº Fatura / Documento") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Descrição da mercadoria") },
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = quantityText,
                onValueChange = { quantityText = it },
                label = { Text("QTD") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("Peso (KG)") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = unitsText,
                onValueChange = { unitsText = it },
                label = { Text("UNID") },
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = purchasePriceText,
                onValueChange = { purchasePriceText = it },
                label = { Text("Preço Compra") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = exchangeRateText,
                onValueChange = { exchangeRateText = it },
                label = { Text("Câmbio") },
                modifier = Modifier.weight(1f)
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = freightText,
                onValueChange = { freightText = it },
                label = { Text("Frete") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = marginPercentText,
                onValueChange = { marginPercentText = it },
                label = { Text("Margem (%)") },
                modifier = Modifier.weight(1f)
            )
        }

        previewCalc?.let { calc ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Pré-visualização", style = MaterialTheme.typography.titleMedium)
                    Text("D.T: ${PricingConstants.formatKz(calc.totalCost)} Kz")
                    Text("P.V.G: ${PricingConstants.formatKz(calc.grossSalePrice)} Kz")
                    Text("P.V.R: ${PricingConstants.formatKz(calc.unitSalePrice)} Kz")
                }
            }
        }

        Button(
            onClick = {
                val validation = Validators.validateProduct(
                    ProductInput(
                        invoiceNumber = invoiceNumber,
                        description = parsedLine.description,
                        quantity = parsedLine.quantity,
                        weightKg = parsedLine.weightKg,
                        units = parsedLine.units,
                        purchasePrice = parsedLine.purchasePrice,
                        exchangeRate = parsedLine.exchangeRate,
                        freight = parsedLine.freight,
                        marginRate = parsedLine.marginRate
                    )
                )
                if (validation is ValidationResult.Invalid) {
                    feedback = validation.message
                    return@Button
                }
                onSaveLine(invoiceNumber, parsedLine) { msg ->
                    feedback = msg
                    description = ""
                    invoiceNumber = ""
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar no Armazenamento Local")
        }

        feedback?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
