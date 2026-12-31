package com.example.core.domain

import androidx.compose.runtime.Immutable
import com.example.ui.theme.ThemeMode
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class DialerCustomizationState(
    // Layer 1: Theme & Surface (+10 new)
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val accentHex: String = "#00B755",
    val cardCornerRadiusDp: Int = 24,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.FLAT,
    val fontFamily: AppFontFamily = AppFontFamily.JAKARTA,
    val fontWeight: AppFontWeight = AppFontWeight.MEDIUM,
    val cardBorderWidthDp: Float = 1f,
    val cardBorderOpacityPercent: Int = 18,
    val dialogCornerRadiusDp: Int = 24,
    val sheetScrimOpacityPercent: Int = 48,
    val iconStrokeStyle: IconStrokeStyle = IconStrokeStyle.ROUNDED,
    val statusBarTintMode: StatusBarTintMode = StatusBarTintMode.AUTO,
    val rippleIntensity: RippleIntensity = RippleIntensity.SUBTLE,
    val highContrastOutlines: Boolean = false,

    // Layer 2: Caller Screen Studio & Pro Video/Photo Framing (+15 new)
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
    val mediaScaleMode: MediaScaleMode = MediaScaleMode.FILL,
    val mediaZoomPercent: Int = 100,
    val mediaPanX: Int = 0,
    val mediaPanY: Int = 0,
    val mediaRotationDeg: Int = 0,
    val mediaMirror: Boolean = false,
    val mediaBrightnessPercent: Int = 0,
    val mediaContrastPercent: Int = 100,
    val mediaSaturationPercent: Int = 100,
    val videoPlaybackSpeed: Float = 1.0f,
    val videoAudioMode: VideoAudioMode = VideoAudioMode.MUTE,
    val videoLoopStartPercent: Int = 0,
    val videoLoopEndPercent: Int = 100,
    val callerNameSizeSp: Int = 30,
    val callerNamePosition: CallerNamePosition = CallerNamePosition.CENTER,
    val pulseRingStyle: PulseRingStyle = PulseRingStyle.GLOW,

    // Layer 3: Keypad Architecture (+10 new)
    val keypadHeight: KeypadHeightMode = KeypadHeightMode.STANDARD,
    val keypadDigitSizeSp: Int = 32,
    val keypadKeyShape: KeypadKeyShape = KeypadKeyShape.NONE,
    val showKeypadSubLabels: Boolean = true,
    val t9HighlightStyle: T9HighlightStyle = T9HighlightStyle.ACCENT,
    val dtmfTonesEnabled: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.CRISP,
    val keypadSpacing: KeypadSpacingMode = KeypadSpacingMode.NORMAL,
    val digitFontWeight: DigitFontWeight = DigitFontWeight.REGULAR,
    val keypadSubLabelSizeSp: Int = 11,
    val keypadCallButtonShape: CallButtonShape = CallButtonShape.CIRCLE,
    val keypadCallButtonWidth: CallButtonWidthMode = CallButtonWidthMode.COMPACT,
    val keypadInputSizeSp: Int = 34,
    val showPasteChip: Boolean = true,
    val keypadHandShift: HandShiftMode = HandShiftMode.CENTER,
    val dtmfDuration: DtmfDurationMode = DtmfDurationMode.NORMAL,
    val muteDtmfInSilent: Boolean = true,

    // Layer 4: Recents & List Anatomy (+10 new)
    val recentsDensity: RowDensity = RowDensity.DEFAULT,
    val recentsAvatarStyle: RecentsAvatarStyle = RecentsAvatarStyle.CIRCLE,
    val recentsTimeFormat: RecentsTimeFormat = RecentsTimeFormat.CLOCK_12H,
    val groupConsecutiveCalls: Boolean = true,
    val showCallDurationAndSim: Boolean = true,
    val recentsTapAction: RecentsTapAction = RecentsTapAction.EXPAND_ACTIONS,
    val recentsAvatarSizeDp: Int = 44,
    val showDateDividers: Boolean = true,
    val dateHeaderStyle: DateHeaderStyle = DateHeaderStyle.BOLD,
    val missedNameHighlight: MissedNameHighlight = MissedNameHighlight.RED,
    val showCallDirectionIcon: Boolean = true,
    val durationFormat: DurationFormatStyle = DurationFormatStyle.LABELED,
    val expandRowAnimation: ExpandRowAnimation = ExpandRowAnimation.SPRING,
    val inlineActionCount: Int = 4,
    val showNotePreview: Boolean = true,
    val autoClearMissedBadge: Boolean = false,

    // Layer 5: Swipe & Gestures (+10 new)
    val swipeRightAction: SwipeAction = SwipeAction.CALL,
    val swipeLeftAction: SwipeAction = SwipeAction.MESSAGE,
    val swipeTriggerPercent: Int = 30,
    val swipeHapticTick: Boolean = true,
    val confirmBeforeSwipeCall: Boolean = false,
    val deepSwipeRightAction: DeepSwipeRightAction = DeepSwipeRightAction.SIM_2,
    val deepSwipeThresholdPercent: Int = 65,
    val swipeRightColorMode: SwipeColorMode = SwipeColorMode.DEFAULT,
    val swipeLeftColorMode: SwipeColorMode = SwipeColorMode.DEFAULT,
    val swipeRightCustomHex: String = "#00B755",
    val swipeLeftCustomHex: String = "#1C7DF7",
    val swipeIconScale: SwipeIconScale = SwipeIconScale.NORMAL,
    val showSwipeLabel: Boolean = true,
    val flickSensitivity: FlickSensitivity = FlickSensitivity.MEDIUM,
    val swipeDownKeypadCollapse: Boolean = true,
    val longPressBackspaceClear: Boolean = true,
    val tapActiveTabScrollTop: Boolean = true,

    // Layer 6: Navigation & One UI Header (+10 new)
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
    val headerHeight: HeaderHeightMode = HeaderHeightMode.STANDARD,
    val headerTitleAlignment: HeaderTitleAlignment = HeaderTitleAlignment.START,
    val showHeaderSubtitle: Boolean = true,
    val bottomBarHeightDp: Int = 64,
    val bottomBarLabels: BottomBarLabelMode = BottomBarLabelMode.ALWAYS,
    val floatingPillMarginDp: Int = 16,
    val activeTabIndicator: ActiveTabIndicatorStyle = ActiveTabIndicatorStyle.PILL,
    val tabTransitionStyle: TabTransitionStyle = TabTransitionStyle.SLIDE,
    val showHeaderSearchIcon: Boolean = true,
    val showStatsTab: Boolean = false,

    // Layer 7: Contacts & Fast-Scroller (+10 new)
    val contactSortOrder: ContactSortOrder = ContactSortOrder.FIRST_NAME,
    val favoritesLayout: FavoritesLayout = FavoritesLayout.HORIZONTAL,
    val fastScrollerPosition: FastScrollerPosition = FastScrollerPosition.RIGHT,
    val showFastScrollerBubble: Boolean = true,
    val showIceBanner: Boolean = true,
    val scrollerTrackWidth: ScrollerTrackWidth = ScrollerTrackWidth.NORMAL,
    val scrollerBubbleShape: ScrollerBubbleShape = ScrollerBubbleShape.CIRCLE,
    val scrollerHapticTick: Boolean = true,
    val showContactCount: Boolean = true,
    val hideNoNumberContacts: Boolean = true,
    val favoritesAvatarSizeDp: Int = 56,
    val showFavoritesLabels: Boolean = true,
    val searchMatchHighlight: SearchMatchHighlight = SearchMatchHighlight.ACCENT,
    val showWorkProfileBadge: Boolean = true,

    // Layer 8: Dual-SIM, Audio & Call Behavior (+10 new)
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
    val vibrateOnConnect: Boolean = true,
    val vibrateOnDisconnect: Boolean = true,
    val proximityScreenOffEnabled: Boolean = true,
    val returnBannerStyle: ReturnBannerStyle = ReturnBannerStyle.PILL,
    val postCallDelay: PostCallDelayMode = PostCallDelayMode.INSTANT,
    val postCallAutoDismiss: PostCallAutoDismissMode = PostCallAutoDismissMode.OFF,

    // Layer 9: Missed Call Notifications & Protection (+10 new)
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
    val missedNotifPreset: MissedNotificationPreset = MissedNotificationPreset.ONE_UI_CLASSIC,
    val missedNotifAvatarShape: NotificationAvatarShape = NotificationAvatarShape.CIRCLE,
    val missedNotifAccent: NotificationAccentMode = NotificationAccentMode.RED,
    val missedNotifShowNumber: Boolean = true,
    val missedNotifShowTime: Boolean = true,
    val missedNotifShowCountBadge: Boolean = true,
    val missedNotifActions: List<MissedNotificationAction> = listOf(
        MissedNotificationAction.CALL_BACK,
        MissedNotificationAction.MESSAGE
    ),
    val missedNotifLockPrivacy: NotificationLockPrivacy = NotificationLockPrivacy.SHOW_ALL,
    val missedNotifGroupMultiple: Boolean = true,
    val missedNotifVibration: NotificationVibrationPattern = NotificationVibrationPattern.DEFAULT,

    // Layer 10: Motion, Presets & Performance (+5 new)
    val animationSpeed: AnimationSpeedMode = AnimationSpeedMode.NORMAL,
    val lowRamVideoFallback: LowRamVideoFallbackMode = LowRamVideoFallbackMode.AUTO,
    val autoCleanOrphanMedia: Boolean = true,
    val showDiagnosticsFrameCounter: Boolean = false,

    // Legacy compatibility flag (always defaults false, unused in production UI)
    val sampleDataEnabled: Boolean = false
) {
    fun visibleTabsInOrder(): List<DialerTabId> {
        val effectiveHidden = if (showStatsTab) hiddenTabs - DialerTabId.STATS else hiddenTabs + DialerTabId.STATS
        val visible = tabOrder.filterNot { it in effectiveHidden }
        return if (visible.isEmpty()) listOf(DialerTabId.KEYPAD) else visible
    }

    fun toFramingConfig(): MediaFramingConfig = MediaFramingConfig(
        scaleMode = mediaScaleMode,
        zoomPercent = mediaZoomPercent,
        panX = mediaPanX,
        panY = mediaPanY,
        rotationDeg = mediaRotationDeg,
        mirror = mediaMirror,
        brightnessPercent = mediaBrightnessPercent,
        contrastPercent = mediaContrastPercent,
        saturationPercent = mediaSaturationPercent,
        playbackSpeed = videoPlaybackSpeed,
        videoAudioMode = videoAudioMode,
        loopStartPercent = videoLoopStartPercent,
        loopEndPercent = videoLoopEndPercent
    )

    fun resetLayer(layer: CustomizationLayer): DialerCustomizationState {
        val d = DialerCustomizationState(sampleDataEnabled = sampleDataEnabled)
        return when (layer) {
            CustomizationLayer.THEME -> copy(
                themeMode = d.themeMode,
                useDynamicColor = d.useDynamicColor,
                accentHex = d.accentHex,
                cardCornerRadiusDp = d.cardCornerRadiusDp,
                surfaceStyle = d.surfaceStyle,
                fontFamily = d.fontFamily,
                fontWeight = d.fontWeight,
                cardBorderWidthDp = d.cardBorderWidthDp,
                cardBorderOpacityPercent = d.cardBorderOpacityPercent,
                dialogCornerRadiusDp = d.dialogCornerRadiusDp,
                sheetScrimOpacityPercent = d.sheetScrimOpacityPercent,
                iconStrokeStyle = d.iconStrokeStyle,
                statusBarTintMode = d.statusBarTintMode,
                rippleIntensity = d.rippleIntensity,
                highContrastOutlines = d.highContrastOutlines
            )
            CustomizationLayer.CALLER_STUDIO -> copy(
                callBackgroundType = d.callBackgroundType,
                callMediaPath = null,
                callMediaIsVideo = false,
                callVideoAudioAsRingtone = false,
                callBackgroundDimPercent = d.callBackgroundDimPercent,
                callBackgroundBlurDp = d.callBackgroundBlurDp,
                callBackgroundVignettePercent = d.callBackgroundVignettePercent,
                callGradientPresetIndex = d.callGradientPresetIndex,
                callAnswerStyle = d.callAnswerStyle,
                callAvatarLayout = d.callAvatarLayout,
                ongoingButtonGrid = d.ongoingButtonGrid,
                callButtonShape = d.callButtonShape,
                showCallerNotesOnScreen = d.showCallerNotesOnScreen,
                autoContrastGuard = d.autoContrastGuard,
                mediaScaleMode = d.mediaScaleMode,
                mediaZoomPercent = d.mediaZoomPercent,
                mediaPanX = d.mediaPanX,
                mediaPanY = d.mediaPanY,
                mediaRotationDeg = d.mediaRotationDeg,
                mediaMirror = d.mediaMirror,
                mediaBrightnessPercent = d.mediaBrightnessPercent,
                mediaContrastPercent = d.mediaContrastPercent,
                mediaSaturationPercent = d.mediaSaturationPercent,
                videoPlaybackSpeed = d.videoPlaybackSpeed,
                videoAudioMode = d.videoAudioMode,
                videoLoopStartPercent = d.videoLoopStartPercent,
                videoLoopEndPercent = d.videoLoopEndPercent,
                callerNameSizeSp = d.callerNameSizeSp,
                callerNamePosition = d.callerNamePosition,
                pulseRingStyle = d.pulseRingStyle
            )
            CustomizationLayer.KEYPAD -> copy(
                keypadHeight = d.keypadHeight,
                keypadDigitSizeSp = d.keypadDigitSizeSp,
                keypadKeyShape = d.keypadKeyShape,
                showKeypadSubLabels = d.showKeypadSubLabels,
                t9HighlightStyle = d.t9HighlightStyle,
                dtmfTonesEnabled = d.dtmfTonesEnabled,
                hapticStrength = d.hapticStrength,
                keypadSpacing = d.keypadSpacing,
                digitFontWeight = d.digitFontWeight,
                keypadSubLabelSizeSp = d.keypadSubLabelSizeSp,
                keypadCallButtonShape = d.keypadCallButtonShape,
                keypadCallButtonWidth = d.keypadCallButtonWidth,
                keypadInputSizeSp = d.keypadInputSizeSp,
                showPasteChip = d.showPasteChip,
                keypadHandShift = d.keypadHandShift,
                dtmfDuration = d.dtmfDuration,
                muteDtmfInSilent = d.muteDtmfInSilent
            )
            CustomizationLayer.RECENTS -> copy(
                recentsDensity = d.recentsDensity,
                recentsAvatarStyle = d.recentsAvatarStyle,
                recentsTimeFormat = d.recentsTimeFormat,
                groupConsecutiveCalls = d.groupConsecutiveCalls,
                showCallDurationAndSim = d.showCallDurationAndSim,
                recentsTapAction = d.recentsTapAction,
                recentsAvatarSizeDp = d.recentsAvatarSizeDp,
                showDateDividers = d.showDateDividers,
                dateHeaderStyle = d.dateHeaderStyle,
                missedNameHighlight = d.missedNameHighlight,
                showCallDirectionIcon = d.showCallDirectionIcon,
                durationFormat = d.durationFormat,
                expandRowAnimation = d.expandRowAnimation,
                inlineActionCount = d.inlineActionCount,
                showNotePreview = d.showNotePreview,
                autoClearMissedBadge = d.autoClearMissedBadge
            )
            CustomizationLayer.SWIPE -> copy(
                swipeRightAction = d.swipeRightAction,
                swipeLeftAction = d.swipeLeftAction,
                swipeTriggerPercent = d.swipeTriggerPercent,
                swipeHapticTick = d.swipeHapticTick,
                confirmBeforeSwipeCall = d.confirmBeforeSwipeCall,
                deepSwipeRightAction = d.deepSwipeRightAction,
                deepSwipeThresholdPercent = d.deepSwipeThresholdPercent,
                swipeRightColorMode = d.swipeRightColorMode,
                swipeLeftColorMode = d.swipeLeftColorMode,
                swipeRightCustomHex = d.swipeRightCustomHex,
                swipeLeftCustomHex = d.swipeLeftCustomHex,
                swipeIconScale = d.swipeIconScale,
                showSwipeLabel = d.showSwipeLabel,
                flickSensitivity = d.flickSensitivity,
                swipeDownKeypadCollapse = d.swipeDownKeypadCollapse,
                longPressBackspaceClear = d.longPressBackspaceClear,
                tapActiveTabScrollTop = d.tapActiveTabScrollTop
            )
            CustomizationLayer.NAVIGATION -> copy(
                headerCollapseMode = d.headerCollapseMode,
                startTab = d.startTab,
                bottomBarStyle = d.bottomBarStyle,
                tabOrder = d.tabOrder,
                hiddenTabs = d.hiddenTabs,
                headerHeight = d.headerHeight,
                headerTitleAlignment = d.headerTitleAlignment,
                showHeaderSubtitle = d.showHeaderSubtitle,
                bottomBarHeightDp = d.bottomBarHeightDp,
                bottomBarLabels = d.bottomBarLabels,
                floatingPillMarginDp = d.floatingPillMarginDp,
                activeTabIndicator = d.activeTabIndicator,
                tabTransitionStyle = d.tabTransitionStyle,
                showHeaderSearchIcon = d.showHeaderSearchIcon,
                showStatsTab = d.showStatsTab
            )
            CustomizationLayer.CONTACTS -> copy(
                contactSortOrder = d.contactSortOrder,
                favoritesLayout = d.favoritesLayout,
                fastScrollerPosition = d.fastScrollerPosition,
                showFastScrollerBubble = d.showFastScrollerBubble,
                showIceBanner = d.showIceBanner,
                scrollerTrackWidth = d.scrollerTrackWidth,
                scrollerBubbleShape = d.scrollerBubbleShape,
                scrollerHapticTick = d.scrollerHapticTick,
                showContactCount = d.showContactCount,
                hideNoNumberContacts = d.hideNoNumberContacts,
                favoritesAvatarSizeDp = d.favoritesAvatarSizeDp,
                showFavoritesLabels = d.showFavoritesLabels,
                searchMatchHighlight = d.searchMatchHighlight,
                showWorkProfileBadge = d.showWorkProfileBadge
            )
            CustomizationLayer.SIM_BEHAVIOR -> copy(
                defaultSimPreference = d.defaultSimPreference,
                perContactSimMemory = d.perContactSimMemory,
                sim1Label = d.sim1Label,
                sim2Label = d.sim2Label,
                sim1ColorHex = d.sim1ColorHex,
                sim2ColorHex = d.sim2ColorHex,
                postCallQuickSheetEnabled = d.postCallQuickSheetEnabled,
                flipToSilenceEnabled = d.flipToSilenceEnabled,
                autoSpeakerFlatEnabled = d.autoSpeakerFlatEnabled,
                vibrateOnCallConnectEnd = d.vibrateOnCallConnectEnd,
                vibrateOnConnect = d.vibrateOnConnect,
                vibrateOnDisconnect = d.vibrateOnDisconnect,
                proximityScreenOffEnabled = d.proximityScreenOffEnabled,
                returnBannerStyle = d.returnBannerStyle,
                postCallDelay = d.postCallDelay,
                postCallAutoDismiss = d.postCallAutoDismiss
            )
            CustomizationLayer.PROTECTION -> copy(
                blockUnknownNumbers = d.blockUnknownNumbers,
                contactsOnlyMode = d.contactsOnlyMode,
                silentDropBlocked = d.silentDropBlocked,
                quietHoursEnabled = d.quietHoursEnabled,
                quietHoursStartHour = d.quietHoursStartHour,
                quietHoursEndHour = d.quietHoursEndHour,
                quietHoursAllowStarred = d.quietHoursAllowStarred,
                quietHoursAllowRepeat = d.quietHoursAllowRepeat,
                flagSecureEnabled = d.flagSecureEnabled,
                privacyLockEnabled = d.privacyLockEnabled,
                appLocaleTag = d.appLocaleTag,
                missedNotifPreset = d.missedNotifPreset,
                missedNotifAvatarShape = d.missedNotifAvatarShape,
                missedNotifAccent = d.missedNotifAccent,
                missedNotifShowNumber = d.missedNotifShowNumber,
                missedNotifShowTime = d.missedNotifShowTime,
                missedNotifShowCountBadge = d.missedNotifShowCountBadge,
                missedNotifActions = d.missedNotifActions,
                missedNotifLockPrivacy = d.missedNotifLockPrivacy,
                missedNotifGroupMultiple = d.missedNotifGroupMultiple,
                missedNotifVibration = d.missedNotifVibration
            )
            CustomizationLayer.PRESETS -> d
        }
    }

    fun toJson(): JSONObject = JSONObject().apply {
        // Layer 1
        put("themeMode", themeMode.name)
        put("useDynamicColor", useDynamicColor)
        put("accentHex", accentHex)
        put("cardCornerRadiusDp", cardCornerRadiusDp)
        put("surfaceStyle", surfaceStyle.name)
        put("fontFamily", fontFamily.name)
        put("fontWeight", fontWeight.name)
        put("cardBorderWidthDp", cardBorderWidthDp.toDouble())
        put("cardBorderOpacityPercent", cardBorderOpacityPercent)
        put("dialogCornerRadiusDp", dialogCornerRadiusDp)
        put("sheetScrimOpacityPercent", sheetScrimOpacityPercent)
        put("iconStrokeStyle", iconStrokeStyle.name)
        put("statusBarTintMode", statusBarTintMode.name)
        put("rippleIntensity", rippleIntensity.name)
        put("highContrastOutlines", highContrastOutlines)

        // Layer 2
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
        put("mediaScaleMode", mediaScaleMode.name)
        put("mediaZoomPercent", mediaZoomPercent)
        put("mediaPanX", mediaPanX)
        put("mediaPanY", mediaPanY)
        put("mediaRotationDeg", mediaRotationDeg)
        put("mediaMirror", mediaMirror)
        put("mediaBrightnessPercent", mediaBrightnessPercent)
        put("mediaContrastPercent", mediaContrastPercent)
        put("mediaSaturationPercent", mediaSaturationPercent)
        put("videoPlaybackSpeed", videoPlaybackSpeed.toDouble())
        put("videoAudioMode", videoAudioMode.name)
        put("videoLoopStartPercent", videoLoopStartPercent)
        put("videoLoopEndPercent", videoLoopEndPercent)
        put("callerNameSizeSp", callerNameSizeSp)
        put("callerNamePosition", callerNamePosition.name)
        put("pulseRingStyle", pulseRingStyle.name)

        // Layer 3
        put("keypadHeight", keypadHeight.name)
        put("keypadDigitSizeSp", keypadDigitSizeSp)
        put("keypadKeyShape", keypadKeyShape.name)
        put("showKeypadSubLabels", showKeypadSubLabels)
        put("t9HighlightStyle", t9HighlightStyle.name)
        put("dtmfTonesEnabled", dtmfTonesEnabled)
        put("hapticStrength", hapticStrength.name)
        put("keypadSpacing", keypadSpacing.name)
        put("digitFontWeight", digitFontWeight.name)
        put("keypadSubLabelSizeSp", keypadSubLabelSizeSp)
        put("keypadCallButtonShape", keypadCallButtonShape.name)
        put("keypadCallButtonWidth", keypadCallButtonWidth.name)
        put("keypadInputSizeSp", keypadInputSizeSp)
        put("showPasteChip", showPasteChip)
        put("keypadHandShift", keypadHandShift.name)
        put("dtmfDuration", dtmfDuration.name)
        put("muteDtmfInSilent", muteDtmfInSilent)

        // Layer 4
        put("recentsDensity", recentsDensity.name)
        put("recentsAvatarStyle", recentsAvatarStyle.name)
        put("recentsTimeFormat", recentsTimeFormat.name)
        put("groupConsecutiveCalls", groupConsecutiveCalls)
        put("showCallDurationAndSim", showCallDurationAndSim)
        put("recentsTapAction", recentsTapAction.name)
        put("recentsAvatarSizeDp", recentsAvatarSizeDp)
        put("showDateDividers", showDateDividers)
        put("dateHeaderStyle", dateHeaderStyle.name)
        put("missedNameHighlight", missedNameHighlight.name)
        put("showCallDirectionIcon", showCallDirectionIcon)
        put("durationFormat", durationFormat.name)
        put("expandRowAnimation", expandRowAnimation.name)
        put("inlineActionCount", inlineActionCount)
        put("showNotePreview", showNotePreview)
        put("autoClearMissedBadge", autoClearMissedBadge)

        // Layer 5
        put("swipeRightAction", swipeRightAction.name)
        put("swipeLeftAction", swipeLeftAction.name)
        put("swipeTriggerPercent", swipeTriggerPercent)
        put("swipeHapticTick", swipeHapticTick)
        put("confirmBeforeSwipeCall", confirmBeforeSwipeCall)
        put("deepSwipeRightAction", deepSwipeRightAction.name)
        put("deepSwipeThresholdPercent", deepSwipeThresholdPercent)
        put("swipeRightColorMode", swipeRightColorMode.name)
        put("swipeLeftColorMode", swipeLeftColorMode.name)
        put("swipeRightCustomHex", swipeRightCustomHex)
        put("swipeLeftCustomHex", swipeLeftCustomHex)
        put("swipeIconScale", swipeIconScale.name)
        put("showSwipeLabel", showSwipeLabel)
        put("flickSensitivity", flickSensitivity.name)
        put("swipeDownKeypadCollapse", swipeDownKeypadCollapse)
        put("longPressBackspaceClear", longPressBackspaceClear)
        put("tapActiveTabScrollTop", tapActiveTabScrollTop)

        // Layer 6
        put("headerCollapseMode", headerCollapseMode.name)
        put("startTab", startTab.name)
        put("lastUsedTab", lastUsedTab.name)
        put("bottomBarStyle", bottomBarStyle.name)
        put("tabOrder", JSONArray(tabOrder.map { it.name }))
        put("hiddenTabs", JSONArray(hiddenTabs.map { it.name }))
        put("headerHeight", headerHeight.name)
        put("headerTitleAlignment", headerTitleAlignment.name)
        put("showHeaderSubtitle", showHeaderSubtitle)
        put("bottomBarHeightDp", bottomBarHeightDp)
        put("bottomBarLabels", bottomBarLabels.name)
        put("floatingPillMarginDp", floatingPillMarginDp)
        put("activeTabIndicator", activeTabIndicator.name)
        put("tabTransitionStyle", tabTransitionStyle.name)
        put("showHeaderSearchIcon", showHeaderSearchIcon)
        put("showStatsTab", showStatsTab)

        // Layer 7
        put("contactSortOrder", contactSortOrder.name)
        put("favoritesLayout", favoritesLayout.name)
        put("fastScrollerPosition", fastScrollerPosition.name)
        put("showFastScrollerBubble", showFastScrollerBubble)
        put("showIceBanner", showIceBanner)
        put("scrollerTrackWidth", scrollerTrackWidth.name)
        put("scrollerBubbleShape", scrollerBubbleShape.name)
        put("scrollerHapticTick", scrollerHapticTick)
        put("showContactCount", showContactCount)
        put("hideNoNumberContacts", hideNoNumberContacts)
        put("favoritesAvatarSizeDp", favoritesAvatarSizeDp)
        put("showFavoritesLabels", showFavoritesLabels)
        put("searchMatchHighlight", searchMatchHighlight.name)
        put("showWorkProfileBadge", showWorkProfileBadge)

        // Layer 8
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
        put("vibrateOnConnect", vibrateOnConnect)
        put("vibrateOnDisconnect", vibrateOnDisconnect)
        put("proximityScreenOffEnabled", proximityScreenOffEnabled)
        put("returnBannerStyle", returnBannerStyle.name)
        put("postCallDelay", postCallDelay.name)
        put("postCallAutoDismiss", postCallAutoDismiss.name)

        // Layer 9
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
        put("missedNotifPreset", missedNotifPreset.name)
        put("missedNotifAvatarShape", missedNotifAvatarShape.name)
        put("missedNotifAccent", missedNotifAccent.name)
        put("missedNotifShowNumber", missedNotifShowNumber)
        put("missedNotifShowTime", missedNotifShowTime)
        put("missedNotifShowCountBadge", missedNotifShowCountBadge)
        put("missedNotifActions", JSONArray(missedNotifActions.take(3).map { it.name }))
        put("missedNotifLockPrivacy", missedNotifLockPrivacy.name)
        put("missedNotifGroupMultiple", missedNotifGroupMultiple)
        put("missedNotifVibration", missedNotifVibration.name)

        // Layer 10
        put("animationSpeed", animationSpeed.name)
        put("lowRamVideoFallback", lowRamVideoFallback.name)
        put("autoCleanOrphanMedia", autoCleanOrphanMedia)
        put("showDiagnosticsFrameCounter", showDiagnosticsFrameCounter)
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
            val fullOrder = parsedOrder + DialerTabId.entries.filterNot { it in parsedOrder }

            val parsedHidden = json.optJSONArray("hiddenTabs")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val name = arr.optString(i)
                    DialerTabId.entries.firstOrNull { it.name == name }
                }.toSet()
            } ?: fallback.hiddenTabs

            val parsedNotifActions = json.optJSONArray("missedNotifActions")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val name = arr.optString(i)
                    MissedNotificationAction.entries.firstOrNull { it.name == name }
                }.distinct().take(3).ifEmpty { null }
            } ?: fallback.missedNotifActions

            return DialerCustomizationState(
                // Layer 1
                themeMode = optEnum("themeMode", fallback.themeMode, ThemeMode.entries.toTypedArray()),
                useDynamicColor = json.optBoolean("useDynamicColor", fallback.useDynamicColor),
                accentHex = json.optString("accentHex", fallback.accentHex).ifBlank { fallback.accentHex },
                cardCornerRadiusDp = json.optInt("cardCornerRadiusDp", fallback.cardCornerRadiusDp).coerceIn(8, 32),
                surfaceStyle = optEnum("surfaceStyle", fallback.surfaceStyle, SurfaceStyle.entries.toTypedArray()),
                fontFamily = optEnum("fontFamily", fallback.fontFamily, AppFontFamily.entries.toTypedArray()),
                fontWeight = optEnum("fontWeight", fallback.fontWeight, AppFontWeight.entries.toTypedArray()),
                cardBorderWidthDp = json.optDouble("cardBorderWidthDp", fallback.cardBorderWidthDp.toDouble()).toFloat().coerceIn(0f, 2f),
                cardBorderOpacityPercent = json.optInt("cardBorderOpacityPercent", fallback.cardBorderOpacityPercent).coerceIn(0, 100),
                dialogCornerRadiusDp = json.optInt("dialogCornerRadiusDp", fallback.dialogCornerRadiusDp).coerceIn(12, 32),
                sheetScrimOpacityPercent = json.optInt("sheetScrimOpacityPercent", fallback.sheetScrimOpacityPercent).coerceIn(20, 80),
                iconStrokeStyle = optEnum("iconStrokeStyle", fallback.iconStrokeStyle, IconStrokeStyle.entries.toTypedArray()),
                statusBarTintMode = optEnum("statusBarTintMode", fallback.statusBarTintMode, StatusBarTintMode.entries.toTypedArray()),
                rippleIntensity = optEnum("rippleIntensity", fallback.rippleIntensity, RippleIntensity.entries.toTypedArray()),
                highContrastOutlines = json.optBoolean("highContrastOutlines", fallback.highContrastOutlines),

                // Layer 2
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
                mediaScaleMode = optEnum("mediaScaleMode", fallback.mediaScaleMode, MediaScaleMode.entries.toTypedArray()),
                mediaZoomPercent = json.optInt("mediaZoomPercent", fallback.mediaZoomPercent).coerceIn(100, 300),
                mediaPanX = json.optInt("mediaPanX", fallback.mediaPanX).coerceIn(-100, 100),
                mediaPanY = json.optInt("mediaPanY", fallback.mediaPanY).coerceIn(-100, 100),
                mediaRotationDeg = json.optInt("mediaRotationDeg", fallback.mediaRotationDeg),
                mediaMirror = json.optBoolean("mediaMirror", fallback.mediaMirror),
                mediaBrightnessPercent = json.optInt("mediaBrightnessPercent", fallback.mediaBrightnessPercent).coerceIn(-50, 50),
                mediaContrastPercent = json.optInt("mediaContrastPercent", fallback.mediaContrastPercent).coerceIn(50, 150),
                mediaSaturationPercent = json.optInt("mediaSaturationPercent", fallback.mediaSaturationPercent).coerceIn(0, 200),
                videoPlaybackSpeed = json.optDouble("videoPlaybackSpeed", fallback.videoPlaybackSpeed.toDouble()).toFloat().coerceIn(0.5f, 1.5f),
                videoAudioMode = optEnum("videoAudioMode", fallback.videoAudioMode, VideoAudioMode.entries.toTypedArray()),
                videoLoopStartPercent = json.optInt("videoLoopStartPercent", fallback.videoLoopStartPercent).coerceIn(0, 90),
                videoLoopEndPercent = json.optInt("videoLoopEndPercent", fallback.videoLoopEndPercent).coerceIn(10, 100),
                callerNameSizeSp = json.optInt("callerNameSizeSp", fallback.callerNameSizeSp).coerceIn(22, 40),
                callerNamePosition = optEnum("callerNamePosition", fallback.callerNamePosition, CallerNamePosition.entries.toTypedArray()),
                pulseRingStyle = optEnum("pulseRingStyle", fallback.pulseRingStyle, PulseRingStyle.entries.toTypedArray()),

                // Layer 3
                keypadHeight = optEnum("keypadHeight", fallback.keypadHeight, KeypadHeightMode.entries.toTypedArray()),
                keypadDigitSizeSp = json.optInt("keypadDigitSizeSp", fallback.keypadDigitSizeSp).coerceIn(24, 38),
                keypadKeyShape = optEnum("keypadKeyShape", fallback.keypadKeyShape, KeypadKeyShape.entries.toTypedArray()),
                showKeypadSubLabels = json.optBoolean("showKeypadSubLabels", fallback.showKeypadSubLabels),
                t9HighlightStyle = optEnum("t9HighlightStyle", fallback.t9HighlightStyle, T9HighlightStyle.entries.toTypedArray()),
                dtmfTonesEnabled = json.optBoolean("dtmfTonesEnabled", fallback.dtmfTonesEnabled),
                hapticStrength = optEnum("hapticStrength", fallback.hapticStrength, HapticStrength.entries.toTypedArray()),
                keypadSpacing = optEnum("keypadSpacing", fallback.keypadSpacing, KeypadSpacingMode.entries.toTypedArray()),
                digitFontWeight = optEnum("digitFontWeight", fallback.digitFontWeight, DigitFontWeight.entries.toTypedArray()),
                keypadSubLabelSizeSp = json.optInt("keypadSubLabelSizeSp", fallback.keypadSubLabelSizeSp).coerceIn(9, 14),
                keypadCallButtonShape = optEnum("keypadCallButtonShape", fallback.keypadCallButtonShape, CallButtonShape.entries.toTypedArray()),
                keypadCallButtonWidth = optEnum("keypadCallButtonWidth", fallback.keypadCallButtonWidth, CallButtonWidthMode.entries.toTypedArray()),
                keypadInputSizeSp = json.optInt("keypadInputSizeSp", fallback.keypadInputSizeSp).coerceIn(24, 42),
                showPasteChip = json.optBoolean("showPasteChip", fallback.showPasteChip),
                keypadHandShift = optEnum("keypadHandShift", fallback.keypadHandShift, HandShiftMode.entries.toTypedArray()),
                dtmfDuration = optEnum("dtmfDuration", fallback.dtmfDuration, DtmfDurationMode.entries.toTypedArray()),
                muteDtmfInSilent = json.optBoolean("muteDtmfInSilent", fallback.muteDtmfInSilent),

                // Layer 4
                recentsDensity = optEnum("recentsDensity", fallback.recentsDensity, RowDensity.entries.toTypedArray()),
                recentsAvatarStyle = optEnum("recentsAvatarStyle", fallback.recentsAvatarStyle, RecentsAvatarStyle.entries.toTypedArray()),
                recentsTimeFormat = optEnum("recentsTimeFormat", fallback.recentsTimeFormat, RecentsTimeFormat.entries.toTypedArray()),
                groupConsecutiveCalls = json.optBoolean("groupConsecutiveCalls", fallback.groupConsecutiveCalls),
                showCallDurationAndSim = json.optBoolean("showCallDurationAndSim", fallback.showCallDurationAndSim),
                recentsTapAction = optEnum("recentsTapAction", fallback.recentsTapAction, RecentsTapAction.entries.toTypedArray()),
                recentsAvatarSizeDp = json.optInt("recentsAvatarSizeDp", fallback.recentsAvatarSizeDp).coerceIn(36, 52),
                showDateDividers = json.optBoolean("showDateDividers", fallback.showDateDividers),
                dateHeaderStyle = optEnum("dateHeaderStyle", fallback.dateHeaderStyle, DateHeaderStyle.entries.toTypedArray()),
                missedNameHighlight = optEnum("missedNameHighlight", fallback.missedNameHighlight, MissedNameHighlight.entries.toTypedArray()),
                showCallDirectionIcon = json.optBoolean("showCallDirectionIcon", fallback.showCallDirectionIcon),
                durationFormat = optEnum("durationFormat", fallback.durationFormat, DurationFormatStyle.entries.toTypedArray()),
                expandRowAnimation = optEnum("expandRowAnimation", fallback.expandRowAnimation, ExpandRowAnimation.entries.toTypedArray()),
                inlineActionCount = json.optInt("inlineActionCount", fallback.inlineActionCount).coerceIn(3, 5),
                showNotePreview = json.optBoolean("showNotePreview", fallback.showNotePreview),
                autoClearMissedBadge = json.optBoolean("autoClearMissedBadge", fallback.autoClearMissedBadge),

                // Layer 5
                swipeRightAction = optEnum("swipeRightAction", fallback.swipeRightAction, SwipeAction.entries.toTypedArray()),
                swipeLeftAction = optEnum("swipeLeftAction", fallback.swipeLeftAction, SwipeAction.entries.toTypedArray()),
                swipeTriggerPercent = json.optInt("swipeTriggerPercent", fallback.swipeTriggerPercent).coerceIn(20, 45),
                swipeHapticTick = json.optBoolean("swipeHapticTick", fallback.swipeHapticTick),
                confirmBeforeSwipeCall = json.optBoolean("confirmBeforeSwipeCall", fallback.confirmBeforeSwipeCall),
                deepSwipeRightAction = optEnum("deepSwipeRightAction", fallback.deepSwipeRightAction, DeepSwipeRightAction.entries.toTypedArray()),
                deepSwipeThresholdPercent = json.optInt("deepSwipeThresholdPercent", fallback.deepSwipeThresholdPercent).coerceIn(55, 80),
                swipeRightColorMode = optEnum("swipeRightColorMode", fallback.swipeRightColorMode, SwipeColorMode.entries.toTypedArray()),
                swipeLeftColorMode = optEnum("swipeLeftColorMode", fallback.swipeLeftColorMode, SwipeColorMode.entries.toTypedArray()),
                swipeRightCustomHex = json.optString("swipeRightCustomHex", fallback.swipeRightCustomHex).ifBlank { fallback.swipeRightCustomHex },
                swipeLeftCustomHex = json.optString("swipeLeftCustomHex", fallback.swipeLeftCustomHex).ifBlank { fallback.swipeLeftCustomHex },
                swipeIconScale = optEnum("swipeIconScale", fallback.swipeIconScale, SwipeIconScale.entries.toTypedArray()),
                showSwipeLabel = json.optBoolean("showSwipeLabel", fallback.showSwipeLabel),
                flickSensitivity = optEnum("flickSensitivity", fallback.flickSensitivity, FlickSensitivity.entries.toTypedArray()),
                swipeDownKeypadCollapse = json.optBoolean("swipeDownKeypadCollapse", fallback.swipeDownKeypadCollapse),
                longPressBackspaceClear = json.optBoolean("longPressBackspaceClear", fallback.longPressBackspaceClear),
                tapActiveTabScrollTop = json.optBoolean("tapActiveTabScrollTop", fallback.tapActiveTabScrollTop),

                // Layer 6
                headerCollapseMode = optEnum("headerCollapseMode", fallback.headerCollapseMode, HeaderCollapseMode.entries.toTypedArray()),
                startTab = optEnum("startTab", fallback.startTab, StartTabOption.entries.toTypedArray()),
                lastUsedTab = optEnum("lastUsedTab", fallback.lastUsedTab, DialerTabId.entries.toTypedArray()),
                bottomBarStyle = optEnum("bottomBarStyle", fallback.bottomBarStyle, BottomBarStyle.entries.toTypedArray()),
                tabOrder = fullOrder,
                hiddenTabs = parsedHidden,
                headerHeight = optEnum("headerHeight", fallback.headerHeight, HeaderHeightMode.entries.toTypedArray()),
                headerTitleAlignment = optEnum("headerTitleAlignment", fallback.headerTitleAlignment, HeaderTitleAlignment.entries.toTypedArray()),
                showHeaderSubtitle = json.optBoolean("showHeaderSubtitle", fallback.showHeaderSubtitle),
                bottomBarHeightDp = json.optInt("bottomBarHeightDp", fallback.bottomBarHeightDp).coerceIn(56, 72),
                bottomBarLabels = optEnum("bottomBarLabels", fallback.bottomBarLabels, BottomBarLabelMode.entries.toTypedArray()),
                floatingPillMarginDp = json.optInt("floatingPillMarginDp", fallback.floatingPillMarginDp).coerceIn(8, 24),
                activeTabIndicator = optEnum("activeTabIndicator", fallback.activeTabIndicator, ActiveTabIndicatorStyle.entries.toTypedArray()),
                tabTransitionStyle = optEnum("tabTransitionStyle", fallback.tabTransitionStyle, TabTransitionStyle.entries.toTypedArray()),
                showHeaderSearchIcon = json.optBoolean("showHeaderSearchIcon", fallback.showHeaderSearchIcon),
                showStatsTab = json.optBoolean("showStatsTab", fallback.showStatsTab),

                // Layer 7
                contactSortOrder = optEnum("contactSortOrder", fallback.contactSortOrder, ContactSortOrder.entries.toTypedArray()),
                favoritesLayout = optEnum("favoritesLayout", fallback.favoritesLayout, FavoritesLayout.entries.toTypedArray()),
                fastScrollerPosition = optEnum("fastScrollerPosition", fallback.fastScrollerPosition, FastScrollerPosition.entries.toTypedArray()),
                showFastScrollerBubble = json.optBoolean("showFastScrollerBubble", fallback.showFastScrollerBubble),
                showIceBanner = json.optBoolean("showIceBanner", fallback.showIceBanner),
                scrollerTrackWidth = optEnum("scrollerTrackWidth", fallback.scrollerTrackWidth, ScrollerTrackWidth.entries.toTypedArray()),
                scrollerBubbleShape = optEnum("scrollerBubbleShape", fallback.scrollerBubbleShape, ScrollerBubbleShape.entries.toTypedArray()),
                scrollerHapticTick = json.optBoolean("scrollerHapticTick", fallback.scrollerHapticTick),
                showContactCount = json.optBoolean("showContactCount", fallback.showContactCount),
                hideNoNumberContacts = json.optBoolean("hideNoNumberContacts", fallback.hideNoNumberContacts),
                favoritesAvatarSizeDp = json.optInt("favoritesAvatarSizeDp", fallback.favoritesAvatarSizeDp).coerceIn(48, 64),
                showFavoritesLabels = json.optBoolean("showFavoritesLabels", fallback.showFavoritesLabels),
                searchMatchHighlight = optEnum("searchMatchHighlight", fallback.searchMatchHighlight, SearchMatchHighlight.entries.toTypedArray()),
                showWorkProfileBadge = json.optBoolean("showWorkProfileBadge", fallback.showWorkProfileBadge),

                // Layer 8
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
                vibrateOnConnect = json.optBoolean("vibrateOnConnect", fallback.vibrateOnConnect),
                vibrateOnDisconnect = json.optBoolean("vibrateOnDisconnect", fallback.vibrateOnDisconnect),
                proximityScreenOffEnabled = json.optBoolean("proximityScreenOffEnabled", fallback.proximityScreenOffEnabled),
                returnBannerStyle = optEnum("returnBannerStyle", fallback.returnBannerStyle, ReturnBannerStyle.entries.toTypedArray()),
                postCallDelay = optEnum("postCallDelay", fallback.postCallDelay, PostCallDelayMode.entries.toTypedArray()),
                postCallAutoDismiss = optEnum("postCallAutoDismiss", fallback.postCallAutoDismiss, PostCallAutoDismissMode.entries.toTypedArray()),

                // Layer 9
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
                missedNotifPreset = optEnum("missedNotifPreset", fallback.missedNotifPreset, MissedNotificationPreset.entries.toTypedArray()),
                missedNotifAvatarShape = optEnum("missedNotifAvatarShape", fallback.missedNotifAvatarShape, NotificationAvatarShape.entries.toTypedArray()),
                missedNotifAccent = optEnum("missedNotifAccent", fallback.missedNotifAccent, NotificationAccentMode.entries.toTypedArray()),
                missedNotifShowNumber = json.optBoolean("missedNotifShowNumber", fallback.missedNotifShowNumber),
                missedNotifShowTime = json.optBoolean("missedNotifShowTime", fallback.missedNotifShowTime),
                missedNotifShowCountBadge = json.optBoolean("missedNotifShowCountBadge", fallback.missedNotifShowCountBadge),
                missedNotifActions = parsedNotifActions,
                missedNotifLockPrivacy = optEnum("missedNotifLockPrivacy", fallback.missedNotifLockPrivacy, NotificationLockPrivacy.entries.toTypedArray()),
                missedNotifGroupMultiple = json.optBoolean("missedNotifGroupMultiple", fallback.missedNotifGroupMultiple),
                missedNotifVibration = optEnum("missedNotifVibration", fallback.missedNotifVibration, NotificationVibrationPattern.entries.toTypedArray()),

                // Layer 10
                animationSpeed = optEnum("animationSpeed", fallback.animationSpeed, AnimationSpeedMode.entries.toTypedArray()),
                lowRamVideoFallback = optEnum("lowRamVideoFallback", fallback.lowRamVideoFallback, LowRamVideoFallbackMode.entries.toTypedArray()),
                autoCleanOrphanMedia = json.optBoolean("autoCleanOrphanMedia", fallback.autoCleanOrphanMedia),
                showDiagnosticsFrameCounter = json.optBoolean("showDiagnosticsFrameCounter", fallback.showDiagnosticsFrameCounter),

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
    val vignettePercent: Int = 25,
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
    fun toFramingConfig(): MediaFramingConfig = MediaFramingConfig(
        scaleMode = scaleMode,
        zoomPercent = zoomPercent,
        panX = panX,
        panY = panY,
        rotationDeg = rotationDeg,
        mirror = mirror,
        brightnessPercent = brightnessPercent,
        contrastPercent = contrastPercent,
        saturationPercent = saturationPercent,
        playbackSpeed = playbackSpeed,
        videoAudioMode = videoAudioMode,
        loopStartPercent = loopStartPercent,
        loopEndPercent = loopEndPercent
    )
}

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
