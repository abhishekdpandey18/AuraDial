package com.example.core.domain

import androidx.compose.runtime.Immutable
import com.example.ui.theme.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

// Layer 1: Theme & Surface
enum class SurfaceStyle { FLAT, ELEVATED, OUTLINED }

// Layer 2: Caller Screen Studio
enum class CallBackgroundType { DEFAULT, IMAGE, VIDEO, GRADIENT }
enum class CallAnswerStyle { ONE_UI_SWIPE, HORIZONTAL_SLIDER, DUAL_BUTTONS }
enum class CallAvatarLayout { LARGE_CIRCLE, FULL_BLEED, COMPACT_TOP, HIDDEN }
enum class OngoingButtonGrid { GRID_3X2, BAR_4_PILL, FLOATING_DOCK }
enum class CallButtonShape { CIRCLE, SQUIRCLE, PILL }

// Layer 3: Keypad Architecture
enum class KeypadHeightMode { COMPACT, STANDARD, TALL }
enum class KeypadKeyShape { NONE, CIRCLE, ROUNDED_BOX }
enum class T9HighlightStyle { ACCENT, BOLD, UNDERLINE }
enum class HapticStrength { OFF, LIGHT, CRISP }

// Layer 4: Recents & List Anatomy
enum class RowDensity { COMPACT, DEFAULT, COMFORTABLE }
enum class RecentsAvatarStyle { CIRCLE, SQUIRCLE, INITIALS_ONLY, HIDDEN }
enum class RecentsTimeFormat { RELATIVE, CLOCK_12H, CLOCK_24H }
enum class RecentsTapAction { EXPAND_ACTIONS, CALL_IMMEDIATELY, OPEN_DETAILS }

// Layer 6: Navigation & One UI Header
enum class HeaderCollapseMode { FULL, COMPACT, OFF }
enum class StartTabOption { KEYPAD, RECENTS, CONTACTS, LAST_USED }
enum class BottomBarStyle { DOCKED, FLOATING_PILL, MINIMAL_ICONS }

enum class DialerTabId { KEYPAD, RECENTS, CONTACTS, STATS }

// Layer 7: Contacts & Fast-Scroller
enum class ContactSortOrder { FIRST_NAME, LAST_NAME }
enum class FavoritesLayout { HORIZONTAL, GRID, HIDDEN }
enum class FastScrollerPosition { RIGHT, LEFT, HIDDEN }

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

