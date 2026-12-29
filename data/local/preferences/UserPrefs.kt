package com.monoinfinito.precofacil.data.local.preferences

data class UserPreferencesState(
    val entityName: String = "MONO INFINITO LDA",
    val nif: String = "5002755890",
    val contacts: String = "mono.infinito23info@gmail.com | 939184491 / 939184496",
    val defaultMarginRate: Double = 0.25,
    val darkTheme: Boolean = true
)

interface UserPrefs {
    suspend fun read(): UserPreferencesState
    suspend fun save(state: UserPreferencesState)
}
