package com.monoinfinito.precofacil.feature.definicoes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.monoinfinito.precofacil.core.licensing.LicenseCheckResult
import com.monoinfinito.precofacil.core.licensing.LicenseStatus
import kotlinx.coroutines.launch

data class DefinicoesUiState(
    val nomeEntidade: String = "",
    val nif: String = "",
    val endereco: String = "",
    val telefone: String = "",
    val moeda: String = "Kz",
    val margemPadrao1: String = "25",
    val margemPadrao2: String = "20",
    val prefixoPdf: String = "folha_preco_facil",
    val incluirAssinaturas: Boolean = true,
    val temaApp: String = "SOFT_LIGHT",
    val contrasteSuave: Boolean = true,
    val versaoApp: String = "1.0.0"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DefinicoesScreen(
    initialState: DefinicoesUiState = DefinicoesUiState(),
    licenseCheckResult: LicenseCheckResult,
    onBack: () -> Unit,
    onSave: (DefinicoesUiState, (String) -> Unit) -> Unit,
    onClearOldSheets: () -> Unit = {}
) {
    var nomeEntidade by remember(initialState) { mutableStateOf(initialState.nomeEntidade) }
    var nif by remember(initialState) { mutableStateOf(initialState.nif) }
    var endereco by remember(initialState) { mutableStateOf(initialState.endereco) }
    var telefone by remember(initialState) { mutableStateOf(initialState.telefone) }
    var moeda by remember(initialState) { mutableStateOf(initialState.moeda.ifBlank { "Kz" }) }
    var margem1 by remember(initialState) { mutableStateOf(initialState.margemPadrao1) }
    var margem2 by remember(initialState) { mutableStateOf(initialState.margemPadrao2) }
    var prefixoPdf by remember(initialState) { mutableStateOf(initialState.prefixoPdf) }
    var incluirAssinaturas by remember(initialState) { mutableStateOf(initialState.incluirAssinaturas) }
    var temaApp by remember(initialState) { mutableStateOf(initialState.temaApp.ifBlank { "SOFT_LIGHT" }) }
    var contrasteSuave by remember(initialState) { mutableStateOf(initialState.contrasteSuave) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Definicoes") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Voltar"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SectionTitle("Entidade / Empresa")
            OutlinedTextField(value = nomeEntidade, onValueChange = { nomeEntidade = it }, label = { Text("Nome comercial") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = nif, onValueChange = { nif = it }, label = { Text("NIF") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = endereco, onValueChange = { endereco = it }, label = { Text("Endereco") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = telefone, onValueChange = { telefone = it }, label = { Text("Telefone / E-mail") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            HorizontalDivider()
            SectionTitle("Moeda e Margens Padrao")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Kz", "AOA").forEach { option ->
                    FilterChip(selected = moeda == option, onClick = { moeda = option }, label = { Text(option) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = margem1, onValueChange = { margem1 = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Margem 1 (%)") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = margem2, onValueChange = { margem2 = it.filter { ch -> ch.isDigit() || ch == '.' } }, label = { Text("Margem 2 (%)") }, modifier = Modifier.weight(1f), singleLine = true)
            }

            HorizontalDivider()
            SectionTitle("Exportacao PDF (A4)")
            OutlinedTextField(value = prefixoPdf, onValueChange = { prefixoPdf = it }, label = { Text("Prefixo do ficheiro PDF") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Incluir espaco para assinaturas")
                Switch(checked = incluirAssinaturas, onCheckedChange = { incluirAssinaturas = it })
            }
            HorizontalDivider()
            SectionTitle("Tema e Saude Ocular")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "SYSTEM" to "Sistema",
                    "SOFT_LIGHT" to "Claro Suave",
                    "SOFT_DARK" to "Escuro Grafite",
                    "NIGHT_AMBER" to "Noturno"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = temaApp == key,
                        onClick = { temaApp = key },
                        label = { Text(label) }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reduzir brilho e contraste agressivo")
                Switch(
                    checked = contrasteSuave,
                    onCheckedChange = { contrasteSuave = it }
                )
            }

            HorizontalDivider()
            SectionTitle("Dados e Aplicacao")
            LicenseStatusCard(licenseCheckResult)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Versao: ${initialState.versaoApp}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            onClearOldSheets()
                            scope.launch { snackbarHostState.showSnackbar("Solicitacao de limpeza enviada.") }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Limpar folhas antigas") }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    val m2Sanitized = if (margem2 == "20" || margem2 == "25") margem2 else "20"
                    onSave(
                        initialState.copy(
                            nomeEntidade = nomeEntidade.trim(),
                            nif = nif.trim(),
                            endereco = endereco.trim(),
                            telefone = telefone.trim(),
                            moeda = moeda,
                            margemPadrao1 = margem1.ifBlank { "25" },
                            margemPadrao2 = m2Sanitized,
                            prefixoPdf = prefixoPdf.ifBlank { "folha_preco_facil" },
                            incluirAssinaturas = incluirAssinaturas,
                            temaApp = temaApp,
                            contrasteSuave = contrasteSuave
                        )
                    ) { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Guardar definicoes") }
        }
    }
}

@Composable
private fun LicenseStatusCard(result: LicenseCheckResult) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Licença do utilizador", style = MaterialTheme.typography.titleMedium)
            when (result) {
                is LicenseCheckResult.Allowed -> {
                    Text(
                        "Estado: ${result.payload.status}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Entidade: ${result.payload.entityName}")
                    Text("Utilizador: ${result.payload.assignedUserId} | Perfil: ${result.payload.role}")
                    Text("Validade até: ${result.payload.validUntilEpochMs}")
                    result.warning?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }
                }
                is LicenseCheckResult.ReadOnly -> {
                    val statusLabel = when (result.status) {
                        LicenseStatus.ACTIVE -> "Ativa"
                        LicenseStatus.GRACE_PERIOD -> "Período de graça"
                        LicenseStatus.EXPIRED -> "Expirada"
                        LicenseStatus.SUSPENDED -> "Suspensa"
                        LicenseStatus.REVOKED -> "Revogada"
                        LicenseStatus.UNLICENSED -> "Sem licença"
                    }
                    Text("Estado: $statusLabel", style = MaterialTheme.typography.bodyMedium)
                    result.payload?.let { payload ->
                        Text("Entidade: ${payload.entityName}")
                        Text("Utilizador: ${payload.assignedUserId} | Perfil: ${payload.role}")
                    }
                    Text(result.reason, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text = text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
}

