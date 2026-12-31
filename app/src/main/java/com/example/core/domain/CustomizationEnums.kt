package com.example.core.domain

import androidx.compose.runtime.Immutable

// Layer 1: Theme & Surface
enum class SurfaceStyle { FLAT, ELEVATED, OUTLINED }
enum class AppFontFamily { JAKARTA, INTER, SYSTEM, MONO }
enum class AppFontWeight { REGULAR, MEDIUM, BOLD }
enum class IconStrokeStyle { ROUNDED, SHARP, OUTLINED }
enum class StatusBarTintMode { AUTO, LIGHT, DARK }
enum class RippleIntensity { OFF, SUBTLE, STRONG }

// Layer 2: Caller Screen Studio & Pro Video/Photo Framing
enum class CallBackgroundType { DEFAULT, IMAGE, VIDEO, GRADIENT }
enum class CallAnswerStyle { ONE_UI_SWIPE, HORIZONTAL_SLIDER, DUAL_BUTTONS }
enum class CallAvatarLayout { LARGE_CIRCLE, FULL_BLEED, COMPACT_TOP, HIDDEN }
enum class OngoingButtonGrid { GRID_3X2, BAR_4_PILL, FLOATING_DOCK }
enum class CallButtonShape { CIRCLE, SQUIRCLE, PILL }
enum class MediaScaleMode { FILL, FIT, ZOOM, STRETCH }
enum class VideoAudioMode { MUTE, SOFT, FULL }
enum class CallerNamePosition { TOP, CENTER, BOTTOM }
enum class PulseRingStyle { OFF, SUBTLE, GLOW }

// Layer 3: Keypad Architecture
enum class KeypadHeightMode { COMPACT, STANDARD, TALL }
enum class KeypadKeyShape { NONE, CIRCLE, ROUNDED_BOX }
enum class T9HighlightStyle { ACCENT, BOLD, UNDERLINE }
enum class HapticStrength { OFF, LIGHT, CRISP }
enum class KeypadSpacingMode { TIGHT, NORMAL, WIDE }
enum class DigitFontWeight { LIGHT, REGULAR, BOLD }
enum class CallButtonWidthMode { COMPACT, WIDE, FULL }
enum class HandShiftMode { CENTER, LEFT, RIGHT }
enum class DtmfDurationMode { SHORT, NORMAL, LONG }

// Layer 4: Recents & List Anatomy
enum class RowDensity { COMPACT, DEFAULT, COMFORTABLE }
enum class RecentsAvatarStyle { CIRCLE, SQUIRCLE, INITIALS_ONLY, HIDDEN }
enum class RecentsTimeFormat { RELATIVE, CLOCK_12H, CLOCK_24H }
enum class RecentsTapAction { EXPAND_ACTIONS, CALL_IMMEDIATELY, OPEN_DETAILS }
enum class DateHeaderStyle { BOLD, PILL, MINIMAL }
enum class MissedNameHighlight { RED, BOLD, NORMAL }
enum class DurationFormatStyle { LABELED, COLON }
enum class ExpandRowAnimation { SPRING, FAST, INSTANT }

// Layer 5: Swipe & Gestures
enum class DeepSwipeRightAction { OFF, SIM_2, WHATSAPP, VIDEO }
enum class SwipeColorMode { DEFAULT, ACCENT, CUSTOM }
enum class SwipeIconScale { SMALL, NORMAL, LARGE }
enum class FlickSensitivity { LOW, MEDIUM, HIGH }

// Layer 6: Navigation & One UI Header
enum class HeaderCollapseMode { FULL, COMPACT, OFF }
enum class StartTabOption { KEYPAD, RECENTS, CONTACTS, LAST_USED }
enum class BottomBarStyle { DOCKED, FLOATING_PILL, MINIMAL_ICONS }
enum class DialerTabId { KEYPAD, RECENTS, CONTACTS, STATS }
enum class HeaderHeightMode { COMPACT, STANDARD, TALL }
enum class HeaderTitleAlignment { START, CENTER }
enum class BottomBarLabelMode { ALWAYS, SELECTED, HIDDEN }
enum class ActiveTabIndicatorStyle { PILL, DOT, UNDERLINE, NONE }
enum class TabTransitionStyle { SLIDE, FADE, INSTANT }

