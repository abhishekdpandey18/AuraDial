package com.example.feature.studio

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.MediaFramingConfig
import com.example.core.domain.MediaScaleMode
import com.example.core.domain.VideoAudioMode
import com.example.core.ui.OneDialIcons
import kotlin.math.roundToInt

/**
 * Compact Zero-Clutter pro video/photo framing editor card for both global and per-contact themes.
 */
@Composable
fun CallerStudioFramingControls(
    framing: MediaFramingConfig,
    isVideo: Boolean,
    onChange: (MediaFramingConfig, Boolean) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier.fillMaxWidth()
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Tune),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(R.string.studio_framing_title),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                TextButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("studio_reset_framing_button")
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.RestartAlt),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.studio_reset_framing),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }

            // Scale Mode Pill: Fill | Fit | Zoom | Stretch
            CompactPillSelector(
                label = stringResource(R.string.studio_scale_mode),
                options = MediaScaleMode.entries,
                selected = framing.scaleMode,
                labelFor = {
                    when (it) {
                        MediaScaleMode.FILL -> stringResource(R.string.studio_scale_fill)
                        MediaScaleMode.FIT -> stringResource(R.string.studio_scale_fit)
                        MediaScaleMode.ZOOM -> stringResource(R.string.studio_scale_zoom)
                        MediaScaleMode.STRETCH -> stringResource(R.string.studio_scale_stretch)
                    }
                },
                onSelect = { mode -> onChange(framing.copy(scaleMode = mode), true) }
            )

            // Zoom, Pan X, Pan Y
            CompactFramingSlider(
                label = stringResource(R.string.studio_zoom),
                valueText = "${framing.zoomPercent}%",
                value = framing.zoomPercent.toFloat(),
                range = 100f..300f,
                onChange = { v -> onChange(framing.copy(zoomPercent = v.roundToInt(), scaleMode = if (v > 102f && framing.scaleMode == MediaScaleMode.FIT) MediaScaleMode.ZOOM else framing.scaleMode), false) },
                onCommit = { onChange(framing, true) }
            )
            CompactFramingSlider(
                label = stringResource(R.string.studio_pan_x),
                valueText = "${framing.panX}%",
                value = framing.panX.toFloat(),
                range = -100f..100f,
                onChange = { v -> onChange(framing.copy(panX = v.roundToInt()), false) },
                onCommit = { onChange(framing, true) }
            )
            CompactFramingSlider(
                label = stringResource(R.string.studio_pan_y),
                valueText = "${framing.panY}%",
                value = framing.panY.toFloat(),
                range = -100f..100f,
                onChange = { v -> onChange(framing.copy(panY = v.roundToInt()), false) },
                onCommit = { onChange(framing, true) }
            )

            // Rotate 0 / 90 / 180 / 270
            CompactPillSelector(
                label = stringResource(R.string.studio_rotate),
                options = MediaFramingConfig.ROTATION_OPTIONS,
                selected = framing.sanitizedRotation(),
                labelFor = { "${it}°" },
                onSelect = { deg -> onChange(framing.copy(rotationDeg = deg), true) }
            )

            // Mirror Flip toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(stringResource(R.string.studio_mirror), style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = framing.mirror,
                    onCheckedChange = { checked -> onChange(framing.copy(mirror = checked), true) },
                    modifier = Modifier.testTag("studio_mirror_switch")
                )
            }

            // Brightness / Contrast / Saturation
            CompactFramingSlider(
                label = stringResource(R.string.studio_brightness),
                valueText = if (framing.brightnessPercent > 0) "+${framing.brightnessPercent}%" else "${framing.brightnessPercent}%",
                value = framing.brightnessPercent.toFloat(),
                range = -50f..50f,
                onChange = { v -> onChange(framing.copy(brightnessPercent = v.roundToInt()), false) },
                onCommit = { onChange(framing, true) }
            )
            CompactFramingSlider(
                label = stringResource(R.string.studio_contrast),
                valueText = "${framing.contrastPercent}%",
                value = framing.contrastPercent.toFloat(),
                range = 50f..150f,
                onChange = { v -> onChange(framing.copy(contrastPercent = v.roundToInt()), false) },
                onCommit = { onChange(framing, true) }
            )
            CompactFramingSlider(
                label = stringResource(R.string.studio_saturation),
                valueText = "${framing.saturationPercent}%",
                value = framing.saturationPercent.toFloat(),
                range = 0f..200f,
                onChange = { v -> onChange(framing.copy(saturationPercent = v.roundToInt()), false) },
                onCommit = { onChange(framing, true) }
            )

            // Video Speed, Audio Mode, Loop Trim (shown cleanly for video or always accessible)
            if (isVideo) {
                CompactPillSelector(
                    label = stringResource(R.string.studio_video_speed),
                    options = MediaFramingConfig.SPEED_OPTIONS,
                    selected = MediaFramingConfig.SPEED_OPTIONS.minByOrNull { kotlin.math.abs(it - framing.playbackSpeed) } ?: 1.0f,
                    labelFor = { "${it}x".replace(".0x", ".0x") },
                    onSelect = { spd -> onChange(framing.copy(playbackSpeed = spd), true) }
                )
                CompactPillSelector(
                    label = stringResource(R.string.studio_audio_mode),
                    options = VideoAudioMode.entries,
                    selected = framing.videoAudioMode,
                    labelFor = {
                        when (it) {
                            VideoAudioMode.MUTE -> stringResource(R.string.studio_audio_mute)
                            VideoAudioMode.SOFT -> stringResource(R.string.studio_audio_soft)
                            VideoAudioMode.FULL -> stringResource(R.string.studio_audio_full)
                        }
                    },
                    onSelect = { mode -> onChange(framing.copy(videoAudioMode = mode), true) }
                )
                CompactFramingSlider(
                    label = stringResource(R.string.studio_loop_start),
                    valueText = "${framing.loopStartPercent}%",
                    value = framing.loopStartPercent.toFloat(),
                    range = 0f..90f,
                    onChange = { v ->
                        val start = v.roundToInt()
                        val end = maxOf(framing.loopEndPercent, start + 5).coerceAtMost(100)
                        onChange(framing.copy(loopStartPercent = start, loopEndPercent = end), false)
                    },
                    onCommit = { onChange(framing, true) }
                )
                CompactFramingSlider(
                    label = stringResource(R.string.studio_loop_end),
                    valueText = "${framing.loopEndPercent}%",
                    value = framing.loopEndPercent.toFloat(),
                    range = 10f..100f,
                    onChange = { v ->
                        val end = v.roundToInt()
                        val start = minOf(framing.loopStartPercent, end - 5).coerceAtLeast(0)
                        onChange(framing.copy(loopStartPercent = start, loopEndPercent = end), false)
                    },
                    onCommit = { onChange(framing, true) }
                )
            }
        }
    }
}

@Composable
private fun CompactFramingSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    onCommit: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            onValueChangeFinished = onCommit,
            valueRange = range
        )
    }
}

@Composable
private fun <T> CompactPillSelector(
    label: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                Surface(
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(option) }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelFor(option),
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
