package com.monoinfinito.precofacil.export.pdf

import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.SheetSummary
import com.monoinfinito.precofacil.data.repository.PrecoFacilRepository

data class FolhaPdfPayload(
    val title: String,
    val entityName: String,
    val nif: String,
    val contacts: String,
    val lines: List<ProductLine>,
    val summary: SheetSummary
)

sealed class ExportBuildResult {
    data class Ready(val payload: FolhaPdfPayload) : ExportBuildResult()
    data class Error(val reason: String) : ExportBuildResult()
}

object FolhaPdfGenerator {
    suspend fun buildFromRepository(
        repository: PrecoFacilRepository,
        title: String,
        entityName: String,
        nif: String,
        contacts: String
    ): ExportBuildResult {
        val persistedLines = repository.getCurrentLines()
        if (persistedLines.isEmpty()) {
            return ExportBuildResult.Error(
                "Sem mercadorias persistidas no repositório local; a folha de cálculo não foi exportada."
            )
        }
        val summary = PricingEngine.summarize(persistedLines)
        return ExportBuildResult.Ready(
            FolhaPdfPayload(
                title = title.trim().ifBlank { "Folha de Cálculo" },
                entityName = entityName.trim().ifBlank { PricingConstants.DEFAULT_ENTITY_NAME },
                nif = nif.trim().ifBlank { PricingConstants.DEFAULT_NIF },
                contacts = contacts.trim(),
                lines = persistedLines,
                summary = summary
            )
        )
    }

    fun prepareSummaryText(payload: FolhaPdfPayload): String {
        val calcLines = payload.lines.map(PricingEngine::calculateLine)
        val totalPvgText = PricingConstants.formatKz(payload.summary.totalPvg)
        return buildString {
            appendLine("${payload.title} — ${payload.entityName} (NIF: ${payload.nif})")
            if (payload.contacts.isNotBlank()) appendLine("Contactos: ${payload.contacts}")
            appendLine("Itens: ${calcLines.size} | P.V.G Total: $totalPvgText Kz")
        }
    }
}
