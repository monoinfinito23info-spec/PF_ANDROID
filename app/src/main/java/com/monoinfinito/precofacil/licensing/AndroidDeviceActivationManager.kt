package com.monoinfinito.precofacil.licensing

import com.monoinfinito.precofacil.core.licensing.ActivationAttemptResult
import com.monoinfinito.precofacil.core.licensing.ActivationCodeCodec
import com.monoinfinito.precofacil.core.licensing.ActivationCodeValidationResult
import com.monoinfinito.precofacil.core.licensing.DeviceActivationRecord
import com.monoinfinito.precofacil.core.licensing.DeviceActivationStatus
import com.monoinfinito.precofacil.core.licensing.DeviceActivationUiState
import com.monoinfinito.precofacil.core.licensing.LicenseCheckResult
import com.monoinfinito.precofacil.core.licensing.LicenseMode
import com.monoinfinito.precofacil.core.licensing.LicensePayload
import com.monoinfinito.precofacil.core.licensing.LicenseStatus
import com.monoinfinito.precofacil.core.licensing.LicenseValidator
import com.monoinfinito.precofacil.core.licensing.UserRole
import android.content.Context
import java.security.PublicKey

data class DeviceLicenseSnapshot(
    val activation: DeviceActivationUiState,
    val licenseCheckResult: LicenseCheckResult
)

class AndroidDeviceActivationManager(context: Context) {
    private val store = LicenseSecureStore(context)
    private val deviceHash = AndroidDeviceFingerprintProvider(context)
        .deviceHash(store.getOrCreateInstallUuid())
    private val requestCode = ActivationCodeCodec.createRequestCode(deviceHash)
    private val publicKey: PublicKey? = LicensePublicKey.load()

    fun snapshot(): DeviceLicenseSnapshot {
        val record = store.readActivation()
        if (!store.isAvailable) {
            return readOnlySnapshot(
                status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
                reason = store.warning
                    ?: "O armazenamento seguro da licença não está disponível."
            )
        }
        if (record == null) {
            return readOnlySnapshot(
                status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
                reason = "Este dispositivo ainda não tem uma licença ativada."
            )
        }
        if (record.deviceHash != deviceHash || record.requestCode != requestCode) {
            return readOnlySnapshot(
                status = DeviceActivationStatus.READ_ONLY_DEVICE_MISMATCH,
                reason = "DEVICE_MISMATCH: esta ativação pertence a outro dispositivo. Contacte a empresa para obter uma nova chave."
            )
        }
        if (record.status != DeviceActivationStatus.ACTIVE) {
            return readOnlySnapshot(
                status = record.status,
                reason = "A ativação não está ativa neste dispositivo."
            )
        }
        val verifier = publicKey ?: return readOnlySnapshot(
            status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
            reason = "A chave pública de verificação da empresa não está configurada."
        )

        when (
            ActivationCodeCodec.validateActivationKey(
                activationKey = record.activationKey,
                expectedRequestCode = requestCode,
                publicKey = verifier
            )
        ) {
            ActivationCodeValidationResult.DEVICE_MISMATCH ->
                return readOnlySnapshot(
                    status = DeviceActivationStatus.READ_ONLY_DEVICE_MISMATCH,
                    reason = "DEVICE_MISMATCH: a chave foi emitida para outro dispositivo."
                )
            ActivationCodeValidationResult.INVALID_KEY ->
                return readOnlySnapshot(
                    status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
                    reason = "A assinatura da licença armazenada não é válida."
                )
            ActivationCodeValidationResult.VERIFIER_UNAVAILABLE ->
                return readOnlySnapshot(
                    status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
                    reason = "A verificação criptográfica da licença não está disponível."
                )
            ActivationCodeValidationResult.VALID -> Unit
        }

        val payload = LicensePayload(
            licenseId = record.requestCode,
            entityId = record.deviceHash,
            entityName = "Preço Fácil — dispositivo ativado",
            seatLimit = 1,
            assignedUserId = deviceHash,
            role = UserRole.OPERADOR,
            validFromEpochMs = record.activatedAtEpochMs,
            validUntilEpochMs = Long.MAX_VALUE,
            graceDays = 0,
            mode = LicenseMode.OFFLINE_SIGNED,
            status = LicenseStatus.ACTIVE
        )
        val now = System.currentTimeMillis()
        val licenseResult = LicenseValidator.evaluate(
            payload = payload,
            nowEpochMs = now,
            lastSeenEpochMs = store.readLastSeenEpochMs(),
            currentUserId = deviceHash
        )
        if (licenseResult is LicenseCheckResult.ReadOnly) {
            return DeviceLicenseSnapshot(
                activation = DeviceActivationUiState(
                    requestCode = requestCode,
                    status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
                    activatedAtEpochMs = record.activatedAtEpochMs,
                    message = licenseResult.reason
                ),
                licenseCheckResult = licenseResult
            )
        }
        if (!store.updateLastSeenEpochMs(now)) {
            return readOnlySnapshot(
                status = DeviceActivationStatus.READ_ONLY_UNLICENSED,
                reason = store.warning
                    ?: "Não foi possível atualizar o relógio seguro da licença."
            )
        }
        return DeviceLicenseSnapshot(
            activation = DeviceActivationUiState(
                requestCode = requestCode,
                status = DeviceActivationStatus.ACTIVE,
                activatedAtEpochMs = record.activatedAtEpochMs
            ),
            licenseCheckResult = licenseResult
        )
    }

