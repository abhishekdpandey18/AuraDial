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

    @Test
    fun jsonRoundTrip_preservesAllNewCustomizationLayers() {
        val original = DialerCustomizationState(
            fontFamily = com.example.core.domain.AppFontFamily.MONO,
            fontWeight = com.example.core.domain.AppFontWeight.BOLD,
            cardBorderWidthDp = 2.0f,
            cardBorderOpacityPercent = 40,
            dialogCornerRadiusDp = 30,
            sheetScrimOpacityPercent = 65,
            highContrastOutlines = true,
            mediaScaleMode = com.example.core.domain.MediaScaleMode.ZOOM,
            mediaZoomPercent = 185,
            mediaPanX = -35,
            mediaPanY = 42,
            mediaRotationDeg = 90,
            mediaMirror = true,
            mediaBrightnessPercent = 15,
            mediaContrastPercent = 125,
            mediaSaturationPercent = 140,
            videoPlaybackSpeed = 1.25f,
            videoAudioMode = com.example.core.domain.VideoAudioMode.SOFT,
            videoLoopStartPercent = 10,
            videoLoopEndPercent = 85,
            callerNameSizeSp = 36,
            callerNamePosition = com.example.core.domain.CallerNamePosition.BOTTOM,
            pulseRingStyle = com.example.core.domain.PulseRingStyle.SUBTLE,
            missedNotifPreset = com.example.core.domain.MissedNotificationPreset.VIP_PRIORITY_CARD,
            missedNotifAvatarShape = com.example.core.domain.NotificationAvatarShape.SQUIRCLE,
            missedNotifAccent = com.example.core.domain.NotificationAccentMode.APP_ACCENT,
            missedNotifShowNumber = false,
            missedNotifShowTime = true,
            missedNotifShowCountBadge = true,
            missedNotifActions = listOf(
                com.example.core.domain.MissedNotificationAction.CALL_BACK,
                com.example.core.domain.MissedNotificationAction.WHATSAPP,
                com.example.core.domain.MissedNotificationAction.REMIND_15M
            ),
            missedNotifLockPrivacy = com.example.core.domain.NotificationLockPrivacy.NAME_ONLY,
            missedNotifGroupMultiple = false,
            missedNotifVibration = com.example.core.domain.NotificationVibrationPattern.DOUBLE,
            animationSpeed = com.example.core.domain.AnimationSpeedMode.HALF,
            lowRamVideoFallback = com.example.core.domain.LowRamVideoFallbackMode.OFF,
            autoCleanOrphanMedia = false,
            showDiagnosticsFrameCounter = true
        )

        val restored = DialerCustomizationState.fromJson(original.toJson())
        assertEquals(original, restored)
    }

    @Test
    fun framingHelpers_computeColorMatrixAndVideoVolume() {
        val identity = com.example.feature.incall.computeFramingColorMatrixValues(
            brightnessPercent = 0,
            contrastPercent = 100,
            saturationPercent = 100
        )
        org.junit.Assert.assertNull(identity)

        val boosted = requireNotNull(
            com.example.feature.incall.computeFramingColorMatrixValues(
                brightnessPercent = 50,
                contrastPercent = 120,
                saturationPercent = 0
            )
        )
        assertEquals(20, boosted.size)
        assertTrue(boosted[4] > 0f)
        // With saturation=0, R, G, and B output rows are identical luminance weights.
        assertEquals(boosted[0], boosted[5], 0.001f)
        assertEquals(boosted[5], boosted[10], 0.001f)

        assertEquals(0f, com.example.feature.incall.computeVideoVolume(false, com.example.core.domain.VideoAudioMode.FULL), 0.001f)
        assertEquals(0f, com.example.feature.incall.computeVideoVolume(true, com.example.core.domain.VideoAudioMode.MUTE), 0.001f)
        assertEquals(0.30f, com.example.feature.incall.computeVideoVolume(true, com.example.core.domain.VideoAudioMode.SOFT), 0.001f)
        assertEquals(1.0f, com.example.feature.incall.computeVideoVolume(true, com.example.core.domain.VideoAudioMode.FULL), 0.001f)
    }

    @Test
    fun missedNotificationPresets_stealthHidesDetailsAndActions() {
        val stealth = com.example.core.telecom.MissedCallNotificationManager.resolvePresetConfig(
            com.example.core.domain.MissedNotificationPreset.STEALTH_PRIVACY
        )
        assertTrue(stealth.isStealth)
        assertFalse(stealth.defaultShowNumber)
        assertFalse(stealth.defaultShowTime)
        assertFalse(stealth.defaultShowCountBadge)
        assertTrue(stealth.defaultActions.isEmpty())

        assertEquals(7, com.example.core.domain.MissedNotificationPreset.entries.size)
        com.example.core.domain.MissedNotificationPreset.entries.forEach { preset ->
            val cfg = com.example.core.telecom.MissedCallNotificationManager.resolvePresetConfig(preset)
            assertTrue(cfg.defaultActions.size <= 3)
        }
    }

    @Test
    fun motionSpeed_scalesTabTweenDuration() {
        val instant = com.example.core.ui.OneDialMotion.tabTweenFor(
            com.example.core.domain.AnimationSpeedMode.OFF,
            com.example.core.domain.TabTransitionStyle.SLIDE
        )
        assertEquals(0, instant.durationMillis)

        val instantStyle = com.example.core.ui.OneDialMotion.tabTweenFor(
            com.example.core.domain.AnimationSpeedMode.NORMAL,
            com.example.core.domain.TabTransitionStyle.INSTANT
        )
        assertEquals(0, instantStyle.durationMillis)

        val half = com.example.core.ui.OneDialMotion.tabTweenFor(
            com.example.core.domain.AnimationSpeedMode.HALF,
            com.example.core.domain.TabTransitionStyle.SLIDE
        )
        val normal = com.example.core.ui.OneDialMotion.tabTweenFor(
            com.example.core.domain.AnimationSpeedMode.NORMAL,
            com.example.core.domain.TabTransitionStyle.SLIDE
        )
        assertTrue(half.durationMillis < normal.durationMillis)
    }
}
