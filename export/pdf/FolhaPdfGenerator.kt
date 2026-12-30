package com.monoinfinito.precofacil.export.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.SheetSummary
import com.monoinfinito.precofacil.data.repository.PrecoFacilRepository
import com.monoinfinito.precofacil.R
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.math.min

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
    private const val PAGE_WIDTH = 842
    private const val PAGE_HEIGHT = 595
    private const val BODY_ROWS_PER_PAGE = 26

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
    fun renderPdfBytes(context: Context, payload: FolhaPdfPayload): ByteArray {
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
        val emblem = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.emblema_cabecalho_angola
        ) ?: throw IOException("Não foi possível carregar o emblema do cabeçalho.")
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val output = ByteArrayOutputStream()

        try {
            rows.chunked(BODY_ROWS_PER_PAGE).forEachIndexed { index, pageRows ->
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, index + 1).create()
                )
                drawInstitutionalHeader(page.canvas, emblem)
                var y = 143f
                pageRows.forEach { row ->
                    page.canvas.drawText(row.take(130), 40f, y, paint)
                    y += 15f
                }
                document.finishPage(page)
            }
            document.writeTo(output)
            return output.toByteArray()
        } finally {
            document.close()
            emblem.recycle()
        }
    }

    private fun drawInstitutionalHeader(canvas: Canvas, emblem: Bitmap) {
        val maxEmblemWidth = 56f
        val maxEmblemHeight = 42f
        val scale = min(
            maxEmblemWidth / emblem.width,
            maxEmblemHeight / emblem.height
        )
        val emblemWidth = emblem.width * scale
        val emblemHeight = emblem.height * scale
        val centerX = PAGE_WIDTH / 2f
        val emblemRect = RectF(
            centerX - emblemWidth / 2f,
            8f,
            centerX + emblemWidth / 2f,
            8f + emblemHeight
        )
        canvas.drawBitmap(emblem, null, emblemRect, Paint(Paint.FILTER_BITMAP_FLAG))

        drawCenteredHeaderText(canvas, "REPUBLICA DE ANGOLA", 64f, 10f)
        drawCenteredHeaderText(canvas, "GOVERNO PROVINCIAL DA LUNDA-NORTE", 77f, 9f)
        drawCenteredHeaderText(
            canvas,
            "GABINETE PROVINCIAL PARA O DESENVOLVIMENTO ECONÓMICO INTEGRADO",
            90f,
            8f
        )

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        canvas.drawLine(40f, 101f, PAGE_WIDTH - 40f, 101f, dividerPaint)
        drawCenteredHeaderText(canvas, "FOLHA DE CÁLCULO DE PREÇOS", 119f, 11f)
    }

    private fun drawCenteredHeaderText(
        canvas: Canvas,
        text: String,
        baselineY: Float,
        textSize: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.BLACK
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(text, PAGE_WIDTH / 2f, baselineY, paint)
    }
}
