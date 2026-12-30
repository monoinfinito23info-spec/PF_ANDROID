package com.monoinfinito.precofacil.feature.historico

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.licensing.LicenseCheckResult
import com.monoinfinito.precofacil.core.licensing.LicenseStatus
import com.monoinfinito.precofacil.data.db.SheetEntity
import com.monoinfinito.precofacil.data.repository.EditableSheetLine

@Composable
fun HistoricoScreen(
    sheets: List<SheetEntity>,
    activeSheet: SheetEntity?,
    items: List<EditableSheetLine>,
    exportStatus: String?,
    onSelectSheet: (Long) -> Unit,
    onCloneSheet: (Long) -> Unit,
    onEditLine: (EditableSheetLine) -> Unit,
    onDeleteLine: (Long) -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier,
    licenseCheckResult: LicenseCheckResult = LicenseCheckResult.ReadOnly(
        status = LicenseStatus.UNLICENSED,
        reason = "Este dispositivo não está ativado."
    )
) {
    val summary = PricingEngine.summarize(items.map { it.line })
    val canWrite = licenseCheckResult is LicenseCheckResult.Allowed
    val readOnlyReason = (licenseCheckResult as? LicenseCheckResult.ReadOnly)?.reason

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Histórico, Folhas e Exportação", style = MaterialTheme.typography.headlineMedium)
        if (!canWrite) {
            Text(
                text = "ReadOnly: ${readOnlyReason ?: "consulta e exportação permanecem disponíveis."}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        if (sheets.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sheets, key = { it.id }) { sheet ->
                    FilterChip(
                        selected = activeSheet?.id == sheet.id,
                        onClick = { onSelectSheet(sheet.id) },
                        label = { Text(sheet.title) }
                    )
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = activeSheet?.title ?: "Folha ativa",
                    style = MaterialTheme.typography.titleMedium
                )
                activeSheet?.clonedFromSheetId?.let { originId ->
                    Text(
                        text = "Clonada da folha #$originId",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text("Mercadorias persistidas: ${items.size}")
                Text("Total D.T: ${PricingConstants.formatKz(summary.totalDt)} Kz")
                Text("Total P.V.G: ${PricingConstants.formatKz(summary.totalPvg)} Kz")
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "Exportar PDF",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            OutlinedButton(
                onClick = { activeSheet?.let { onCloneSheet(it.id) } },
                enabled = activeSheet != null && canWrite,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    "Clonar Folha",
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        exportStatus?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (items.isEmpty()) {
            Text(
                text = "Sem mercadorias nesta folha; a exportação PDF permanece bloqueada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items, key = { it.id }) { item ->
                    val calc = PricingEngine.calculateLine(item.line)
                    val m1 = (item.firstMarginRate * 100.0).toInt()
                    val m2 = (item.secondMarginRate * 100.0).toInt()
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(item.line.description, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "QTD ${item.line.quantity} | Margens: $m1% / $m2% | P.V.G ${PricingConstants.formatKz(calc.pvg)} Kz",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onEditLine(item) },
                                    enabled = canWrite
                                ) {
                                    Text(
                                        "Editar",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onDeleteLine(item.id) },
                                    enabled = canWrite
                                ) {
                                    Text(
                                        "Remover",
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}


