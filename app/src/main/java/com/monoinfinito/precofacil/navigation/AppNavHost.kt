package com.monoinfinito.precofacil.navigation

import android.content.Context
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.monoinfinito.precofacil.data.prefs.EntityPreferences
import com.monoinfinito.precofacil.data.prefs.UserPrefs
import com.monoinfinito.precofacil.data.repository.EditableSheetLine
import com.monoinfinito.precofacil.data.repository.PrecoFacilRepository
import com.monoinfinito.precofacil.core.licensing.LicenseCheckResult
import com.monoinfinito.precofacil.export.pdf.ExportBuildResult
import com.monoinfinito.precofacil.export.pdf.FolhaPdfGenerator
import com.monoinfinito.precofacil.export.pdf.PdfFileNameBuilder
import com.monoinfinito.precofacil.feature.entidade.EntidadeScreen
import com.monoinfinito.precofacil.feature.definicoes.DefinicoesScreen
import com.monoinfinito.precofacil.feature.definicoes.DefinicoesUiState
import com.monoinfinito.precofacil.feature.historico.HistoricoScreen
import com.monoinfinito.precofacil.feature.lancamento.LancamentoScreen
import com.monoinfinito.precofacil.feature.legislacao.LegislacaoScreen
import com.monoinfinito.precofacil.licensing.AndroidDeviceActivationManager
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch

