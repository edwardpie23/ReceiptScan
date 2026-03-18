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

    // QuickBooks credentials
    private val qbClientIdKey = stringPreferencesKey("qb_client_id")
    private val qbClientSecretKey = stringPreferencesKey("qb_client_secret")
    private val qbAccessTokenKey = stringPreferencesKey("qb_access_token")
    private val qbRefreshTokenKey = stringPreferencesKey("qb_refresh_token")
    private val qbRealmIdKey = stringPreferencesKey("qb_realm_id")
    private val qbSandboxModeKey = stringPreferencesKey("qb_sandbox_mode")

    val claudeApiKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[claudeApiKeyKey] ?: ""
    }

    val defaultCurrency: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[defaultCurrencyKey] ?: "USD"
    }

    val defaultCategory: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[defaultCategoryKey] ?: "Other"
    }

    val qbClientId: Flow<String> = context.dataStore.data.map { it[qbClientIdKey] ?: "" }
    val qbClientSecret: Flow<String> = context.dataStore.data.map { it[qbClientSecretKey] ?: "" }
    val qbAccessToken: Flow<String> = context.dataStore.data.map { it[qbAccessTokenKey] ?: "" }
    val qbRefreshToken: Flow<String> = context.dataStore.data.map { it[qbRefreshTokenKey] ?: "" }
    val qbRealmId: Flow<String> = context.dataStore.data.map { it[qbRealmIdKey] ?: "" }
    val qbSandboxMode: Flow<Boolean> = context.dataStore.data.map {
        (it[qbSandboxModeKey] ?: "true") == "true"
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

    suspend fun saveQbClientId(id: String) {
        context.dataStore.edit { it[qbClientIdKey] = id }
    }

    suspend fun saveQbClientSecret(secret: String) {
        context.dataStore.edit { it[qbClientSecretKey] = secret }
    }

    suspend fun saveQbTokens(accessToken: String, refreshToken: String, realmId: String) {
        context.dataStore.edit {
            it[qbAccessTokenKey] = accessToken
            it[qbRefreshTokenKey] = refreshToken
            it[qbRealmIdKey] = realmId
        }
    }

    suspend fun saveQbSandboxMode(sandbox: Boolean) {
        context.dataStore.edit { it[qbSandboxModeKey] = if (sandbox) "true" else "false" }
    }

    suspend fun clearQbTokens() {
        context.dataStore.edit {
            it[qbAccessTokenKey] = ""
            it[qbRefreshTokenKey] = ""
            it[qbRealmIdKey] = ""
        }
    }
}
