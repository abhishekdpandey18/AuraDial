package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.ActiveTabIndicatorStyle
import com.example.core.domain.AnimationSpeedMode
import com.example.core.domain.AppFontFamily
import com.example.core.domain.AppFontWeight
import com.example.core.domain.BottomBarLabelMode
import com.example.core.domain.CallButtonShape
import com.example.core.domain.CallButtonWidthMode
import com.example.core.domain.DateHeaderStyle
import com.example.core.domain.DeepSwipeRightAction
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.DigitFontWeight
import com.example.core.domain.DtmfDurationMode
import com.example.core.domain.DurationFormatStyle
import com.example.core.domain.ExpandRowAnimation
import com.example.core.domain.FlickSensitivity
import com.example.core.domain.HandShiftMode
import com.example.core.domain.HeaderHeightMode
import com.example.core.domain.HeaderTitleAlignment
import com.example.core.domain.IconStrokeStyle
import com.example.core.domain.KeypadSpacingMode
import com.example.core.domain.LowRamVideoFallbackMode
import com.example.core.domain.MissedNameHighlight
import com.example.core.domain.PostCallAutoDismissMode
import com.example.core.domain.PostCallDelayMode
import com.example.core.domain.ReturnBannerStyle
import com.example.core.domain.RippleIntensity
import com.example.core.domain.ScrollerBubbleShape
import com.example.core.domain.ScrollerTrackWidth
import com.example.core.domain.SearchMatchHighlight
import com.example.core.domain.StatusBarTintMode
import com.example.core.domain.SwipeColorMode
import com.example.core.domain.SwipeIconScale
import com.example.core.domain.TabTransitionStyle
import com.example.core.domain.parseHexColorLong
import kotlin.math.roundToInt

private fun Enum<*>.shortLabel(): String = name
    .substringBefore("_")
    .lowercase()
    .replaceFirstChar(Char::uppercase)

@Composable
internal fun SettingsSliderRowCard(
    label: String,
    value: Int,
    unit: String,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = "$value$unit",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Slider(
                value = value.toFloat().coerceIn(range.start, range.endInclusive),
                onValueChange = { onChange(it.roundToInt()) },
                valueRange = range
            )
        }
    }
}

@Composable
private fun SimColorRowCard(
    label: String,
    selectedHex: String,
    onSelect: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DialerCustomizationState.ACCENT_PRESETS.take(5).forEach { hex ->
                    val active = selectedHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(parseHexColorLong(hex)))
                            .then(
                                if (active) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                else Modifier
                            )
                            .clickable { onSelect(hex) }
                    )
                }
            }
        }
    }
}

