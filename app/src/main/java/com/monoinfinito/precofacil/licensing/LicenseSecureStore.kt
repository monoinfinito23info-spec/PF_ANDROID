package com.monoinfinito.precofacil.licensing

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.monoinfinito.precofacil.core.licensing.DeviceActivationRecord
import com.monoinfinito.precofacil.core.licensing.DeviceActivationStatus
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID

class LicenseStorageUnavailableException(message: String, cause: Throwable? = null) :
    Exception(message, cause)

class LicenseSecureStore(context: Context) {
    private val appContext = context.applicationContext
    @Volatile
    private var failureMessage: String? = null
    private val preferences: SharedPreferences? = openEncryptedPreferences()
    private var transientInstallUuid: String? = null

    val isAvailable: Boolean
        get() = preferences != null && failureMessage == null

    val warning: String?
        get() = failureMessage

    fun getOrCreateInstallUuid(): String {
        val prefs = preferences ?: return transientUuid()
        return try {
            prefs.getString(KEY_INSTALL_UUID, null)
                ?.takeIf(String::isNotBlank)
                ?: UUID.randomUUID().toString().also { newUuid ->
                    if (!prefs.edit().putString(KEY_INSTALL_UUID, newUuid).commit()) {
                        throw LicenseStorageUnavailableException(
                            "Não foi possível persistir o identificador local da instalação."
                        )
                    }
                }
        } catch (error: SecurityException) {
            markUnavailable("O armazenamento cifrado local não está acessível.", error)
            transientUuid()
        } catch (error: IllegalStateException) {
            markUnavailable("O armazenamento cifrado local não está acessível.", error)
            transientUuid()
        } catch (error: LicenseStorageUnavailableException) {
            markUnavailable(error.message.orEmpty(), error)
            transientUuid()
        }
    }

    fun readActivation(): DeviceActivationRecord? {
        val prefs = preferences ?: return null
        return try {
            val hasAnyActivationField = listOf(
                KEY_REQUEST_CODE,
                KEY_ACTIVATION_KEY,
                KEY_ACTIVATED_AT,
                KEY_DEVICE_HASH,
                KEY_STATUS
            ).any(prefs::contains)
            if (!hasAnyActivationField) return null

            val requestCode = prefs.getString(KEY_REQUEST_CODE, null)
            val activationKey = prefs.getString(KEY_ACTIVATION_KEY, null)
            val activatedAt = if (prefs.contains(KEY_ACTIVATED_AT)) {
                prefs.getLong(KEY_ACTIVATED_AT, 0L)
            } else {
                null
            }
            val deviceHash = prefs.getString(KEY_DEVICE_HASH, null)
            val statusName = prefs.getString(KEY_STATUS, null)
            if (requestCode == null || activationKey == null || activatedAt == null ||
                deviceHash == null || statusName == null
            ) {
                markUnavailable("Os dados cifrados da licença estão incompletos.")
                return null
            }
            val status = try {
                DeviceActivationStatus.valueOf(statusName)
            } catch (error: IllegalArgumentException) {
                markUnavailable("O estado cifrado da licença é inválido.", error)
                return null
            }
            DeviceActivationRecord(
                requestCode = requestCode,
                activationKey = activationKey,
                activatedAtEpochMs = activatedAt,
                deviceHash = deviceHash,
                status = status
            )
        } catch (error: SecurityException) {
            markUnavailable("Não foi possível autenticar os dados cifrados da licença.", error)
            null
        } catch (error: IllegalStateException) {
            markUnavailable("Não foi possível ler os dados cifrados da licença.", error)
            null
        } catch (error: ClassCastException) {
            markUnavailable("O formato dos dados cifrados da licença é inválido.", error)
            null
        }
    }

    fun readLastSeenEpochMs(): Long? {
        val prefs = preferences ?: return null
        return try {
            if (prefs.contains(KEY_LAST_SEEN)) prefs.getLong(KEY_LAST_SEEN, 0L) else null
        } catch (error: SecurityException) {
            markUnavailable("Não foi possível ler o relógio de segurança cifrado.", error)
            null
        } catch (error: IllegalStateException) {
            markUnavailable("Não foi possível ler o relógio de segurança cifrado.", error)
            null
        } catch (error: ClassCastException) {
            markUnavailable("O relógio de segurança cifrado tem formato inválido.", error)
            null
        }
    }

