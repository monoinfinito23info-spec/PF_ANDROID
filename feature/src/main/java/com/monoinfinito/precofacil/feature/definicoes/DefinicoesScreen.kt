package com.monoinfinito.precofacil.feature.definicoes

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monoinfinito.precofacil.core.licensing.ActivationAttemptResult
import com.monoinfinito.precofacil.core.licensing.DeviceActivationStatus
import com.monoinfinito.precofacil.core.licensing.DeviceActivationUiState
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DefinicoesScreen(
    initialState: DefinicoesUiState = DefinicoesUiState(),
    licenseCheckResult: LicenseCheckResult,
    activationState: DeviceActivationUiState = DeviceActivationUiState(
        requestCode = "",
        status = DeviceActivationStatus.READ_ONLY_UNLICENSED
    ),
    onActivateLicense: (String) -> ActivationAttemptResult = {
        ActivationAttemptResult.VERIFIER_UNAVAILABLE
    },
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
    var activationKeyInput by remember { mutableStateOf("") }
    var activationFeedback by remember { mutableStateOf<String?>(null) }
    val canEnterLicenseKey = true

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Definições") },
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
            OutlinedTextField(value = endereco, onValueChange = { endereco = it }, label = { Text("Endereço") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = telefone, onValueChange = { telefone = it }, label = { Text("Telefone / E-mail") }, modifier = Modifier.fillMaxWidth(), singleLine = true)

            HorizontalDivider()
            SectionTitle("Moeda e Margens Padrão")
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
            SectionTitle("Exportação PDF (A4)")
            OutlinedTextField(value = prefixoPdf, onValueChange = { prefixoPdf = it }, label = { Text("Prefixo do ficheiro PDF") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Incluir espaço para assinaturas")
                Switch(checked = incluirAssinaturas, onCheckedChange = { incluirAssinaturas = it })
            }
            HorizontalDivider()
            SectionTitle("Tema e Saúde Ocular")
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "SYSTEM" to "Sistema",
                    "SOFT_LIGHT" to "Claro Suave",
                    "SOFT_DARK" to "Escuro Grafite",
                    "NIGHT_AMBER" to "Night Amber"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = temaApp == key,
                        onClick = { temaApp = key },
                        label = {
                            Text(
                                text = label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        }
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
            SectionTitle("Dados e Aplicação")
            LicenseStatusCard(licenseCheckResult)
            DeviceActivationCard(
                state = activationState,
                activationKey = activationKeyInput,
                canEnterLicenseKey = canEnterLicenseKey,
                onActivationKeyChange = { activationKeyInput = it },
                onCopyRequestCode = {
                    clipboardManager.setText(AnnotatedString(activationState.requestCode))
                    scope.launch {
                        snackbarHostState.showSnackbar("Código do dispositivo copiado.")
                    }
                },
                onShareRequestCode = {
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Código do dispositivo do Preço Fácil: ${activationState.requestCode}"
                        )
                    }
                    try {
                        context.startActivity(
                            Intent.createChooser(sendIntent, "Enviar código do dispositivo")
                        )
                    } catch (_: ActivityNotFoundException) {
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Não existe uma aplicação disponível para partilhar o código."
                            )
                        }
                    }
                },
                onActivate = {
                    val result = onActivateLicense(activationKeyInput.trim())
                    activationFeedback = when (result) {
                        ActivationAttemptResult.ACTIVATED -> {
                            activationKeyInput = ""
                            "Licença ativada neste dispositivo."
                        }
                        ActivationAttemptResult.INVALID_KEY ->
                            "Chave inválida. Verifique o código e tente novamente."
                        ActivationAttemptResult.DEVICE_MISMATCH ->
                            "DEVICE_MISMATCH: esta chave pertence a outro dispositivo."
                        ActivationAttemptResult.STORAGE_UNAVAILABLE ->
                            "Ativação bloqueada: armazenamento cifrado indisponível."
                        ActivationAttemptResult.VERIFIER_UNAVAILABLE ->
                            "Ativação bloqueada: chave pública da empresa não configurada."
                        ActivationAttemptResult.CLOCK_ROLLBACK ->
                            "Ativação bloqueada: o relógio do dispositivo recuou."
                        ActivationAttemptResult.ALREADY_ACTIVE ->
                            "Este dispositivo já está ativado."
                    }
                },
                activationFeedback = activationFeedback
            )
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Versão: ${initialState.versaoApp}", style = MaterialTheme.typography.bodyMedium)
                    OutlinedButton(
                        onClick = {
                            onClearOldSheets()
                            scope.launch { snackbarHostState.showSnackbar("Solicitação de limpeza enviada.") }
                        },
                        enabled = licenseCheckResult is LicenseCheckResult.Allowed,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Limpar folhas antigas",
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
            ) {
                Text(
                    "Guardar definições",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DeviceActivationCard(
    state: DeviceActivationUiState,
    activationKey: String,
    canEnterLicenseKey: Boolean,
    onActivationKeyChange: (String) -> Unit,
    onCopyRequestCode: () -> Unit,
    onShareRequestCode: () -> Unit,
    onActivate: () -> Unit,
    activationFeedback: String?
) {
    val statusText = when (state.status) {
        DeviceActivationStatus.ACTIVE -> "Ativa neste dispositivo"
        DeviceActivationStatus.READ_ONLY_UNLICENSED -> "ReadOnly — não ativada"
        DeviceActivationStatus.READ_ONLY_DEVICE_MISMATCH ->
            "ReadOnly — DEVICE_MISMATCH"
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Ativação do dispositivo", style = MaterialTheme.typography.titleMedium)
            Text("Estado: $statusText", style = MaterialTheme.typography.bodyMedium)
            Text("Código do Dispositivo (Request Code)")
            Text(
                text = state.requestCode,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = FontFamily.Monospace
                ),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                softWrap = false
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyRequestCode,
                    enabled = state.requestCode.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Copiar",
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center
                    )
                }
                OutlinedButton(
                    onClick = onShareRequestCode,
                    enabled = state.requestCode.isNotBlank(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        "Partilhar / enviar",
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
            state.message?.let { message ->
                Text(
                    text = message,
                    color = if (state.status == DeviceActivationStatus.ACTIVE) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (!state.verificationKeyConfigured) {
                Text(
                    text = "PF_LICENSE_PUBLIC_KEY não está configurada neste build. Pode inserir a chave, mas a ativação só será possível com um build configurado pela empresa.",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            OutlinedTextField(
                value = activationKey,
                onValueChange = onActivationKeyChange,
                label = { Text("Chave de Ativação") },
                placeholder = { Text("Cole ou digite a chave fornecida pela empresa") },
                modifier = Modifier.fillMaxWidth(),
                enabled = canEnterLicenseKey,
                readOnly = false,
                singleLine = false,
                minLines = 2,
                maxLines = 4
            )
            Button(
                onClick = onActivate,
                enabled = activationKey.isNotBlank() &&
                    state.storageAvailable &&
                    state.verificationKeyConfigured &&
                    state.status != DeviceActivationStatus.ACTIVE,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Ativar licença",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            activationFeedback?.let { feedback ->
                Text(
                    text = feedback,
                    color = if (feedback.startsWith("Licença ativada")) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    style = MaterialTheme.typography.bodySmall
                )
            }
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
            Text("Validação de licença", style = MaterialTheme.typography.titleMedium)
            when (result) {
                is LicenseCheckResult.Allowed -> {
                    val statusLabel = when (result.payload.status) {
                        LicenseStatus.ACTIVE -> "Ativa"
                        LicenseStatus.GRACE_PERIOD -> "Período de graça"
                        LicenseStatus.EXPIRED -> "Expirada"
                        LicenseStatus.SUSPENDED -> "Suspensa"
                        LicenseStatus.REVOKED -> "Revogada"
                        LicenseStatus.UNLICENSED -> "Sem licença"
                    }
                    Text(
                        "Estado: $statusLabel",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text("Entidade: ${result.payload.entityName}")
                    Text("Utilizador: ${result.payload.assignedUserId} | Perfil: ${result.payload.role}")
                    if (result.payload.validUntilEpochMs < Long.MAX_VALUE) {
                        Text("Validade até: ${result.payload.validUntilEpochMs}")
                    }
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