@Immutable
data class DialerCustomizationState(
    // Layer 1: Theme & Surface
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val accentHex: String = "#00B755",
    val cardCornerRadiusDp: Int = 24,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.FLAT,

    // Layer 2: Caller Screen Studio (Animated Gradient default per user choice)
    val callBackgroundType: CallBackgroundType = CallBackgroundType.GRADIENT,
    val callMediaPath: String? = null,
    val callMediaIsVideo: Boolean = false,
    val callVideoAudioAsRingtone: Boolean = false,
    val callBackgroundDimPercent: Int = 32,
    val callBackgroundBlurDp: Int = 0,
    val callBackgroundVignettePercent: Int = 25,
    val callGradientPresetIndex: Int = 0,
    val callAnswerStyle: CallAnswerStyle = CallAnswerStyle.ONE_UI_SWIPE,
    val callAvatarLayout: CallAvatarLayout = CallAvatarLayout.LARGE_CIRCLE,
    val ongoingButtonGrid: OngoingButtonGrid = OngoingButtonGrid.GRID_3X2,
    val callButtonShape: CallButtonShape = CallButtonShape.CIRCLE,
    val showCallerNotesOnScreen: Boolean = true,
    val autoContrastGuard: Boolean = true,

    // Layer 3: Keypad Architecture
    val keypadHeight: KeypadHeightMode = KeypadHeightMode.STANDARD,
    val keypadDigitSizeSp: Int = 32,
    val keypadKeyShape: KeypadKeyShape = KeypadKeyShape.NONE,
    val showKeypadSubLabels: Boolean = true,
    val t9HighlightStyle: T9HighlightStyle = T9HighlightStyle.ACCENT,
    val dtmfTonesEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.CRISP,

    // Layer 4: Recents & List Anatomy
    val recentsDensity: RowDensity = RowDensity.DEFAULT,
    val recentsAvatarStyle: RecentsAvatarStyle = RecentsAvatarStyle.CIRCLE,
    val recentsTimeFormat: RecentsTimeFormat = RecentsTimeFormat.CLOCK_12H,
    val groupConsecutiveCalls: Boolean = true,
    val showCallDurationAndSim: Boolean = true,
    val recentsTapAction: RecentsTapAction = RecentsTapAction.EXPAND_ACTIONS,

    // Layer 5: Swipe & Gestures
    val swipeRightAction: SwipeAction = SwipeAction.CALL,
    val swipeLeftAction: SwipeAction = SwipeAction.MESSAGE,
    val swipeTriggerPercent: Int = 30,
    val swipeHapticTick: Boolean = true,
    val confirmBeforeSwipeCall: Boolean = false,

    // Layer 6: Navigation & One UI Header
    val headerCollapseMode: HeaderCollapseMode = HeaderCollapseMode.FULL,
    val startTab: StartTabOption = StartTabOption.KEYPAD,
    val lastUsedTab: DialerTabId = DialerTabId.KEYPAD,
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.DOCKED,
    val tabOrder: List<DialerTabId> = listOf(
        DialerTabId.KEYPAD,
        DialerTabId.RECENTS,
        DialerTabId.CONTACTS,
        DialerTabId.STATS
    ),
    val hiddenTabs: Set<DialerTabId> = setOf(DialerTabId.STATS),

    // Layer 7: Contacts & Fast-Scroller
    val contactSortOrder: ContactSortOrder = ContactSortOrder.FIRST_NAME,
    val favoritesLayout: FavoritesLayout = FavoritesLayout.HORIZONTAL,
    val fastScrollerPosition: FastScrollerPosition = FastScrollerPosition.RIGHT,
    val showFastScrollerBubble: Boolean = true,
    val showIceBanner: Boolean = true,

    // Layer 8: Dual-SIM & Call Behavior
    val defaultSimPreference: DefaultSimPreference = DefaultSimPreference.ASK_EVERY_TIME,
    val perContactSimMemory: Boolean = true,
    val sim1Label: String = "SIM 1",
    val sim2Label: String = "SIM 2",
    val sim1ColorHex: String = "#00B755",
    val sim2ColorHex: String = "#1C7DF7",
    val postCallQuickSheetEnabled: Boolean = true,
    val flipToSilenceEnabled: Boolean = true,
    val autoSpeakerFlatEnabled: Boolean = false,
    val vibrateOnCallConnectEnd: Boolean = true,

    // Layer 9: Call Protection, Privacy & Quick Replies
    val blockUnknownNumbers: Boolean = false,
    val contactsOnlyMode: Boolean = false,
    val silentDropBlocked: Boolean = false,
    val quietHoursEnabled: Boolean = false,
    val quietHoursStartHour: Int = 22,
    val quietHoursEndHour: Int = 7,
    val quietHoursAllowStarred: Boolean = true,
    val quietHoursAllowRepeat: Boolean = true,
    val flagSecureEnabled: Boolean = false,
    val privacyLockEnabled: Boolean = false,
    val appLocaleTag: String = "",

    // Explicit preview toggle from Phase 1
    val sampleDataEnabled: Boolean = false
) {
    fun visibleTabsInOrder(): List<DialerTabId> {
        val visible = tabOrder.filterNot { it in hiddenTabs }
        return if (visible.isEmpty()) listOf(DialerTabId.KEYPAD) else visible
    }

    fun resetLayer(layer: CustomizationLayer): DialerCustomizationState {
        val defaults = DialerCustomizationState(sampleDataEnabled = sampleDataEnabled)
        return when (layer) {
            CustomizationLayer.THEME -> copy(
                themeMode = defaults.themeMode,
                useDynamicColor = defaults.useDynamicColor,
                accentHex = defaults.accentHex,
                cardCornerRadiusDp = defaults.cardCornerRadiusDp,
                surfaceStyle = defaults.surfaceStyle
            )
            CustomizationLayer.CALLER_STUDIO -> copy(
                callBackgroundType = defaults.callBackgroundType,
                callMediaPath = null,
                callMediaIsVideo = false,
                callVideoAudioAsRingtone = false,
                callBackgroundDimPercent = defaults.callBackgroundDimPercent,
                callBackgroundBlurDp = defaults.callBackgroundBlurDp,
                callBackgroundVignettePercent = defaults.callBackgroundVignettePercent,
                callGradientPresetIndex = defaults.callGradientPresetIndex,
                callAnswerStyle = defaults.callAnswerStyle,
                callAvatarLayout = defaults.callAvatarLayout,
                ongoingButtonGrid = defaults.ongoingButtonGrid,
                callButtonShape = defaults.callButtonShape,
                showCallerNotesOnScreen = defaults.showCallerNotesOnScreen,
                autoContrastGuard = defaults.autoContrastGuard
            )
            CustomizationLayer.KEYPAD -> copy(
                keypadHeight = defaults.keypadHeight,
                keypadDigitSizeSp = defaults.keypadDigitSizeSp,
                keypadKeyShape = defaults.keypadKeyShape,
                showKeypadSubLabels = defaults.showKeypadSubLabels,
                t9HighlightStyle = defaults.t9HighlightStyle,
                dtmfTonesEnabled = defaults.dtmfTonesEnabled,
                hapticStrength = defaults.hapticStrength
            )
            CustomizationLayer.RECENTS -> copy(
                recentsDensity = defaults.recentsDensity,
                recentsAvatarStyle = defaults.recentsAvatarStyle,
                recentsTimeFormat = defaults.recentsTimeFormat,
                groupConsecutiveCalls = defaults.groupConsecutiveCalls,
                showCallDurationAndSim = defaults.showCallDurationAndSim,
                recentsTapAction = defaults.recentsTapAction
            )
            CustomizationLayer.SWIPE -> copy(
                swipeRightAction = defaults.swipeRightAction,
                swipeLeftAction = defaults.swipeLeftAction,
                swipeTriggerPercent = defaults.swipeTriggerPercent,
                swipeHapticTick = defaults.swipeHapticTick,
                confirmBeforeSwipeCall = defaults.confirmBeforeSwipeCall
            )
            CustomizationLayer.NAVIGATION -> copy(
                headerCollapseMode = defaults.headerCollapseMode,
                startTab = defaults.startTab,
                bottomBarStyle = defaults.bottomBarStyle,
                tabOrder = defaults.tabOrder,
                hiddenTabs = defaults.hiddenTabs
            )
            CustomizationLayer.CONTACTS -> copy(
                contactSortOrder = defaults.contactSortOrder,
                favoritesLayout = defaults.favoritesLayout,
                fastScrollerPosition = defaults.fastScrollerPosition,
                showFastScrollerBubble = defaults.showFastScrollerBubble,
                showIceBanner = defaults.showIceBanner
            )
            CustomizationLayer.SIM_BEHAVIOR -> copy(
                defaultSimPreference = defaults.defaultSimPreference,
                perContactSimMemory = defaults.perContactSimMemory,
                sim1Label = defaults.sim1Label,
                sim2Label = defaults.sim2Label,
                sim1ColorHex = defaults.sim1ColorHex,
                sim2ColorHex = defaults.sim2ColorHex,
                postCallQuickSheetEnabled = defaults.postCallQuickSheetEnabled,
                flipToSilenceEnabled = defaults.flipToSilenceEnabled,
                autoSpeakerFlatEnabled = defaults.autoSpeakerFlatEnabled,
                vibrateOnCallConnectEnd = defaults.vibrateOnCallConnectEnd
            )
            CustomizationLayer.PROTECTION -> copy(
                blockUnknownNumbers = defaults.blockUnknownNumbers,
                contactsOnlyMode = defaults.contactsOnlyMode,
                silentDropBlocked = defaults.silentDropBlocked,
                quietHoursEnabled = defaults.quietHoursEnabled,
                quietHoursStartHour = defaults.quietHoursStartHour,
                quietHoursEndHour = defaults.quietHoursEndHour,
                quietHoursAllowStarred = defaults.quietHoursAllowStarred,
                quietHoursAllowRepeat = defaults.quietHoursAllowRepeat,
                flagSecureEnabled = defaults.flagSecureEnabled,
                privacyLockEnabled = defaults.privacyLockEnabled,
                appLocaleTag = defaults.appLocaleTag
            )
            CustomizationLayer.PRESETS -> defaults
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("themeMode", themeMode.name)
        put("useDynamicColor", useDynamicColor)
        put("accentHex", accentHex)
        put("cardCornerRadiusDp", cardCornerRadiusDp)
        put("surfaceStyle", surfaceStyle.name)

        put("callBackgroundType", callBackgroundType.name)
        put("callMediaPath", callMediaPath ?: JSONObject.NULL)
        put("callMediaIsVideo", callMediaIsVideo)
        put("callVideoAudioAsRingtone", callVideoAudioAsRingtone)
        put("callBackgroundDimPercent", callBackgroundDimPercent)
        put("callBackgroundBlurDp", callBackgroundBlurDp)
        put("callBackgroundVignettePercent", callBackgroundVignettePercent)
        put("callGradientPresetIndex", callGradientPresetIndex)
        put("callAnswerStyle", callAnswerStyle.name)
        put("callAvatarLayout", callAvatarLayout.name)
        put("ongoingButtonGrid", ongoingButtonGrid.name)
        put("callButtonShape", callButtonShape.name)
        put("showCallerNotesOnScreen", showCallerNotesOnScreen)
        put("autoContrastGuard", autoContrastGuard)

        put("keypadHeight", keypadHeight.name)
        put("keypadDigitSizeSp", keypadDigitSizeSp)
        put("keypadKeyShape", keypadKeyShape.name)
        put("showKeypadSubLabels", showKeypadSubLabels)
        put("t9HighlightStyle", t9HighlightStyle.name)
        put("dtmfTonesEnabled", dtmfTonesEnabled)
        put("hapticStrength", hapticStrength.name)

        put("recentsDensity", recentsDensity.name)
        put("recentsAvatarStyle", recentsAvatarStyle.name)
        put("recentsTimeFormat", recentsTimeFormat.name)
        put("groupConsecutiveCalls", groupConsecutiveCalls)
        put("showCallDurationAndSim", showCallDurationAndSim)
        put("recentsTapAction", recentsTapAction.name)

        put("swipeRightAction", swipeRightAction.name)
        put("swipeLeftAction", swipeLeftAction.name)
        put("swipeTriggerPercent", swipeTriggerPercent)
        put("swipeHapticTick", swipeHapticTick)
        put("confirmBeforeSwipeCall", confirmBeforeSwipeCall)

        put("headerCollapseMode", headerCollapseMode.name)
        put("startTab", startTab.name)
        put("lastUsedTab", lastUsedTab.name)
        put("bottomBarStyle", bottomBarStyle.name)
        put("tabOrder", JSONArray(tabOrder.map { it.name }))
        put("hiddenTabs", JSONArray(hiddenTabs.map { it.name }))

        put("contactSortOrder", contactSortOrder.name)
        put("favoritesLayout", favoritesLayout.name)
        put("fastScrollerPosition", fastScrollerPosition.name)
        put("showFastScrollerBubble", showFastScrollerBubble)
        put("showIceBanner", showIceBanner)

        put("defaultSimPreference", defaultSimPreference.name)
        put("perContactSimMemory", perContactSimMemory)
        put("sim1Label", sim1Label)
        put("sim2Label", sim2Label)
        put("sim1ColorHex", sim1ColorHex)
        put("sim2ColorHex", sim2ColorHex)
        put("postCallQuickSheetEnabled", postCallQuickSheetEnabled)
        put("flipToSilenceEnabled", flipToSilenceEnabled)
        put("autoSpeakerFlatEnabled", autoSpeakerFlatEnabled)
        put("vibrateOnCallConnectEnd", vibrateOnCallConnectEnd)

        put("blockUnknownNumbers", blockUnknownNumbers)
        put("contactsOnlyMode", contactsOnlyMode)
        put("silentDropBlocked", silentDropBlocked)
        put("quietHoursEnabled", quietHoursEnabled)
        put("quietHoursStartHour", quietHoursStartHour)
        put("quietHoursEndHour", quietHoursEndHour)
        put("quietHoursAllowStarred", quietHoursAllowStarred)
        put("quietHoursAllowRepeat", quietHoursAllowRepeat)
        put("flagSecureEnabled", flagSecureEnabled)
        put("privacyLockEnabled", privacyLockEnabled)
        put("appLocaleTag", appLocaleTag)
    }

    companion object {
        val ACCENT_PRESETS = listOf(
            "#00B755",
            "#1C7DF7",
            "#7C3AED",
            "#EA580C",
            "#0891B2",
            "#DB2777",
            "#E53935",
            "#0D9488"
        )

        val BUILT_IN_GRADIENTS: List<List<Long>> = listOf(
            listOf(0xFF0A2E20, 0xFF071722, 0xFF030508), // Aurora Green
            listOf(0xFF10254D, 0xFF0B1430, 0xFF04060D), // Midnight Cobalt
            listOf(0xFF3A104C, 0xFF19123B, 0xFF070511), // Velvet Violet
            listOf(0xFF421911, 0xFF210F18, 0xFF080508)  // Amber Ember
        )

        fun fromJson(json: JSONObject, fallback: DialerCustomizationState = DialerCustomizationState()): DialerCustomizationState {
            fun <T : Enum<T>> optEnum(key: String, default: T, values: Array<T>): T {
                val raw = json.optString(key, default.name)
                return values.firstOrNull { it.name == raw } ?: default
            }

            val parsedOrder = json.optJSONArray("tabOrder")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val name = arr.optString(i)
                    DialerTabId.entries.firstOrNull { it.name == name }
                }.distinct().ifEmpty { null }
            } ?: fallback.tabOrder

            val fullOrder = (parsedOrder + DialerTabId.entries.filterNot { it in parsedOrder })

            val parsedHidden = json.optJSONArray("hiddenTabs")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val name = arr.optString(i)
                    DialerTabId.entries.firstOrNull { it.name == name }
                }.toSet()
            } ?: fallback.hiddenTabs

            return DialerCustomizationState(
                themeMode = optEnum("themeMode", fallback.themeMode, ThemeMode.entries.toTypedArray()),
                useDynamicColor = json.optBoolean("useDynamicColor", fallback.useDynamicColor),
                accentHex = json.optString("accentHex", fallback.accentHex).ifBlank { fallback.accentHex },
                cardCornerRadiusDp = json.optInt("cardCornerRadiusDp", fallback.cardCornerRadiusDp).coerceIn(8, 32),
                surfaceStyle = optEnum("surfaceStyle", fallback.surfaceStyle, SurfaceStyle.entries.toTypedArray()),

                callBackgroundType = optEnum("callBackgroundType", fallback.callBackgroundType, CallBackgroundType.entries.toTypedArray()),
                callMediaPath = if (json.isNull("callMediaPath")) null else json.optString("callMediaPath").takeIf { it.isNotBlank() },
                callMediaIsVideo = json.optBoolean("callMediaIsVideo", fallback.callMediaIsVideo),
                callVideoAudioAsRingtone = json.optBoolean("callVideoAudioAsRingtone", fallback.callVideoAudioAsRingtone),
                callBackgroundDimPercent = json.optInt("callBackgroundDimPercent", fallback.callBackgroundDimPercent).coerceIn(0, 80),
                callBackgroundBlurDp = json.optInt("callBackgroundBlurDp", fallback.callBackgroundBlurDp).coerceIn(0, 24),
                callBackgroundVignettePercent = json.optInt("callBackgroundVignettePercent", fallback.callBackgroundVignettePercent).coerceIn(0, 80),
                callGradientPresetIndex = json.optInt("callGradientPresetIndex", fallback.callGradientPresetIndex).coerceIn(0, BUILT_IN_GRADIENTS.lastIndex),
                callAnswerStyle = optEnum("callAnswerStyle", fallback.callAnswerStyle, CallAnswerStyle.entries.toTypedArray()),
                callAvatarLayout = optEnum("callAvatarLayout", fallback.callAvatarLayout, CallAvatarLayout.entries.toTypedArray()),
                ongoingButtonGrid = optEnum("ongoingButtonGrid", fallback.ongoingButtonGrid, OngoingButtonGrid.entries.toTypedArray()),
                callButtonShape = optEnum("callButtonShape", fallback.callButtonShape, CallButtonShape.entries.toTypedArray()),
                showCallerNotesOnScreen = json.optBoolean("showCallerNotesOnScreen", fallback.showCallerNotesOnScreen),
                autoContrastGuard = json.optBoolean("autoContrastGuard", fallback.autoContrastGuard),

                keypadHeight = optEnum("keypadHeight", fallback.keypadHeight, KeypadHeightMode.entries.toTypedArray()),
                keypadDigitSizeSp = json.optInt("keypadDigitSizeSp", fallback.keypadDigitSizeSp).coerceIn(24, 38),
                keypadKeyShape = optEnum("keypadKeyShape", fallback.keypadKeyShape, KeypadKeyShape.entries.toTypedArray()),
                showKeypadSubLabels = json.optBoolean("showKeypadSubLabels", fallback.showKeypadSubLabels),
                t9HighlightStyle = optEnum("t9HighlightStyle", fallback.t9HighlightStyle, T9HighlightStyle.entries.toTypedArray()),
                dtmfTonesEnabled = json.optBoolean("dtmfTonesEnabled", fallback.dtmfTonesEnabled),
                hapticStrength = optEnum("hapticStrength", fallback.hapticStrength, HapticStrength.entries.toTypedArray()),

                recentsDensity = optEnum("recentsDensity", fallback.recentsDensity, RowDensity.entries.toTypedArray()),
                recentsAvatarStyle = optEnum("recentsAvatarStyle", fallback.recentsAvatarStyle, RecentsAvatarStyle.entries.toTypedArray()),
                recentsTimeFormat = optEnum("recentsTimeFormat", fallback.recentsTimeFormat, RecentsTimeFormat.entries.toTypedArray()),
                groupConsecutiveCalls = json.optBoolean("groupConsecutiveCalls", fallback.groupConsecutiveCalls),
                showCallDurationAndSim = json.optBoolean("showCallDurationAndSim", fallback.showCallDurationAndSim),
                recentsTapAction = optEnum("recentsTapAction", fallback.recentsTapAction, RecentsTapAction.entries.toTypedArray()),

                swipeRightAction = optEnum("swipeRightAction", fallback.swipeRightAction, SwipeAction.entries.toTypedArray()),
                swipeLeftAction = optEnum("swipeLeftAction", fallback.swipeLeftAction, SwipeAction.entries.toTypedArray()),
                swipeTriggerPercent = json.optInt("swipeTriggerPercent", fallback.swipeTriggerPercent).coerceIn(20, 45),
                swipeHapticTick = json.optBoolean("swipeHapticTick", fallback.swipeHapticTick),
                confirmBeforeSwipeCall = json.optBoolean("confirmBeforeSwipeCall", fallback.confirmBeforeSwipeCall),

                headerCollapseMode = optEnum("headerCollapseMode", fallback.headerCollapseMode, HeaderCollapseMode.entries.toTypedArray()),
                startTab = optEnum("startTab", fallback.startTab, StartTabOption.entries.toTypedArray()),
                lastUsedTab = optEnum("lastUsedTab", fallback.lastUsedTab, DialerTabId.entries.toTypedArray()),
                bottomBarStyle = optEnum("bottomBarStyle", fallback.bottomBarStyle, BottomBarStyle.entries.toTypedArray()),
                tabOrder = fullOrder,
                hiddenTabs = parsedHidden,

                contactSortOrder = optEnum("contactSortOrder", fallback.contactSortOrder, ContactSortOrder.entries.toTypedArray()),
                favoritesLayout = optEnum("favoritesLayout", fallback.favoritesLayout, FavoritesLayout.entries.toTypedArray()),
                fastScrollerPosition = optEnum("fastScrollerPosition", fallback.fastScrollerPosition, FastScrollerPosition.entries.toTypedArray()),
                showFastScrollerBubble = json.optBoolean("showFastScrollerBubble", fallback.showFastScrollerBubble),
                showIceBanner = json.optBoolean("showIceBanner", fallback.showIceBanner),

                defaultSimPreference = optEnum("defaultSimPreference", fallback.defaultSimPreference, DefaultSimPreference.entries.toTypedArray()),
                perContactSimMemory = json.optBoolean("perContactSimMemory", fallback.perContactSimMemory),
                sim1Label = json.optString("sim1Label", fallback.sim1Label).ifBlank { fallback.sim1Label }.take(12),
                sim2Label = json.optString("sim2Label", fallback.sim2Label).ifBlank { fallback.sim2Label }.take(12),
                sim1ColorHex = json.optString("sim1ColorHex", fallback.sim1ColorHex).ifBlank { fallback.sim1ColorHex },
                sim2ColorHex = json.optString("sim2ColorHex", fallback.sim2ColorHex).ifBlank { fallback.sim2ColorHex },
                postCallQuickSheetEnabled = json.optBoolean("postCallQuickSheetEnabled", fallback.postCallQuickSheetEnabled),
                flipToSilenceEnabled = json.optBoolean("flipToSilenceEnabled", fallback.flipToSilenceEnabled),
                autoSpeakerFlatEnabled = json.optBoolean("autoSpeakerFlatEnabled", fallback.autoSpeakerFlatEnabled),
                vibrateOnCallConnectEnd = json.optBoolean("vibrateOnCallConnectEnd", fallback.vibrateOnCallConnectEnd),

                blockUnknownNumbers = json.optBoolean("blockUnknownNumbers", fallback.blockUnknownNumbers),
                contactsOnlyMode = json.optBoolean("contactsOnlyMode", fallback.contactsOnlyMode),
                silentDropBlocked = json.optBoolean("silentDropBlocked", fallback.silentDropBlocked),
                quietHoursEnabled = json.optBoolean("quietHoursEnabled", fallback.quietHoursEnabled),
                quietHoursStartHour = json.optInt("quietHoursStartHour", fallback.quietHoursStartHour).coerceIn(0, 23),
                quietHoursEndHour = json.optInt("quietHoursEndHour", fallback.quietHoursEndHour).coerceIn(0, 23),
                quietHoursAllowStarred = json.optBoolean("quietHoursAllowStarred", fallback.quietHoursAllowStarred),
                quietHoursAllowRepeat = json.optBoolean("quietHoursAllowRepeat", fallback.quietHoursAllowRepeat),
                flagSecureEnabled = json.optBoolean("flagSecureEnabled", fallback.flagSecureEnabled),
                privacyLockEnabled = json.optBoolean("privacyLockEnabled", fallback.privacyLockEnabled),
                appLocaleTag = json.optString("appLocaleTag", fallback.appLocaleTag),

                sampleDataEnabled = fallback.sampleDataEnabled
            )
        }
    }
}

