package com.dnd.campaignmanager.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dnd.campaignmanager.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsState(
    val apiKey: String = "",
    val campaignFolderUri: String = "",
    val campaignName: String = "My Campaign",
    val saved: Boolean = false
)

class SettingsViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = PreferencesManager(app)

    private val _state = MutableStateFlow(SettingsState())
    val state: StateFlow<SettingsState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.apiKey.collect { key ->
                _state.value = _state.value.copy(apiKey = key)
            }
        }
        viewModelScope.launch {
            prefs.campaignFolderUri.collect { uri ->
                _state.value = _state.value.copy(campaignFolderUri = uri)
            }
        }
        viewModelScope.launch {
            prefs.campaignName.collect { name ->
                _state.value = _state.value.copy(campaignName = name)
            }
        }
    }

    fun updateApiKey(key: String) {
        _state.value = _state.value.copy(apiKey = key, saved = false)
    }

    fun updateCampaignName(name: String) {
        _state.value = _state.value.copy(campaignName = name, saved = false)
    }

    fun save() {
        viewModelScope.launch {
            prefs.saveApiKey(_state.value.apiKey)
            prefs.saveCampaignName(_state.value.campaignName)
            _state.value = _state.value.copy(saved = true)
        }
    }

    fun saveFolderUri(uri: String) {
        viewModelScope.launch {
            prefs.saveCampaignFolderUri(uri)
            _state.value = _state.value.copy(campaignFolderUri = uri)
        }
    }
}
