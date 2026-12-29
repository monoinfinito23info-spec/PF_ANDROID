package com.monoinfinito.precofacil.export.saf

interface ExportDestination {
    fun savePdfBytes(suggestedName: String, bytes: ByteArray): Result<String>
}

object FileExportHelper {
    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("""[^A-Za-z0-9._-]"""), "_")
        val baseName = cleaned.ifBlank { "folha_calculo" }
        return if (baseName.lowercase().endsWith(".pdf")) baseName else "$baseName.pdf"
    }
}
