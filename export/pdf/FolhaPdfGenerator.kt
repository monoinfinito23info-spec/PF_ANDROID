package com.monoinfinito.precofacil.export.pdf

import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.SheetSummary

data class FolhaPdfPayload(
    val title: String,
    val entityName: String,
    val nif: String,
    val contacts: String,
    val lines: List<ProductLine>,
    val summary: SheetSummary
)

sealed class ExportResult {
    data class Success(val fileName: String, val itemCount: Int, val totalPvgFormatted: String) : ExportResult()
    data class Error(val reason: String) : ExportResult()
}

object FolhaPdfGenerator {
    fun buildPayload(
        title: String,
        entityName: String,
        nif: String,
        contacts: String,
        lines: List<ProductLine>
    ): ExportResult.Error? {
        if (lines.isEmpty()) {
            return ExportResult.Error(
                "Não foi possível gerar a Folha de Cálculo: Sem mercadorias registadas no armazenamento local; a folha não foi exportada."
            )
        }
        return null
    }

    fun prepareSummaryText(payload: FolhaPdfPayload): String {
        val calcLines = payload.lines.map(PricingEngine::calculateLine)
        val totalPvgText = PricingConstants.formatKz(payload.summary.totalPvg)
        return buildString {
            appendLine("${payload.title} — ${payload.entityName} (NIF: ${payload.nif})")
            appendLine("Contactos: ${payload.contacts}")
            appendLine("Itens: ${calcLines.size} | P.V.G Total: $totalPvgText Kz")
        }
    }
}
