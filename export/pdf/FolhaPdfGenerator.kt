package com.monoinfinito.precofacil.export.pdf

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.SheetSummary
import com.monoinfinito.precofacil.data.repository.PrecoFacilRepository
import java.io.ByteArrayOutputStream
import java.io.IOException

data class FolhaPdfPayload(
    val sheetId: Long,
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
        activeSheetId: Long = 0L,
        title: String,
        entityName: String,
        nif: String,
        contacts: String
    ): ExportBuildResult {
        val persistedLines = repository.getSheetLines(activeSheetId)
        if (persistedLines.isEmpty()) {
            return ExportBuildResult.Error(
                "Sem mercadorias na folha ativa ($activeSheetId); a folha de cálculo não foi exportada."
            )
        }
        val summary = PricingEngine.summarize(persistedLines)
        return ExportBuildResult.Ready(
            FolhaPdfPayload(
                sheetId = activeSheetId,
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
            appendLine("Folha #${payload.sheetId} | Itens: ${calcLines.size} | P.V.G Total: $totalPvgText Kz")
        }
    }

    @Throws(IOException::class)
    fun renderPdfBytes(payload: FolhaPdfPayload): ByteArray {
        val rows = buildList {
            addAll(prepareSummaryText(payload).lineSequence().toList())
            add("")
            payload.lines.forEach { line ->
                val calculated = PricingEngine.calculateLine(line)
                add("${line.description} | QTD ${line.quantity} | UNID ${line.units}")
                add(
                    "D.T ${PricingConstants.formatKz(calculated.totalValue)} Kz | " +
                        "P.V.G ${PricingConstants.formatKz(calculated.pvg)} Kz | " +
                        "P.V.R ${PricingConstants.formatKz(calculated.pvr)} Kz"
                )
            }
        }
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 11f }
        val output = ByteArrayOutputStream()

        try {
            rows.chunked(38).forEachIndexed { index, pageRows ->
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(595, 842, index + 1).create()
                )
                var y = 48f
                pageRows.forEach { row ->
                    page.canvas.drawText(row.take(100), 40f, y, paint)
                    y += 19f
                }
                document.finishPage(page)
            }
            document.writeTo(output)
            return output.toByteArray()
        } finally {
            document.close()
        }
    }
}
