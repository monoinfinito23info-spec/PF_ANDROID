package com.monoinfinito.precofacil.core.licensing

enum class LicenseStatus {
    ACTIVE,
    GRACE_PERIOD,
    EXPIRED,
    SUSPENDED,
    REVOKED,
    UNLICENSED
}

enum class UserRole {
    ADMIN,
    OPERADOR,
    LEITURA
}

enum class LicenseMode {
    OFFLINE_SIGNED,
    ONLINE_LEASE
}

data class LicensePayload(
    val licenseId: String,
    val entityId: String,
    val entityName: String,
    val seatLimit: Int,
    val assignedUserId: String,
    val role: UserRole,
    val validFromEpochMs: Long,
    val validUntilEpochMs: Long,
    val graceDays: Int,
    val mode: LicenseMode,
    val status: LicenseStatus
)

sealed class LicenseCheckResult {
    data class Allowed(
        val payload: LicensePayload,
        val warning: String? = null
    ) : LicenseCheckResult()

    data class ReadOnly(
        val status: LicenseStatus,
        val reason: String,
        val payload: LicensePayload? = null
    ) : LicenseCheckResult()
}
