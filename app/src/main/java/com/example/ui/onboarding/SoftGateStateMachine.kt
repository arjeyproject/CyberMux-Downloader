package com.example.ui.onboarding

sealed class SoftGateState {
    data object Locked : SoftGateState()
    data class AwaitingReturn(val clickedAtMs: Long, val returnedTooEarly: Boolean = false) : SoftGateState()
    data object Verifying : SoftGateState()
    data object Unlocked : SoftGateState()
}

/**
 * Pure, deterministic state machine driving the CyberMux first-launch YouTube Soft-Gate.
 * Enforces the minimum away duration (>= 2000ms) before entering the 2.5s scanning phase,
 * and never requires OAuth or API keys.
 */
class SoftGateStateMachine(
    initialUnlocked: Boolean = false,
    private val minAwayDurationMs: Long = DEFAULT_MIN_AWAY_MS
) {
    var state: SoftGateState = if (initialUnlocked) SoftGateState.Unlocked else SoftGateState.Locked
        private set

    fun hydrate(isUnlocked: Boolean, persistedClickedAtMs: Long): SoftGateState {
        state = when {
            isUnlocked -> SoftGateState.Unlocked
            persistedClickedAtMs > 0L && state is SoftGateState.Locked ->
                SoftGateState.AwaitingReturn(clickedAtMs = persistedClickedAtMs)
            else -> state
        }
        return state
    }

    fun onSubscribeClicked(nowMs: Long): SoftGateState {
        if (state is SoftGateState.Unlocked || state is SoftGateState.Verifying) return state
        state = SoftGateState.AwaitingReturn(clickedAtMs = nowMs, returnedTooEarly = false)
        return state
    }

    fun onAppResumed(nowMs: Long): SoftGateState {
        val current = state
        if (current !is SoftGateState.AwaitingReturn) return current

        val elapsed = nowMs - current.clickedAtMs
        state = if (elapsed >= minAwayDurationMs) {
            SoftGateState.Verifying
        } else {
            current.copy(returnedTooEarly = true)
        }
        return state
    }

    /**
     * Anti-bug fallback when no external browser or YouTube app is installed on the device:
     * transitions directly into verification so the user is never soft-locked.
     */
    fun onExternalLaunchUnavailable(): SoftGateState {
        if (state is SoftGateState.Unlocked) return state
        state = SoftGateState.Verifying
        return state
    }

    fun onVerificationFinished(): SoftGateState {
        if (state is SoftGateState.Verifying) {
            state = SoftGateState.Unlocked
        }
        return state
    }

    companion object {
        const val DEFAULT_MIN_AWAY_MS = 2_000L
        const val VERIFICATION_SCAN_MS = 2_500L
        const val UNLOCK_CELEBRATION_MS = 1_150L
    }
}
