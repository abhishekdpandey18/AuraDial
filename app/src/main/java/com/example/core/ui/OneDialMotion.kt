package com.example.core.ui

import android.os.Build
import android.view.Window
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.dp

/**
 * Centralized 120Hz motion physics tokens and refresh-rate helpers tuned for OneDial.
 */
object OneDialMotion {
    const val FAST_SNAP_DAMPING = 0.85f
    const val FAST_SNAP_STIFFNESS = 900f

    const val FLUID_SPATIAL_DAMPING = 0.88f
    const val FLUID_SPATIAL_STIFFNESS = 520f

    const val TAB_TRANSITION_MILLIS = 160
    const val VIDEO_CROSSFADE_MILLIS = 180
    val TAB_SLIDE_DISTANCE = 12.dp

    const val SWIPE_FLICK_VELOCITY_PX = 1200f
    const val SWIPE_FLICK_MIN_DISTANCE_FRACTION = 0.30f

    fun <T> fastSnapSpring(): SpringSpec<T> = spring(
        dampingRatio = FAST_SNAP_DAMPING,
        stiffness = FAST_SNAP_STIFFNESS
    )

    fun <T> fluidSpatialSpring(): SpringSpec<T> = spring(
        dampingRatio = FLUID_SPATIAL_DAMPING,
        stiffness = FLUID_SPATIAL_STIFFNESS
    )

    fun <T> tabTween(): TweenSpec<T> = tween(
        durationMillis = TAB_TRANSITION_MILLIS,
        easing = FastOutSlowInEasing
    )

    fun tabTweenFor(
        speedMode: com.example.core.domain.AnimationSpeedMode,
        style: com.example.core.domain.TabTransitionStyle = com.example.core.domain.TabTransitionStyle.SLIDE
    ): TweenSpec<Float> {
        if (style == com.example.core.domain.TabTransitionStyle.INSTANT || speedMode == com.example.core.domain.AnimationSpeedMode.OFF) {
            return tween(durationMillis = 0)
        }
        val mult = when (speedMode) {
            com.example.core.domain.AnimationSpeedMode.HALF -> 0.5f
            com.example.core.domain.AnimationSpeedMode.NORMAL -> 1.0f
            com.example.core.domain.AnimationSpeedMode.SLOW -> 1.5f
            com.example.core.domain.AnimationSpeedMode.OFF -> 0f
        }
        return tween(
            durationMillis = (TAB_TRANSITION_MILLIS * mult).toInt().coerceAtLeast(1),
            easing = FastOutSlowInEasing
        )
    }

    fun <T> videoFadeTween(): TweenSpec<T> = tween(
        durationMillis = VIDEO_CROSSFADE_MILLIS,
        easing = FastOutSlowInEasing
    )

    /**
     * Returns true when a horizontal drag ends with enough distance or flick velocity to commit.
     */
    fun shouldCompleteSwipe(
        offsetPx: Float,
        thresholdPx: Float,
        velocityPxPerSec: Float,
        positiveDirection: Boolean
    ): Boolean {
        if (thresholdPx <= 0f) return false
        return if (positiveDirection) {
            offsetPx >= thresholdPx ||
                (velocityPxPerSec >= SWIPE_FLICK_VELOCITY_PX && offsetPx >= thresholdPx * SWIPE_FLICK_MIN_DISTANCE_FRACTION)
        } else {
            offsetPx <= -thresholdPx ||
                (velocityPxPerSec <= -SWIPE_FLICK_VELOCITY_PX && offsetPx <= -thresholdPx * SWIPE_FLICK_MIN_DISTANCE_FRACTION)
        }
    }

    /**
     * Requests the highest supported refresh rate matching the display's current resolution.
     */
    fun requestHighestRefreshRate(window: Window) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        runCatching {
            val display = window.context.display
            val currentMode = display.mode
            val bestMode = display.supportedModes
                .filter { it.physicalWidth == currentMode.physicalWidth && it.physicalHeight == currentMode.physicalHeight }
                .maxByOrNull { it.refreshRate }
            if (bestMode != null && bestMode.modeId != currentMode.modeId) {
                val lp = window.attributes
                lp.preferredDisplayModeId = bestMode.modeId
                window.attributes = lp
            }
        }
    }
}
