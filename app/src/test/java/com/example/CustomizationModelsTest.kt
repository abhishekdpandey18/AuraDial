package com.example

import com.example.core.domain.BottomBarStyle
import com.example.core.domain.BuiltInThemePresets
import com.example.core.domain.CallAnswerStyle
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.CustomizationLayer
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.DialerTabId
import com.example.core.domain.KeypadHeightMode
import com.example.core.domain.RecentsTimeFormat
import com.example.core.domain.RowDensity
import com.example.core.domain.parseHexColorLong
import com.example.core.telecom.OneDialCallScreeningService
import com.example.ui.theme.ThemeMode
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomizationModelsTest {

    @Test
    fun jsonRoundTrip_preservesAllFields() {
        val original = DialerCustomizationState(
            themeMode = ThemeMode.AMOLED_BLACK,
            useDynamicColor = true,
            accentHex = "#1C7DF7",
            cardCornerRadiusDp = 18,
            callBackgroundType = CallBackgroundType.GRADIENT,
            callGradientPresetIndex = 2,
            callBackgroundDimPercent = 55,
            callBackgroundBlurDp = 10,
            callBackgroundVignettePercent = 60,
            callAnswerStyle = CallAnswerStyle.HORIZONTAL_SLIDER,
            keypadHeight = KeypadHeightMode.TALL,
            keypadDigitSizeSp = 36,
            recentsDensity = RowDensity.COMPACT,
            recentsTimeFormat = RecentsTimeFormat.RELATIVE,
            swipeTriggerPercent = 40,
            bottomBarStyle = BottomBarStyle.FLOATING_PILL,
            tabOrder = listOf(DialerTabId.RECENTS, DialerTabId.KEYPAD, DialerTabId.STATS, DialerTabId.CONTACTS),
            hiddenTabs = setOf(DialerTabId.STATS),
            quietHoursEnabled = true,
            quietHoursStartHour = 23,
            quietHoursEndHour = 6
        )

        val parsed = DialerCustomizationState.fromJson(original.toJson())
        assertEquals(original, parsed)
    }

    @Test
    fun resetLayer_onlyResetsTargetedLayer() {
        val customized = DialerCustomizationState(
            themeMode = ThemeMode.AMOLED_BLACK,
            keypadDigitSizeSp = 38,
            swipeTriggerPercent = 42,
            sampleDataEnabled = true
        )

        val afterKeypadReset = customized.resetLayer(CustomizationLayer.KEYPAD)
        assertEquals(32, afterKeypadReset.keypadDigitSizeSp)
        assertEquals(ThemeMode.AMOLED_BLACK, afterKeypadReset.themeMode)
        assertEquals(42, afterKeypadReset.swipeTriggerPercent)
        assertTrue(afterKeypadReset.sampleDataEnabled)
    }

    @Test
    fun visibleTabsInOrder_fallsBackToKeypadIfAllHidden() {
        val state = DialerCustomizationState(
            hiddenTabs = DialerTabId.entries.toSet()
        )
        assertEquals(listOf(DialerTabId.KEYPAD), state.visibleTabsInOrder())
    }

    @Test
    fun builtInPresets_containsFivePresets() {
        assertEquals(5, BuiltInThemePresets.ALL.size)
        assertTrue(BuiltInThemePresets.ALL.all { it.isBuiltIn })
        assertTrue(BuiltInThemePresets.ALL.any { it.name == "Expressive Neon" })
    }

    @Test
    fun parseHexColorLong_handlesValidAndInvalidHex() {
        assertEquals(0xFF1C7DF7L, parseHexColorLong("#1C7DF7"))
        assertEquals(0xFF00B755L, parseHexColorLong("invalid", 0xFF00B755L))
    }

    @Test
    fun quietHoursWindow_handlesOvernightAndSameDay() {
        // Overnight window 22:00 -> 07:00
        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(23, 22, 7))
        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(2, 22, 7))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(12, 22, 7))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(7, 22, 7))

        // Same-day window 09:00 -> 17:00
        assertTrue(OneDialCallScreeningService.isHourInQuietWindow(10, 9, 17))
        assertFalse(OneDialCallScreeningService.isHourInQuietWindow(18, 9, 17))
    }

    @Test
    fun vignettePercent_clampsInFromJsonAndResetsWithCallerStudio() {
        val overMax = DialerCustomizationState.fromJson(JSONObject("""{"callBackgroundVignettePercent":120}"""))
        assertEquals(80, overMax.callBackgroundVignettePercent)

        val underMin = DialerCustomizationState.fromJson(JSONObject("""{"callBackgroundVignettePercent":-15}"""))
        assertEquals(0, underMin.callBackgroundVignettePercent)

        val customized = DialerCustomizationState(
            callBackgroundVignettePercent = 65,
            themeMode = ThemeMode.AMOLED_BLACK
        )
        val afterReset = customized.resetLayer(CustomizationLayer.CALLER_STUDIO)
        assertEquals(25, afterReset.callBackgroundVignettePercent)
        assertEquals(ThemeMode.AMOLED_BLACK, afterReset.themeMode)
    }
}
