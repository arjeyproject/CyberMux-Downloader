package com.example

import com.example.ui.onboarding.SoftGateState
import com.example.ui.onboarding.SoftGateStateMachine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoftGateStateMachineTest {

    @Test
    fun `initial state starts locked when not yet unlocked`() {
        val machine = SoftGateStateMachine(initialUnlocked = false)
        assertEquals(SoftGateState.Locked, machine.state)
    }

    @Test
    fun `hydrate immediately unlocks when persisted preference is unlocked`() {
        val machine = SoftGateStateMachine(initialUnlocked = false)
        val state = machine.hydrate(isUnlocked = true, persistedClickedAtMs = 0L)
        assertEquals(SoftGateState.Unlocked, state)
    }

    @Test
    fun `returning before 2 seconds keeps awaiting state and flags returnedTooEarly`() {
        val machine = SoftGateStateMachine(minAwayDurationMs = 2_000L)
        machine.onSubscribeClicked(nowMs = 10_000L)
        assertEquals(SoftGateState.AwaitingReturn(10_000L, returnedTooEarly = false), machine.state)

        val resumedEarly = machine.onAppResumed(nowMs = 11_200L)
        assertTrue(resumedEarly is SoftGateState.AwaitingReturn)
        assertTrue((resumedEarly as SoftGateState.AwaitingReturn).returnedTooEarly)
    }

    @Test
    fun `returning after 2 or more seconds transitions to Verifying then Unlocked`() {
        val machine = SoftGateStateMachine(minAwayDurationMs = 2_000L)
        machine.onSubscribeClicked(nowMs = 10_000L)

        val verifying = machine.onAppResumed(nowMs = 12_500L)
        assertEquals(SoftGateState.Verifying, verifying)

        val unlocked = machine.onVerificationFinished()
        assertEquals(SoftGateState.Unlocked, unlocked)
    }

    @Test
    fun `resuming without clicking subscribe stays Locked`() {
        val machine = SoftGateStateMachine()
        val state = machine.onAppResumed(nowMs = 50_000L)
        assertEquals(SoftGateState.Locked, state)
    }

    @Test
    fun `external launch unavailable safeguard enters Verifying so user is never stuck`() {
        val machine = SoftGateStateMachine()
        val verifying = machine.onExternalLaunchUnavailable()
        assertEquals(SoftGateState.Verifying, verifying)

        val unlocked = machine.onVerificationFinished()
        assertEquals(SoftGateState.Unlocked, unlocked)
        assertFalse(machine.state is SoftGateState.Locked)
    }
}
