package com.example.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLocaleManager
import com.example.data.local.PreferencesRepository
import com.example.domain.model.AppLanguage
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val gateState: SoftGateState = SoftGateState.Locked,
    val scanProgress: Float = 0f,
    val showCelebration: Boolean = false,
    val language: AppLanguage = AppLanguage.ENGLISH
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val stateMachine = SoftGateStateMachine()
    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    private var verificationJob: Job? = null

    init {
        viewModelScope.launch {
            preferencesRepository.preferencesFlow.collect { prefs ->
                val updated = stateMachine.hydrate(
                    isUnlocked = prefs.isAppUnlocked,
                    persistedClickedAtMs = prefs.gateClickedAt
                )
                _uiState.update { current ->
                    current.copy(
                        gateState = updated,
                        language = prefs.language
                    )
                }
            }
        }
    }

    fun onLanguageSelected(language: AppLanguage) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            AppLocaleManager.applyLanguage(language)
        }
    }

    fun onSubscribeClicked(externalIntentLaunched: Boolean) {
        val now = System.currentTimeMillis()
        if (externalIntentLaunched) {
            val next = stateMachine.onSubscribeClicked(now)
            _uiState.update { it.copy(gateState = next) }
            viewModelScope.launch {
                preferencesRepository.recordGateClicked(now)
            }
        } else {
            // Safeguard: device has neither YouTube nor a browser installed
            val next = stateMachine.onExternalLaunchUnavailable()
            _uiState.update { it.copy(gateState = next) }
            if (next is SoftGateState.Verifying) {
                startVerificationSequence()
            }
        }
    }

    fun onHostResumed() {
        val next = stateMachine.onAppResumed(System.currentTimeMillis())
        _uiState.update { it.copy(gateState = next) }
        if (next is SoftGateState.Verifying) {
            startVerificationSequence()
        }
    }

    private fun startVerificationSequence() {
        if (verificationJob?.isActive == true) return
        verificationJob = viewModelScope.launch {
            val steps = 50
            val stepDelay = SoftGateStateMachine.VERIFICATION_SCAN_MS / steps
            for (i in 1..steps) {
                delay(stepDelay)
                _uiState.update { it.copy(scanProgress = i / steps.toFloat()) }
            }

            val unlocked = stateMachine.onVerificationFinished()
            _uiState.update {
                it.copy(
                    gateState = unlocked,
                    scanProgress = 1f,
                    showCelebration = true
                )
            }
            delay(SoftGateStateMachine.UNLOCK_CELEBRATION_MS)
            preferencesRepository.setAppUnlocked(true)
        }
    }

    companion object {
        const val CYBERMUX_YOUTUBE_URL = "https://youtube.com/@cybermux"
    }
}
