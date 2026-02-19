package com.dnd.campaignmanager.ui.generate

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dnd.campaignmanager.data.models.ContentType
import com.dnd.campaignmanager.data.models.GeneratedContent
import com.dnd.campaignmanager.data.repository.CampaignRepository
import com.dnd.campaignmanager.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class GenerateState(
    val isGenerating: Boolean = false,
    val generatedText: String = "",
    val savedItems: List<GeneratedContent> = emptyList(),
    val error: String? = null,
    val showResult: Boolean = false
)

class GenerateViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = PreferencesManager(app)
    private val repo = CampaignRepository(app)

    private val _state = MutableStateFlow(GenerateState())
    val state: StateFlow<GenerateState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.getAllContent().collect { items ->
                _state.value = _state.value.copy(savedItems = items)
            }
        }
    }

    fun generate(
        contentType: ContentType,
        parameters: Map<String, String>,
        campaignContext: String = ""
    ) {
        viewModelScope.launch {
            val apiKey = prefs.apiKey.first()
            if (apiKey.isBlank()) {
                _state.value = _state.value.copy(
                    error = "Please set your Claude API key in Settings.",
                    showResult = true,
                    generatedText = "Please set your Claude API key in Settings to use content generation."
                )
                return@launch
            }

            _state.value = _state.value.copy(
                isGenerating = true,
                error = null,
                showResult = false
            )

            val result = repo.generateContent(apiKey, contentType, parameters, campaignContext)

            when (result) {
                is CampaignRepository.ApiResult.Success -> {
                    _state.value = _state.value.copy(
                        isGenerating = false,
                        generatedText = result.text,
                        showResult = true
                    )
                }
                is CampaignRepository.ApiResult.Error -> {
                    _state.value = _state.value.copy(
                        isGenerating = false,
                        error = result.message,
                        showResult = true,
                        generatedText = "Error: ${result.message}"
                    )
                }
            }
        }
    }

    fun saveContent(type: ContentType, title: String) {
        val text = _state.value.generatedText
        if (text.isBlank()) return
        viewModelScope.launch {
            repo.saveContent(GeneratedContent(
                type = type.name,
                title = title.ifBlank { "${type.displayName} - ${java.text.SimpleDateFormat("MMM dd HH:mm").format(java.util.Date())}" },
                content = text
            ))
        }
    }

    fun deleteContent(id: String) {
        viewModelScope.launch { repo.deleteContent(id) }
    }

    fun clearResult() {
        _state.value = _state.value.copy(showResult = false, generatedText = "", error = null)
    }
}
