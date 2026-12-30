package com.monoinfinito.precofacil.licensing

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.monoinfinito.precofacil.core.licensing.DeviceFingerprintComponents
import com.monoinfinito.precofacil.core.licensing.DeviceFingerprintHash
import com.monoinfinito.precofacil.core.licensing.DeviceFingerprintProvider

class AndroidDeviceFingerprintProvider(context: Context) : DeviceFingerprintProvider {
    private val appContext = context.applicationContext

    override fun deviceHash(installUuid: String): String =
        DeviceFingerprintHash.create(
            components = DeviceFingerprintComponents(
                androidId = Settings.Secure.getString(
                    appContext.contentResolver,
                    Settings.Secure.ANDROID_ID
                ).orEmpty(),
                board = Build.BOARD.orEmpty(),
                brand = Build.BRAND.orEmpty(),
                device = Build.DEVICE.orEmpty(),
                model = Build.MODEL.orEmpty()
            ),
            installUuid = installUuid
        )
}
