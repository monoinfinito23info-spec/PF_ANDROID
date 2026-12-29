package com.monoinfinito.precofacil.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.monoinfinito.precofacil.core.constants.PricingConstants
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "preco_facil_prefs"
)

data class EntityPreferences(
    val entityName: String = PricingConstants.DEFAULT_ENTITY_NAME,
    val nif: String = PricingConstants.DEFAULT_NIF,
    val contacts: String = "",
    val slogan: String = "Precisão na margem, clareza na folha",
    val defaultExchangeRate: Double = 1.0,
    val defaultMarginRate: Double = 0.25
)

class UserPrefs(private val context: Context) {
    private object Keys {
        val ENTITY_NAME = stringPreferencesKey("entity_name")
        val NIF = stringPreferencesKey("nif")
        val CONTACTS = stringPreferencesKey("contacts")
        val SLOGAN = stringPreferencesKey("slogan")
        val DEFAULT_EXCHANGE = doublePreferencesKey("default_exchange_rate")
        val DEFAULT_MARGIN = doublePreferencesKey("default_margin_rate")
    }

    val preferencesFlow: Flow<EntityPreferences> = context.userPrefsDataStore.data.map { prefs ->
        EntityPreferences(
            entityName = prefs[Keys.ENTITY_NAME] ?: PricingConstants.DEFAULT_ENTITY_NAME,
            nif = prefs[Keys.NIF] ?: PricingConstants.DEFAULT_NIF,
            contacts = prefs[Keys.CONTACTS].orEmpty(),
            slogan = prefs[Keys.SLOGAN] ?: "Precisão na margem, clareza na folha",
            defaultExchangeRate = prefs[Keys.DEFAULT_EXCHANGE] ?: 1.0,
            defaultMarginRate = prefs[Keys.DEFAULT_MARGIN] ?: 0.25
        )
    }

    suspend fun saveEntityPrefs(
        entityName: String,
        nif: String,
        contacts: String,
        slogan: String,
        defaultExchangeRate: Double,
        defaultMarginRate: Double
    ) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.ENTITY_NAME] = entityName.trim()
            prefs[Keys.NIF] = nif.trim()
            prefs[Keys.CONTACTS] = contacts.trim()
            prefs[Keys.SLOGAN] = slogan.trim()
            if (defaultExchangeRate.isFinite() && defaultExchangeRate > 0.0) {
                prefs[Keys.DEFAULT_EXCHANGE] = defaultExchangeRate
            }
            if (defaultMarginRate.isFinite() && defaultMarginRate in 0.0..0.99) {
                prefs[Keys.DEFAULT_MARGIN] = defaultMarginRate
            }
        }
    }
}
