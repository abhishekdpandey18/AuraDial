package com.example.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.domain.SwipeAction
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 120fps One UI swipe row with velocity-aware fling and optional dual-stage deep swipe right (>65%).
 * Uses lambda-deferred offset, graphicsLayer, and drawBehind with pre-allocated Path so dragging
 * never triggers row recomposition or heap allocations.
 */
@Composable
fun SwipeableOneUiRow(
    rightAction: SwipeAction,
    leftAction: SwipeAction,
    hapticsEnabled: Boolean,
    shape: Shape,
    containerColor: Color,
    onRightAction: () -> Unit,
    onLeftAction: () -> Unit,
    onDeepRightAction: (() -> Unit)? = null,
    deepRightLabel: String? = null,
    deepRightColor: Color? = null,
    @DrawableRes deepRightIconRes: Int? = null,
    onAddNoteAccessibilityAction: (() -> Unit)? = null,
    triggerFraction: Float = SWIPE_THRESHOLD_FRACTION,
    haptic: HapticFeedback = LocalHapticFeedback.current,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val effectiveThreshold = triggerFraction.coerceIn(0.20f, 0.45f)
    val deepThreshold = DEEP_SWIPE_THRESHOLD_FRACTION
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var rowWidthPx by remember { mutableFloatStateOf(1f) }
    var primaryTicked by remember { mutableStateOf(false) }
    var deepTicked by remember { mutableStateOf(false) }
    var isDeepActive by remember { mutableStateOf(false) }
    val currentOnRightAction by rememberUpdatedState(onRightAction)
    val currentOnLeftAction by rememberUpdatedState(onLeftAction)
    val currentOnDeepRightAction by rememberUpdatedState(onDeepRightAction)

    val rightColor = swipeActionColor(rightAction)
    val leftColor = swipeActionColor(leftAction)
    val resolvedDeepColor = deepRightColor ?: rightColor
    val rightLabel = swipeActionShortLabel(rightAction)
    val leftLabel = swipeActionShortLabel(leftAction)
    val rightIconRes = swipeActionIconRes(rightAction)
    val leftIconRes = swipeActionIconRes(leftAction)
    val border = amoledHairlineBorder()

    val accessibilityActions = remember(
        rightAction,
        leftAction,
        rightLabel,
        leftLabel,
        deepRightLabel,
        onRightAction,
        onLeftAction,
        onDeepRightAction,
        onAddNoteAccessibilityAction
    ) {
        buildList {
            if (rightAction != SwipeAction.DISABLED) {
                add(CustomAccessibilityAction(rightLabel) { onRightAction(); true })
            }
            if (onDeepRightAction != null && !deepRightLabel.isNullOrBlank()) {
                add(CustomAccessibilityAction(deepRightLabel) { onDeepRightAction(); true })
            }
            if (leftAction != SwipeAction.DISABLED) {
                add(CustomAccessibilityAction(leftLabel) { onLeftAction(); true })
            }
            if (onAddNoteAccessibilityAction != null) {
                add(CustomAccessibilityAction("Add note") { onAddNoteAccessibilityAction(); true })
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .onSizeChanged { rowWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .drawBehind {
                val currentOffset = offsetX.value
                if (currentOffset > 1f && rightAction != SwipeAction.DISABLED) {
                    val thresholdPx = size.width * effectiveThreshold
                    val progress = (currentOffset / thresholdPx).coerceIn(0f, 1f)
                    val activeColor = if (onDeepRightAction != null && currentOffset >= size.width * deepThreshold) {
                        resolvedDeepColor
                    } else {
                        rightColor
                    }
                    val revealWidth = currentOffset.coerceAtMost(size.width)
                    drawRect(
                        color = activeColor.copy(alpha = 0.80f + 0.20f * progress),
                        topLeft = Offset.Zero,
                        size = Size(revealWidth, size.height)
                    )
                    if (currentOffset < size.width) {
                        drawRect(color = activeColor.copy(alpha = 0.14f * progress))
                    }
                } else if (currentOffset < -1f && leftAction != SwipeAction.DISABLED) {
                    val progress = (abs(currentOffset) / (size.width * effectiveThreshold)).coerceIn(0f, 1f)
                    val leftEdge = (size.width + currentOffset).coerceAtLeast(0f)
                    drawRect(
                        color = leftColor.copy(alpha = 0.80f + 0.20f * progress),
                        topLeft = Offset(leftEdge, 0f),
                        size = Size(size.width - leftEdge, size.height)
                    )
                    drawRect(color = leftColor.copy(alpha = 0.14f * progress))
                }
            }
            .semantics {
                customActions = accessibilityActions
            }
    ) {
        if (rightAction != SwipeAction.DISABLED) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 24.dp)
                    .graphicsLayer {
                        val p = (offsetX.value / (rowWidthPx * effectiveThreshold)).coerceIn(0f, 1f)
                        alpha = p
                        val deepBoost = if (isDeepActive) 1.12f else 1.0f
                        val scale = (0.82f + 0.20f * p) * deepBoost
                        scaleX = scale
                        scaleY = scale
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = OneDialIcons.vector(
                        if (isDeepActive && deepRightIconRes != null) deepRightIconRes else rightIconRes
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isDeepActive && !deepRightLabel.isNullOrBlank()) deepRightLabel else rightLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        }

        if (leftAction != SwipeAction.DISABLED) {
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 24.dp)
                    .graphicsLayer {
                        val p = (-offsetX.value / (rowWidthPx * effectiveThreshold)).coerceIn(0f, 1f)
                        alpha = p
                        val scale = 0.82f + 0.20f * p
                        scaleX = scale
                        scaleY = scale
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = leftLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Icon(
                    imageVector = OneDialIcons.vector(leftIconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Surface(
            color = containerColor,
            shape = shape,
            border = border,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .pointerInput(rightAction, leftAction, hapticsEnabled, effectiveThreshold, onDeepRightAction != null) {
                    if (rightAction == SwipeAction.DISABLED && leftAction == SwipeAction.DISABLED) {
                        return@pointerInput
                    }
                    val velocityTracker = VelocityTracker()
                    var cumulativeDragX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            velocityTracker.resetTracking()
                            cumulativeDragX = offsetX.value
                            primaryTicked = false
                            deepTicked = false
                            isDeepActive = false
                        },
                        onDragEnd = {
                            val threshold = rowWidthPx * effectiveThreshold
                            val deepPx = rowWidthPx * deepThreshold
                            val finalOffset = offsetX.value
                            val velocityX = velocityTracker.calculateVelocity().x
                            val triggerRight = OneDialMotion.shouldCompleteSwipe(
                                offsetPx = finalOffset,
                                thresholdPx = threshold,
                                velocityPxPerSec = velocityX,
                                positiveDirection = true
                            )
                            val triggerLeft = OneDialMotion.shouldCompleteSwipe(
                                offsetPx = finalOffset,
                                thresholdPx = threshold,
                                velocityPxPerSec = velocityX,
                                positiveDirection = false
                            )
                            val deepAction = currentOnDeepRightAction
                            scope.launch {
                                when {
                                    deepAction != null && finalOffset >= deepPx -> {
                                        deepAction()
                                    }
                                    triggerRight && rightAction != SwipeAction.DISABLED -> {
                                        currentOnRightAction()
                                    }
                                    triggerLeft && leftAction != SwipeAction.DISABLED -> {
                                        currentOnLeftAction()
                                    }
                                }
                                isDeepActive = false
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = OneDialMotion.fluidSpatialSpring()
                                )
                            }
                            primaryTicked = false
                            deepTicked = false
                        },
                        onDragCancel = {
                            primaryTicked = false
                            deepTicked = false
                            isDeepActive = false
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = OneDialMotion.fluidSpatialSpring()
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            cumulativeDragX += dragAmount
                            velocityTracker.addPosition(change.uptimeMillis, Offset(cumulativeDragX, 0f))
                            val maxRight = if (currentOnDeepRightAction != null) {
                                rowWidthPx * DEEP_MAX_DRAG_FRACTION
                            } else {
                                (rowWidthPx * MAX_DRAG_FRACTION).coerceAtLeast(rowWidthPx * (effectiveThreshold + 0.08f))
                            }
                            val maxLeft = (rowWidthPx * MAX_DRAG_FRACTION).coerceAtLeast(rowWidthPx * (effectiveThreshold + 0.08f))
                            val candidate = (offsetX.value + dragAmount).let { raw ->
                                val minAllowed = if (leftAction == SwipeAction.DISABLED) 0f else -maxLeft
                                val maxAllowed = if (rightAction == SwipeAction.DISABLED) 0f else maxRight
                                raw.coerceIn(minAllowed, maxAllowed)
                            }
                            if (candidate != offsetX.value) {
                                change.consume()
                                val threshold = rowWidthPx * effectiveThreshold
                                val nowCrossed = abs(candidate) >= threshold
                                if (nowCrossed && !primaryTicked) {
                                    OneDialHaptics.confirm(haptic, hapticsEnabled)
                                }
                                primaryTicked = nowCrossed

                                val nowDeep = onDeepRightAction != null && candidate >= rowWidthPx * deepThreshold
                                if (nowDeep && !deepTicked) {
                                    OneDialHaptics.deepSwipe(haptic, hapticsEnabled)
                                }
                                deepTicked = nowDeep
                                if (isDeepActive != nowDeep) {
                                    isDeepActive = nowDeep
                                }

                                scope.launch {
                                    offsetX.snapTo(candidate)
                                }
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}

private const val SWIPE_THRESHOLD_FRACTION = 0.30f
private const val DEEP_SWIPE_THRESHOLD_FRACTION = 0.65f
private const val MAX_DRAG_FRACTION = 0.45f
private const val DEEP_MAX_DRAG_FRACTION = 0.80f
