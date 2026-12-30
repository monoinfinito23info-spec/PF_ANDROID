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

enum class DeviceActivationStatus {
    ACTIVE,
    READ_ONLY_UNLICENSED,
    READ_ONLY_DEVICE_MISMATCH
}

data class DeviceActivationRecord(
    val requestCode: String,
    val activationKey: String,
    val activatedAtEpochMs: Long,
    val deviceHash: String,
    val status: DeviceActivationStatus
)

data class DeviceActivationUiState(
    val requestCode: String,
    val status: DeviceActivationStatus,
    val activatedAtEpochMs: Long? = null,
    val message: String? = null,
    val storageAvailable: Boolean = true,
    val verificationKeyConfigured: Boolean = true
)

enum class ActivationAttemptResult {
    ACTIVATED,
    INVALID_KEY,
    DEVICE_MISMATCH,
    STORAGE_UNAVAILABLE,
    VERIFIER_UNAVAILABLE,
    CLOCK_ROLLBACK,
    ALREADY_ACTIVE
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