    fun activate(activationKey: String): ActivationAttemptResult {
        if (!store.isAvailable) return ActivationAttemptResult.STORAGE_UNAVAILABLE
        if (publicKey == null) return ActivationAttemptResult.VERIFIER_UNAVAILABLE
        if (snapshot().activation.status == DeviceActivationStatus.ACTIVE) {
            return ActivationAttemptResult.ALREADY_ACTIVE
        }
        val now = System.currentTimeMillis()
        val lastSeen = store.readLastSeenEpochMs()
        if (!store.isAvailable) return ActivationAttemptResult.STORAGE_UNAVAILABLE
        if (lastSeen != null && now < lastSeen) {
            return ActivationAttemptResult.CLOCK_ROLLBACK
        }

        when (
            ActivationCodeCodec.validateActivationKey(
                activationKey = activationKey,
                expectedRequestCode = requestCode,
                publicKey = publicKey
            )
        ) {
            ActivationCodeValidationResult.INVALID_KEY ->
                return ActivationAttemptResult.INVALID_KEY
            ActivationCodeValidationResult.DEVICE_MISMATCH ->
                return ActivationAttemptResult.DEVICE_MISMATCH
            ActivationCodeValidationResult.VERIFIER_UNAVAILABLE ->
                return ActivationAttemptResult.VERIFIER_UNAVAILABLE
            ActivationCodeValidationResult.VALID -> Unit
        }

        return try {
            store.saveActivation(
                record = DeviceActivationRecord(
                    requestCode = requestCode,
                    activationKey = activationKey.trim(),
                    activatedAtEpochMs = now,
                    deviceHash = deviceHash,
                    status = DeviceActivationStatus.ACTIVE
                ),
                lastSeenEpochMs = now
            )
            ActivationAttemptResult.ACTIVATED
        } catch (_: LicenseStorageUnavailableException) {
            ActivationAttemptResult.STORAGE_UNAVAILABLE
        }
    }

    private fun readOnlySnapshot(
        status: DeviceActivationStatus,
        reason: String
    ) = DeviceLicenseSnapshot(
        activation = DeviceActivationUiState(
            requestCode = requestCode,
            status = status,
            message = reason,
            storageAvailable = store.isAvailable,
            verificationKeyConfigured = publicKey != null
        ),
        licenseCheckResult = LicenseCheckResult.ReadOnly(
            status = LicenseStatus.UNLICENSED,
            reason = reason
        )
    )
}
