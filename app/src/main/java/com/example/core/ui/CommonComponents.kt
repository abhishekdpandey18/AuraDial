package com.example.core.ui

import android.content.Context
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.core.domain.SwipeAction
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.OneUiCardRadius

/**
 * Checks the system animator duration scale so loops pause gracefully under Reduce Motion.
 */
fun isAnimatorScaleEnabled(context: Context): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f
        ) > 0f
    }.getOrDefault(true)
}

/**
 * Subtle tactile palette for keypad, swipe thresholds, and selection actions.
 */
object OneDialHaptics {
    fun tick(haptic: HapticFeedback, enabled: Boolean) {
        if (enabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun confirm(haptic: HapticFeedback, enabled: Boolean) {
        if (enabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun deepSwipe(haptic: HapticFeedback, enabled: Boolean) {
        if (enabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
}

/**
 * Returns an optional 1.dp hairline border when AMOLED pure-black mode is active.
 */
@Composable
fun amoledHairlineBorder(): BorderStroke? {
    val extended = OneDialThemeTokens.colors
    return if (extended.isAmoled) BorderStroke(1.dp, extended.amoledHairlineColor) else null
}

@Composable
fun ContactAvatar(
    initials: String,
    colorIndex: Int,
    photoUri: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val bg = AvatarPalette[colorIndex.mod(AvatarPalette.size)]
    val displayInitials = remember(initials) { initials.take(2).uppercase() }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = displayInitials,
            style = if (size >= 56.dp) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
            color = bg,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        if (!photoUri.isNullOrBlank()) {
            val context = LocalContext.current
            AsyncImage(
                model = remember(photoUri) {
                    ImageRequest.Builder(context)
                        .data(photoUri)
                        .size(96, 96)
                        .crossfade(false)
                        .build()
                },
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
            )
        }
    }
}

@Composable
fun OneDialOverflowMenu(
    onOpenInsights: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenBlocklist: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.testTag("overflow_menu_button")
        ) {
            Icon(
                imageVector = OneDialIcons.vector(OneDialIcons.MoreVert),
                contentDescription = stringResource(R.string.action_more_options)
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_insights)) },
                leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Analytics), contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenInsights()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_notes)) },
                leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.EditNote), contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenNotes()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_blocklist)) },
                leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Block), contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenBlocklist()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_speed_dial)) },
                leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Speed), contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenSpeedDial()
                }
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.action_settings)) },
                leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Settings), contentDescription = null) },
                onClick = {
                    expanded = false
                    onOpenSettings()
                }
            )
        }
    }
}

@Composable
fun EmptyPermissionStateCard(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    showPermissionButton: Boolean,
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animate = remember(context) { isAnimatorScaleEnabled(context) }
    val pulseScale = if (animate) {
        val transition = rememberInfiniteTransition(label = "empty_pulse")
        transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_pulse_scale"
        ).value
    } else {
        1f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(OneUiCardRadius),
        border = amoledHairlineBorder()
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .graphicsLayer {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = OneDialIcons.vector(iconRes),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(30.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            if (showPermissionButton) {
                Button(
                    onClick = onGrantPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grant_permission_button"),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(stringResource(R.string.action_grant_permissions))
                }
            }
        }
    }
}

/**
 * Lightweight animated empty state card with optional action CTA.
 */
@Composable
fun AnimatedEmptyState(
    @DrawableRes iconRes: Int,
    title: String,
    ctaLabel: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val animate = remember(context) { isAnimatorScaleEnabled(context) }
    val pulseScale = if (animate) {
        val transition = rememberInfiniteTransition(label = "empty_cta_pulse")
        transition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.05f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500),
                repeatMode = RepeatMode.Reverse
            ),
            label = "empty_cta_scale"
        ).value
    } else {
        1f
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = pulseScale
                    scaleY = pulseScale
                }
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = OneDialIcons.vector(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (ctaLabel != null && onCtaClick != null) {
            OutlinedButton(
                onClick = onCtaClick,
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(ctaLabel)
            }
        }
    }
}

/**
 * Shimmer skeleton placeholder matching One UI grouped list rows.
 */
