package com.monoinfinito.precofacil.core.licensing

import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

class ActivationCodeCodecTest {
    @Test
    fun requestCodeForSameDeviceIsDeterministic() {
        val deviceHash = DeviceFingerprintHash.create(
            components = DeviceFingerprintComponents(
                androidId = "android-id",
                board = "board",
                brand = "brand",
                device = "device",
                model = "model"
            ),
            installUuid = "install-uuid"
        )

        assertEquals(
            ActivationCodeCodec.createRequestCode(deviceHash),
            ActivationCodeCodec.createRequestCode(deviceHash)
        )
    }

    @Test
    fun keyForOneDeviceIsRejectedForAnotherDevice() {
        val pair = newSigningKey()
        val firstDeviceHash = deviceHash("install-one")
        val secondDeviceHash = deviceHash("install-two")
        val firstRequestCode = ActivationCodeCodec.createRequestCode(firstDeviceHash)
        val secondRequestCode = ActivationCodeCodec.createRequestCode(secondDeviceHash)
        val key = ActivationCodeCodec.createActivationKey(firstRequestCode, pair.private)

        assertEquals(
            ActivationCodeValidationResult.DEVICE_MISMATCH,
            ActivationCodeCodec.validateActivationKey(key, secondRequestCode, pair.public)
        )
    }

    @Test
    fun oneChangedSignatureByteIsRejectedEvenWithUpdatedChecksum() {
        val pair = newSigningKey()
        val requestCode = ActivationCodeCodec.createRequestCode(deviceHash("install-one"))
        val activationKey = ActivationCodeCodec.createActivationKey(requestCode, pair.private)
        val tamperedKey = tamperSignatureByteAndRecomputeChecksum(activationKey)

        assertEquals(
            ActivationCodeValidationResult.INVALID_KEY,
            ActivationCodeCodec.validateActivationKey(tamperedKey, requestCode, pair.public)
        )
    }

    private fun deviceHash(installUuid: String) = DeviceFingerprintHash.create(
        components = DeviceFingerprintComponents(
            androidId = "android-id",
            board = "board",
            brand = "brand",
            device = "device",
            model = "model"
        ),
        installUuid = installUuid
    )

    private fun newSigningKey(): KeyPair =
        KeyPairGenerator.getInstance("RSA").run {
            initialize(2048)
            generateKeyPair()
        }

    private fun tamperSignatureByteAndRecomputeChecksum(activationKey: String): String {
        val parts = activationKey.split('.')
        val signatureBytes = Base64.getUrlDecoder().decode(parts[1])
        signatureBytes[0] = (signatureBytes[0].toInt() xor 1).toByte()
        val signature = Base64.getUrlEncoder().withoutPadding().encodeToString(signatureBytes)
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${parts[0]}.$signature".toByteArray(Charsets.UTF_8))
        val checksum = digest.take(2).joinToString("") { byte ->
            "%02X".format(Locale.ROOT, byte.toInt() and 0xFF)
        }
        return "${parts[0]}.$signature.$checksum"
    }
}
