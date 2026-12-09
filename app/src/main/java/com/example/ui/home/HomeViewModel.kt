package com.example.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.MediaExtractionException
import com.example.core.UrlParser
import com.example.core.YoutubeDlManager
import com.example.data.local.PreferencesRepository
import com.example.data.repository.DownloadRepository
import com.example.domain.model.DownloadPreset
import com.example.domain.model.DownloadRequestConfig
import com.example.domain.model.MediaInfo
import com.example.domain.model.UserPreferences
import com.example.domain.model.VideoContainer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class MediaFetchState {
    data object Idle : MediaFetchState()
    data object Loading : MediaFetchState()
    data class Success(val mediaInfo: MediaInfo) : MediaFetchState()
    data class Error(
        val message: String,
        val isDrm: Boolean = false,
        val isAuthRequired: Boolean = false
    ) : MediaFetchState()
}

data class HomeUiState(
    val urlInput: String = "",
    val clipboardSuggestionUrl: String? = null,
    val dismissedClipboardUrl: String? = null,
    val fetchState: MediaFetchState = MediaFetchState.Idle,
    val showQuickSheet: Boolean = false,
    val selectedPreset: DownloadPreset = DownloadPreset.BEST_QUALITY,
    val customFormatId: String? = null,
    val selectedContainer: VideoContainer = VideoContainer.MP4,
    val embedThumbnail: Boolean = true,
    val embedMetadata: Boolean = true,
    val embedSubtitles: Boolean = false,
    val splitChapters: Boolean = false,
    val sponsorBlockEnabled: Boolean = false,
    val useAria2c: Boolean = true,
    val saveToVault: Boolean = false,
    val customCliArgs: String = "",
    val selectedPlaylistIds: Set<String> = emptySet(),
    val isEnqueuing: Boolean = false
)

sealed class HomeEvent {
    data class DownloadEnqueued(val count: Int) : HomeEvent()
    data class ShowMessage(val message: String) : HomeEvent()
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val youtubeDlManager: YoutubeDlManager,
    private val downloadRepository: DownloadRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<HomeEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<HomeEvent> = _events.asSharedFlow()

