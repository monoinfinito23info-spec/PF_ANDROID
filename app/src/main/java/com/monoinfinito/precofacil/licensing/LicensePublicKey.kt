package com.monoinfinito.precofacil.licensing

import android.util.Base64
import android.util.Log
import com.monoinfinito.precofacil.BuildConfig
import java.security.GeneralSecurityException
import java.security.KeyFactory
import java.security.PublicKey
import java.security.interfaces.RSAPublicKey
import java.security.spec.X509EncodedKeySpec

internal object LicensePublicKey {
    fun load(): PublicKey? {
        val encoded = BuildConfig.PF_LICENSE_PUBLIC_KEY.trim()
        if (encoded.isEmpty()) {
            Log.w(
                "LicensePublicKey",
                "PF_LICENSE_PUBLIC_KEY is not configured; activation will remain read-only."
            )
            return null
        }
        return try {
            val keyBytes = Base64.decode(encoded, Base64.DEFAULT)
            val key = KeyFactory.getInstance("RSA")
                .generatePublic(X509EncodedKeySpec(keyBytes))
            require(((key as? RSAPublicKey)?.modulus?.bitLength() ?: 0) >= 2048) {
                "The RSA verification key must be at least 2048 bits."
            }
            key
        } catch (error: IllegalArgumentException) {
            Log.w(
                "LicensePublicKey",
                "Configured license verification key is malformed; activation is disabled.",
                error
            )
            null
        } catch (error: GeneralSecurityException) {
            Log.w(
                "LicensePublicKey",
                "Configured license verification key could not be loaded; activation is disabled.",
                error
            )
            null
        }
    }
}
