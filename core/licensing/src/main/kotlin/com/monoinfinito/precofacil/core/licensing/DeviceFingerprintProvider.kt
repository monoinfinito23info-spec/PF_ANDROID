package com.monoinfinito.precofacil.core.licensing

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Locale

fun interface DeviceFingerprintProvider {
    fun deviceHash(installUuid: String): String
}

data class DeviceFingerprintComponents(
    val androidId: String,
    val board: String,
    val brand: String,
    val device: String,
    val model: String
)

object DeviceFingerprintHash {
    fun create(
        components: DeviceFingerprintComponents,
        installUuid: String
    ): String {
        require(installUuid.isNotBlank()) { "installUuid must not be blank." }
        val fields = listOf(
            components.androidId,
            components.board,
            components.brand,
            components.device,
            components.model,
            installUuid
        ).map { it.trim().uppercase(Locale.ROOT) }
        val canonical = fields.joinToString(separator = "") { "${it.length}:$it" }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(StandardCharsets.UTF_8))
        val shortHash = digest.take(8).joinToString("") { byte ->
            "%02X".format(Locale.ROOT, byte.toInt() and 0xFF)
        }
        return "PF1-${shortHash.chunked(4).joinToString("-")}"
    }
}