@Composable
fun ShimmerSkeletonRow(
    isFirst: Boolean,
    isLast: Boolean,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val base = MaterialTheme.colorScheme.surfaceVariant
    val highlight = MaterialTheme.colorScheme.surface
    val shift = if (animate) {
        val transition = rememberInfiniteTransition(label = "shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 600f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "shimmer_shift"
        ).value
    } else {
        0f
    }
    val brush = remember(base, highlight, shift) {
        Brush.horizontalGradient(
            colors = listOf(base.copy(alpha = 0.55f), highlight.copy(alpha = 0.9f), base.copy(alpha = 0.55f)),
            startX = shift - 220f,
            endX = shift + 220f
        )
    }
    val top = if (isFirst) 24.dp else 4.dp
    val bottom = if (isLast) 24.dp else 4.dp
    val shape = RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
        border = amoledHairlineBorder(),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.35f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )
            }
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
        }
    }
}

@Immutable
data class ConnectedButtonOption<T>(
    val value: T,
    val label: String,
    val testTag: String? = null
)

/**
 * M3 Expressive connected toggle button group with spring-animated corner & color transitions.
 */
@Composable
fun <T> ConnectedButtonGroup(
    options: List<ConnectedButtonOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val extended = OneDialThemeTokens.colors
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option.value == selected
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "btn_grp_bg"
            )
            val contentColor by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "btn_grp_fg"
            )
            val startRadius = if (index == 0 || isSelected) 22.dp else 8.dp
            val endRadius = if (index == options.lastIndex || isSelected) 22.dp else 8.dp
            val shape = RoundedCornerShape(
                topStart = startRadius,
                bottomStart = startRadius,
                topEnd = endRadius,
                bottomEnd = endRadius
            )
            Box(
                modifier = Modifier
                    .then(if (option.testTag != null) Modifier.testTag(option.testTag) else Modifier)
                    .clip(shape)
                    .background(containerColor)
                    .then(
                        if (extended.isAmoled && !isSelected) {
                            Modifier.border(1.dp, extended.amoledHairlineColor, shape)
                        } else {
                            Modifier
                        }
                    )
                    .clickable { onSelect(option.value) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun swipeActionColor(action: SwipeAction): Color {
    val extended = OneDialThemeTokens.colors
    return when (action) {
        SwipeAction.CALL, SwipeAction.SIM_1_CALL, SwipeAction.SIM_2_CALL -> extended.callGreen
        SwipeAction.MESSAGE -> extended.messageBlue
        SwipeAction.WHATSAPP -> extended.whatsappGreen
        SwipeAction.CALL_NOTE -> extended.noteAmber
        SwipeAction.DISABLED -> MaterialTheme.colorScheme.surfaceVariant
    }
}

@DrawableRes
fun swipeActionIconRes(action: SwipeAction): Int {
    return when (action) {
        SwipeAction.CALL, SwipeAction.SIM_1_CALL, SwipeAction.SIM_2_CALL -> OneDialIcons.Call
        SwipeAction.MESSAGE -> OneDialIcons.Chat
        SwipeAction.WHATSAPP -> OneDialIcons.Chat
        SwipeAction.CALL_NOTE -> OneDialIcons.EditNote
        SwipeAction.DISABLED -> OneDialIcons.Close
    }
}

@Composable
fun swipeActionLabel(action: SwipeAction): String {
    return when (action) {
        SwipeAction.CALL -> stringResource(R.string.settings_action_call)
        SwipeAction.SIM_1_CALL -> stringResource(R.string.settings_action_sim1)
        SwipeAction.SIM_2_CALL -> stringResource(R.string.settings_action_sim2)
        SwipeAction.MESSAGE -> stringResource(R.string.settings_action_message)
        SwipeAction.WHATSAPP -> stringResource(R.string.settings_action_whatsapp)
        SwipeAction.CALL_NOTE -> stringResource(R.string.settings_action_note)
        SwipeAction.DISABLED -> stringResource(R.string.settings_action_disabled)
    }
}

@Composable
fun swipeActionShortLabel(action: SwipeAction): String {
    return when (action) {
        SwipeAction.CALL -> stringResource(R.string.recents_swipe_call_label)
        SwipeAction.SIM_1_CALL -> stringResource(R.string.keypad_sim_label, 1)
        SwipeAction.SIM_2_CALL -> stringResource(R.string.keypad_sim_label, 2)
        SwipeAction.MESSAGE -> stringResource(R.string.recents_swipe_message_label)
        SwipeAction.WHATSAPP -> stringResource(R.string.recents_swipe_whatsapp_label)
        SwipeAction.CALL_NOTE -> stringResource(R.string.recents_swipe_note_label)
        SwipeAction.DISABLED -> ""
    }
}