// Layer 7: Contacts & Fast-Scroller
enum class ContactSortOrder { FIRST_NAME, LAST_NAME }
enum class FavoritesLayout { HORIZONTAL, GRID, HIDDEN }
enum class FastScrollerPosition { RIGHT, LEFT, HIDDEN }
enum class ScrollerTrackWidth { SLIM, NORMAL, WIDE }
enum class ScrollerBubbleShape { CIRCLE, TEARDROP, PILL }
enum class SearchMatchHighlight { ACCENT, BOLD, BACKGROUND }

// Layer 8: Dual-SIM, Audio & Call Behavior
enum class ReturnBannerStyle { PILL, FULL_BAR }
enum class PostCallDelayMode { INSTANT, ONE_SEC, TWO_SEC }
enum class PostCallAutoDismissMode { OFF, FIVE_SEC, TEN_SEC }

// Layer 9: Missed Call Notifications & Protection
enum class MissedNotificationPreset {
    ONE_UI_CLASSIC,
    ONE_UI_DARK_PILL,
    AMOLED_MINIMAL,
    ACCENT_GLOW,
    COMPACT_ACTION_BAR,
    VIP_PRIORITY_CARD,
    STEALTH_PRIVACY
}
enum class NotificationAvatarShape { CIRCLE, SQUIRCLE, HIDDEN }
enum class NotificationAccentMode { RED, APP_ACCENT, MONOCHROME }
enum class NotificationLockPrivacy { SHOW_ALL, NAME_ONLY, HIDE_CONTENT }
enum class NotificationVibrationPattern { DEFAULT, DOUBLE, SHORT, SILENT }
enum class MissedNotificationAction { CALL_BACK, MESSAGE, WHATSAPP, REMIND_15M }

// Layer 10: Motion, Presets & Performance
enum class AnimationSpeedMode { HALF, NORMAL, SLOW, OFF }
enum class LowRamVideoFallbackMode { AUTO, ALWAYS, OFF }

enum class CustomizationLayer(val id: Int) {
    THEME(1),
    CALLER_STUDIO(2),
    KEYPAD(3),
    RECENTS(4),
    SWIPE(5),
    NAVIGATION(6),
    CONTACTS(7),
    SIM_BEHAVIOR(8),
    PROTECTION(9),
    PRESETS(10)
}

/**
 * Unified pro video/photo framing configuration shared by global Caller Studio and per-contact themes.
 */
@Immutable
data class MediaFramingConfig(
    val scaleMode: MediaScaleMode = MediaScaleMode.FILL,
    val zoomPercent: Int = 100,
    val panX: Int = 0,
    val panY: Int = 0,
    val rotationDeg: Int = 0,
    val mirror: Boolean = false,
    val brightnessPercent: Int = 0,
    val contrastPercent: Int = 100,
    val saturationPercent: Int = 100,
    val playbackSpeed: Float = 1.0f,
    val videoAudioMode: VideoAudioMode = VideoAudioMode.MUTE,
    val loopStartPercent: Int = 0,
    val loopEndPercent: Int = 100
) {
    fun normalizedPanX(): Float = (panX.coerceIn(-100, 100)) / 100f
    fun normalizedPanY(): Float = (panY.coerceIn(-100, 100)) / 100f
    fun zoomScale(): Float = (zoomPercent.coerceIn(100, 300)) / 100f
    fun sanitizedRotation(): Int {
        val snapped = ((rotationDeg % 360) + 360) % 360
        return when {
            snapped < 45 -> 0
            snapped < 135 -> 90
            snapped < 225 -> 180
            snapped < 315 -> 270
            else -> 0
        }
    }

    companion object {
        val DEFAULT = MediaFramingConfig()
        val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f)
        val ROTATION_OPTIONS = listOf(0, 90, 180, 270)
    }
}
