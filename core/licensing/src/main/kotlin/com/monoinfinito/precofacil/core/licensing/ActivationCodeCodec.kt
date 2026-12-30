package com.monoinfinito.precofacil.core.licensing

import java.nio.charset.StandardCharsets
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.Signature
import java.util.Locale

enum class ActivationCodeValidationResult {
    VALID,
    INVALID_KEY,
    DEVICE_MISMATCH,
    VERIFIER_UNAVAILABLE
}

object ActivationCodeCodec {
    const val APP_ID = "PRECO_FACIL"
    const val SCHEMA_VERSION = 1

    private const val REQUEST_CODE_PREFIX = "PF1"
    private const val SIGNATURE_ALGORITHM = "SHA256withRSA"
    private val requestCodePattern = Regex("^PF1(?:-[0-9A-F]{4}){4}$")
    private const val BASE64_URL_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    fun createRequestCode(deviceHash: String, userRef: String = ""): String =
        createRequestCode(APP_ID, SCHEMA_VERSION, deviceHash, userRef)

    fun createRequestCode(
        appId: String,
        schemaVersion: Int,
        deviceHash: String,
        userRef: String = ""
    ): String {
        require(appId.isNotBlank()) { "appId must not be blank." }
        require(schemaVersion > 0) { "schemaVersion must be positive." }
        require(deviceHash.isNotBlank()) { "deviceHash must not be blank." }
        val fields = listOf(
            appId.trim().uppercase(Locale.ROOT),
            schemaVersion.toString(),
            deviceHash.trim().uppercase(Locale.ROOT),
            userRef.trim().uppercase(Locale.ROOT)
        )
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical(fields).toByteArray(StandardCharsets.UTF_8))
        val code = digest.take(8).joinToString("") { byte ->
            "%02X".format(Locale.ROOT, byte.toInt() and 0xFF)
        }
        return "$REQUEST_CODE_PREFIX-${code.chunked(4).joinToString("-")}"
    }

    fun createActivationKey(requestCode: String, privateKey: PrivateKey): String {
        require(isValidRequestCode(requestCode)) { "requestCode has an invalid format." }
        val signatureBytes = try {
            Signature.getInstance(SIGNATURE_ALGORITHM).run {
                initSign(privateKey)
                update(signedPayload(requestCode))
                sign()
            }
        } catch (error: GeneralSecurityException) {
            throw IllegalArgumentException("The private signing key is not usable.", error)
        }
        val signature = encodeBase64Url(signatureBytes)
        return "$requestCode.$signature.${checksum(requestCode, signature)}"
    }

    fun validateActivationKey(
        activationKey: String,
        expectedRequestCode: String,
        publicKey: PublicKey
    ): ActivationCodeValidationResult {
        if (!isValidRequestCode(expectedRequestCode)) {
            return ActivationCodeValidationResult.INVALID_KEY
        }
        val parts = activationKey.trim().split('.')
        if (parts.size != 3 || !isValidRequestCode(parts[0])) {
            return ActivationCodeValidationResult.INVALID_KEY
        }
        val requestCode = parts[0]
        if (requestCode != expectedRequestCode) {
            return ActivationCodeValidationResult.DEVICE_MISMATCH
        }
        val signatureText = parts[1]
        if (parts[2] != checksum(requestCode, signatureText)) {
            return ActivationCodeValidationResult.INVALID_KEY
        }
        val signatureBytes = decodeBase64Url(signatureText)
            ?: return ActivationCodeValidationResult.INVALID_KEY
        if (signatureBytes.isEmpty() || publicKey.algorithm != "RSA") {
            return ActivationCodeValidationResult.INVALID_KEY
        }
        return try {
            val verified = Signature.getInstance(SIGNATURE_ALGORITHM).run {
                initVerify(publicKey)
                update(signedPayload(requestCode))
                verify(signatureBytes)
            }
            if (verified) {
                ActivationCodeValidationResult.VALID
            } else {
                ActivationCodeValidationResult.INVALID_KEY
            }
        } catch (_: GeneralSecurityException) {
            ActivationCodeValidationResult.VERIFIER_UNAVAILABLE
        }
    }

    fun isValidRequestCode(value: String): Boolean = requestCodePattern.matches(value)

    private fun signedPayload(requestCode: String): ByteArray =
        canonical(
            listOf(
                APP_ID,
                SCHEMA_VERSION.toString(),
                requestCode
            )
        ).toByteArray(StandardCharsets.UTF_8)

    private fun canonical(fields: List<String>): String =
        fields.joinToString(separator = "") { "${it.length}:$it" }

    private fun checksum(requestCode: String, signature: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$requestCode.$signature".toByteArray(StandardCharsets.UTF_8))
        return digest.take(2).joinToString("") { byte ->
            "%02X".format(Locale.ROOT, byte.toInt() and 0xFF)
        }
    }

    private fun encodeBase64Url(bytes: ByteArray): String {
        val output = StringBuilder((bytes.size * 4 + 2) / 3)
        var buffer = 0
        var bitCount = 0
        bytes.forEach { byte ->
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bitCount += 8
            while (bitCount >= 6) {
                bitCount -= 6
                output.append(BASE64_URL_ALPHABET[(buffer shr bitCount) and 0x3F])
                buffer = buffer and ((1 shl bitCount) - 1)
            }
        }
        if (bitCount > 0) {
            output.append(BASE64_URL_ALPHABET[(buffer shl (6 - bitCount)) and 0x3F])
        }
        return output.toString()
    }

    private fun decodeBase64Url(value: String): ByteArray? {
        if (value.isEmpty() || value.length % 4 == 1) return null
        val output = ArrayList<Byte>(value.length * 3 / 4)
        var buffer = 0
        var bitCount = 0
        value.forEach { character ->
            val digit = BASE64_URL_ALPHABET.indexOf(character)
            if (digit < 0) return null
            buffer = (buffer shl 6) or digit
            bitCount += 6
            if (bitCount >= 8) {
                bitCount -= 8
                output.add(((buffer shr bitCount) and 0xFF).toByte())
                buffer = buffer and ((1 shl bitCount) - 1)
            }
        }
        if (bitCount > 0 && (buffer and ((1 shl bitCount) - 1)) != 0) return null
        return output.toByteArray()
    }
}
