package com.monoinfinito.precofacil.export.pdf

import java.text.Normalizer
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object PdfFileNameBuilder {

    private val ptMonths = mapOf(
        1 to "JAN", 2 to "FEV", 3 to "MAR", 4 to "ABR",
        5 to "MAI", 6 to "JUN", 7 to "JUL", 8 to "AGO",
        9 to "SET", 10 to "OUT", 11 to "NOV", 12 to "DEZ"
    )

    fun build(
        prefixo: String = "Folha_de_Preco",
        nomeEntidade: String = "",
        data: LocalDate = LocalDate.now(ZoneId.of("Africa/Luanda")),
        maxEntityLength: Int = 24
    ): String {
        val cleanPrefix = sanitizeToken(prefixo.ifBlank { "Folha_de_Preco" }, maxLen = 30)
            .ifBlank { "Folha_de_Preco" }

        val cleanEntity = sanitizeToken(nomeEntidade.ifBlank { "ENTIDADE" }, maxLen = maxEntityLength)
            .uppercase(Locale.ROOT)
            .ifBlank { "ENTIDADE" }

        val mesAbrev = ptMonths[data.monthValue] ?: "MES"
        val mesDia = data.format(DateTimeFormatter.ofPattern("MM-dd"))

        return "${cleanPrefix}_${cleanEntity}_${mesAbrev}_${mesDia}.pdf"
    }

    private fun sanitizeToken(raw: String, maxLen: Int): String {
        val normalized = Normalizer.normalize(raw, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return normalized
            .replace(Regex("[^A-Za-z0-9]+"), "_")
            .trim('_')
            .take(maxLen)
            .trim('_')
    }
}
