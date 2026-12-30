package com.monoinfinito.precofacil.core.licensing

object LicenseValidator {
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private const val EXPIRY_WARNING_DAYS = 7L

    fun evaluate(
        payload: LicensePayload?,
        nowEpochMs: Long,
        lastSeenEpochMs: Long? = null,
        currentUserId: String? = null
    ): LicenseCheckResult {
        if (payload == null) {
            return LicenseCheckResult.ReadOnly(
                status = LicenseStatus.UNLICENSED,
                reason = "Não existe uma licença atribuída a este utilizador."
            )
        }

        if (lastSeenEpochMs != null && nowEpochMs < lastSeenEpochMs) {
            return readOnly(payload, "O relógio do dispositivo recuou; escrita suspensa por segurança.")
        }
        if (payload.licenseId.isBlank() || payload.entityId.isBlank() ||
            payload.entityName.isBlank() || payload.assignedUserId.isBlank() ||
            payload.seatLimit <= 0 || payload.graceDays < 0 ||
            payload.validFromEpochMs > payload.validUntilEpochMs
        ) {
            return readOnly(payload, "Os dados da licença são inválidos.")
        }
        if (currentUserId.isNullOrBlank()) {
            return readOnly(payload, "Não foi possível verificar a identidade do utilizador.")
        }
        if (payload.assignedUserId != currentUserId) {
            return readOnly(payload, "A licença não está atribuída a este utilizador.")
        }
        if (nowEpochMs < payload.validFromEpochMs) {
            return readOnly(payload, "A licença ainda não está válida.")
        }

        when (payload.status) {
            LicenseStatus.SUSPENDED ->
                return readOnly(payload, "A licença está suspensa.")
            LicenseStatus.REVOKED ->
                return readOnly(payload, "A licença foi revogada.")
            LicenseStatus.UNLICENSED ->
                return readOnly(payload, "Não existe uma licença ativa para este utilizador.")
            else -> Unit
        }

        val graceEndEpochMs = addGracePeriod(payload.validUntilEpochMs, payload.graceDays)
        val withinGrace = payload.graceDays > 0 &&
            nowEpochMs > payload.validUntilEpochMs &&
            nowEpochMs <= graceEndEpochMs
        val explicitlyInGrace = payload.status == LicenseStatus.GRACE_PERIOD &&
            nowEpochMs <= graceEndEpochMs

        if (nowEpochMs > payload.validUntilEpochMs && !withinGrace) {
            return readOnly(
                payload,
                "A licença expirou e o período de graça terminou.",
                status = LicenseStatus.EXPIRED
            )
        }
        if (payload.status == LicenseStatus.EXPIRED && !withinGrace) {
            return readOnly(payload, "A licença está expirada.", LicenseStatus.EXPIRED)
        }
        if (payload.role == UserRole.LEITURA) {
            return readOnly(
                payload,
                "O perfil LEITURA pode consultar histórico e exportar PDF, mas não pode alterar dados.",
                if (withinGrace || explicitlyInGrace) LicenseStatus.GRACE_PERIOD else payload.status
            )
        }

        if (withinGrace || explicitlyInGrace || payload.status == LicenseStatus.EXPIRED) {
            return LicenseCheckResult.Allowed(
                payload = payload.copy(status = LicenseStatus.GRACE_PERIOD),
                warning = "A licença está em período de graça."
            )
        }

        val remainingMs = payload.validUntilEpochMs - nowEpochMs
        val warning = if (remainingMs <= EXPIRY_WARNING_DAYS * MILLIS_PER_DAY) {
            "A licença expira em até 7 dias."
        } else {
            null
        }
        return LicenseCheckResult.Allowed(payload = payload, warning = warning)
    }

    private fun readOnly(
        payload: LicensePayload,
        reason: String,
        status: LicenseStatus = payload.status
    ) = LicenseCheckResult.ReadOnly(status = status, reason = reason, payload = payload)

    private fun addGracePeriod(validUntilEpochMs: Long, graceDays: Int): Long {
        val graceDurationMs = graceDays.toLong() * MILLIS_PER_DAY
        return if (validUntilEpochMs > Long.MAX_VALUE - graceDurationMs) {
            Long.MAX_VALUE
        } else {
            validUntilEpochMs + graceDurationMs
        }
    }
}