    @Throws(LicenseStorageUnavailableException::class)
    fun saveActivation(record: DeviceActivationRecord, lastSeenEpochMs: Long) {
        val prefs = requirePreferences()
        try {
            val saved = prefs.edit()
                .putString(KEY_REQUEST_CODE, record.requestCode)
                .putString(KEY_ACTIVATION_KEY, record.activationKey)
                .putLong(KEY_ACTIVATED_AT, record.activatedAtEpochMs)
                .putString(KEY_DEVICE_HASH, record.deviceHash)
                .putString(KEY_STATUS, record.status.name)
                .putLong(KEY_LAST_SEEN, lastSeenEpochMs)
                .commit()
            if (!saved) {
                throw LicenseStorageUnavailableException(
                    "O Keystore não confirmou a gravação da licença."
                )
            }
        } catch (error: SecurityException) {
            markUnavailable("Não foi possível guardar a licença cifrada.", error)
            throw LicenseStorageUnavailableException(
                "Não foi possível guardar a licença cifrada.",
                error
            )
        } catch (error: IllegalStateException) {
            markUnavailable("Não foi possível guardar a licença cifrada.", error)
            throw LicenseStorageUnavailableException(
                "Não foi possível guardar a licença cifrada.",
                error
            )
        } catch (error: LicenseStorageUnavailableException) {
            markUnavailable(error.message.orEmpty(), error)
            throw error
        }
    }

    fun updateLastSeenEpochMs(epochMs: Long): Boolean {
        if (!isAvailable) return false
        val prefs = preferences ?: return false
        return try {
            val updated = prefs.edit().putLong(KEY_LAST_SEEN, epochMs).commit()
            if (!updated) markUnavailable("Não foi possível atualizar o relógio de segurança.")
            updated
        } catch (error: SecurityException) {
            markUnavailable("Não foi possível atualizar o relógio de segurança.", error)
            false
        } catch (error: IllegalStateException) {
            markUnavailable("Não foi possível atualizar o relógio de segurança.", error)
            false
        }
    }

    private fun openEncryptedPreferences(): SharedPreferences? {
        return try {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                PREFS_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (error: GeneralSecurityException) {
            markUnavailable("O Android Keystore não disponibilizou cifragem para a licença.", error)
            null
        } catch (error: IOException) {
            markUnavailable("Não foi possível abrir o armazenamento cifrado da licença.", error)
            null
        } catch (error: SecurityException) {
            markUnavailable("O Android Keystore recusou o armazenamento da licença.", error)
            null
        } catch (error: IllegalStateException) {
            markUnavailable("O Android Keystore não está num estado utilizável.", error)
            null
        }
    }

    private fun requirePreferences(): SharedPreferences =
        preferences?.takeIf { failureMessage == null }
            ?: throw LicenseStorageUnavailableException(
                failureMessage ?: "O armazenamento cifrado da licença não está disponível."
            )

    private fun transientUuid(): String =
        transientInstallUuid ?: UUID.randomUUID().toString().also { transientInstallUuid = it }

    private fun markUnavailable(message: String, error: Throwable? = null) {
        failureMessage = message
        if (error == null) {
            Log.w(TAG, "$message A ativação foi bloqueada; não existe fallback em texto limpo.")
        } else {
            Log.w(
                TAG,
                "$message A ativação foi bloqueada; não existe fallback em texto limpo.",
                error
            )
        }
    }

    private companion object {
        const val TAG = "LicenseSecureStore"
        const val PREFS_FILE = "pf_license_secure"
        const val KEY_INSTALL_UUID = "install_uuid"
        const val KEY_REQUEST_CODE = "request_code"
        const val KEY_ACTIVATION_KEY = "activation_key"
        const val KEY_ACTIVATED_AT = "activated_at_epoch_ms"
        const val KEY_DEVICE_HASH = "device_hash"
        const val KEY_STATUS = "status"
        const val KEY_LAST_SEEN = "last_seen_epoch_ms"
    }
}
