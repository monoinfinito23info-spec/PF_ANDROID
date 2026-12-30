package com.monoinfinito.precofacil.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    val defaultFirstMarginRate: Double = PricingConstants.DEFAULT_MARGIN_RATE,
    val defaultSecondMarginRate: Double = PricingConstants.DEFAULT_SECOND_MARGIN_RATE,
    val themeModeKey: String = "SOFT_LIGHT",
    val contrasteSuave: Boolean = true,
    val pdfFileNamePrefix: String = "folha_preco_facil"
)

object MarginDefaults {
    const val FIRST_MARGIN_DEFAULT: Double = PricingConstants.DEFAULT_MARGIN_RATE
    const val SECOND_MARGIN_DEFAULT: Double = PricingConstants.DEFAULT_SECOND_MARGIN_RATE
    const val SECOND_MARGIN_OPTIONAL: Double = PricingConstants.OPTIONAL_SECOND_MARGIN_RATE

    fun isAllowedSecondMargin(rate: Double): Boolean =
        rate.isFinite() &&
            (kotlin.math.abs(rate - SECOND_MARGIN_DEFAULT) < 1e-6 ||
                kotlin.math.abs(rate - SECOND_MARGIN_OPTIONAL) < 1e-6)
}

class UserPrefs(private val context: Context) {
    private object Keys {
        val ENTITY_NAME = stringPreferencesKey("entity_name")
        val NIF = stringPreferencesKey("nif")
        val CONTACTS = stringPreferencesKey("contacts")
        val SLOGAN = stringPreferencesKey("slogan")
        val DEFAULT_EXCHANGE = doublePreferencesKey("default_exchange_rate")
        val DEFAULT_FIRST_MARGIN = doublePreferencesKey("default_margin_rate")
        val DEFAULT_SECOND_MARGIN = doublePreferencesKey("default_second_margin_rate")
        val THEME_MODE = stringPreferencesKey("theme_mode_key")
        val SOFT_CONTRAST = booleanPreferencesKey("soft_contrast")
        val PDF_FILE_NAME_PREFIX = stringPreferencesKey("pdf_file_name_prefix")
    }

    val preferencesFlow: Flow<EntityPreferences> = context.userPrefsDataStore.data.map { prefs ->
        EntityPreferences(
            entityName = prefs[Keys.ENTITY_NAME] ?: PricingConstants.DEFAULT_ENTITY_NAME,
            nif = prefs[Keys.NIF] ?: PricingConstants.DEFAULT_NIF,
            contacts = prefs[Keys.CONTACTS].orEmpty(),
            slogan = prefs[Keys.SLOGAN] ?: "Precisão na margem, clareza na folha",
            defaultExchangeRate = prefs[Keys.DEFAULT_EXCHANGE] ?: 1.0,
            defaultFirstMarginRate = prefs[Keys.DEFAULT_FIRST_MARGIN]
                ?: PricingConstants.DEFAULT_MARGIN_RATE,
            defaultSecondMarginRate = prefs[Keys.DEFAULT_SECOND_MARGIN]
                ?.takeIf(MarginDefaults::isAllowedSecondMargin)
                ?: PricingConstants.DEFAULT_SECOND_MARGIN_RATE,
            themeModeKey = prefs[Keys.THEME_MODE]?.takeIf {
                it in setOf("SYSTEM", "SOFT_LIGHT", "SOFT_DARK", "NIGHT_AMBER")
            } ?: "SOFT_LIGHT",
            contrasteSuave = prefs[Keys.SOFT_CONTRAST] ?: true,
            pdfFileNamePrefix = prefs[Keys.PDF_FILE_NAME_PREFIX]
                ?.trim()
                ?.takeIf(String::isNotEmpty)
                ?: "folha_preco_facil"
        )
    }

    suspend fun saveAppSettings(
        themeModeKey: String,
        contrasteSuave: Boolean,
        pdfFileNamePrefix: String
    ) {
        val validTheme = themeModeKey.takeIf {
            it in setOf("SYSTEM", "SOFT_LIGHT", "SOFT_DARK", "NIGHT_AMBER")
        } ?: "SOFT_LIGHT"
        val validPrefix = pdfFileNamePrefix.trim().ifBlank { "folha_preco_facil" }
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = validTheme
            prefs[Keys.SOFT_CONTRAST] = contrasteSuave
            prefs[Keys.PDF_FILE_NAME_PREFIX] = validPrefix
        }
    }

    suspend fun saveEntityPrefs(preferences: EntityPreferences) {
        context.userPrefsDataStore.edit { prefs ->
            prefs[Keys.ENTITY_NAME] = preferences.entityName.trim()
            prefs[Keys.NIF] = preferences.nif.trim()
            prefs[Keys.CONTACTS] = preferences.contacts.trim()
            prefs[Keys.SLOGAN] = preferences.slogan.trim()
            if (preferences.defaultExchangeRate.isFinite() && preferences.defaultExchangeRate > 0.0) {
                prefs[Keys.DEFAULT_EXCHANGE] = preferences.defaultExchangeRate
            }
            if (preferences.defaultFirstMarginRate.isFinite() &&
                preferences.defaultFirstMarginRate in 0.0..0.99
            ) {
                prefs[Keys.DEFAULT_FIRST_MARGIN] = preferences.defaultFirstMarginRate
            }
            if (MarginDefaults.isAllowedSecondMargin(preferences.defaultSecondMarginRate)) {
                prefs[Keys.DEFAULT_SECOND_MARGIN] = preferences.defaultSecondMarginRate
            }
        }
    }
}
