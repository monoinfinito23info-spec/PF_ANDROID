package com.monoinfinito.precofacil

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.res.stringResource
import com.monoinfinito.precofacil.data.db.AppDatabase
import com.monoinfinito.precofacil.data.prefs.UserPrefs
import com.monoinfinito.precofacil.data.repository.RoomPrecoFacilRepository
import com.monoinfinito.precofacil.navigation.AppNavHost
import com.monoinfinito.precofacil.theme.PrecoFacilTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = AppDatabase.getInstance(applicationContext)
        val repository = RoomPrecoFacilRepository(database)
        val userPrefs = UserPrefs(applicationContext)

        setContent {
            PrecoFacilTheme {
                AppNavHost(
                    brandTitle = stringResource(R.string.app_name),
                    brandSlogan = stringResource(R.string.brand_slogan),
                    repository = repository,
                    userPrefs = userPrefs
                )
            }
        }
    }
}
