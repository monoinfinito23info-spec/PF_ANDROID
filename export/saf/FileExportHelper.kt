package com.monoinfinito.precofacil.export.saf

interface ExportDestination {
    fun savePdfBytes(suggestedName: String, bytes: ByteArray): Result<String>
}

object FileExportHelper {
    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        return if (cleaned.isBlank()) "folha_calculo.pdf" else cleaned.ensureSuffix(".pdf")
    }
}
