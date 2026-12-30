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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.licensing.LicenseCheckResult
import com.monoinfinito.precofacil.core.validation.ProductInput
import com.monoinfinito.precofacil.core.validation.ValidationResult
import com.monoinfinito.precofacil.core.validation.Validators
import com.monoinfinito.precofacil.data.prefs.MarginDefaults
import com.monoinfinito.precofacil.data.repository.EditableSheetLine
import kotlin.math.abs

@Composable
fun LancamentoScreen(
    activeSheetTitle: String,
    defaultExchangeRate: Double,
    licenseCheckResult: LicenseCheckResult,
    defaultFirstMarginRate: Double = MarginDefaults.FIRST_MARGIN_DEFAULT,
    defaultSecondMarginRate: Double = MarginDefaults.SECOND_MARGIN_DEFAULT,
    editingItem: EditableSheetLine? = null,
    onCancelEdit: () -> Unit = {},
    onSaveLine: (
        invoiceNumber: String,
        line: ProductLine,
        firstMarginRate: Double,
        secondMarginRate: Double,
        onResult: (String) -> Unit
    ) -> Unit,
    onUpdateLine: (
        updated: EditableSheetLine,
        onResult: (String) -> Unit
    ) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val editKey = editingItem?.id
    val canWrite = licenseCheckResult is LicenseCheckResult.Allowed
    val readOnlyMessage = (licenseCheckResult as? LicenseCheckResult.ReadOnly)?.reason

    var invoiceNumber by remember(editKey) { mutableStateOf(editingItem?.invoiceNumber.orEmpty()) }
    var description by remember(editKey) { mutableStateOf(editingItem?.line?.description.orEmpty()) }
    var quantityText by remember(editKey) { mutableStateOf((editingItem?.line?.quantity ?: 1.0).toString()) }
    var weightText by remember(editKey) { mutableStateOf((editingItem?.line?.weightKg ?: 0.0).toString()) }
    var unitsText by remember(editKey) { mutableStateOf((editingItem?.line?.units ?: 1).toString()) }
    var purchasePriceText by remember(editKey) { mutableStateOf((editingItem?.line?.purchasePrice ?: 0.0).toString()) }
    var exchangeRateText by remember(editKey, defaultExchangeRate) {
        mutableStateOf((editingItem?.line?.exchangeRate ?: defaultExchangeRate).toString())
    }
    var freightText by remember(editKey) { mutableStateOf((editingItem?.line?.freight ?: 0.0).toString()) }
    var firstMarginPercentText by remember(editKey, defaultFirstMarginRate) {
        val base = editingItem?.firstMarginRate ?: defaultFirstMarginRate
        mutableStateOf((base * 100.0).toString())
    }
    var selectedSecondMargin by remember(editKey, defaultSecondMarginRate) {
        val initial = editingItem?.secondMarginRate ?: defaultSecondMarginRate
        mutableDoubleStateOf(
            if (MarginDefaults.isAllowedSecondMargin(initial)) initial else MarginDefaults.SECOND_MARGIN_DEFAULT
        )
    }
    var feedback by remember(editKey) { mutableStateOf<String?>(null) }

    val parsedFirstMargin = (firstMarginPercentText.replace(',', '.').toDoubleOrNull() ?: Double.NaN) / 100.0
    val parsedLine = remember(
        editKey, invoiceNumber, description, quantityText, weightText, unitsText,
        purchasePriceText, exchangeRateText, freightText, parsedFirstMargin, selectedSecondMargin
    ) {
        ProductLine(
            id = editingItem?.id ?: 0L,
            invoiceNumber = invoiceNumber.trim(),
            description = description.trim(),
            quantity = quantityText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            weightKg = weightText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            units = unitsText.toIntOrNull() ?: 0,
            purchasePrice = purchasePriceText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            exchangeRate = exchangeRateText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            freight = freightText.replace(',', '.').toDoubleOrNull() ?: Double.NaN,
            marginRate = parsedFirstMargin,
            secondMarginRate = selectedSecondMargin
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
                marginRate = parsedLine.marginRate,
                secondMarginRate = selectedSecondMargin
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
        if (!canWrite) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = readOnlyMessage
                            ?: "A licença não permite alterações nesta sessão.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
        Text(
            text = if (editingItem == null) "Lançamento e Cálculo" else "Editar Linha #${editingItem.id}",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Folha ativa: $activeSheetTitle",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        if (editingItem != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Modo edição ativo — a linha será atualizada no mesmo ID.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = onCancelEdit) {
                        Text("Cancelar")
                    }
                }
            }
        }

        OutlinedTextField(
            value = invoiceNumber,
            onValueChange = { invoiceNumber = it },
            label = { Text("Nº Fatura / Documento") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Descrição da mercadoria") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = quantityText,
                onValueChange = { quantityText = it },
                label = { Text("QTD") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
            OutlinedTextField(
                value = weightText,
                onValueChange = { weightText = it },
                label = { Text("Peso (KG)") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
            OutlinedTextField(
                value = unitsText,
                onValueChange = { unitsText = it },
                label = { Text("UNID") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = purchasePriceText,
                onValueChange = { purchasePriceText = it },
                label = { Text("Preço Compra") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
            OutlinedTextField(
                value = exchangeRateText,
                onValueChange = { exchangeRateText = it },
                label = { Text("Câmbio") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = freightText,
                onValueChange = { freightText = it },
                label = { Text("Frete") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
            OutlinedTextField(
                value = firstMarginPercentText,
                onValueChange = { firstMarginPercentText = it },
                label = { Text("1.ª Margem (%)") },
                modifier = Modifier.weight(1f),
                enabled = canWrite
            )
        }

        Text("2.ª Margem (padrão 20% | opcional 25%)", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = abs(selectedSecondMargin - MarginDefaults.SECOND_MARGIN_DEFAULT) < 1e-6,
                onClick = { selectedSecondMargin = MarginDefaults.SECOND_MARGIN_DEFAULT },
                enabled = canWrite,
                label = {
                    Text(
                        "20% (Padrão)",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp
                    )
                }
            )
            FilterChip(
                selected = abs(selectedSecondMargin - MarginDefaults.SECOND_MARGIN_OPTIONAL) < 1e-6,
                onClick = { selectedSecondMargin = MarginDefaults.SECOND_MARGIN_OPTIONAL },
                enabled = canWrite,
                label = {
                    Text(
                        "25% (Opcional)",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp
                    )
                }
            )
        }

        previewCalc?.let { calc ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val m1Label = (parsedFirstMargin * 100.0).toInt()
                    val m2Label = (selectedSecondMargin * 100.0).toInt()
                    Text("Pré-visualização ($m1Label% / $m2Label%)", style = MaterialTheme.typography.titleMedium)
                    Text("D.T: ${PricingConstants.formatKz(calc.totalValue)} Kz")
                    Text("P.V.G: ${PricingConstants.formatKz(calc.pvg)} Kz")
                    Text("P.V.R: ${PricingConstants.formatKz(calc.pvr)} Kz")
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
                        marginRate = parsedLine.marginRate,
                        secondMarginRate = selectedSecondMargin
                    )
                )
                if (!canWrite) {
                    feedback = readOnlyMessage
                        ?: "A licença não permite guardar alterações."
                    return@Button
                }
                if (validation is ValidationResult.Invalid) {
                    feedback = validation.message
                    return@Button
                }
                if (!MarginDefaults.isAllowedSecondMargin(selectedSecondMargin)) {
                    feedback = "A 2.ª margem deve ser 20% (padrão) ou 25% (opcional)."
                    return@Button
                }
                if (editingItem == null) {
                    onSaveLine(
                        invoiceNumber,
                        parsedLine,
                        parsedFirstMargin,
                        selectedSecondMargin
                    ) { msg ->
                        feedback = msg
                        description = ""
                    }
                } else {
                    onUpdateLine(
                        editingItem.copy(
                            invoiceNumber = invoiceNumber.trim(),
                            line = parsedLine,
                            firstMarginRate = parsedFirstMargin,
                            secondMarginRate = selectedSecondMargin,
                            updatedAtEpochMs = System.currentTimeMillis()
                        )
                    ) { msg ->
                        feedback = msg
                    }
                }
            },
            enabled = canWrite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (editingItem == null) "Guardar no Armazenamento Local" else "Atualizar Linha",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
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


