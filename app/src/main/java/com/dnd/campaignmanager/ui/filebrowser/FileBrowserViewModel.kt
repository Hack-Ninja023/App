package com.dnd.campaignmanager.ui.filebrowser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dnd.campaignmanager.data.models.FileNode
import com.dnd.campaignmanager.data.models.FileType
import com.dnd.campaignmanager.data.models.PinnedItem
import com.dnd.campaignmanager.data.repository.CampaignRepository
import com.dnd.campaignmanager.utils.FileScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class FileBrowserState(
    val root: FileNode? = null,
    val searchQuery: String = "",
    val searchResults: List<FileNode> = emptyList(),
    val isSearching: Boolean = false,
    val selectedFile: FileNode? = null,
    val fileContent: String? = null,
    val pinnedPaths: Set<String> = emptySet()
)

class FileBrowserViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = CampaignRepository(app)

    private val _state = MutableStateFlow(FileBrowserState())
    val state: StateFlow<FileBrowserState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            repo.getPinnedItems().collect { items ->
                _state.value = _state.value.copy(pinnedPaths = items.map { it.path }.toSet())
            }
        }
    }

    fun setRoot(root: FileNode?) {
        _state.value = _state.value.copy(root = root)
    }

    fun search(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        if (query.isBlank()) {
            _state.value = _state.value.copy(searchResults = emptyList(), isSearching = false)
        } else {
            val results = FileScanner.searchFiles(_state.value.root, query)
            _state.value = _state.value.copy(searchResults = results, isSearching = true)
        }
    }

    fun toggleExpand(node: FileNode) {
        node.isExpanded = !node.isExpanded
        // Trigger recomposition by updating state
        _state.value = _state.value.copy(root = _state.value.root)
    }

    fun selectFile(node: FileNode) {
        _state.value = _state.value.copy(selectedFile = node)
        if (!node.isDirectory && node.fileType in listOf(FileType.TEXT, FileType.MARKDOWN)) {
            val content = FileScanner.readFileContent(getApplication(), node.uri)
            _state.value = _state.value.copy(fileContent = content)
        } else {
            _state.value = _state.value.copy(fileContent = null)
        }
    }

    fun clearSelection() {
        _state.value = _state.value.copy(selectedFile = null, fileContent = null)
    }

    fun pinFile(node: FileNode) {
        viewModelScope.launch {
            if (repo.isPinned(node.path)) {
                // unpin: find and remove
                repo.getPinnedItems().collect { items ->
                    items.find { it.path == node.path }?.let { repo.unpinItem(it.id) }
                    return@collect
                }
            } else {
                repo.pinItem(PinnedItem(
                    name = node.name,
                    path = node.path,
                    type = "file"
                ))
            }
        }
    }
}
