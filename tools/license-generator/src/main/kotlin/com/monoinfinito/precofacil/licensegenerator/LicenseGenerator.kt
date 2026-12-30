package com.monoinfinito.precofacil.licensegenerator

import com.monoinfinito.precofacil.core.licensing.ActivationCodeCodec
import com.monoinfinito.precofacil.core.licensing.ActivationCodeValidationResult
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.interfaces.RSAPrivateCrtKey
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.util.Base64

data class GeneratedLicense(
    val activationKey: String,
    val verificationPublicKeyBase64: String
)

object LicenseGenerator {
    fun generate(requestCode: String, masterSecretBase64: String): GeneratedLicense {
        require(ActivationCodeCodec.isValidRequestCode(requestCode)) {
            "The request code must match PF1-XXXX-XXXX-XXXX-XXXX."
        }
        val privateKey = parsePrivateKey(masterSecretBase64)
        val rsaPrivateKey = privateKey as? RSAPrivateCrtKey
            ?: throw IllegalArgumentException("The master key must be an RSA PKCS#8 private key.")
        require(rsaPrivateKey.modulus.bitLength() >= 2048) {
            "The RSA master key must be at least 2048 bits."
        }
        val publicKey = KeyFactory.getInstance("RSA").generatePublic(
            RSAPublicKeySpec(rsaPrivateKey.modulus, rsaPrivateKey.publicExponent)
        )
        val activationKey = ActivationCodeCodec.createActivationKey(requestCode, privateKey)
        check(
            ActivationCodeCodec.validateActivationKey(
                activationKey = activationKey,
                expectedRequestCode = requestCode,
                publicKey = publicKey
            ) == ActivationCodeValidationResult.VALID
        ) {
            "Generated activation key failed its own public-key verification."
        }
        return GeneratedLicense(
            activationKey = activationKey,
            verificationPublicKeyBase64 = Base64.getEncoder().encodeToString(publicKey.encoded)
        )
    }

    private fun parsePrivateKey(secret: String): PrivateKey {
        val encoded = try {
            Base64.getDecoder().decode(secret.trim())
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException(
                "PF_LICENSE_MASTER_SECRET must be Base64-encoded RSA PKCS#8.",
                error
            )
        }
        return KeyFactory.getInstance("RSA")
            .generatePrivate(PKCS8EncodedKeySpec(encoded))
    }
}
