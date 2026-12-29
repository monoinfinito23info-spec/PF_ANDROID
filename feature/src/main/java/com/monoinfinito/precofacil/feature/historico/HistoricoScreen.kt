package com.monoinfinito.precofacil.feature.historico

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine

@Composable
fun HistoricoScreen(
    lines: List<ProductLine>,
    exportStatus: String?,
    onDeleteLine: (Long) -> Unit,
    onExportPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = PricingEngine.summarize(lines)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Histórico e Exportação", style = MaterialTheme.typography.headlineMedium)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Mercadorias persistidas: ${lines.size}", style = MaterialTheme.typography.titleMedium)
                Text("Total D.T: ${PricingConstants.formatKz(summary.totalCost)} Kz")
                Text("Total P.V.G: ${PricingConstants.formatKz(summary.totalPvg)} Kz")
            }
        }

        Button(
            onClick = onExportPdf,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Exportar Folha de Cálculo (.PDF)")
        }

        exportStatus?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (lines.isEmpty()) {
            Text(
                text = "Sem mercadorias registadas no armazenamento local; a exportação PDF permanece bloqueada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(lines, key = { it.id }) { line ->
                    val calc = PricingEngine.calculateLine(line)
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.description, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "QTD ${line.quantity} | P.V.G ${PricingConstants.formatKz(calc.grossSalePrice)} Kz",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            OutlinedButton(onClick = { onDeleteLine(line.id) }) {
                                Text("Remover")
                            }
                        }
                    }
                }
            }
        }
    }
}
