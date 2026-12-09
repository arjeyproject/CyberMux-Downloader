package com.example.ui.downloads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PreferencesRepository
import com.example.data.repository.DownloadRepository
import com.example.domain.model.DownloadTask
import com.example.domain.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DownloadsTab {
    ACTIVE,
    COMPLETED,
    VAULT
}

data class DownloadsUiState(
    val selectedTab: DownloadsTab = DownloadsTab.ACTIVE,
    val activeTasks: List<DownloadTask> = emptyList(),
    val completedTasks: List<DownloadTask> = emptyList(),
    val vaultTasks: List<DownloadTask> = emptyList(),
    val speedHistory: Map<String, List<Long>> = emptyMap(),
    val preferences: UserPreferences = UserPreferences(),
    val isVaultUnlocked: Boolean = false,
    val previewTask: DownloadTask? = null,
    val infoTask: DownloadTask? = null,
    val deleteTargetTask: DownloadTask? = null
)

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val downloadRepository: DownloadRepository,
    preferencesRepository: PreferencesRepository
) : ViewModel() {

    private data class LocalUiOverrides(
        val selectedTab: DownloadsTab = DownloadsTab.ACTIVE,
        val isVaultUnlocked: Boolean = false,
        val previewTask: DownloadTask? = null,
        val infoTask: DownloadTask? = null,
        val deleteTargetTask: DownloadTask? = null
    )

    private val localOverrides = MutableStateFlow(LocalUiOverrides())

    val uiState: StateFlow<DownloadsUiState> = combine(
        downloadRepository.activeQueue,
        downloadRepository.completedHistory,
        downloadRepository.vaultItems,
        downloadRepository.speedHistory,
        preferencesRepository.preferencesFlow,
        localOverrides
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val active = values[0] as List<DownloadTask>
        @Suppress("UNCHECKED_CAST")
        val completed = values[1] as List<DownloadTask>
        @Suppress("UNCHECKED_CAST")
        val vault = values[2] as List<DownloadTask>
        @Suppress("UNCHECKED_CAST")
        val speeds = values[3] as Map<String, List<Long>>
        val prefs = values[4] as UserPreferences
        val local = values[5] as LocalUiOverrides

        DownloadsUiState(
            selectedTab = local.selectedTab,
            activeTasks = active,
            completedTasks = completed,
            vaultTasks = vault,
            speedHistory = speeds,
            preferences = prefs,
            isVaultUnlocked = local.isVaultUnlocked || !prefs.biometricVaultLock,
            previewTask = local.previewTask,
            infoTask = local.infoTask,
            deleteTargetTask = local.deleteTargetTask
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DownloadsUiState()
    )

    fun selectTab(tab: DownloadsTab) {
        localOverrides.update { it.copy(selectedTab = tab) }
    }

    fun markVaultUnlocked(unlocked: Boolean) {
        localOverrides.update { it.copy(isVaultUnlocked = unlocked) }
    }

    fun openPreview(task: DownloadTask) {
        localOverrides.update { it.copy(previewTask = task) }
    }

    fun closePreview() {
        localOverrides.update { it.copy(previewTask = null) }
    }

    fun openFileInfo(task: DownloadTask) {
        localOverrides.update { it.copy(infoTask = task) }
    }

    fun closeFileInfo() {
        localOverrides.update { it.copy(infoTask = null) }
    }

    fun requestDelete(task: DownloadTask) {
        localOverrides.update { it.copy(deleteTargetTask = task) }
    }

    fun cancelDeleteRequest() {
        localOverrides.update { it.copy(deleteTargetTask = null) }
    }

    fun confirmDelete(deleteFileFromDisk: Boolean) {
        val target = localOverrides.value.deleteTargetTask ?: return
        localOverrides.update { it.copy(deleteTargetTask = null) }
        viewModelScope.launch {
            downloadRepository.deleteDownload(target.id, deleteFile = deleteFileFromDisk)
        }
    }

    fun pauseTask(taskId: String) {
        viewModelScope.launch { downloadRepository.pauseDownload(taskId) }
    }

    fun resumeTask(taskId: String) {
        viewModelScope.launch { downloadRepository.resumeDownload(taskId) }
    }

    fun retryTask(taskId: String) {
        viewModelScope.launch { downloadRepository.retryDownload(taskId) }
    }

    fun cancelTask(taskId: String) {
        viewModelScope.launch { downloadRepository.cancelDownload(taskId) }
    }

    fun moveTaskOrder(taskId: String, moveUp: Boolean) {
        val currentIds = uiState.value.activeTasks.map { it.id }.toMutableList()
        val index = currentIds.indexOf(taskId)
        if (index < 0) return
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (targetIndex !in currentIds.indices) return
        currentIds[index] = currentIds[targetIndex].also { currentIds[targetIndex] = currentIds[index] }
        viewModelScope.launch {
            downloadRepository.reorderQueue(currentIds)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { downloadRepository.clearCompletedHistory() }
    }
}
