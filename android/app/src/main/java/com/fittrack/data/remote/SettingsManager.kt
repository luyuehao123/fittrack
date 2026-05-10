package com.fittrack.data.remote

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsManager(private val context: Context) {

    companion object {
        val SERVER_URL = stringPreferencesKey("server_url")
        val BODYWEIGHT_KG = stringPreferencesKey("bodyweight_kg")
        val USER_GOAL = stringPreferencesKey("user_goal")
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val AI_API_KEY = stringPreferencesKey("ai_api_key")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_BASE_URL = stringPreferencesKey("ai_base_url")
    }

    val serverUrl: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[SERVER_URL] ?: ""
    }

    val bodyweightKg: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[BODYWEIGHT_KG] ?: "75"
    }

    val userGoal: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[USER_GOAL] ?: "肌肥大"
    }

    val aiProvider: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AI_PROVIDER] ?: "gemini"
    }

    val aiApiKey: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AI_API_KEY] ?: ""
    }

    val aiModel: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AI_MODEL] ?: "gemini-2.0-flash"
    }

    val aiBaseUrl: Flow<String> = context.dataStore.data.map { preferences ->
        preferences[AI_BASE_URL] ?: ""
    }

    suspend fun updateServerUrl(url: String) {
        context.dataStore.edit { preferences ->
            preferences[SERVER_URL] = url
        }
    }

    suspend fun updateBodyweightKg(kg: String) {
        context.dataStore.edit { preferences ->
            preferences[BODYWEIGHT_KG] = kg
        }
    }

    suspend fun updateUserGoal(goal: String) {
        context.dataStore.edit { preferences ->
            preferences[USER_GOAL] = goal
        }
    }

    suspend fun updateAiConfig(provider: String, apiKey: String, model: String, baseUrl: String) {
        context.dataStore.edit { preferences ->
            preferences[AI_PROVIDER] = provider
            preferences[AI_API_KEY] = apiKey
            preferences[AI_MODEL] = model
            preferences[AI_BASE_URL] = baseUrl
        }
    }
}