    val preferences: StateFlow<UserPreferences> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserPreferences()
        )

    val activeDownloadCount: StateFlow<Int> = downloadRepository.activeQueue
        .let { flow ->
            MutableStateFlow(0).also { state ->
                viewModelScope.launch {
                    flow.collect { list -> state.value = list.count { it.status.isActive } }
                }
            }
        }

    private var fetchJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                _uiState.update { state ->
                    state.copy(
                        selectedContainer = prefs.defaultVideoContainer,
                        embedThumbnail = prefs.embedThumbnail,
                        embedMetadata = prefs.embedMetadata,
                        embedSubtitles = prefs.embedSubtitles,
                        splitChapters = prefs.splitChapters,
                        sponsorBlockEnabled = prefs.sponsorBlockEnabled,
                        useAria2c = prefs.useAria2c,
                        customCliArgs = prefs.customCliArgs
                    )
                }
            }
        }
    }

    fun onUrlInputChanged(value: String) {
        _uiState.update { it.copy(urlInput = value) }
    }

    fun clearUrlInput() {
        _uiState.update { it.copy(urlInput = "") }
    }

    fun inspectClipboardText(rawText: String?) {
        if (!preferences.value.clipboardAutoDetect) return
        val extracted = UrlParser.extractFirstUrl(rawText) ?: return
        val current = _uiState.value
        if (extracted != current.dismissedClipboardUrl && extracted != current.urlInput.trim()) {
            _uiState.update { it.copy(clipboardSuggestionUrl = extracted) }
        }
    }

    fun dismissClipboardSuggestion() {
        _uiState.update {
            it.copy(
                dismissedClipboardUrl = it.clipboardSuggestionUrl,
                clipboardSuggestionUrl = null
            )
        }
    }

    fun useClipboardSuggestion() {
        val url = _uiState.value.clipboardSuggestionUrl ?: return
        _uiState.update {
            it.copy(
                urlInput = url,
                dismissedClipboardUrl = url,
                clipboardSuggestionUrl = null
            )
        }
        fetchMediaForSheet(url)
    }

    fun selectPreset(preset: DownloadPreset) {
        _uiState.update {
            it.copy(
                selectedPreset = preset,
                customFormatId = null
            )
        }
    }

    fun selectCustomFormat(formatId: String?) {
        _uiState.update { it.copy(customFormatId = formatId) }
    }

    fun selectContainer(container: VideoContainer) {
        _uiState.update { it.copy(selectedContainer = container) }
    }

    fun updateSheetOptions(
        embedThumbnail: Boolean = _uiState.value.embedThumbnail,
        embedMetadata: Boolean = _uiState.value.embedMetadata,
        embedSubtitles: Boolean = _uiState.value.embedSubtitles,
        splitChapters: Boolean = _uiState.value.splitChapters,
        sponsorBlockEnabled: Boolean = _uiState.value.sponsorBlockEnabled,
        useAria2c: Boolean = _uiState.value.useAria2c,
        saveToVault: Boolean = _uiState.value.saveToVault,
        customCliArgs: String = _uiState.value.customCliArgs
    ) {
        _uiState.update {
            it.copy(
                embedThumbnail = embedThumbnail,
                embedMetadata = embedMetadata,
                embedSubtitles = embedSubtitles,
                splitChapters = splitChapters,
                sponsorBlockEnabled = sponsorBlockEnabled,
                useAria2c = useAria2c,
                saveToVault = saveToVault,
                customCliArgs = customCliArgs
            )
        }
    }

    fun togglePlaylistEntry(entryId: String) {
        _uiState.update { state ->
            val updated = if (entryId in state.selectedPlaylistIds) {
                state.selectedPlaylistIds - entryId
            } else {
                state.selectedPlaylistIds + entryId
            }
            state.copy(selectedPlaylistIds = updated)
        }
    }

    fun selectAllPlaylistEntries(selectAll: Boolean) {
        val info = (_uiState.value.fetchState as? MediaFetchState.Success)?.mediaInfo ?: return
        _uiState.update {
            it.copy(
                selectedPlaylistIds = if (selectAll) info.playlistEntries.map { e -> e.id }.toSet() else emptySet()
            )
        }
    }

    fun fetchMediaForSheet(rawUrl: String = _uiState.value.urlInput) {
        val extracted = UrlParser.extractFirstUrl(rawUrl)
        if (extracted == null) {
            _events.tryEmit(HomeEvent.ShowMessage("Please enter a valid http:// or https:// media link"))
            return
        }

        fetchJob?.cancel()
        _uiState.update {
            it.copy(
                urlInput = extracted,
                showQuickSheet = true,
                fetchState = MediaFetchState.Loading,
                customFormatId = null,
                selectedPlaylistIds = emptySet()
            )
        }

        fetchJob = viewModelScope.launch {
            val result = youtubeDlManager.fetchMediaInfo(extracted)
            result.onSuccess { info ->
                _uiState.update {
                    it.copy(
                        fetchState = MediaFetchState.Success(info),
                        selectedPlaylistIds = info.playlistEntries.map { e -> e.id }.toSet()
                    )
                }
            }.onFailure { error ->
                val isDrm = error is MediaExtractionException.DrmProtected
                val isAuth = error is MediaExtractionException.AuthRequired
                _uiState.update {
                    it.copy(
                        fetchState = MediaFetchState.Error(
                            message = error.message ?: "Unable to fetch media info",
                            isDrm = isDrm,
                            isAuthRequired = isAuth
                        )
                    )
                }
            }
        }
    }

    fun quickBestDownload(rawUrl: String = _uiState.value.urlInput) {
        val extracted = UrlParser.extractFirstUrl(rawUrl)
        if (extracted == null) {
            _events.tryEmit(HomeEvent.ShowMessage("Paste a valid media link first"))
            return
        }
        val state = _uiState.value
        viewModelScope.launch {
            val config = DownloadRequestConfig(
                url = extracted,
                preset = state.selectedPreset,
                videoContainer = state.selectedContainer,
                embedThumbnail = state.embedThumbnail,
                embedMetadata = state.embedMetadata,
                embedSubtitles = state.embedSubtitles,
                splitChapters = state.splitChapters,
                sponsorBlockEnabled = state.sponsorBlockEnabled,
                useAria2c = state.useAria2c,
                customCliArgs = state.customCliArgs,
                saveToVault = state.saveToVault,
                isIncognito = preferences.value.incognitoMode
            )
            downloadRepository.enqueueDownload(config)
            _uiState.update { it.copy(urlInput = "") }
            _events.tryEmit(HomeEvent.DownloadEnqueued(1))
        }
    }

    fun confirmSheetDownload(onDone: () -> Unit = {}) {
        val state = _uiState.value
        val successInfo = (state.fetchState as? MediaFetchState.Success)?.mediaInfo
        val url = successInfo?.url ?: UrlParser.extractFirstUrl(state.urlInput) ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(isEnqueuing = true) }
            try {
                if (successInfo != null && successInfo.isPlaylist && successInfo.playlistEntries.isNotEmpty()) {
                    val chosen = successInfo.playlistEntries.filter { it.id in state.selectedPlaylistIds }
                    if (chosen.isEmpty()) {
                        _events.tryEmit(HomeEvent.ShowMessage("Select at least one playlist item"))
                        return@launch
                    }
                    val batchConfigs = chosen.map { entry ->
                        DownloadRequestConfig(
                            url = entry.url,
                            title = entry.title,
                            uploader = entry.uploader ?: successInfo.uploader,
                            thumbnailUrl = entry.thumbnailUrl ?: successInfo.thumbnailUrl,
                            durationSeconds = entry.durationSeconds,
                            preset = state.selectedPreset,
                            customFormatId = null,
                            videoContainer = state.selectedContainer,
                            embedThumbnail = state.embedThumbnail,
                            embedMetadata = state.embedMetadata,
                            embedSubtitles = state.embedSubtitles,
                            splitChapters = state.splitChapters,
                            sponsorBlockEnabled = state.sponsorBlockEnabled,
                            useAria2c = state.useAria2c,
                            customCliArgs = state.customCliArgs,
                            saveToVault = state.saveToVault,
                            isIncognito = preferences.value.incognitoMode
                        )
                    }
                    downloadRepository.enqueueBatch(batchConfigs)
                    _events.tryEmit(HomeEvent.DownloadEnqueued(batchConfigs.size))
                } else {
                    val config = DownloadRequestConfig(
                        url = url,
                        title = successInfo?.title.orEmpty(),
                        uploader = successInfo?.uploader.orEmpty(),
                        thumbnailUrl = successInfo?.thumbnailUrl,
                        durationSeconds = successInfo?.durationSeconds ?: 0L,
                        preset = state.selectedPreset,
                        customFormatId = state.customFormatId,
                        videoContainer = state.selectedContainer,
                        embedThumbnail = state.embedThumbnail,
                        embedMetadata = state.embedMetadata,
                        embedSubtitles = state.embedSubtitles,
                        splitChapters = state.splitChapters,
                        sponsorBlockEnabled = state.sponsorBlockEnabled,
                        useAria2c = state.useAria2c,
                        customCliArgs = state.customCliArgs,
                        saveToVault = state.saveToVault,
                        isIncognito = preferences.value.incognitoMode
                    )
                    downloadRepository.enqueueDownload(config)
                    _events.tryEmit(HomeEvent.DownloadEnqueued(1))
                }
                dismissQuickSheet()
                _uiState.update { it.copy(urlInput = "") }
                onDone()
            } finally {
                _uiState.update { it.copy(isEnqueuing = false) }
            }
        }
    }

    fun dismissQuickSheet() {
        fetchJob?.cancel()
        _uiState.update {
            it.copy(
                showQuickSheet = false,
                fetchState = MediaFetchState.Idle
            )
        }
    }
}