@Composable
fun AppNavHost(
    brandTitle: String,
    brandSlogan: String,
    repository: PrecoFacilRepository,
    userPrefs: UserPrefs,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activationManager = remember(context) { AndroidDeviceActivationManager(context) }
    var deviceLicenseSnapshot by remember(activationManager) {
        mutableStateOf(activationManager.snapshot())
    }
    val preferencesFlow = remember(userPrefs) { userPrefs.preferencesFlow }
    val sheetsFlow = remember(repository) { repository.observeSheets() }
    val preferences by preferencesFlow.collectAsState(
        initial = EntityPreferences()
    )
    val licenseCheckResult = deviceLicenseSnapshot.licenseCheckResult
    val canEditPricing = licenseCheckResult is LicenseCheckResult.Allowed
    val readOnlyReason = (licenseCheckResult as? LicenseCheckResult.ReadOnly)?.reason
    val sheets by sheetsFlow.collectAsState(initial = emptyList())
    var activeSheetId by rememberSaveable { mutableLongStateOf(0L) }
    var editingItem by remember { mutableStateOf<EditableSheetLine?>(null) }
    var exportStatus by remember { mutableStateOf<String?>(null) }
    var pendingPdfBytes by remember { mutableStateOf<ByteArray?>(null) }
    val activeSheet = sheets.firstOrNull { it.id == activeSheetId }
    val linesFlow: Flow<List<EditableSheetLine>> = remember(repository, activeSheetId) {
        if (activeSheetId > 0L) repository.observeSheetLines(activeSheetId)
        else flowOf(emptyList())
    }
    val items by linesFlow.collectAsState(initial = emptyList())

    val pdfDestination = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri == null) {
            pendingPdfBytes = null
            exportStatus = "Exportação PDF cancelada."
        } else {
            savePendingPdf(context, uri, pendingPdfBytes) { message ->
                pendingPdfBytes = null
                exportStatus = message
            }
        }
    }

    LaunchedEffect(repository) {
        try {
            activeSheetId = repository.ensureDefaultSheet()
        } catch (error: SQLiteException) {
            exportStatus = "Não foi possível abrir o armazenamento local: ${error.message}"
        }
    }
    LaunchedEffect(sheets, activeSheetId) {
        if (sheets.isNotEmpty() && sheets.none { it.id == activeSheetId }) {
            activeSheetId = sheets.first().id
            editingItem = null
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppRoute.LANCAMENTO.route

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                AppRoute.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        alwaysShowLabel = true,
                        icon = {
                            val navIcon = when (destination) {
                                AppRoute.LANCAMENTO -> Icons.Outlined.Add
                                AppRoute.ENTIDADE -> Icons.Outlined.Business
                                AppRoute.HISTORICO -> Icons.Outlined.History
                                AppRoute.LEGISLACAO -> Icons.Outlined.Info
                                AppRoute.DEFINICOES -> Icons.Outlined.Settings
                            }
                            Icon(
                                imageVector = navIcon,
                                contentDescription = destination.label
                            )
                        },
                        label = {
                            Text(
                                text = destination.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                text = destination.label,
                                modifier = Modifier.padding(horizontal = 1.dp),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoute.LANCAMENTO.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoute.LANCAMENTO.route) {
                LancamentoScreen(
                    activeSheetTitle = activeSheet?.title ?: brandTitle,
                    defaultExchangeRate = preferences.defaultExchangeRate,
                    licenseCheckResult = licenseCheckResult,
                    defaultFirstMarginRate = preferences.defaultFirstMarginRate,
                    defaultSecondMarginRate = preferences.defaultSecondMarginRate,
                    editingItem = editingItem,
                    onCancelEdit = { editingItem = null },
                    onSaveLine = { invoice, line, firstMargin, secondMargin, onResult ->
                        if (!canEditPricing) {
                            onResult(readOnlyReason ?: "A licença não permite guardar alterações.")
                        } else if (activeSheetId <= 0L) {
                            onResult("Não existe uma folha ativa para guardar a mercadoria.")
                        } else {
                            scope.launch {
                                try {
                                    repository.addLine(
                                        sheetId = activeSheetId,
                                        line = line,
                                        invoiceNumber = invoice,
                                        firstMarginRate = firstMargin,
                                        secondMarginRate = secondMargin
                                    )
                                    onResult("Mercadoria guardada na folha ativa.")
                                } catch (error: SQLiteException) {
                                    onResult("Não foi possível guardar a mercadoria: ${error.message}")
                                }
                            }
                        }
                    },
                    onUpdateLine = { item, onResult ->
                        if (!canEditPricing) {
                            onResult(readOnlyReason ?: "A licença não permite atualizar alterações.")
                        } else if (activeSheetId <= 0L) {
                            onResult("Não existe uma folha ativa para atualizar a mercadoria.")
                        } else {
                            scope.launch {
                                try {
                                    repository.updateLine(activeSheetId, item)
                                    editingItem = null
                                    onResult("Mercadoria atualizada.")
                                } catch (error: IllegalArgumentException) {
                                    onResult(error.message ?: "A mercadoria já não pertence à folha ativa.")
                                } catch (error: SQLiteException) {
                                    onResult("Não foi possível atualizar a mercadoria: ${error.message}")
                                }
                            }
                        }
                    }
                )
            }
            composable(AppRoute.ENTIDADE.route) {
                EntidadeScreen(
                    currentPrefs = preferences,
                    licenseCheckResult = licenseCheckResult,
                    onSavePrefs = { updated, onResult ->
                        if (!canEditPricing) {
                            onResult(readOnlyReason ?: "A licença não permite guardar dados da entidade.")
                        } else {
                            scope.launch {
                                try {
                                    userPrefs.saveEntityPrefs(updated)
                                    onResult("Preferências guardadas.")
                                } catch (error: IOException) {
                                    onResult("Não foi possível guardar as preferências: ${error.message}")
                                }
                            }
                        }
                    }
                )
            }
            composable(AppRoute.HISTORICO.route) {
                HistoricoScreen(
                    sheets = sheets,
                    activeSheet = activeSheet,
                    items = items,
                    exportStatus = exportStatus,
                    onSelectSheet = { sheetId ->
                        activeSheetId = sheetId
                        editingItem = null
                        exportStatus = null
                    },
                    onCloneSheet = { sourceId ->
                        if (!canEditPricing) {
                            exportStatus = readOnlyReason ?: "A licença não permite clonar folhas."
                        } else {
                            scope.launch {
                                try {
                                    activeSheetId = repository.cloneSheet(sourceId)
                                    editingItem = null
                                    exportStatus = "Folha clonada com mercadorias independentes."
                                } catch (error: IllegalArgumentException) {
                                    exportStatus = error.message ?: "A folha de origem não existe."
                                } catch (error: SQLiteException) {
                                    exportStatus = "Não foi possível clonar a folha: ${error.message}"
                                }
                            }
                        }
                    },
                    onEditLine = { item ->
                        editingItem = item
                        navController.navigate(AppRoute.LANCAMENTO.route) {
                            launchSingleTop = true
                        }
                    },
                    onDeleteLine = { id ->
                        if (!canEditPricing) {
                            exportStatus = readOnlyReason ?: "A licença não permite remover mercadorias."
                        } else if (activeSheetId > 0L) {
                            scope.launch {
                                try {
                                    repository.deleteLine(activeSheetId, id)
                                    exportStatus = "Mercadoria removida da folha ativa."
                                } catch (error: SQLiteException) {
                                    exportStatus = "Não foi possível remover a mercadoria: ${error.message}"
                                }
                            }
                        }
                    },
                    onExportPdf = {
                        val sheet = activeSheet
                        if (sheet == null) {
                            exportStatus = "Selecione uma folha antes de exportar."
                        } else {
                            scope.launch {
                                try {
                                    when (
                                        val result = FolhaPdfGenerator.buildFromRepository(
                                            repository = repository,
                                            activeSheetId = sheet.id,
                                            title = sheet.title,
                                            entityName = preferences.entityName,
                                            nif = preferences.nif,
                                            contacts = preferences.contacts
                                        )
                                    ) {
                                        is ExportBuildResult.Error -> exportStatus = result.reason
                                        is ExportBuildResult.Ready -> {
                                            pendingPdfBytes =
                                                FolhaPdfGenerator.renderPdfBytes(context, result.payload)
                                            exportStatus = "Escolha onde guardar o PDF."
                                            pdfDestination.launch(
                                                PdfFileNameBuilder.build(
                                                    prefixo = preferences.pdfFileNamePrefix,
                                                    nomeEntidade = preferences.entityName
                                                )
                                            )
                                        }
                                    }
                                } catch (error: SQLiteException) {
                                    exportStatus = "Não foi possível ler a folha ativa: ${error.message}"
                                } catch (error: IOException) {
                                    exportStatus = "Não foi possível preparar o PDF: ${error.message}"
                                }
                            }
                        }
                    },
                    licenseCheckResult = licenseCheckResult
                )
            }
            composable(AppRoute.LEGISLACAO.route) {
                LegislacaoScreen()
            }
            composable(AppRoute.DEFINICOES.route) {
                DefinicoesScreen(
                    initialState = DefinicoesUiState(
                        nomeEntidade = preferences.entityName,
                        nif = preferences.nif,
                        telefone = preferences.contacts,
                        margemPadrao1 = (preferences.defaultFirstMarginRate * 100.0).toInt().toString(),
                        margemPadrao2 = (preferences.defaultSecondMarginRate * 100.0).toInt().toString(),
                        prefixoPdf = preferences.pdfFileNamePrefix,
                        temaApp = preferences.themeModeKey,
                        contrasteSuave = preferences.contrasteSuave
                    ),
                    licenseCheckResult = licenseCheckResult,
                    activationState = deviceLicenseSnapshot.activation,
                    onActivateLicense = { activationKey ->
                        activationManager.activate(activationKey).also {
                            deviceLicenseSnapshot = activationManager.snapshot()
                        }
                    },
                    onBack = { navController.popBackStack() },
                    onSave = { updated, onResult ->
                        scope.launch {
                            try {
                                userPrefs.saveAppSettings(
                                    themeModeKey = updated.temaApp,
                                    contrasteSuave = updated.contrasteSuave,
                                    pdfFileNamePrefix = updated.prefixoPdf
                                )
                                onResult("Preferências de tema e exportação guardadas.")
                            } catch (error: IOException) {
                                onResult("Não foi possível guardar as preferências: ${error.message}")
                            }
                        }
                    }
                )
            }
        }
    }
}

private fun savePendingPdf(
    context: Context,
    uri: Uri,
    bytes: ByteArray?,
    onComplete: (String) -> Unit
) {
    if (bytes == null) {
        onComplete("Não há conteúdo PDF preparado para guardar.")
        return
    }
    try {
        val output = context.contentResolver.openOutputStream(uri)
            ?: throw IOException("O destino SAF não abriu um fluxo de escrita.")
        output.use { it.write(bytes) }
        onComplete("PDF guardado com sucesso.")
    } catch (error: IOException) {
        onComplete("Falha ao guardar o PDF: ${error.message}")
    } catch (error: SecurityException) {
        onComplete("Sem permissão para guardar o PDF: ${error.message}")
    }
}



