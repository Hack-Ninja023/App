package com.dnd.campaignmanager.utils

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dnd_prefs")

class PreferencesManager(private val context: Context) {
    companion object {
        val API_KEY = stringPreferencesKey("claude_api_key")
        val CAMPAIGN_FOLDER_URI = stringPreferencesKey("campaign_folder_uri")
        val CAMPAIGN_NAME = stringPreferencesKey("campaign_name")
    }

    val apiKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[API_KEY] ?: ""
    }

    val campaignFolderUri: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[CAMPAIGN_FOLDER_URI] ?: ""
    }

    val campaignName: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[CAMPAIGN_NAME] ?: "My Campaign"
    }

    suspend fun saveApiKey(key: String) {
        context.dataStore.edit { prefs -> prefs[API_KEY] = key }
    }

    suspend fun saveCampaignFolderUri(uri: String) {
        context.dataStore.edit { prefs -> prefs[CAMPAIGN_FOLDER_URI] = uri }
    }

    suspend fun saveCampaignName(name: String) {
        context.dataStore.edit { prefs -> prefs[CAMPAIGN_NAME] = name }
    }
}