@Immutable
data class ThemePresetModel(
    val id: Long,
    val name: String,
    val isBuiltIn: Boolean,
    val state: DialerCustomizationState
)

object BuiltInThemePresets {
    val ALL: List<ThemePresetModel> = listOf(
        ThemePresetModel(
            id = -1L,
            name = "One UI Classic",
            isBuiltIn = true,
            state = DialerCustomizationState(
                themeMode = ThemeMode.LIGHT,
                accentHex = "#00B755",
                cardCornerRadiusDp = 24,
                surfaceStyle = SurfaceStyle.FLAT,
                callBackgroundType = CallBackgroundType.GRADIENT,
                callGradientPresetIndex = 0,
                callAnswerStyle = CallAnswerStyle.ONE_UI_SWIPE,
                bottomBarStyle = BottomBarStyle.DOCKED
            )
        ),
        ThemePresetModel(
            id = -2L,
            name = "AMOLED Stealth",
            isBuiltIn = true,
            state = DialerCustomizationState(
                themeMode = ThemeMode.AMOLED_BLACK,
                accentHex = "#00C853",
                cardCornerRadiusDp = 20,
                surfaceStyle = SurfaceStyle.OUTLINED,
                callBackgroundType = CallBackgroundType.GRADIENT,
                callGradientPresetIndex = 1,
                callAnswerStyle = CallAnswerStyle.HORIZONTAL_SLIDER,
                ongoingButtonGrid = OngoingButtonGrid.FLOATING_DOCK,
                bottomBarStyle = BottomBarStyle.FLOATING_PILL
            )
        ),
        ThemePresetModel(
            id = -3L,
            name = "Minimal Glass",
            isBuiltIn = true,
            state = DialerCustomizationState(
                themeMode = ThemeMode.DARK,
                accentHex = "#3D8BFF",
                cardCornerRadiusDp = 28,
                surfaceStyle = SurfaceStyle.ELEVATED,
                callBackgroundType = CallBackgroundType.GRADIENT,
                callGradientPresetIndex = 2,
                keypadKeyShape = KeypadKeyShape.CIRCLE,
                callButtonShape = CallButtonShape.SQUIRCLE,
                bottomBarStyle = BottomBarStyle.MINIMAL_ICONS
            )
        ),
        ThemePresetModel(
            id = -4L,
            name = "High Contrast",
            isBuiltIn = true,
            state = DialerCustomizationState(
                themeMode = ThemeMode.AMOLED_BLACK,
                accentHex = "#EA580C",
                cardCornerRadiusDp = 12,
                surfaceStyle = SurfaceStyle.OUTLINED,
                callBackgroundType = CallBackgroundType.GRADIENT,
                callGradientPresetIndex = 3,
                keypadDigitSizeSp = 36,
                recentsDensity = RowDensity.COMFORTABLE,
                callAnswerStyle = CallAnswerStyle.DUAL_BUTTONS,
                callButtonShape = CallButtonShape.PILL
            )
        ),
        ThemePresetModel(
            id = -5L,
            name = "Expressive Neon",
            isBuiltIn = true,
            state = DialerCustomizationState(
                themeMode = ThemeMode.DARK,
                accentHex = "#DB2777",
                cardCornerRadiusDp = 28,
                surfaceStyle = SurfaceStyle.ELEVATED,
                callBackgroundType = CallBackgroundType.GRADIENT,
                callGradientPresetIndex = 2,
                callAnswerStyle = CallAnswerStyle.ONE_UI_SWIPE,
                ongoingButtonGrid = OngoingButtonGrid.FLOATING_DOCK,
                callButtonShape = CallButtonShape.SQUIRCLE,
                bottomBarStyle = BottomBarStyle.FLOATING_PILL,
                keypadKeyShape = KeypadKeyShape.ROUNDED_BOX
            )
        )
    )
}

@Immutable
data class ContactCallThemeModel(
    val normalizedNumber: String,
    val backgroundType: CallBackgroundType,
    val mediaPath: String?,
    val mediaIsVideo: Boolean,
    val accentHex: String?,
    val dimPercent: Int,
    val blurDp: Int,
    val gradientPresetIndex: Int,
    val vignettePercent: Int = 25
)

@Immutable
data class RejectTemplateModel(
    val id: Long,
    val message: String
)

fun parseHexColorLong(hex: String, fallback: Long = 0xFF00B755): Long {
    val clean = hex.trim().removePrefix("#")
    return when (clean.length) {
        6 -> clean.toLongOrNull(16)?.or(0xFF000000L) ?: fallback
        8 -> clean.toLongOrNull(16) ?: fallback
        else -> fallback
    }
}
