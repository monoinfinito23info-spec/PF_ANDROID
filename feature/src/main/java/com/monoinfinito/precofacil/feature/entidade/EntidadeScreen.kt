package com.monoinfinito.precofacil.feature.entidade

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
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
import com.monoinfinito.precofacil.core.licensing.LicenseCheckResult
import com.monoinfinito.precofacil.core.licensing.LicenseStatus
import com.monoinfinito.precofacil.core.validation.ValidationResult
import com.monoinfinito.precofacil.core.validation.Validators
import com.monoinfinito.precofacil.data.prefs.EntityPreferences
import com.monoinfinito.precofacil.data.prefs.MarginDefaults
import kotlin.math.abs

@Composable
fun EntidadeScreen(
    currentPrefs: EntityPreferences,
    onSavePrefs: (EntityPreferences, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    licenseCheckResult: LicenseCheckResult = LicenseCheckResult.ReadOnly(
        status = LicenseStatus.UNLICENSED,
        reason = "Este dispositivo não está ativado."
    )
) {
    val canWrite = licenseCheckResult is LicenseCheckResult.Allowed
    val readOnlyReason = (licenseCheckResult as? LicenseCheckResult.ReadOnly)?.reason
    var entityName by remember(currentPrefs.entityName) { mutableStateOf(currentPrefs.entityName) }
    var nif by remember(currentPrefs.nif) { mutableStateOf(currentPrefs.nif) }
    var contacts by remember(currentPrefs.contacts) { mutableStateOf(currentPrefs.contacts) }
    var slogan by remember(currentPrefs.slogan) { mutableStateOf(currentPrefs.slogan) }
    var exchangeText by remember(currentPrefs.defaultExchangeRate) {
        mutableStateOf(currentPrefs.defaultExchangeRate.toString())
    }
    var firstMarginPercentText by remember(currentPrefs.defaultFirstMarginRate) {
        mutableStateOf((currentPrefs.defaultFirstMarginRate * 100.0).toString())
    }
    var secondMarginRate by remember(currentPrefs.defaultSecondMarginRate) {
        mutableDoubleStateOf(currentPrefs.defaultSecondMarginRate)
    }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Identidade da Entidade", style = MaterialTheme.typography.headlineMedium)
        if (!canWrite) {
            Text(
                text = "ReadOnly: ${readOnlyReason ?: "não é possível guardar dados comerciais."}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        Text(
            text = "Estes dados alimentam o cabeçalho do PDF e os padrões de margem (20% / 20% por omissão).",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = entityName,
            onValueChange = { entityName = it },
            label = { Text("Nome da empresa / entidade") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )
        OutlinedTextField(
            value = nif,
            onValueChange = { nif = it },
            label = { Text("NIF") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )
        OutlinedTextField(
            value = contacts,
            onValueChange = { contacts = it },
            label = { Text("Contactos / Morada") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )
        OutlinedTextField(
            value = slogan,
            onValueChange = { slogan = it },
            label = { Text("Slogan / Subtítulo") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )
        OutlinedTextField(
            value = exchangeText,
            onValueChange = { exchangeText = it },
            label = { Text("Câmbio padrão") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )
        OutlinedTextField(
            value = firstMarginPercentText,
            onValueChange = { firstMarginPercentText = it },
            label = { Text("1.ª Margem padrão (%)") },
            modifier = Modifier.fillMaxWidth(),
            enabled = canWrite
        )

        Text("2.ª Margem padrão", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = abs(secondMarginRate - MarginDefaults.SECOND_MARGIN_DEFAULT) < 1e-6,
                onClick = { secondMarginRate = MarginDefaults.SECOND_MARGIN_DEFAULT },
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
                selected = abs(secondMarginRate - MarginDefaults.SECOND_MARGIN_OPTIONAL) < 1e-6,
                onClick = { secondMarginRate = MarginDefaults.SECOND_MARGIN_OPTIONAL },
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

        Button(
            onClick = {
                val nifCheck = Validators.validateNif(nif)
                if (nifCheck is ValidationResult.Invalid) {
                    statusMessage = nifCheck.message
                    return@Button
                }
                val rate = exchangeText.replace(',', '.').toDoubleOrNull() ?: 0.0
                val firstMargin = (firstMarginPercentText.replace(',', '.').toDoubleOrNull() ?: -1.0) / 100.0
                if (!rate.isFinite() || rate <= 0.0) {
                    statusMessage = "Informe um câmbio padrão finito maior que zero."
                    return@Button
                }
                if (!firstMargin.isFinite() || firstMargin < 0.0 || firstMargin >= 1.0) {
                    statusMessage = "Informe uma 1.ª margem padrão entre 0% e 99%."
                    return@Button
                }
                val updated = EntityPreferences(
                    entityName = entityName.trim(),
                    nif = nif.trim(),
                    contacts = contacts.trim(),
                    slogan = slogan.trim(),
                    defaultExchangeRate = rate,
                    defaultFirstMarginRate = firstMargin,
                    defaultSecondMarginRate = secondMarginRate
                )
                onSavePrefs(updated) { msg -> statusMessage = msg }
            },
            enabled = canWrite,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "Guardar Preferências",
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        statusMessage?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}
