package com.example

import android.telecom.Call
import com.example.core.domain.ContactModel
import com.example.core.telecom.ActiveCallUiState
import com.example.core.telecom.CallStateHolder
import com.example.core.telecom.CallerFastCache
import com.example.core.telecom.FastCallerMeta
import com.example.core.ui.OneDialMotion
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4PerformanceTest {

    @After
    fun tearDown() {
        CallerFastCache.clear()
        CallStateHolder.clear()
    }

    @Test
    fun callerFastCache_normalizesLookupAndCapsAtMaxEntries() {
        CallerFastCache.put(
            "+1 (415) 555-0199",
            FastCallerMeta(displayName = "Alex Mercer", photoUri = "content://photo/1", hasCustomTheme = true)
        )
        val hit = CallerFastCache.get("14155550199")
        assertNotNull(hit)
        assertEquals("Alex Mercer", hit?.displayName)
        assertEquals("content://photo/1", hit?.photoUri)
        assertTrue(hit?.hasCustomTheme == true)

        assertNull(CallerFastCache.get("+19999990000"))

        val contacts = (1..620).map { i ->
            ContactModel(
                contactId = i.toLong(),
                lookupKey = "k$i",
                displayName = "Contact $i",
                phoneNumber = "+1415555%04d".format(i),
                normalizedNumber = "1415555%04d".format(i),
                t9Key = "2668228",
                photoUri = null,
                isStarred = i <= 10,
                label = "Mobile",
                initials = "C",
                colorIndex = i % 6,
                sectionLetter = "C"
            )
        }
        CallerFastCache.warmFromContacts(contacts, customThemeNumbers = setOf("14155550001"))
        assertTrue(CallerFastCache.size() <= CallerFastCache.MAX_ENTRIES)
        assertTrue(CallerFastCache.get("14155550001")?.hasCustomTheme == true)
    }

    @Test
    fun callStateHolder_hydratesMatchingActiveCallWithoutClobberingOtherFields() {
        CallStateHolder.updateState(
            ActiveCallUiState(
                hasCall = true,
                number = "+14155550142",
                displayName = "+14155550142",
                state = Call.STATE_RINGING,
                isMuted = true
            )
        )

        // Ignored when target number differs
        CallStateHolder.hydrateCallerMetadata(
            targetNumber = "+10000000000",
            displayName = "Wrong Caller",
            photoUri = "content://wrong",
            hasCustomTheme = true
        )
        assertEquals("+14155550142", CallStateHolder.callState.value.displayName)
        assertFalse(CallStateHolder.callState.value.isHydrated)

        // Merges smoothly for matching number
        CallStateHolder.hydrateCallerMetadata(
            targetNumber = "+14155550142",
            displayName = "Maya Lin",
            photoUri = "content://maya",
            hasCustomTheme = true
        )
        val state = CallStateHolder.callState.value
        assertEquals("Maya Lin", state.displayName)
        assertEquals("content://maya", state.photoUri)
        assertTrue(state.hasCustomTheme)
        assertTrue(state.isHydrated)
        assertTrue(state.isMuted)
        assertEquals(Call.STATE_RINGING, state.state)
    }

    @Test
    fun oneDialMotion_shouldCompleteSwipeHandlesDistanceAndVelocityFlick() {
        // Right swipe distance threshold
        assertTrue(OneDialMotion.shouldCompleteSwipe(offsetPx = 120f, thresholdPx = 100f, velocityPxPerSec = 0f, positiveDirection = true))
        // Right quick flick below full distance
        assertTrue(OneDialMotion.shouldCompleteSwipe(offsetPx = 35f, thresholdPx = 100f, velocityPxPerSec = 1500f, positiveDirection = true))
        // Too short & slow
        assertFalse(OneDialMotion.shouldCompleteSwipe(offsetPx = 20f, thresholdPx = 100f, velocityPxPerSec = 200f, positiveDirection = true))
        // Left quick flick
        assertTrue(OneDialMotion.shouldCompleteSwipe(offsetPx = -40f, thresholdPx = 100f, velocityPxPerSec = -1600f, positiveDirection = false))
        // Wrong direction velocity ignored
        assertFalse(OneDialMotion.shouldCompleteSwipe(offsetPx = -40f, thresholdPx = 100f, velocityPxPerSec = 1600f, positiveDirection = false))
    }
}
