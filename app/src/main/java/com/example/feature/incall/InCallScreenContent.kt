package com.example.feature.incall

import android.telecom.Call
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.domain.CallAnswerStyle
import com.example.core.domain.CallAvatarLayout
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.CallButtonShape
import com.example.core.domain.CallerNamePosition
import com.example.core.domain.ContactCallThemeModel
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.MediaFramingConfig
import com.example.core.domain.OngoingButtonGrid
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.PulseRingStyle
import com.example.core.domain.RejectTemplateModel
import com.example.core.domain.VideoAudioMode
import com.example.core.domain.parseHexColorLong
import com.example.core.telecom.ActiveCallUiState
import com.example.core.telecom.AudioRouteOption
import com.example.ui.theme.CallTimerStyle
import com.example.ui.theme.DialpadDigitStyle
import com.example.ui.theme.OneDialThemeTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Shared live-reactive InCall UI rendered both inside InCallActivity and inside CallerStudioScreen preview.
 */
@Composable
fun InCallScreenContent(
    state: ActiveCallUiState,
    customization: DialerCustomizationState,
    contactTheme: ContactCallThemeModel? = null,
    framingOverride: MediaFramingConfig? = null,
    callerNotePreview: String? = null,
    rejectTemplates: List<RejectTemplateModel> = emptyList(),
    isLowRamDevice: Boolean = false,
    isPreview: Boolean = false,
    onAnswer: () -> Unit,
    onEnd: () -> Unit,
    onRejectWithSms: (String) -> Unit = {},
    onToggleMute: () -> Unit,
    onToggleHold: () -> Unit,
    onSwap: () -> Unit,
    onSelectAudioRoute: (AudioRouteOption) -> Unit,
    onPlayDtmf: (Char) -> Unit,
    onSaveQuickNote: (String) -> Unit
) {
    val extended = OneDialThemeTokens.colors
    var showKeypad by remember { mutableStateOf(false) }
    var showAudioPicker by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var noteDraft by remember { mutableStateOf("") }
    var dtmfDigits by remember { mutableStateOf("") }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(state.state, state.connectTimeMillis, isPreview) {
        if (isPreview && state.state == Call.STATE_ACTIVE) {
            elapsedSeconds = 83L
        } else if (state.state == Call.STATE_ACTIVE && state.connectTimeMillis > 0L) {
            while (true) {
                elapsedSeconds = ((System.currentTimeMillis() - state.connectTimeMillis) / 1000L).coerceAtLeast(0L)
                delay(1000L)
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    val effectiveBgType = contactTheme?.backgroundType ?: customization.callBackgroundType
    val effectiveMediaPath = contactTheme?.mediaPath ?: customization.callMediaPath
    val effectiveIsVideo = contactTheme?.mediaIsVideo ?: customization.callMediaIsVideo
    val effectiveDim = contactTheme?.dimPercent ?: customization.callBackgroundDimPercent
    val effectiveBlur = contactTheme?.blurDp ?: customization.callBackgroundBlurDp
    val effectiveVignette = contactTheme?.vignettePercent ?: customization.callBackgroundVignettePercent
    val effectiveGradientIdx = contactTheme?.gradientPresetIndex ?: customization.callGradientPresetIndex
    val effectiveFraming = framingOverride
        ?: contactTheme?.toFramingConfig()
        ?: customization.toFramingConfig()
    val effectiveVideoAudioEnabled = !isPreview &&
        state.state == Call.STATE_RINGING &&
        (effectiveFraming.videoAudioMode != VideoAudioMode.MUTE || customization.callVideoAudioAsRingtone)
    val resolvedFraming = if (effectiveFraming.videoAudioMode == VideoAudioMode.MUTE && customization.callVideoAudioAsRingtone) {
        effectiveFraming.copy(videoAudioMode = VideoAudioMode.FULL)
    } else {
        effectiveFraming
    }

    val effectiveAccent = Color(
        parseHexColorLong(contactTheme?.accentHex ?: customization.accentHex)
    )

    val buttonShape: Shape = when (customization.callButtonShape) {
        CallButtonShape.CIRCLE -> CircleShape
        CallButtonShape.SQUIRCLE -> RoundedCornerShape(18.dp)
        CallButtonShape.PILL -> RoundedCornerShape(50.dp)
    }

    val statusText = when (state.state) {
        Call.STATE_RINGING -> stringResource(R.string.incall_status_ringing)
        Call.STATE_DIALING -> stringResource(R.string.incall_status_dialing)
        Call.STATE_CONNECTING -> stringResource(R.string.incall_status_connecting)
        Call.STATE_HOLDING -> stringResource(R.string.incall_status_holding)
        Call.STATE_ACTIVE -> stringResource(R.string.incall_status_active)
        else -> stringResource(R.string.incall_status_ended)
    }

    val displayTitle = state.displayName.ifBlank { state.number.ifBlank { stringResource(R.string.recents_unknown_caller) } }

    Box(modifier = Modifier.fillMaxSize()) {
        CallBackgroundRenderer(
            backgroundType = effectiveBgType,
            mediaPath = effectiveMediaPath,
            isVideo = effectiveIsVideo,
            videoAudioEnabled = effectiveVideoAudioEnabled,
            gradientPresetIndex = effectiveGradientIdx,
            dimPercent = effectiveDim,
            blurDp = effectiveBlur,
            vignettePercent = effectiveVignette,
            autoContrastGuard = customization.autoContrastGuard,
            isLowRamDevice = isLowRamDevice,
            lowRamVideoFallback = customization.lowRamVideoFallback,
            framing = resolvedFraming
        )

        // Optional Full-Bleed avatar watermark
        if (customization.callAvatarLayout == CallAvatarLayout.FULL_BLEED) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = PhoneNumberNormalizer.initialsFor(displayTitle),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = if (isPreview) MaterialTheme.typography.displayLarge.fontSize else MaterialTheme.typography.displayLarge.fontSize * 2.2f
                    ),
                    color = Color.White.copy(alpha = 0.08f)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isPreview) Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                    else Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 20.dp)
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top compact status row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = stringResource(R.string.incall_hd_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = effectiveAccent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.9f)
                )
                state.simLabel?.let { sim ->
                    Text(
                        text = "• $sim",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.65f)
                    )
                }
                val areaTag = remember(state.number) {
                    com.example.core.domain.OfflineAreaCodeLookup.lookup(state.number)
                }
                areaTag?.let { tag ->
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.90f),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (state.state == Call.STATE_ACTIVE) {
                Spacer(modifier = Modifier.height(if (isPreview) 4.dp else 8.dp))
                Text(
                    text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                    style = CallTimerStyle,
                    color = Color.White
                )
            }

            val nameFontSize = (if (isPreview) customization.callerNameSizeSp * 0.72f else customization.callerNameSizeSp.toFloat()).sp
            if (customization.callerNamePosition == CallerNamePosition.CENTER) {
                Spacer(modifier = Modifier.weight(0.35f))
            } else if (customization.callerNamePosition == CallerNamePosition.BOTTOM) {
                Spacer(modifier = Modifier.weight(0.85f))
            } else {
                Spacer(modifier = Modifier.height(if (isPreview) 10.dp else 22.dp))
            }

            val pulseTransition = rememberInfiniteTransition(label = "pulse_ring")
            val pulseScale by pulseTransition.animateFloat(
                initialValue = 1.0f,
                targetValue = if (customization.pulseRingStyle == PulseRingStyle.GLOW) 1.24f else 1.12f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulse_scale"
            )
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = if (customization.pulseRingStyle == PulseRingStyle.GLOW) 0.55f else 0.28f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1500, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "pulse_alpha"
            )

            when (customization.callAvatarLayout) {
                CallAvatarLayout.LARGE_CIRCLE -> {
                    val avatarDp = if (isPreview) 64.dp else 104.dp
                    Box(contentAlignment = Alignment.Center) {
                        if (customization.pulseRingStyle != PulseRingStyle.OFF && state.state == Call.STATE_RINGING) {
                            Box(
                                modifier = Modifier
                                    .size(avatarDp * pulseScale)
                                    .clip(CircleShape)
                                    .border(
                                        width = if (customization.pulseRingStyle == PulseRingStyle.GLOW) 3.dp else 1.5.dp,
                                        color = effectiveAccent.copy(alpha = pulseAlpha),
                                        shape = CircleShape
                                    )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(avatarDp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PhoneNumberNormalizer.initialsFor(displayTitle),
                                style = if (isPreview) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(if (isPreview) 8.dp else 16.dp))
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = nameFontSize),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                CallAvatarLayout.COMPACT_TOP -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isPreview) 40.dp else 52.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = PhoneNumberNormalizer.initialsFor(displayTitle),
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = nameFontSize),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                CallAvatarLayout.FULL_BLEED, CallAvatarLayout.HIDDEN -> {
                    Text(
                        text = displayTitle,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = nameFontSize),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (state.number.isNotBlank() && state.number != displayTitle) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = PhoneNumberNormalizer.formatForDisplay(state.number),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            if (customization.showCallerNotesOnScreen && !callerNotePreview.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = Color.Black.copy(alpha = 0.38f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = callerNotePreview,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            AnimatedVisibility(visible = showKeypad && state.state != Call.STATE_RINGING && !isPreview) {
                InCallDtmfPad(
                    entered = dtmfDigits,
                    onDigit = { ch ->
                        dtmfDigits += ch
                        onPlayDtmf(ch)
                    }
                )
            }

            if (state.state == Call.STATE_RINGING) {
                // Quick reject SMS templates strip
                if (rejectTemplates.isNotEmpty() && !isPreview) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    ) {
                        items(rejectTemplates, key = { "rj_${it.id}" }) { template ->
                            Surface(
                                color = Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier.clickable { onRejectWithSms(template.message) }
                            ) {
                                Text(
                                    text = template.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                when (customization.callAnswerStyle) {
                    CallAnswerStyle.DUAL_BUTTONS -> DualAnswerButtons(
                        accent = effectiveAccent,
                        red = extended.missedRed,
                        shape = buttonShape,
                        compact = isPreview,
                        onAnswer = onAnswer,
                        onDecline = onEnd
                    )
                    CallAnswerStyle.HORIZONTAL_SLIDER -> HorizontalAnswerSlider(
                        accent = effectiveAccent,
                        red = extended.missedRed,
                        compact = isPreview,
                        onAnswer = onAnswer,
                        onDecline = onEnd
                    )
                    CallAnswerStyle.ONE_UI_SWIPE -> OneUiSwipeAnswerControls(
                        accent = effectiveAccent,
                        red = extended.missedRed,
                        shape = buttonShape,
                        compact = isPreview,
                        onAnswer = onAnswer,
                        onDecline = onEnd
                    )
                }
                Spacer(modifier = Modifier.height(if (isPreview) 6.dp else 16.dp))
            } else {
                // Ongoing control layouts
                val audioIcon = when (state.audioRoute) {
                    AudioRouteOption.SPEAKER -> OneDialIcons.VolumeUp
                    AudioRouteOption.BLUETOOTH -> OneDialIcons.BluetoothAudio
                    AudioRouteOption.WIRED_HEADSET -> OneDialIcons.Headset
                    AudioRouteOption.EARPIECE -> OneDialIcons.PhoneInTalk
                }
                val audioLabel = when (state.audioRoute) {
                    AudioRouteOption.SPEAKER -> stringResource(R.string.incall_audio_speaker)
                    AudioRouteOption.BLUETOOTH -> stringResource(R.string.incall_audio_bluetooth)
                    AudioRouteOption.WIRED_HEADSET -> stringResource(R.string.incall_audio_wired)
                    AudioRouteOption.EARPIECE -> stringResource(R.string.incall_audio)
                }

                when (customization.ongoingButtonGrid) {
                    OngoingButtonGrid.GRID_3X2 -> {
                        Surface(
                            color = Color.White.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = if (isPreview) 10.dp else 18.dp),
                                verticalArrangement = Arrangement.spacedBy(if (isPreview) 8.dp else 16.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    CallControlTile(if (state.isMuted) OneDialIcons.MicOff else OneDialIcons.Mic, stringResource(R.string.incall_mute), state.isMuted, buttonShape, isPreview, onClick = onToggleMute)
                                    CallControlTile(OneDialIcons.Dialpad, stringResource(R.string.incall_keypad), showKeypad, buttonShape, isPreview) { showKeypad = !showKeypad }
                                    CallControlTile(audioIcon, audioLabel, state.audioRoute != AudioRouteOption.EARPIECE, buttonShape, isPreview) { showAudioPicker = true }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                                    CallControlTile(if (state.isHolding) OneDialIcons.PlayArrow else OneDialIcons.Pause, stringResource(if (state.isHolding) R.string.incall_resume else R.string.incall_hold), state.isHolding, buttonShape, isPreview, onClick = onToggleHold)
                                    CallControlTile(OneDialIcons.SwapCalls, stringResource(R.string.incall_swap), false, buttonShape, isPreview, enabled = state.hasSecondCall, onClick = onSwap)
                                    CallControlTile(OneDialIcons.EditNote, stringResource(R.string.incall_note), false, buttonShape, isPreview) { showNoteDialog = true }
                                }
                            }
                        }
                    }
                    OngoingButtonGrid.BAR_4_PILL -> {
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = if (isPreview) 8.dp else 12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                CallControlTile(if (state.isMuted) OneDialIcons.MicOff else OneDialIcons.Mic, stringResource(R.string.incall_mute), state.isMuted, buttonShape, true, onClick = onToggleMute)
                                CallControlTile(audioIcon, audioLabel, state.audioRoute != AudioRouteOption.EARPIECE, buttonShape, true) { showAudioPicker = true }
                                CallControlTile(OneDialIcons.Dialpad, stringResource(R.string.incall_keypad), showKeypad, buttonShape, true) { showKeypad = !showKeypad }
                                CallControlTile(OneDialIcons.EditNote, stringResource(R.string.incall_note), false, buttonShape, true) { showNoteDialog = true }
                            }
                        }
                    }
                    OngoingButtonGrid.FLOATING_DOCK -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            CallControlTile(if (state.isMuted) OneDialIcons.MicOff else OneDialIcons.Mic, stringResource(R.string.incall_mute), state.isMuted, buttonShape, isPreview, onClick = onToggleMute)
                            CallControlTile(audioIcon, audioLabel, state.audioRoute != AudioRouteOption.EARPIECE, buttonShape, isPreview) { showAudioPicker = true }
                            CallControlTile(if (state.isHolding) OneDialIcons.PlayArrow else OneDialIcons.Pause, stringResource(R.string.incall_hold), state.isHolding, buttonShape, isPreview, onClick = onToggleHold)
                            CallControlTile(OneDialIcons.EditNote, stringResource(R.string.incall_note), false, buttonShape, isPreview) { showNoteDialog = true }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isPreview) 10.dp else 22.dp))

                Box(
                    modifier = Modifier
                        .size(if (isPreview) 48.dp else 72.dp)
                        .clip(buttonShape)
                        .background(extended.missedRed)
                        .clickable(onClick = onEnd)
                        .testTag("incall_end_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.CallEnd),
                        contentDescription = stringResource(R.string.incall_end),
                        tint = Color.White,
                        modifier = Modifier.size(if (isPreview) 24.dp else 32.dp)
                    )
                }
            }
        }
    }

    if (showAudioPicker && !isPreview) {
        AlertDialog(
            onDismissRequest = { showAudioPicker = false },
            title = { Text(stringResource(R.string.incall_audio)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AudioRouteOption.entries.forEach { option ->
                        val label = when (option) {
                            AudioRouteOption.EARPIECE -> stringResource(R.string.incall_audio_earpiece)
                            AudioRouteOption.SPEAKER -> stringResource(R.string.incall_audio_speaker)
                            AudioRouteOption.BLUETOOTH -> stringResource(R.string.incall_audio_bluetooth)
                            AudioRouteOption.WIRED_HEADSET -> stringResource(R.string.incall_audio_wired)
                        }
                        if (option == state.audioRoute) {
                            Button(onClick = { onSelectAudioRoute(option); showAudioPicker = false }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                        } else {
                            OutlinedButton(onClick = { onSelectAudioRoute(option); showAudioPicker = false }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAudioPicker = false }) { Text(stringResource(R.string.action_close)) } }
        )
    }

    if (showNoteDialog && !isPreview) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text(stringResource(R.string.notes_for_number, displayTitle)) },
            text = {
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text(stringResource(R.string.notes_input_hint)) },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = { onSaveQuickNote(noteDraft); noteDraft = ""; showNoteDialog = false }, enabled = noteDraft.isNotBlank()) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun DualAnswerButtons(
    accent: Color,
    red: Color,
    shape: Shape,
    compact: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val size = if (compact) 48.dp else 72.dp
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(red)
                .clickable(onClick = onDecline)
                .testTag("incall_decline_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(OneDialIcons.vector(OneDialIcons.CallEnd), contentDescription = stringResource(R.string.incall_decline), tint = Color.White)
        }
        Box(
            modifier = Modifier
                .size(size)
                .clip(shape)
                .background(accent)
                .clickable(onClick = onAnswer)
                .testTag("incall_answer_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(OneDialIcons.vector(OneDialIcons.Call), contentDescription = stringResource(R.string.incall_answer), tint = Color.White)
        }
    }
}

@Composable
private fun OneUiSwipeAnswerControls(
    accent: Color,
    red: Color,
    shape: Shape,
    compact: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val answerDrag = remember { Animatable(0f) }
    val declineDrag = remember { Animatable(0f) }
    val size = if (compact) 46.dp else 68.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 12.dp else 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(answerDrag.value.roundToInt(), 0) }
                .size(size)
                .clip(shape)
                .background(accent)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (answerDrag.value > 90f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onAnswer()
                            }
                            scope.launch { answerDrag.animateTo(0f, spring()) }
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { answerDrag.snapTo((answerDrag.value + amount).coerceIn(0f, 180f)) }
                        }
                    )
                }
                .clickable(onClick = onAnswer)
                .testTag("incall_answer_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(OneDialIcons.vector(OneDialIcons.Call), contentDescription = stringResource(R.string.incall_answer), tint = Color.White)
        }

        Text(
            text = stringResource(R.string.incall_swipe_hint),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(declineDrag.value.roundToInt(), 0) }
                .size(size)
                .clip(shape)
                .background(red)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (declineDrag.value < -90f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDecline()
                            }
                            scope.launch { declineDrag.animateTo(0f, spring()) }
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch { declineDrag.snapTo((declineDrag.value + amount).coerceIn(-180f, 0f)) }
                        }
                    )
                }
                .clickable(onClick = onDecline)
                .testTag("incall_decline_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(OneDialIcons.vector(OneDialIcons.CallEnd), contentDescription = stringResource(R.string.incall_decline), tint = Color.White)
        }
    }
}