fun LazyListScope.themeExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SettingsPillRowCard(stringResource(R.string.opt_font_family), AppFontFamily.entries, state.fontFamily, { it.shortLabel() }) { v -> onUpdate { it.copy(fontFamily = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_font_weight), AppFontWeight.entries, state.fontWeight, { it.shortLabel() }) { v -> onUpdate { it.copy(fontWeight = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_border_width), (state.cardBorderWidthDp * 10).roundToInt(), "×0.1", 0f..30f) { v -> onUpdate { it.copy(cardBorderWidthDp = v / 10f) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_border_opacity), state.cardBorderOpacityPercent, "%", 0f..60f) { v -> onUpdate { it.copy(cardBorderOpacityPercent = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_dialog_radius), state.dialogCornerRadiusDp, "dp", 12f..36f) { v -> onUpdate { it.copy(dialogCornerRadiusDp = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_sheet_scrim), state.sheetScrimOpacityPercent, "%", 20f..80f) { v -> onUpdate { it.copy(sheetScrimOpacityPercent = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_icon_style), IconStrokeStyle.entries, state.iconStrokeStyle, { it.shortLabel() }) { v -> onUpdate { it.copy(iconStrokeStyle = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_status_bar_tint), StatusBarTintMode.entries, state.statusBarTintMode, { it.shortLabel() }) { v -> onUpdate { it.copy(statusBarTintMode = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_ripple), RippleIntensity.entries, state.rippleIntensity, { it.shortLabel() }) { v -> onUpdate { it.copy(rippleIntensity = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_high_contrast), state.highContrastOutlines) { v -> onUpdate { it.copy(highContrastOutlines = v) } } }
}

fun LazyListScope.keypadExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SettingsPillRowCard(stringResource(R.string.opt_keypad_spacing), KeypadSpacingMode.entries, state.keypadSpacing, { it.shortLabel() }) { v -> onUpdate { it.copy(keypadSpacing = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_digit_weight), DigitFontWeight.entries, state.digitFontWeight, { it.shortLabel() }) { v -> onUpdate { it.copy(digitFontWeight = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_sublabel_size), state.keypadSubLabelSizeSp, "sp", 9f..15f) { v -> onUpdate { it.copy(keypadSubLabelSizeSp = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_call_btn_shape), CallButtonShape.entries, state.keypadCallButtonShape, { it.shortLabel() }) { v -> onUpdate { it.copy(keypadCallButtonShape = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_call_btn_width), CallButtonWidthMode.entries, state.keypadCallButtonWidth, { it.shortLabel() }) { v -> onUpdate { it.copy(keypadCallButtonWidth = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_input_size), state.keypadInputSizeSp, "sp", 24f..44f) { v -> onUpdate { it.copy(keypadInputSizeSp = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_paste_chip), state.showPasteChip) { v -> onUpdate { it.copy(showPasteChip = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_hand_shift), HandShiftMode.entries, state.keypadHandShift, { it.shortLabel() }) { v -> onUpdate { it.copy(keypadHandShift = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_dtmf_duration), DtmfDurationMode.entries, state.dtmfDuration, { it.shortLabel() }) { v -> onUpdate { it.copy(dtmfDuration = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_mute_dtmf_silent), state.muteDtmfInSilent) { v -> onUpdate { it.copy(muteDtmfInSilent = v) } } }
}

fun LazyListScope.recentsExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SettingsSliderRowCard(stringResource(R.string.opt_avatar_size), state.recentsAvatarSizeDp, "dp", 36f..56f) { v -> onUpdate { it.copy(recentsAvatarSizeDp = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_date_dividers), state.showDateDividers) { v -> onUpdate { it.copy(showDateDividers = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_date_style), DateHeaderStyle.entries, state.dateHeaderStyle, { it.shortLabel() }) { v -> onUpdate { it.copy(dateHeaderStyle = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_missed_highlight), MissedNameHighlight.entries, state.missedNameHighlight, { it.shortLabel() }) { v -> onUpdate { it.copy(missedNameHighlight = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_dir_icon), state.showCallDirectionIcon) { v -> onUpdate { it.copy(showCallDirectionIcon = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_duration_format), DurationFormatStyle.entries, state.durationFormat, { it.shortLabel() }) { v -> onUpdate { it.copy(durationFormat = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_expand_anim), ExpandRowAnimation.entries, state.expandRowAnimation, { it.shortLabel() }) { v -> onUpdate { it.copy(expandRowAnimation = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_inline_actions), state.inlineActionCount, "", 2f..4f) { v -> onUpdate { it.copy(inlineActionCount = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_note_preview), state.showNotePreview) { v -> onUpdate { it.copy(showNotePreview = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_auto_clear_badge), state.autoClearMissedBadge) { v -> onUpdate { it.copy(autoClearMissedBadge = v) } } }
}

fun LazyListScope.swipeExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SettingsPillRowCard(stringResource(R.string.opt_deep_swipe), DeepSwipeRightAction.entries, state.deepSwipeRightAction, { it.shortLabel() }) { v -> onUpdate { it.copy(deepSwipeRightAction = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_deep_threshold), state.deepSwipeThresholdPercent, "%", 50f..85f) { v -> onUpdate { it.copy(deepSwipeThresholdPercent = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_right_color), SwipeColorMode.entries, state.swipeRightColorMode, { it.shortLabel() }) { v -> onUpdate { it.copy(swipeRightColorMode = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_left_color), SwipeColorMode.entries, state.swipeLeftColorMode, { it.shortLabel() }) { v -> onUpdate { it.copy(swipeLeftColorMode = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_swipe_icon_scale), SwipeIconScale.entries, state.swipeIconScale, { it.shortLabel() }) { v -> onUpdate { it.copy(swipeIconScale = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_swipe_label), state.showSwipeLabel) { v -> onUpdate { it.copy(showSwipeLabel = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_flick_sensitivity), FlickSensitivity.entries, state.flickSensitivity, { it.shortLabel() }) { v -> onUpdate { it.copy(flickSensitivity = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_swipe_collapse), state.swipeDownKeypadCollapse) { v -> onUpdate { it.copy(swipeDownKeypadCollapse = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_long_clear), state.longPressBackspaceClear) { v -> onUpdate { it.copy(longPressBackspaceClear = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_tap_scroll_top), state.tapActiveTabScrollTop) { v -> onUpdate { it.copy(tapActiveTabScrollTop = v) } } }
}

fun LazyListScope.navigationExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SettingsPillRowCard(stringResource(R.string.opt_header_height), HeaderHeightMode.entries, state.headerHeight, { it.shortLabel() }) { v -> onUpdate { it.copy(headerHeight = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_header_align), HeaderTitleAlignment.entries, state.headerTitleAlignment, { it.shortLabel() }) { v -> onUpdate { it.copy(headerTitleAlignment = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_header_subtitle), state.showHeaderSubtitle) { v -> onUpdate { it.copy(showHeaderSubtitle = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_bar_height), state.bottomBarHeightDp, "dp", 56f..80f) { v -> onUpdate { it.copy(bottomBarHeightDp = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_bar_labels), BottomBarLabelMode.entries, state.bottomBarLabels, { it.shortLabel() }) { v -> onUpdate { it.copy(bottomBarLabels = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_pill_margin), state.floatingPillMarginDp, "dp", 8f..28f) { v -> onUpdate { it.copy(floatingPillMarginDp = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_tab_indicator), ActiveTabIndicatorStyle.entries, state.activeTabIndicator, { it.shortLabel() }) { v -> onUpdate { it.copy(activeTabIndicator = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_tab_transition), TabTransitionStyle.entries, state.tabTransitionStyle, { it.shortLabel() }) { v -> onUpdate { it.copy(tabTransitionStyle = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_header_search), state.showHeaderSearchIcon) { v -> onUpdate { it.copy(showHeaderSearchIcon = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_show_stats_tab), state.showStatsTab) { v -> onUpdate { it.copy(showStatsTab = v) } } }
}

fun LazyListScope.contactsExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SettingsPillRowCard(stringResource(R.string.opt_track_width), ScrollerTrackWidth.entries, state.scrollerTrackWidth, { it.shortLabel() }) { v -> onUpdate { it.copy(scrollerTrackWidth = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_bubble_shape), ScrollerBubbleShape.entries, state.scrollerBubbleShape, { it.shortLabel() }) { v -> onUpdate { it.copy(scrollerBubbleShape = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_scroller_haptic), state.scrollerHapticTick) { v -> onUpdate { it.copy(scrollerHapticTick = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_contact_count), state.showContactCount) { v -> onUpdate { it.copy(showContactCount = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_hide_no_number), state.hideNoNumberContacts) { v -> onUpdate { it.copy(hideNoNumberContacts = v) } } }
    item { SettingsSliderRowCard(stringResource(R.string.opt_fav_size), state.favoritesAvatarSizeDp, "dp", 44f..68f) { v -> onUpdate { it.copy(favoritesAvatarSizeDp = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_fav_labels), state.showFavoritesLabels) { v -> onUpdate { it.copy(showFavoritesLabels = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_search_highlight), SearchMatchHighlight.entries, state.searchMatchHighlight, { it.shortLabel() }) { v -> onUpdate { it.copy(searchMatchHighlight = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_work_badge), state.showWorkProfileBadge) { v -> onUpdate { it.copy(showWorkProfileBadge = v) } } }
}

fun LazyListScope.simExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item { SimColorRowCard(stringResource(R.string.opt_sim1_color), state.sim1ColorHex) { v -> onUpdate { it.copy(sim1ColorHex = v) } } }
    item { SimColorRowCard(stringResource(R.string.opt_sim2_color), state.sim2ColorHex) { v -> onUpdate { it.copy(sim2ColorHex = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_vibe_connect), state.vibrateOnConnect) { v -> onUpdate { it.copy(vibrateOnConnect = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_vibe_disconnect), state.vibrateOnDisconnect) { v -> onUpdate { it.copy(vibrateOnDisconnect = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_proximity_off), state.proximityScreenOffEnabled) { v -> onUpdate { it.copy(proximityScreenOffEnabled = v) } } }
    item { SettingsPillRowCard(stringResource(R.string.opt_return_banner), ReturnBannerStyle.entries, state.returnBannerStyle, { it.shortLabel() }) { v -> onUpdate { it.copy(returnBannerStyle = v) } } }
    item {
        SettingsPillRowCard(
            label = stringResource(R.string.opt_postcall_delay),
            options = PostCallDelayMode.entries,
            selected = state.postCallDelay,
            labelFor = {
                when (it) {
                    PostCallDelayMode.INSTANT -> "0s"
                    PostCallDelayMode.ONE_SEC -> "1s"
                    PostCallDelayMode.TWO_SEC -> "2s"
                }
            },
            onSelect = { v -> onUpdate { it.copy(postCallDelay = v) } }
        )
    }
    item {
        SettingsPillRowCard(
            label = stringResource(R.string.opt_postcall_dismiss),
            options = PostCallAutoDismissMode.entries,
            selected = state.postCallAutoDismiss,
            labelFor = {
                when (it) {
                    PostCallAutoDismissMode.OFF -> "Off"
                    PostCallAutoDismissMode.FIVE_SEC -> "5s"
                    PostCallAutoDismissMode.TEN_SEC -> "10s"
                }
            },
            onSelect = { v -> onUpdate { it.copy(postCallAutoDismiss = v) } }
        )
    }
}

fun LazyListScope.presetsExtraControls(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit
) {
    item {
        SettingsPillRowCard(
            label = stringResource(R.string.opt_anim_speed),
            options = AnimationSpeedMode.entries,
            selected = state.animationSpeed,
            labelFor = {
                when (it) {
                    AnimationSpeedMode.HALF -> "0.5×"
                    AnimationSpeedMode.NORMAL -> "1×"
                    AnimationSpeedMode.SLOW -> "1.5×"
                    AnimationSpeedMode.OFF -> "Off"
                }
            },
            onSelect = { v -> onUpdate { it.copy(animationSpeed = v) } }
        )
    }
    item { SettingsPillRowCard(stringResource(R.string.opt_low_ram_video), LowRamVideoFallbackMode.entries, state.lowRamVideoFallback, { it.shortLabel() }) { v -> onUpdate { it.copy(lowRamVideoFallback = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_auto_clean_media), state.autoCleanOrphanMedia) { v -> onUpdate { it.copy(autoCleanOrphanMedia = v) } } }
    item { SettingsToggleRowCard(stringResource(R.string.opt_frame_counter), state.showDiagnosticsFrameCounter) { v -> onUpdate { it.copy(showDiagnosticsFrameCounter = v) } } }
}
