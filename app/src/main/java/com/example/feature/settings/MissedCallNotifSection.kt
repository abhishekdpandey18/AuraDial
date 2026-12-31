package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.MissedNotificationAction
import com.example.core.domain.MissedNotificationPreset
import com.example.core.domain.NotificationAccentMode
import com.example.core.domain.NotificationAvatarShape
import com.example.core.domain.NotificationLockPrivacy
import com.example.core.domain.NotificationVibrationPattern
import com.example.core.telecom.MissedCallNotificationManager
import com.example.core.ui.OneDialIcons

/**
 * Adds Layer 9's One UI Missed Call Notification customization controls and live preview card.
 */
fun LazyListScope.missedCallNotificationSection(
    state: DialerCustomizationState,
    onUpdate: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit,
    onSendTestAlert: () -> Unit
) {
    item(key = "missed_notif_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.missed_notif_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Button(
                onClick = onSendTestAlert,
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier.testTag("missed_notif_test_button")
            ) {
                Icon(
                    imageVector = OneDialIcons.vector(OneDialIcons.RingVolume),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.missed_notif_test_alert), style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    item(key = "missed_notif_preview_card") {
        MissedCallNotificationPreviewCard(state = state)
    }

    item(key = "missed_notif_presets") {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(stringResource(R.string.missed_notif_preset), style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(MissedNotificationPreset.entries, key = { it.name }) { preset ->
                        val active = state.missedNotifPreset == preset
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .clickable {
                                    val cfg = MissedCallNotificationManager.resolvePresetConfig(preset)
                                    onUpdate { cur ->
                                        cur.copy(
                                            missedNotifPreset = preset,
                                            missedNotifAvatarShape = cfg.defaultAvatarShape,
                                            missedNotifAccent = cfg.defaultAccentMode,
                                            missedNotifShowNumber = cfg.defaultShowNumber,
                                            missedNotifShowTime = cfg.defaultShowTime,
                                            missedNotifShowCountBadge = cfg.defaultShowCountBadge,
                                            missedNotifVibration = cfg.defaultVibration,
                                            missedNotifActions = cfg.defaultActions,
                                            missedNotifLockPrivacy = if (cfg.isStealth) {
                                                NotificationLockPrivacy.HIDE_CONTENT
                                            } else {
                                                cur.missedNotifLockPrivacy
                                            }
                                        )
                                    }
                                }
                                .testTag("missed_preset_${preset.name.lowercase()}")
                        ) {
                            Text(
                                text = stringResource(presetLabelRes(preset)),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    item(key = "missed_notif_avatar_shape") {
        SettingsPillRowCard(
            label = stringResource(R.string.missed_notif_avatar_shape),
            options = NotificationAvatarShape.entries,
            selected = state.missedNotifAvatarShape,
            labelFor = {
                when (it) {
                    NotificationAvatarShape.CIRCLE -> "Circle"
                    NotificationAvatarShape.SQUIRCLE -> "Squircle"
                    NotificationAvatarShape.HIDDEN -> "Hide"
                }
            },
            onSelect = { shape -> onUpdate { it.copy(missedNotifAvatarShape = shape) } }
        )
    }

    item(key = "missed_notif_accent") {
        SettingsPillRowCard(
            label = stringResource(R.string.missed_notif_accent),
            options = NotificationAccentMode.entries,
            selected = state.missedNotifAccent,
            labelFor = {
                when (it) {
                    NotificationAccentMode.RED -> stringResource(R.string.missed_notif_accent_red)
                    NotificationAccentMode.APP_ACCENT -> stringResource(R.string.missed_notif_accent_app)
                    NotificationAccentMode.MONOCHROME -> stringResource(R.string.missed_notif_accent_mono)
                }
            },
            onSelect = { accent -> onUpdate { it.copy(missedNotifAccent = accent) } }
        )
    }

    item(key = "missed_notif_privacy") {
        SettingsPillRowCard(
            label = stringResource(R.string.missed_notif_lock_privacy),
            options = NotificationLockPrivacy.entries,
            selected = state.missedNotifLockPrivacy,
            labelFor = {
                when (it) {
                    NotificationLockPrivacy.SHOW_ALL -> stringResource(R.string.missed_notif_privacy_all)
                    NotificationLockPrivacy.NAME_ONLY -> stringResource(R.string.missed_notif_privacy_name)
                    NotificationLockPrivacy.HIDE_CONTENT -> stringResource(R.string.missed_notif_privacy_hide)
                }
            },
            onSelect = { privacy -> onUpdate { it.copy(missedNotifLockPrivacy = privacy) } }
        )
    }

    item(key = "missed_notif_vibration") {
        SettingsPillRowCard(
            label = stringResource(R.string.missed_notif_vibration),
            options = NotificationVibrationPattern.entries,
            selected = state.missedNotifVibration,
            labelFor = {
                when (it) {
                    NotificationVibrationPattern.DEFAULT -> stringResource(R.string.missed_notif_vibe_default)
                    NotificationVibrationPattern.DOUBLE -> stringResource(R.string.missed_notif_vibe_double)
                    NotificationVibrationPattern.SHORT -> stringResource(R.string.missed_notif_vibe_short)
                    NotificationVibrationPattern.SILENT -> stringResource(R.string.missed_notif_vibe_silent)
                }
            },
            onSelect = { vibe -> onUpdate { it.copy(missedNotifVibration = vibe) } }
        )
    }

    item(key = "missed_notif_actions") {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.missed_notif_actions), style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "${state.missedNotifActions.size}/3",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MissedNotificationAction.entries, key = { it.name }) { action ->
                        val selected = action in state.missedNotifActions
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdate { cur ->
                                    val list = cur.missedNotifActions.toMutableList()
                                    if (selected) {
                                        list.remove(action)
                                    } else if (list.size < 3) {
                                        list.add(action)
                                    } else {
                                        list.removeAt(0)
                                        list.add(action)
                                    }
                                    cur.copy(missedNotifActions = list)
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(actionLabelRes(action)),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    item(key = "missed_notif_show_number") {
        SettingsToggleRowCard(
            label = stringResource(R.string.missed_notif_show_number),
            checked = state.missedNotifShowNumber,
            onChange = { v -> onUpdate { it.copy(missedNotifShowNumber = v) } }
        )
    }
    item(key = "missed_notif_show_time") {
        SettingsToggleRowCard(
            label = stringResource(R.string.missed_notif_show_time),
            checked = state.missedNotifShowTime,
            onChange = { v -> onUpdate { it.copy(missedNotifShowTime = v) } }
        )
    }
    item(key = "missed_notif_show_count") {
        SettingsToggleRowCard(
            label = stringResource(R.string.missed_notif_show_count),
            checked = state.missedNotifShowCountBadge,
            onChange = { v -> onUpdate { it.copy(missedNotifShowCountBadge = v) } }
        )
    }
    item(key = "missed_notif_group_multi") {
        SettingsToggleRowCard(
            label = stringResource(R.string.missed_notif_group_multi),
            checked = state.missedNotifGroupMultiple,
            onChange = { v -> onUpdate { it.copy(missedNotifGroupMultiple = v) } }
        )
    }
}

@Composable
private fun MissedCallNotificationPreviewCard(state: DialerCustomizationState) {
    var previewLocked by remember { mutableStateOf(false) }
    val presetCfg = remember(state.missedNotifPreset) {
        MissedCallNotificationManager.resolvePresetConfig(state.missedNotifPreset)
    }
    val accentColor = remember(state.missedNotifAccent, state.accentHex) {
        Color(MissedCallNotificationManager.resolveAccentArgb(state.missedNotifAccent, state.accentHex))
    }
    val isStealth = presetCfg.isStealth
    val hideDetails = isStealth || (previewLocked && state.missedNotifLockPrivacy == NotificationLockPrivacy.HIDE_CONTENT)
    val nameOnly = previewLocked && state.missedNotifLockPrivacy == NotificationLockPrivacy.NAME_ONLY && !isStealth

    val cardBg = if (presetCfg.colorize && !hideDetails) {
        accentColor.copy(alpha = 0.24f)
    } else {
        Color(presetCfg.surfaceArgb)
    }
    val cardBorder = Color(presetCfg.borderArgb)

    Surface(
        color = cardBg,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, cardBorder, RoundedCornerShape(24.dp))
            .testTag("missed_notif_preview_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.CallMissed),
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                    if (state.missedNotifShowTime && !hideDetails) {
                        Text(
                            text = "• ${stringResource(R.string.missed_notif_preview_time)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    }
                }
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.clickable { previewLocked = !previewLocked }
                ) {
                    Text(
                        text = stringResource(
                            if (previewLocked) R.string.missed_notif_preview_locked else R.string.missed_notif_preview_unlocked
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!hideDetails && state.missedNotifAvatarShape != NotificationAvatarShape.HIDDEN) {
                    val avatarShape = if (state.missedNotifAvatarShape == NotificationAvatarShape.SQUIRCLE) {
                        RoundedCornerShape(12.dp)
                    } else {
                        CircleShape
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(avatarShape)
                            .background(accentColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "AR",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (hideDetails) {
                                stringResource(R.string.missed_notif_stealth_title)
                            } else if (state.missedNotifShowCountBadge) {
                                stringResource(R.string.missed_notif_title_multi, 2)
                            } else {
                                stringResource(R.string.missed_notif_title_single)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!hideDetails && state.missedNotifShowCountBadge) {
                            Surface(color = accentColor, shape = CircleShape) {
                                Text(
                                    text = "2",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = when {
                            hideDetails -> stringResource(R.string.missed_notif_stealth_body)
                            nameOnly || !state.missedNotifShowNumber -> stringResource(R.string.missed_notif_preview_caller)
                            else -> "${stringResource(R.string.missed_notif_preview_caller)} • ${stringResource(R.string.missed_notif_preview_number)}"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!hideDetails && !nameOnly && state.missedNotifActions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.missedNotifActions.take(3).forEach { action ->
                        Surface(
                            color = accentColor.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = stringResource(actionLabelRes(action)),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun presetLabelRes(preset: MissedNotificationPreset): Int = when (preset) {
    MissedNotificationPreset.ONE_UI_CLASSIC -> R.string.missed_notif_preset_classic
    MissedNotificationPreset.ONE_UI_DARK_PILL -> R.string.missed_notif_preset_dark_pill
    MissedNotificationPreset.AMOLED_MINIMAL -> R.string.missed_notif_preset_amoled
    MissedNotificationPreset.ACCENT_GLOW -> R.string.missed_notif_preset_glow
    MissedNotificationPreset.COMPACT_ACTION_BAR -> R.string.missed_notif_preset_compact
    MissedNotificationPreset.VIP_PRIORITY_CARD -> R.string.missed_notif_preset_vip
    MissedNotificationPreset.STEALTH_PRIVACY -> R.string.missed_notif_preset_stealth
}

private fun actionLabelRes(action: MissedNotificationAction): Int = when (action) {
    MissedNotificationAction.CALL_BACK -> R.string.missed_notif_action_callback
    MissedNotificationAction.MESSAGE -> R.string.missed_notif_action_message
    MissedNotificationAction.WHATSAPP -> R.string.missed_notif_action_whatsapp
    MissedNotificationAction.REMIND_15M -> R.string.missed_notif_action_remind
}

@Composable
internal fun SettingsToggleRowCard(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
internal fun <T> SettingsPillRowCard(
    label: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                options.forEach { option ->
                    val active = option == selected
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(option) }
                    ) {
                        Text(
                            text = labelFor(option),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
