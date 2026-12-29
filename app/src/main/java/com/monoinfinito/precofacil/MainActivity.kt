package com.monoinfinito.precofacil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.res.stringResource
import com.monoinfinito.precofacil.navigation.AppNavHost
import com.monoinfinito.precofacil.theme.PrecoFacilTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PrecoFacilTheme {
                AppNavHost(
                    brandTitle = stringResource(R.string.app_name),
                    brandSlogan = stringResource(R.string.brand_slogan)
                )
            }
        }
    }
}
