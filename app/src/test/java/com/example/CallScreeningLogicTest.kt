package com.example

import com.example.core.domain.CallBackgroundType
import com.example.core.domain.OfflineAreaCodeLookup
import com.example.core.telecom.OneDialCallScreeningService
import com.example.feature.incall.computeSafeDimPercent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallScreeningLogicTest {

    @Test
    fun quietHoursWindow_handlesOvernightSameDayAndEqualBounds() {
        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(23, 22, 7))
        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(0, 22, 7))
        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(6, 22, 7))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(7, 22, 7))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(14, 22, 7))

        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(9, 9, 17))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(17, 9, 17))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(10, 10, 10))
    }

    @Test
    fun repeatCallerBypass_requiresToggleAndPriorRecentCall() {
        assertTrue(OneDialCallScreeningService.isRepeatCallerAllowed(recentCallsInWindow = 1, allowRepeat = true))
        assertTrue(OneDialCallScreeningService.isRepeatCallerAllowed(recentCallsInWindow = 3, allowRepeat = true))
        assertFalse(OneDialCallScreeningService.isRepeatCallerAllowed(recentCallsInWindow = 0, allowRepeat = true))
        assertFalse(OneDialCallScreeningService.isRepeatCallerAllowed(recentCallsInWindow = 2, allowRepeat = false))
    }

    @Test
    fun offlineAreaCodeLookup_resolvesCountryAreaAndTelemarketerTags() {
        assertEquals("Telemarketer", OfflineAreaCodeLookup.lookup("1408881234"))
        assertEquals("Telemarketer", OfflineAreaCodeLookup.lookup("+91 140 555 1234"))
        assertEquals("Bengaluru, IN", OfflineAreaCodeLookup.lookup("+918012345678"))
        assertEquals("San Francisco, CA", OfflineAreaCodeLookup.lookup("+1 (415) 555-0142"))
        assertEquals("Toll-Free", OfflineAreaCodeLookup.lookup("8005550199"))
        assertEquals("United Kingdom", OfflineAreaCodeLookup.lookup("+447911123456"))
        assertNull(OfflineAreaCodeLookup.lookup("12"))
    }

    @Test
    fun computeSafeDimPercent_enforcesMinimumContrastWhenGuardEnabled() {
        assertEquals(34, computeSafeDimPercent(CallBackgroundType.IMAGE, 10, autoContrastGuard = true, paletteLuminance = 0.5f))
        assertEquals(34, computeSafeDimPercent(CallBackgroundType.VIDEO, 0, autoContrastGuard = true, paletteLuminance = 0.5f))
        assertEquals(42, computeSafeDimPercent(CallBackgroundType.GRADIENT, 15, autoContrastGuard = true, paletteLuminance = 0.4f))
        assertEquals(22, computeSafeDimPercent(CallBackgroundType.GRADIENT, 5, autoContrastGuard = true, paletteLuminance = 0.1f))
        assertEquals(65, computeSafeDimPercent(CallBackgroundType.IMAGE, 65, autoContrastGuard = true, paletteLuminance = 0.5f))
        assertEquals(10, computeSafeDimPercent(CallBackgroundType.IMAGE, 10, autoContrastGuard = false, paletteLuminance = 0.5f))
        assertEquals(80, computeSafeDimPercent(CallBackgroundType.IMAGE, 120, autoContrastGuard = false, paletteLuminance = 0.5f))
    }
}
