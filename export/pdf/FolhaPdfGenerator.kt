package com.monoinfinito.precofacil.export.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.monoinfinito.precofacil.R
import com.monoinfinito.precofacil.core.constants.PricingConstants
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.SheetSummary
import com.monoinfinito.precofacil.data.repository.PrecoFacilRepository
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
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
    private const val MARGIN_X = 20f
    private const val TABLE_TOP_Y = 148f
    private const val TABLE_BOTTOM_Y = 515f
    private const val ROW_HEIGHT = 18f

    private val ptSymbols = DecimalFormatSymbols(Locale("pt", "PT")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val numberFormat = DecimalFormat("#,##0.00", ptSymbols)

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
        val totalPvgColumn = calcLines.sumOf { it.totalValue }
        return buildString {
            appendLine("${payload.title} — ${payload.entityName} (NIF: ${payload.nif})")
            if (payload.contacts.isNotBlank()) appendLine("Contactos: ${payload.contacts}")
            appendLine("Folha #${payload.sheetId} | Itens: ${calcLines.size} | P.V.G Total: ${formatNum(totalPvgColumn)} Kz")
        }
    }

    @Throws(IOException::class)
    fun renderPdfBytes(context: Context, payload: FolhaPdfPayload): ByteArray {
        val emblem = BitmapFactory.decodeResource(
            context.resources,
            R.drawable.emblema_cabecalho_angola
        ) ?: throw IOException("Não foi possível carregar o emblema do cabeçalho.")

        val calculatedLines = payload.lines.map(PricingEngine::calculateLine)
        val maxRowsPerPage = ((TABLE_BOTTOM_Y - TABLE_TOP_Y - 26f) / ROW_HEIGHT).toInt().coerceAtLeast(1)
        val pages = calculatedLines.chunked(maxRowsPerPage).ifEmpty { listOf(emptyList()) }

        val document = PdfDocument()
        val output = ByteArrayOutputStream()

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
        }
        val headerFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(235, 239, 245)
            style = Paint.Style.FILL
        }
        val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val boldTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 7.4f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // 13 colunas somando 802pt (842 - 2*20)
        val colWidths = floatArrayOf(
            58f, 132f, 34f, 32f, 36f, 68f, 68f, 68f, 68f, 44f, 68f, 72f, 54f
        )
        val colHeaders = listOf(
            "FACTURA", "MERCADORIAS", "QTD", "KGS", "UNID", "PREÇO DE COMPRA",
            "D.T ${formatPct(payload.lines.firstOrNull()?.dtRate?.times(100.0) ?: 20.0)}",
            "GERAIS", "P.C.A", "MARGEM ${formatPct(payload.lines.firstOrNull()?.marginRate?.times(100.0) ?: 20.0)}",
            "VALOR", "P.V.G", "P.V.R"
        )

        try {
            pages.forEachIndexed { pageIndex, pageItems ->
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                )
                val canvas = page.canvas

                drawInstitutionalHeader(canvas, emblem, payload, pageIndex + 1, pages.size, boldTextPaint, cellTextPaint)

                // Sub-faixa oficial D.T / Margem
                val dtRatePct = payload.lines.firstOrNull()?.dtRate?.times(100.0) ?: 20.0
                val marginRatePct = payload.lines.firstOrNull()?.marginRate?.times(100.0) ?: 20.0
                val bandRect = RectF(MARGIN_X, TABLE_TOP_Y - 14f, PAGE_WIDTH - MARGIN_X, TABLE_TOP_Y)
                canvas.drawRect(bandRect, borderPaint)
                canvas.drawText(
                    "D.T ${formatPct(dtRatePct)}  |  MARGEM ${formatPct(marginRatePct)} DE LUCROS",
                    MARGIN_X + 6f,
                    TABLE_TOP_Y - 4f,
                    boldTextPaint
                )

                // Cabeçalho da grelha
                var x = MARGIN_X
                val headerTop = TABLE_TOP_Y
                val headerBottom = headerTop + 20f
                colHeaders.forEachIndexed { idx, label ->
                    val w = colWidths[idx]
                    val rect = RectF(x, headerTop, x + w, headerBottom)
                    canvas.drawRect(rect, headerFillPaint)
                    canvas.drawRect(rect, borderPaint)
                    drawCellText(canvas, label, rect, boldTextPaint, alignCenter = true)
                    x += w
                }

                // Linhas
                var y = headerBottom
                pageItems.forEach { calc ->
                    val line = calc.line
                    val values = listOf(
                        line.invoiceNumber.ifBlank { "-" },
                        line.description,
                        formatQty(line.quantity),
                        formatWeight(line.weightKg),
                        line.units.toString(),
                        formatNum(calc.purchaseTotal),
                        formatNum(calc.dtAmount),
                        formatNum(line.freight),
                        formatNum(calc.generalCosts),
                        formatPct(line.marginRate * 100.0),
                        formatNum(calc.marginAmount),
                        formatNum(calc.totalValue),
                        formatNum(calc.pvr)
                    )

                    x = MARGIN_X
                    val rowRectBottom = y + ROW_HEIGHT
                    values.forEachIndexed { idx, text ->
                        val w = colWidths[idx]
                        val rect = RectF(x, y, x + w, rowRectBottom)
                        canvas.drawRect(rect, borderPaint)
                        val isRightAligned = idx >= 5 && idx != 8
                        val isCenterAligned = idx in listOf(0, 2, 3, 4, 8)
                        drawCellText(
                            canvas = canvas,
                            text = text,
                            rect = rect,
                            paint = cellTextPaint,
                            alignCenter = isCenterAligned,
                            alignRight = isRightAligned
                        )
                        x += w
                    }
                    y = rowRectBottom
                }

                if (pageIndex == pages.lastIndex) {
                    val sumCompra = calculatedLines.sumOf { it.purchaseTotal }
                    val sumDt = calculatedLines.sumOf { it.dtAmount }
                    val sumGerais = calculatedLines.sumOf { it.line.freight }
                    val sumPca = calculatedLines.sumOf { it.generalCosts }
                    val sumLucros = calculatedLines.sumOf { it.marginAmount }
                    val sumPvg = calculatedLines.sumOf { it.totalValue }

                    val totalRect = RectF(MARGIN_X, y + 4f, PAGE_WIDTH - MARGIN_X, y + 22f)
                    canvas.drawRect(totalRect, headerFillPaint)
                    canvas.drawRect(totalRect, borderPaint)
                    val totalText =
                        "TOTAIS | Compra: ${formatNum(sumCompra)} | " +
                            "D.T: ${formatNum(sumDt)} | Gerais: ${formatNum(sumGerais)} | " +
                            "P.C.A: ${formatNum(sumPca)} | Margem: ${formatNum(sumLucros)} | " +
                            "P.V.G Total: ${formatNum(sumPvg)} Kz"
                    drawCellText(canvas, totalText, totalRect, boldTextPaint, alignRight = true)
                }

                drawSignaturesFooter(canvas, borderPaint, boldTextPaint)
                document.finishPage(page)
            }

            document.writeTo(output)
            return output.toByteArray()
        } finally {
            document.close()
            emblem.recycle()
        }
    }

    private fun drawInstitutionalHeader(
        canvas: Canvas,
        emblem: Bitmap,
        payload: FolhaPdfPayload,
        pageNumber: Int,
        totalPages: Int,
        boldPaint: Paint,
        regularPaint: Paint
    ) {
        val maxEmblemWidth = 48f
        val maxEmblemHeight = 36f
        val scale = min(maxEmblemWidth / emblem.width, maxEmblemHeight / emblem.height)
        val emblemWidth = emblem.width * scale
        val emblemHeight = emblem.height * scale
        val centerX = PAGE_WIDTH / 2f
        val emblemRect = RectF(centerX - emblemWidth / 2f, 6f, centerX + emblemWidth / 2f, 6f + emblemHeight)
        canvas.drawBitmap(emblem, null, emblemRect, Paint(Paint.FILTER_BITMAP_FLAG))

        drawCenteredHeaderText(canvas, "REPUBLICA DE ANGOLA", 54f, 9.5f)
        drawCenteredHeaderText(canvas, "GOVERNO PROVINCIAL DA LUNDA-NORTE", 65f, 8.5f)
        drawCenteredHeaderText(
            canvas,
            "GABINETE PROVINCIAL PARA O DESENVOLVIMENTO ECONÓMICO INTEGRADO",
            75f,
            7.8f
        )

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, 83f, PAGE_WIDTH - MARGIN_X, 83f, dividerPaint)
        drawCenteredHeaderText(canvas, "FOLHA DE CÁLCULO DE PREÇOS", 96f, 10.5f)

        val metaY = 115f
        canvas.drawText("EMPRESA: ${payload.entityName}", MARGIN_X, metaY, boldPaint)
        canvas.drawText("NIF: ${payload.nif}", MARGIN_X + 360f, metaY, boldPaint)
        canvas.drawText("REF. FOLHA: ${payload.title}", MARGIN_X + 530f, metaY, boldPaint)

        val metaY2 = 128f
        val contactInfo = if (payload.contacts.isNotBlank()) "CONTACTOS: ${payload.contacts}" else "FOLHA #${payload.sheetId}"
        canvas.drawText(contactInfo, MARGIN_X, metaY2, regularPaint)
        canvas.drawText("PÁG. $pageNumber/$totalPages", PAGE_WIDTH - MARGIN_X - 55f, metaY2, regularPaint)
    }

    private fun drawSignaturesFooter(canvas: Canvas, borderPaint: Paint, boldPaint: Paint) {
        val lineY = 562f
        val labels = listOf(
            "ELABORADO POR" to MARGIN_X + 20f,
            "CONFERENTE" to MARGIN_X + 295f,
            "APROVADO COORDENADOR DA COMISSÃO" to MARGIN_X + 555f
        )
        labels.forEach { (label, startX) ->
            canvas.drawLine(startX, lineY, startX + 210f, lineY, borderPaint)
            val textWidth = boldPaint.measureText(label)
            canvas.drawText(label, startX + (210f - textWidth) / 2f, lineY + 12f, boldPaint)
        }
    }

    private fun drawCellText(
        canvas: Canvas,
        text: String,
        rect: RectF,
        paint: Paint,
        alignCenter: Boolean = false,
        alignRight: Boolean = false
    ) {
        val padding = 3f
        val maxWidth = (rect.width() - padding * 2f).coerceAtLeast(1f)
        var fitted = text
        if (paint.measureText(fitted) > maxWidth) {
            val ellipsis = "…"
            while (fitted.isNotEmpty() && paint.measureText(fitted + ellipsis) > maxWidth) {
                fitted = fitted.dropLast(1)
            }
            fitted = if (fitted.isEmpty()) ellipsis else fitted + ellipsis
        }
        val baseline = rect.centerY() - (paint.descent() + paint.ascent()) / 2f
        val x = when {
            alignRight -> rect.right - padding - paint.measureText(fitted)
            alignCenter -> rect.left + (rect.width() - paint.measureText(fitted)) / 2f
            else -> rect.left + padding
        }
        canvas.drawText(fitted, x, baseline, paint)
    }

    private fun drawCenteredHeaderText(
        canvas: Canvas,
        text: String,
        baselineY: Float,
        textSize: Float
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            this.textSize = textSize
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(text, PAGE_WIDTH / 2f, baselineY, paint)
    }

    private fun formatNum(value: Double): String = numberFormat.format(value)

    private fun formatPct(value: Double): String =
        if (value % 1.0 == 0.0) "${value.toLong()}%" else String.format(Locale("pt", "PT"), "%.1f%%", value)

    private fun formatQty(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale("pt", "PT"), "%.2f", value)

    private fun formatWeight(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else String.format(Locale("pt", "PT"), "%.2f", value)
}

