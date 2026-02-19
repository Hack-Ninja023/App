package com.dnd.campaignmanager.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.dnd.campaignmanager.data.models.CampaignStats
import com.dnd.campaignmanager.data.models.FileNode
import com.dnd.campaignmanager.data.models.PinnedItem
import com.dnd.campaignmanager.data.repository.CampaignRepository
import com.dnd.campaignmanager.utils.FileScanner
import com.dnd.campaignmanager.utils.PreferencesManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class DashboardState(
    val campaignName: String = "My Campaign",
    val stats: CampaignStats = CampaignStats(),
    val pinnedItems: List<PinnedItem> = emptyList(),
    val isScanning: Boolean = false,
    val folderSet: Boolean = false,
    val scanError: String? = null
)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = PreferencesManager(app)
    private val repo = CampaignRepository(app)

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    // Exposed as a StateFlow so observers (Chat, Files) recompose when the tree changes
    private val _fileTree = MutableStateFlow<FileNode?>(null)
    val fileTree: StateFlow<FileNode?> = _fileTree.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.campaignName.collect { name ->
                _state.value = _state.value.copy(campaignName = name)
            }
        }
        viewModelScope.launch {
            repo.getPinnedItems().collect { items ->
                _state.value = _state.value.copy(pinnedItems = items)
            }
        }
        // Auto-load previously selected folder on startup
        viewModelScope.launch {
            val savedUri = prefs.campaignFolderUri.first()
            if (savedUri.isNotBlank()) {
                scanFolder(savedUri, persist = false) // already persisted
            }
        }
    }

    /**
     * Scans [uriString] and, when [persist] is true, saves it to preferences.
     * Building the tree is done on IO via FileScanner.buildFileTree().
     */
    fun scanFolder(uriString: String, persist: Boolean = true) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isScanning = true, folderSet = true, scanError = null)

            if (persist) {
                prefs.saveCampaignFolderUri(uriString)
            }

            val tree = FileScanner.buildFileTree(getApplication(), uriString)
            if (tree == null) {
                _state.value = _state.value.copy(
                    isScanning = false,
                    scanError = "Could not read folder. Make sure you granted access."
                )
                return@launch
            }

            _fileTree.value = tree
            val stats = FileScanner.computeStats(tree)
            _state.value = _state.value.copy(
                stats = stats,
                isScanning = false,
                folderSet = true
            )
        }
    }

    fun unpinItem(id: String) {
        viewModelScope.launch { repo.unpinItem(id) }
    }
}
