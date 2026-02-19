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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class FileBrowserState(
    val root: FileNode? = null,
    val searchQuery: String = "",
    val searchResults: List<FileScanner.SearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val isSearchLoading: Boolean = false,
    val selectedFile: FileNode? = null,
    val fileContent: String? = null,
    val isLoadingContent: Boolean = false,
    val pinnedPaths: Set<String> = emptySet(),
    /** Paths of directories the user has expanded in the tree view. */
    val expandedPaths: Set<String> = emptySet()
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
        // Reset expanded paths when the folder changes
        _state.value = _state.value.copy(root = root, expandedPaths = emptySet())
    }

    /** Asynchronously searches both filenames and file contents. */
    fun search(query: String) {
        _state.value = _state.value.copy(searchQuery = query)
        if (query.isBlank()) {
            _state.value = _state.value.copy(
                searchResults = emptyList(),
                isSearching = false,
                isSearchLoading = false
            )
            return
        }
        _state.value = _state.value.copy(isSearching = true, isSearchLoading = true)
        viewModelScope.launch {
            val results = FileScanner.searchFiles(getApplication(), _state.value.root, query)
            _state.value = _state.value.copy(searchResults = results, isSearchLoading = false)
        }
    }

    /** Toggles a directory open/closed by tracking its path in [FileBrowserState.expandedPaths]. */
    fun toggleExpand(node: FileNode) {
        val current = _state.value.expandedPaths
        val newPaths = if (node.path in current) current - node.path else current + node.path
        _state.value = _state.value.copy(expandedPaths = newPaths)
    }

    /** Selects a file and asynchronously loads its text content for readable types. */
    fun selectFile(node: FileNode) {
        _state.value = _state.value.copy(selectedFile = node, fileContent = null, isLoadingContent = false)
        if (!node.isDirectory && node.fileType in listOf(FileType.TEXT, FileType.MARKDOWN)) {
            _state.value = _state.value.copy(isLoadingContent = true)
            viewModelScope.launch {
                val content = FileScanner.readFileContent(getApplication(), node.uri)
                _state.value = _state.value.copy(fileContent = content, isLoadingContent = false)
            }
        }
    }

    fun clearSelection() {
        _state.value = _state.value.copy(selectedFile = null, fileContent = null, isLoadingContent = false)
    }

    fun pinFile(node: FileNode) {
        viewModelScope.launch {
            if (repo.isPinned(node.path)) {
                // Fetch the current list once (not a streaming collect) and remove the matching item
                val items = repo.getPinnedItems().first()
                items.find { it.path == node.path }?.let { repo.unpinItem(it.id) }
            } else {
                repo.pinItem(PinnedItem(name = node.name, path = node.path, type = "file"))
            }
        }
    }
}
