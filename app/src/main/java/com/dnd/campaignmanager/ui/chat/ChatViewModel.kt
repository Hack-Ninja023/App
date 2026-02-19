package com.dnd.campaignmanager.ui.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dnd.campaignmanager.data.models.ChatMessage
import com.dnd.campaignmanager.data.models.FileNode
import com.dnd.campaignmanager.data.models.MessageRole
import com.dnd.campaignmanager.data.repository.CampaignRepository
import com.dnd.campaignmanager.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ChatState(
    val messages: List<ChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = PreferencesManager(app)
    private val repo = CampaignRepository(app)

    private val _state = MutableStateFlow(ChatState())
    val state: StateFlow<ChatState> = _state.asStateFlow()

    var fileTree: FileNode? = null

    fun sendMessage(userText: String) {
        if (userText.isBlank() || _state.value.isLoading) return

        val userMsg = ChatMessage(role = MessageRole.USER, content = userText)
        val loadingMsg = ChatMessage(
            role = MessageRole.ASSISTANT,
            content = "",
            isLoading = true
        )

        _state.value = _state.value.copy(
            messages = _state.value.messages + userMsg + loadingMsg,
            isLoading = true,
            error = null
        )

        viewModelScope.launch {
            val apiKey = prefs.apiKey.first()
            val campaignName = prefs.campaignName.first()

            if (apiKey.isBlank()) {
                replaceLoading(ChatMessage(
                    role = MessageRole.ASSISTANT,
                    content = "Please set your Claude API key in Settings before chatting."
                ))
                _state.value = _state.value.copy(isLoading = false)
                return@launch
            }

            val result = repo.chat(
                apiKey = apiKey,
                userMessage = userText,
                history = _state.value.messages.dropLast(1), // exclude loading
                fileTree = fileTree,
                campaignName = campaignName
            )

            when (result) {
                is CampaignRepository.ApiResult.Success -> {
                    replaceLoading(ChatMessage(
                        role = MessageRole.ASSISTANT,
                        content = result.text,
                        sourceFiles = result.sourceFiles
                    ))
                    _state.value = _state.value.copy(isLoading = false)
                }
                is CampaignRepository.ApiResult.Error -> {
                    replaceLoading(ChatMessage(
                        role = MessageRole.ASSISTANT,
                        content = "Error: ${result.message}"
                    ))
                    _state.value = _state.value.copy(isLoading = false, error = result.message)
                }
            }
        }
    }

    private fun replaceLoading(newMsg: ChatMessage) {
        val msgs = _state.value.messages.toMutableList()
        val idx = msgs.indexOfLast { it.isLoading }
        if (idx >= 0) msgs[idx] = newMsg else msgs.add(newMsg)
        _state.value = _state.value.copy(messages = msgs)
    }

    fun clearChat() {
        _state.value = ChatState()
    }

    fun askAboutFile(fileName: String, fileContent: String) {
        sendMessage("Tell me about the file \"$fileName\":\n\n$fileContent")
    }
}
