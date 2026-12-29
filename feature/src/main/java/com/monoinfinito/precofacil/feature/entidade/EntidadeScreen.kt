package com.monoinfinito.precofacil.feature.entidade

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import com.monoinfinito.precofacil.core.validation.ValidationResult
import com.monoinfinito.precofacil.core.validation.Validators
import com.monoinfinito.precofacil.data.prefs.EntityPreferences

@Composable
fun EntidadeScreen(
    currentPrefs: EntityPreferences,
    onSavePrefs: (EntityPreferences, (String) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    var entityName by remember(currentPrefs.entityName) { mutableStateOf(currentPrefs.entityName) }
    var nif by remember(currentPrefs.nif) { mutableStateOf(currentPrefs.nif) }
    var contacts by remember(currentPrefs.contacts) { mutableStateOf(currentPrefs.contacts) }
    var slogan by remember(currentPrefs.slogan) { mutableStateOf(currentPrefs.slogan) }
    var exchangeText by remember(currentPrefs.defaultExchangeRate) {
        mutableStateOf(currentPrefs.defaultExchangeRate.toString())
    }
    var marginPercentText by remember(currentPrefs.defaultMarginRate) {
        mutableStateOf((currentPrefs.defaultMarginRate * 100.0).toString())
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
        Text(
            text = "Estes dados alimentam o cabeçalho da Folha de Cálculo (PDF) e os padrões de cálculo.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = entityName,
            onValueChange = { entityName = it },
            label = { Text("Nome da empresa / entidade") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = nif,
            onValueChange = { nif = it },
            label = { Text("NIF") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = contacts,
            onValueChange = { contacts = it },
            label = { Text("Contactos / Morada") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = slogan,
            onValueChange = { slogan = it },
            label = { Text("Slogan / Subtítulo") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = exchangeText,
            onValueChange = { exchangeText = it },
            label = { Text("Câmbio padrão") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = marginPercentText,
            onValueChange = { marginPercentText = it },
            label = { Text("Margem padrão (%)") },
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = {
                val nifCheck = Validators.validateNif(nif)
                if (nifCheck is ValidationResult.Invalid) {
                    statusMessage = nifCheck.message
                    return@Button
                }
                val rate = exchangeText.replace(',', '.').toDoubleOrNull() ?: 0.0
                val margin = ((marginPercentText.replace(',', '.').toDoubleOrNull() ?: -1.0) / 100.0)
                if (!rate.isFinite() || rate <= 0.0) {
                    statusMessage = "Informe um câmbio padrão finito maior que zero."
                    return@Button
                }
                if (!margin.isFinite() || margin < 0.0 || margin >= 1.0) {
                    statusMessage = "Informe uma margem padrão entre 0% e 99%."
                    return@Button
                }
                val updated = EntityPreferences(
                    entityName = entityName.trim(),
                    nif = nif.trim(),
                    contacts = contacts.trim(),
                    slogan = slogan.trim(),
                    defaultExchangeRate = rate,
                    defaultMarginRate = margin
                )
                onSavePrefs(updated) { msg -> statusMessage = msg }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar Preferências")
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