@Composable
private fun HorizontalAnswerSlider(
    accent: Color,
    red: Color,
    compact: Boolean,
    onAnswer: () -> Unit,
    onDecline: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(300f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 48.dp else 64.dp)
            .clip(RoundedCornerShape(50.dp))
            .background(Color.White.copy(alpha = 0.14f))
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(100f) }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(OneDialIcons.vector(OneDialIcons.CallEnd), contentDescription = stringResource(R.string.incall_decline), tint = red)
            Icon(OneDialIcons.vector(OneDialIcons.Call), contentDescription = stringResource(R.string.incall_answer), tint = accent)
        }

        val maxOffset = (trackWidthPx * 0.36f)
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .size(if (compact) 38.dp else 50.dp)
                .clip(CircleShape)
                .background(Color.White)
                .pointerInput(maxOffset) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                offsetX.value >= maxOffset * 0.72f -> onAnswer()
                                offsetX.value <= -maxOffset * 0.72f -> onDecline()
                            }
                            scope.launch { offsetX.animateTo(0f, spring()) }
                        },
                        onHorizontalDrag = { change, amount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo((offsetX.value + amount).coerceIn(-maxOffset, maxOffset))
                            }
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(OneDialIcons.vector(OneDialIcons.PhoneInTalk), contentDescription = null, tint = Color(0xFF111216), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun CallControlTile(
    @DrawableRes iconRes: Int,
    label: String,
    active: Boolean,
    shape: Shape,
    compact: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val bgColor = when {
        !enabled -> Color.White.copy(alpha = 0.04f)
        active -> Color.White
        else -> Color.White.copy(alpha = 0.16f)
    }
    val tint = when {
        !enabled -> Color.White.copy(alpha = 0.35f)
        active -> Color(0xFF111216)
        else -> Color.White
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 40.dp else 54.dp)
                .clip(shape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = OneDialIcons.vector(iconRes), contentDescription = label, tint = tint, modifier = Modifier.size(if (compact) 20.dp else 24.dp))
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (enabled) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.38f),
            maxLines = 1
        )
    }
}

@Composable
private fun InCallDtmfPad(
    entered: String,
    onDigit: (Char) -> Unit
) {
    val rows = listOf(
        listOf('1', '2', '3'),
        listOf('4', '5', '6'),
        listOf('7', '8', '9'),
        listOf('*', '0', '#')
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (entered.isNotEmpty()) {
            Text(entered.takeLast(18), style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = Color.White)
        }
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { digit ->
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { onDigit(digit) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(digit.toString(), style = DialpadDigitStyle.copy(color = Color.White))
                    }
                }
            }
        }
    }
}
