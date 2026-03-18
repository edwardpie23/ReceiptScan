package com.receiptscan.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val claudeApiKeyKey = stringPreferencesKey("claude_api_key")
    private val defaultCurrencyKey = stringPreferencesKey("default_currency")
    private val defaultCategoryKey = stringPreferencesKey("default_category")

    val claudeApiKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[claudeApiKeyKey] ?: ""
    }

    val defaultCurrency: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[defaultCurrencyKey] ?: "USD"
    }

    val defaultCategory: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[defaultCategoryKey] ?: "Other"
    }

    suspend fun saveClaudeApiKey(apiKey: String) {
        context.dataStore.edit { preferences ->
            preferences[claudeApiKeyKey] = apiKey
        }
    }

    suspend fun saveDefaultCurrency(currency: String) {
        context.dataStore.edit { preferences ->
            preferences[defaultCurrencyKey] = currency
        }
    }

    suspend fun saveDefaultCategory(category: String) {
        context.dataStore.edit { preferences ->
            preferences[defaultCategoryKey] = category
        }
    }
}
