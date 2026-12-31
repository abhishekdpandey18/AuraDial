package com.example

import android.telecom.Call
import com.example.core.telecom.ActiveCallUiState
import com.example.core.telecom.CallStateHolder
import com.example.core.telecom.MissedCallEvent
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InCallGuardTest {

    @After
    fun tearDown() {
        CallStateHolder.clear()
    }

    @Test
    fun isLiveCallState_acceptsOnlyActiveStates() {
        assertTrue(CallStateHolder.isLiveCallState(Call.STATE_RINGING))
        assertTrue(CallStateHolder.isLiveCallState(Call.STATE_DIALING))
        assertTrue(CallStateHolder.isLiveCallState(Call.STATE_CONNECTING))
        assertTrue(CallStateHolder.isLiveCallState(Call.STATE_ACTIVE))
        assertTrue(CallStateHolder.isLiveCallState(Call.STATE_HOLDING))

        assertFalse(CallStateHolder.isLiveCallState(Call.STATE_DISCONNECTED))
        assertFalse(CallStateHolder.isLiveCallState(Call.STATE_DISCONNECTING))
        assertFalse(CallStateHolder.isLiveCallState(Call.STATE_NEW))
    }

    @Test
    fun hasLiveCall_guardsPhantomDisconnectedWake() {
        CallStateHolder.clear()
        assertFalse(CallStateHolder.hasLiveCall())

        CallStateHolder.updateState(
            ActiveCallUiState(
                hasCall = true,
                number = "+15550101234",
                state = Call.STATE_DISCONNECTED
            )
        )
        assertFalse(CallStateHolder.hasLiveCall())

        CallStateHolder.updateState(
            ActiveCallUiState(
                hasCall = true,
                number = "+15550101234",
                state = Call.STATE_RINGING
            )
        )
        assertTrue(CallStateHolder.hasLiveCall())
    }

    @Test
    fun clearAndFinish_clearsStateAndEmitsFinishEvent() = runTest {
        CallStateHolder.updateState(
            ActiveCallUiState(
                hasCall = true,
                number = "+15550101234",
                state = Call.STATE_RINGING
            )
        )
        val finishDeferred = async { CallStateHolder.finishInCallEvents.first() }
        testScheduler.runCurrent()

        CallStateHolder.clearAndFinish()
        finishDeferred.await()

        assertFalse(CallStateHolder.hasLiveCall())
        assertFalse(CallStateHolder.callState.value.hasCall)
    }

    @Test
    fun emitMissedCall_deliversMissedCallEvent() = runTest {
        val deferred = async { CallStateHolder.missedCallEvents.first() }
        testScheduler.runCurrent()

        val expected = MissedCallEvent(
            rawNumber = "+15550148820",
            displayName = "Test Caller",
            timestampMillis = 123456L
        )
        CallStateHolder.emitMissedCall(expected)

        val actual = deferred.await()
        assertEquals(expected, actual)
    }
}
