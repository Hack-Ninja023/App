package com.dnd.campaignmanager.ui.dashboard

import android.app.Application
import android.net.Uri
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
    val folderSet: Boolean = false
)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = PreferencesManager(app)
    private val repo = CampaignRepository(app)

    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    var fileTree: FileNode? = null
        private set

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
        viewModelScope.launch {
            prefs.campaignFolderUri.first().let { uri ->
                if (uri.isNotBlank()) scanFolder(uri)
            }
        }
    }

    fun scanFolder(uriString: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(isScanning = true, folderSet = true)
            val tree = FileScanner.buildFileTree(getApplication(), uriString)
            fileTree = tree
            val stats = FileScanner.computeStats(tree)
            _state.value = _state.value.copy(
                stats = stats,
                isScanning = false,
                folderSet = uriString.isNotBlank()
            )
        }
    }

    fun unpinItem(id: String) {
        viewModelScope.launch { repo.unpinItem(id) }
    }
}
