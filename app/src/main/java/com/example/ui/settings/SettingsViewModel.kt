package com.example.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLocaleManager
import com.example.core.CyberMuxCookieManager
import com.example.core.GitHubReleaseChecker
import com.example.core.ProxyConfigValidator
import com.example.core.YoutubeDlManager
import com.example.data.local.PreferencesRepository
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppReleaseInfo
import com.example.domain.model.EngineUpdateStatus
import com.example.domain.model.ProxyType
import com.example.domain.model.ThemeMode
import com.example.domain.model.UpdateChannel
import com.example.domain.model.UserPreferences
import com.example.domain.model.VideoContainer
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val engineUpdateStatus: EngineUpdateStatus = EngineUpdateStatus.Idle,
    val isCheckingAppUpdate: Boolean = false,
    val latestRelease: AppReleaseInfo? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    private val youtubeDlManager: YoutubeDlManager,
    private val cookieManager: CyberMuxCookieManager,
    private val gitHubReleaseChecker: GitHubReleaseChecker
) : ViewModel() {

    private data class TransientSettingsState(
        val engineUpdateStatus: EngineUpdateStatus = EngineUpdateStatus.Idle,
        val isCheckingAppUpdate: Boolean = false,
        val latestRelease: AppReleaseInfo? = null
    )

    private val transientState = MutableStateFlow(TransientSettingsState())
    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        transientState
    ) { prefs, transient ->
        SettingsUiState(
            preferences = prefs,
            engineUpdateStatus = transient.engineUpdateStatus,
            isCheckingAppUpdate = transient.isCheckingAppUpdate,
            latestRelease = transient.latestRelease
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SettingsUiState()
    )

    init {
        viewModelScope.launch {
            if (preferencesRepository.getSnapshot().ytDlpVersion.isBlank()) {
                youtubeDlManager.getYtDlpVersion()
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            AppLocaleManager.applyLanguage(language)
        }
    }

    fun setDownloadSubfolder(subfolder: String) {
        viewModelScope.launch { preferencesRepository.setDownloadSubfolder(subfolder) }
    }

    fun setUpdateChannel(channel: UpdateChannel) {
        viewModelScope.launch { preferencesRepository.setUpdateChannel(channel) }
    }

    fun setAutoUpdateYtDlp(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoUpdateYtDlp(enabled) }
    }

    fun updateYtDlpNow() {
        val channel = uiState.value.preferences.updateChannel
        viewModelScope.launch {
            transientState.update { it.copy(engineUpdateStatus = EngineUpdateStatus.Checking) }
            val result = youtubeDlManager.updateYtDlp(channel)
            transientState.update { it.copy(engineUpdateStatus = result) }
            when (result) {
                is EngineUpdateStatus.Updated -> _toastMessages.tryEmit("yt-dlp updated to ${result.version}")
                is EngineUpdateStatus.UpToDate -> _toastMessages.tryEmit("yt-dlp is up to date (${result.version})")
                is EngineUpdateStatus.Error -> _toastMessages.tryEmit(result.message)
                else -> Unit
            }
        }
    }

    fun setUseAria2c(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseAria2c(enabled) }
    }

    fun setConcurrentDownloads(limit: Int) {
        viewModelScope.launch { preferencesRepository.setConcurrentDownloads(limit) }
    }

    fun setDefaultVideoContainer(container: VideoContainer) {
        viewModelScope.launch { preferencesRepository.setDefaultVideoContainer(container) }
    }

    fun updatePostProcessing(
        embedThumbnail: Boolean = uiState.value.preferences.embedThumbnail,
        embedMetadata: Boolean = uiState.value.preferences.embedMetadata,
        embedSubtitles: Boolean = uiState.value.preferences.embedSubtitles,
        splitChapters: Boolean = uiState.value.preferences.splitChapters,
        sponsorBlockEnabled: Boolean = uiState.value.preferences.sponsorBlockEnabled
    ) {
        viewModelScope.launch {
            preferencesRepository.setPostProcessingOptions(
                embedThumbnail = embedThumbnail,
                embedMetadata = embedMetadata,
                embedSubtitles = embedSubtitles,
                splitChapters = splitChapters,
                sponsorBlockEnabled = sponsorBlockEnabled
            )
        }
    }

    fun setCustomCliArgs(args: String) {
        viewModelScope.launch {
            preferencesRepository.setCustomCliArgs(args)
            _toastMessages.tryEmit("Custom CLI template saved")
        }
    }

    fun saveProxySettings(
        type: ProxyType,
        host: String,
        portText: String,
        username: String,
        password: String
    ): String? {
        val port = portText.toIntOrNull() ?: if (type == ProxyType.NONE) 1080 else -1
        val validation = ProxyConfigValidator.validateAndBuildUri(
            type = type,
            host = host,
            port = port,
            username = username,
            password = password
        )
        if (validation is ProxyConfigValidator.ValidationResult.Invalid) {
            return validation.reason
        }
        viewModelScope.launch {
            preferencesRepository.saveProxyConfig(
                type = type,
                host = host,
                port = port.coerceIn(1, 65535),
                username = username,
                password = if (password.isEmpty() && type != ProxyType.NONE) null else password
            )
            _toastMessages.tryEmit(
                if (type == ProxyType.NONE) "Proxy disabled" else "${type.name} proxy saved"
            )
        }
        return null
    }

    fun captureWebViewCookies(urls: List<String>) {
        viewModelScope.launch {
            val savedCount = cookieManager.captureFromWebView(urls)
            _toastMessages.tryEmit(
                if (savedCount > 0) "Encrypted & saved $savedCount session cookies"
                else "No session cookies found for this page"
            )
        }
    }

    fun clearSavedCookies() {
        viewModelScope.launch {
            cookieManager.clearAllCookies()
            _toastMessages.tryEmit("All saved cookies cleared")
        }
    }

    fun updatePrivacy(
        incognitoMode: Boolean? = null,
        nsfwBlurMask: Boolean? = null,
        biometricVaultLock: Boolean? = null,
        clipboardAutoDetect: Boolean? = null
    ) {
        viewModelScope.launch {
            preferencesRepository.setPrivacyOptions(
                incognitoMode = incognitoMode,
                nsfwBlurMask = nsfwBlurMask,
                biometricVaultLock = biometricVaultLock,
                clipboardAutoDetect = clipboardAutoDetect
            )
        }
    }

    fun checkForAppUpdates() {
        viewModelScope.launch {
            transientState.update { it.copy(isCheckingAppUpdate = true) }
            val result = gitHubReleaseChecker.checkLatestRelease()
            transientState.update {
                it.copy(
                    isCheckingAppUpdate = false,
                    latestRelease = result.getOrNull()
                )
            }
            result.onSuccess { release ->
                _toastMessages.tryEmit(
                    if (release.isNewer) "Update available: ${release.tagName}"
                    else "You're running the latest CyberMux (${release.tagName})"
                )
            }.onFailure { err ->
                _toastMessages.tryEmit("Update check failed: ${err.message ?: "Offline"}")
            }
        }
    }

    companion object {
        const val CYBERMUX_YOUTUBE_URL = "https://youtube.com/@cybermux"
        const val CYBERMUX_TELEGRAM_URL = "https://t.me/cyber_mux"
    }
}
