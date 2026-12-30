package com.monoinfinito.precofacil.licensegenerator

import com.monoinfinito.precofacil.core.licensing.ActivationCodeCodec
import com.monoinfinito.precofacil.core.licensing.ActivationCodeValidationResult
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.util.Base64
import java.security.spec.X509EncodedKeySpec
import kotlin.test.Test
import kotlin.test.assertEquals

class LicenseGeneratorTest {
    private val requestCode = "PF1-91A2-BC34-D567-EF80"

    @Test
    fun sameRequestCodeProducesSameActivationKey() {
        val pair = newSigningKey()
        val secret = encodePrivateKey(pair)

        val first = LicenseGenerator.generate(requestCode, secret)
        val second = LicenseGenerator.generate(requestCode, secret)

        assertEquals(first.activationKey, second.activationKey)
    }

    @Test
    fun changedRequestCodeIsRejectedAsDeviceMismatch() {
        val pair = newSigningKey()
        val generated = LicenseGenerator.generate(requestCode, encodePrivateKey(pair))
        val changedRequestCode = requestCode.dropLast(1) +
            if (requestCode.last() == '0') "1" else "0"

        assertEquals(
            ActivationCodeValidationResult.DEVICE_MISMATCH,
            ActivationCodeCodec.validateActivationKey(
                generated.activationKey,
                changedRequestCode,
                publicKeyFrom(generated)
            )
        )
    }

    @Test
    fun changedActivationKeyCharacterIsRejected() {
        val pair = newSigningKey()
        val generated = LicenseGenerator.generate(requestCode, encodePrivateKey(pair))
        val signatureStart = generated.activationKey.indexOf('.') + 1
        val changedCharacter = if (generated.activationKey[signatureStart] == 'A') 'B' else 'A'
        val changedKey = generated.activationKey.replaceRange(
            signatureStart,
            signatureStart + 1,
            changedCharacter.toString()
        )

        assertEquals(
            ActivationCodeValidationResult.INVALID_KEY,
            ActivationCodeCodec.validateActivationKey(
                changedKey,
                requestCode,
                publicKeyFrom(generated)
            )
        )
    }

    @Test
    fun generatedKeyPassesAppCodecValidation() {
        val pair = newSigningKey()
        val generated = LicenseGenerator.generate(requestCode, encodePrivateKey(pair))

        assertEquals(
            ActivationCodeValidationResult.VALID,
            ActivationCodeCodec.validateActivationKey(
                generated.activationKey,
                requestCode,
                publicKeyFrom(generated)
            )
        )
    }

    private fun publicKeyFrom(generated: GeneratedLicense) =
        KeyFactory.getInstance("RSA").generatePublic(
            X509EncodedKeySpec(
                Base64.getDecoder().decode(generated.verificationPublicKeyBase64)
            )
        )

    private fun newSigningKey(): KeyPair =
        KeyPairGenerator.getInstance("RSA").run {
            initialize(2048)
            generateKeyPair()
        }

    private fun encodePrivateKey(pair: KeyPair): String =
        Base64.getEncoder().encodeToString(pair.private.encoded)
}
