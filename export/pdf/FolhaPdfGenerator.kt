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
import com.monoinfinito.precofacil.core.domain.CalculatedLine
import com.monoinfinito.precofacil.core.domain.PricingEngine
import com.monoinfinito.precofacil.core.domain.ProductLine
import com.monoinfinito.precofacil.core.domain.SheetSummary
import com.monoinfinito.precofacil.data.repository.PrecoFacilRepository
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.math.BigDecimal
import java.math.RoundingMode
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
    private const val HEADER_GROUP_HEIGHT = 20f
    private const val HEADER_SUBROW_HEIGHT = 22f
    private const val TABLE_HEADER_HEIGHT = HEADER_GROUP_HEIGHT + HEADER_SUBROW_HEIGHT
    private const val TOTALS_RESERVED_HEIGHT = 26f
    private const val ROW_HEIGHT = 18f

    private val colWidths = floatArrayOf(
        62f, 120f, 32f, 30f, 34f, 78f, 66f, 65f, 65f, 48f, 65f, 70f, 67f
    )
    private val ptSymbols = DecimalFormatSymbols(Locale("pt", "PT")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val numberFormat = DecimalFormat("#,##0.00", ptSymbols).apply {
        roundingMode = RoundingMode.HALF_UP
    }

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
        val maxRowsPerPage = (
            (TABLE_BOTTOM_Y - TABLE_TOP_Y - TABLE_HEADER_HEIGHT - TOTALS_RESERVED_HEIGHT) / ROW_HEIGHT
            ).toInt().coerceAtLeast(1)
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

        try {
            pages.forEachIndexed { pageIndex, pageItems ->
                val page = document.startPage(
                    PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageIndex + 1).create()
                )
                val canvas = page.canvas

                drawInstitutionalHeader(canvas, emblem, payload, pageIndex + 1, pages.size, boldTextPaint, cellTextPaint)

                val dtRatePct = payload.lines.firstOrNull()?.dtRate?.times(100.0) ?: 20.0
                val marginRatePct = payload.lines.firstOrNull()?.marginRate?.times(100.0) ?: 20.0
                val headerBottom = drawTableHeader(
                    canvas = canvas,
                    headerTop = TABLE_TOP_Y,
                    dtRatePct = dtRatePct,
                    marginRatePct = marginRatePct,
                    fillPaint = headerFillPaint,
                    borderPaint = borderPaint,
                    textPaint = boldTextPaint
                )

                // Linhas
                var x: Float
                var y = headerBottom
                pageItems.forEach { calc ->
                    val values = lineCellValues(calc)
                    x = MARGIN_X
                    val rowRectBottom = y + ROW_HEIGHT
                    values.forEachIndexed { idx, text ->
                        val w = colWidths[idx]
                        val rect = RectF(x, y, x + w, rowRectBottom)
                        canvas.drawRect(rect, borderPaint)
                        val isRightAligned = idx >= 5 && idx != 9
                        val isCenterAligned = idx in listOf(0, 2, 3, 4, 9)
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
                    val totalRect = RectF(MARGIN_X, y + 4f, PAGE_WIDTH - MARGIN_X, y + 22f)
                    canvas.drawRect(totalRect, headerFillPaint)
                    canvas.drawRect(totalRect, borderPaint)
                    val totalText = totalsText(calculatedLines)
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

    private fun drawTableHeader(
        canvas: Canvas,
        headerTop: Float,
        dtRatePct: Double,
        marginRatePct: Double,
        fillPaint: Paint,
        borderPaint: Paint,
        textPaint: Paint
    ): Float {
        val groupBottom = headerTop + HEADER_GROUP_HEIGHT
        val headerBottom = groupBottom + HEADER_SUBROW_HEIGHT
        val spanningHeaders = listOf(
            Triple(0, 1, "NÚMERO DE\nFACTURA"),
            Triple(1, 1, "MERCADORIAS"),
            Triple(2, 1, "QTD"),
            Triple(3, 1, "KGS"),
            Triple(4, 1, "UNID"),
            Triple(5, 1, "PREÇO DE\nCOMPRA"),
            Triple(8, 1, "P.C.A"),
            Triple(11, 1, "P.V.G"),
            Triple(12, 1, "P.V.R")
        )
        spanningHeaders.forEach { (column, span, label) ->
            drawHeaderCell(
                canvas,
                columnRect(column, column + span, headerTop, headerBottom),
                label,
                fillPaint,
                borderPaint,
                textPaint
            )
        }

        drawHeaderCell(
            canvas,
            columnRect(6, 8, headerTop, groupBottom),
            "ENCARGOS",
            fillPaint,
            borderPaint,
            textPaint
        )
        drawHeaderCell(
            canvas,
            columnRect(6, 7, groupBottom, headerBottom),
            "D.T\n${formatPct(dtRatePct)}",
            fillPaint,
            borderPaint,
            textPaint
        )
        drawHeaderCell(
            canvas,
            columnRect(7, 8, groupBottom, headerBottom),
            "GERAIS",
            fillPaint,
            borderPaint,
            textPaint
        )
        drawHeaderCell(
            canvas,
            columnRect(9, 11, headerTop, groupBottom),
            "MARGEM DE LUCROS",
            fillPaint,
            borderPaint,
            textPaint
        )
        drawHeaderCell(
            canvas,
            columnRect(9, 10, groupBottom, headerBottom),
            formatPct(marginRatePct),
            fillPaint,
            borderPaint,
            textPaint
        )
        drawHeaderCell(
            canvas,
            columnRect(10, 11, groupBottom, headerBottom),
            "VALOR",
            fillPaint,
            borderPaint,
            textPaint
        )
        return headerBottom
    }

    private fun columnRect(
        startColumn: Int,
        endColumnExclusive: Int,
        top: Float,
        bottom: Float
    ): RectF {
        val left = MARGIN_X + colWidths.take(startColumn).sum()
        val width = colWidths.slice(startColumn until endColumnExclusive).sum()
        return RectF(left, top, left + width, bottom)
    }

    private fun drawHeaderCell(
        canvas: Canvas,
        rect: RectF,
        text: String,
        fillPaint: Paint,
        borderPaint: Paint,
        textPaint: Paint
    ) {
        canvas.drawRect(rect, fillPaint)
        canvas.drawRect(rect, borderPaint)
        drawCellText(canvas, text, rect, textPaint, alignCenter = true)
    }

    internal fun lineCellValues(calc: CalculatedLine): List<String> = listOf(
        calc.line.invoiceNumber.ifBlank { "-" },
        calc.line.description,
        formatQty(calc.line.quantity),
        formatWeight(calc.line.weightKg),
        calc.line.units.toString(),
        formatNum(calc.purchaseTotal),
        formatNum(calc.dtAmount),
        formatOptionalMoney(generalCostsFor(calc)),
        formatNum(calc.generalCosts),
        formatPct(calc.line.marginRate * 100.0),
        formatNum(calc.marginAmount),
        formatNum(calc.totalValue),
        formatNum(calc.pvr)
    )

    internal fun totalsText(calculatedLines: List<CalculatedLine>): String {
        val sumUnits = calculatedLines.sumOf { it.line.units }
        val sumCompra = sumMoney(calculatedLines.map { it.purchaseTotal })
        val sumDt = sumMoney(calculatedLines.map { it.dtAmount })
        val sumGerais = sumMoney(calculatedLines.map(::generalCostsFor))
        val sumPca = sumMoney(calculatedLines.map { it.generalCosts })
        val sumLucros = sumMoney(calculatedLines.map { it.marginAmount })
        val sumPvg = sumMoney(calculatedLines.map { it.totalValue })
        val generalTotal = if (sumGerais > 0.0) " | Gerais: ${formatNum(sumGerais)}" else ""
        return "TOTAIS | UNID: $sumUnits | Compra: ${formatNum(sumCompra)} | D.T: ${formatNum(sumDt)}" +
            "$generalTotal | P.C.A: ${formatNum(sumPca)} | Margem: ${formatNum(sumLucros)}" +
            " | P.V.G: ${formatNum(sumPvg)} | P.V.R: —"
    }

    private fun sumMoney(values: Iterable<Double>): Double =
        values.fold(BigDecimal.ZERO) { total, value ->
            val amount = if (value.isFinite()) {
                BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP)
            } else {
                BigDecimal.ZERO
            }
            total.add(amount)
        }.toDouble()

    private fun generalCostsFor(calc: CalculatedLine): Double =
        normalizedGeneralCost(calc.line.freight)

    private fun normalizedGeneralCost(value: Double): Double =
        if (value.isFinite() && value > 0.0) value else 0.0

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

        drawCellText(
            canvas,
            "EMPRESA: ${payload.entityName}",
            RectF(MARGIN_X, 103f, 370f, 119f),
            boldPaint
        )
        drawCellText(
            canvas,
            "NIF: ${payload.nif}",
            RectF(374f, 103f, 520f, 119f),
            boldPaint
        )
        drawCellText(
            canvas,
            "REF. FOLHA: ${payload.title}",
            RectF(524f, 103f, PAGE_WIDTH - MARGIN_X, 119f),
            boldPaint,
            alignRight = true
        )

        val contactInfo = if (payload.contacts.isNotBlank()) {
            "CONTACTOS: ${payload.contacts}"
        } else {
            "FOLHA #${payload.sheetId}"
        }
        drawCellText(
            canvas,
            contactInfo,
            RectF(MARGIN_X, 119f, PAGE_WIDTH - MARGIN_X - 70f, 141f),
            regularPaint
        )
        drawCellText(
            canvas,
            "PÁG. $pageNumber/$totalPages",
            RectF(PAGE_WIDTH - MARGIN_X - 70f, 119f, PAGE_WIDTH - MARGIN_X, 141f),
            regularPaint,
            alignRight = true
        )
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
        val fittedLines = text.split('\n').map { original ->
            var fitted = original
            if (paint.measureText(fitted) > maxWidth) {
                val ellipsis = "…"
                while (fitted.isNotEmpty() && paint.measureText(fitted + ellipsis) > maxWidth) {
                    fitted = fitted.dropLast(1)
                }
                fitted = if (fitted.isEmpty()) ellipsis else fitted + ellipsis
            }
            fitted
        }
        val lineHeight = paint.descent() - paint.ascent()
        val firstBaseline = rect.centerY() -
            (lineHeight * fittedLines.size) / 2f - paint.ascent()
        fittedLines.forEachIndexed { index, fitted ->
            val x = when {
                alignRight -> rect.right - padding - paint.measureText(fitted)
                alignCenter -> rect.left + (rect.width() - paint.measureText(fitted)) / 2f
                else -> rect.left + padding
            }
            canvas.drawText(fitted, x, firstBaseline + lineHeight * index, paint)
        }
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
        if (value.isFinite() && value > 0.0) formatQty(value) else ""

    private fun formatOptionalMoney(value: Double): String =
        if (value.isFinite() && value > 0.0) formatNum(value) else ""
}

