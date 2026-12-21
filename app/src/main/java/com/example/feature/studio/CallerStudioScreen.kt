package com.example.feature.studio

import android.telecom.Call
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.CallAnswerStyle
import com.example.core.domain.CallAvatarLayout
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.CallButtonShape
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.OngoingButtonGrid
import com.example.core.telecom.ActiveCallUiState
import com.example.core.telecom.SimulatedCallController
import com.example.feature.incall.InCallScreenContent
import kotlinx.coroutines.launch

@Composable
fun CallerStudioScreen(
    container: AppContainer,
    contactOverrideNumber: String? = null,
    contactOverrideName: String? = null,
    onBack: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = DialerCustomizationState()
    )
    val contactTheme by remember(contactOverrideNumber) {
        if (!contactOverrideNumber.isNullOrBlank()) {
            container.customizationRepository.observeContactTheme(contactOverrideNumber)
        } else {
            kotlinx.coroutines.flow.flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    var previewIncoming by remember { mutableStateOf(true) }
    var showDelayMenu by remember { mutableStateOf(false) }

    val savedMediaMsg = stringResource(R.string.studio_media_saved)
    val ringScheduledTemplate = stringResource(R.string.studio_test_ring_scheduled)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val prefix = if (contactOverrideNumber != null) "contact" else "global"
                val result = container.mediaStorage.importMedia(uri, prefix)
                result.onSuccess { stored ->
                    val nextType = if (stored.isVideo) CallBackgroundType.VIDEO else CallBackgroundType.IMAGE
                    if (contactOverrideNumber != null) {
                        container.customizationRepository.saveContactTheme(
                            rawNumber = contactOverrideNumber,
                            backgroundType = nextType,
                            mediaPath = stored.path,
                            mediaIsVideo = stored.isVideo,
                            accentHex = contactTheme?.accentHex,
                            dimPercent = contactTheme?.dimPercent ?: state.callBackgroundDimPercent,
                            blurDp = contactTheme?.blurDp ?: state.callBackgroundBlurDp,
                            gradientPresetIndex = contactTheme?.gradientPresetIndex ?: state.callGradientPresetIndex,
                            vignettePercent = contactTheme?.vignettePercent ?: state.callBackgroundVignettePercent
                        )
                    } else {
                        container.mediaStorage.deleteMedia(state.callMediaPath)
                        container.customizationRepository.update {
                            it.copy(
                                callBackgroundType = nextType,
                                callMediaPath = stored.path,
                                callMediaIsVideo = stored.isVideo
                            )
                        }
                    }
                    onShowSnackbar(savedMediaMsg)
                }
            }
        }
    }

    val previewCallState = ActiveCallUiState(
        hasCall = true,
        displayName = contactOverrideName ?: stringResource(R.string.studio_test_caller_name),
        number = contactOverrideNumber ?: stringResource(R.string.studio_test_caller_number),
        state = if (previewIncoming) Call.STATE_RINGING else Call.STATE_ACTIVE,
        simLabel = "SIM 1"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Compact header bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(OneDialIcons.vector(OneDialIcons.ArrowBack), contentDescription = stringResource(R.string.action_back))
            }
            Text(
                text = contactOverrideName ?: stringResource(R.string.studio_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            if (contactOverrideNumber != null && contactTheme != null) {
                val clearedMsg = stringResource(R.string.studio_override_cleared)
                IconButton(
                    onClick = {
                        scope.launch {
                            container.customizationRepository.clearContactTheme(contactOverrideNumber)
                            onShowSnackbar(clearedMsg)
                        }
                    },
                    modifier = Modifier.testTag("studio_reset_override_button")
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.RestartAlt),
                        contentDescription = stringResource(R.string.studio_reset_override)
                    )
                }
            }
            Box {
                Button(
                    onClick = { showDelayMenu = true },
                    shape = RoundedCornerShape(50.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("studio_test_ring_button")
                ) {
                    Icon(OneDialIcons.vector(OneDialIcons.RingVolume), contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.studio_test_ring))
                }
                DropdownMenu(expanded = showDelayMenu, onDismissRequest = { showDelayMenu = false }) {
                    listOf(0, 5, 15).forEach { delaySec ->
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.studio_delay_sec, delaySec)) },
                            onClick = {
                                showDelayMenu = false
                                SimulatedCallController.scheduleTestCall(
                                    context = context,
                                    delaySeconds = delaySec,
                                    callerName = previewCallState.displayName,
                                    callerNumber = previewCallState.number
                                )
                                if (delaySec > 0) onShowSnackbar(ringScheduledTemplate.format(delaySec))
                            }
                        )
                    }
                }
            }
        }

        // Top 52% live interactive InCallScreen canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
        ) {
            InCallScreenContent(
                state = previewCallState,
                customization = state,
                contactTheme = contactTheme,
                callerNotePreview = if (state.showCallerNotesOnScreen) "Design review at 10 AM" else null,
                isLowRamDevice = container.isLowRamDevice,
                isPreview = true,
                onAnswer = { previewIncoming = false },
                onEnd = { previewIncoming = true },
                onToggleMute = {},
                onToggleHold = {},
                onSwap = {},
                onSelectAudioRoute = {},
                onPlayDtmf = {},
                onSaveQuickNote = {}
            )

            // Incoming | Ongoing pill overlay
            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(50.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    listOf(true to R.string.studio_incoming, false to R.string.studio_ongoing).forEach { (isInc, labelRes) ->
                        val active = previewIncoming == isInc
                        Surface(
                            color = if (active) Color.White else Color.Transparent,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.clickable { previewIncoming = isInc }
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.Black else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Bottom zero-clutter controls
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "bg_type") {
                val selectedType = contactTheme?.backgroundType ?: state.callBackgroundType
                CompactStudioCard {
                    StudioPillRow(
                        label = stringResource(R.string.studio_bg_type),
                        options = CallBackgroundType.entries,
                        selected = selectedType,
                        labelFor = {
                            when (it) {
                                CallBackgroundType.DEFAULT -> "Dark"
                                CallBackgroundType.IMAGE -> "Photo"
                                CallBackgroundType.VIDEO -> "Video"
                                CallBackgroundType.GRADIENT -> "Gradient"
                            }
                        },
                        onSelect = { type ->
                            scope.launch {
                                if (contactOverrideNumber != null) {
                                    container.customizationRepository.saveContactTheme(
                                        rawNumber = contactOverrideNumber,
                                        backgroundType = type,
                                        mediaPath = contactTheme?.mediaPath,
                                        mediaIsVideo = contactTheme?.mediaIsVideo ?: false,
                                        accentHex = contactTheme?.accentHex,
                                        dimPercent = contactTheme?.dimPercent ?: state.callBackgroundDimPercent,
                                        blurDp = contactTheme?.blurDp ?: state.callBackgroundBlurDp,
                                        gradientPresetIndex = contactTheme?.gradientPresetIndex ?: state.callGradientPresetIndex,
                                        vignettePercent = contactTheme?.vignettePercent ?: state.callBackgroundVignettePercent
                                    )
                                } else {
                                    container.customizationRepository.update { it.copy(callBackgroundType = type) }
                                }
                            }
                        }
                    )
                }
            }

            item(key = "gradient_swatches") {
                val activeIdx = contactTheme?.gradientPresetIndex ?: state.callGradientPresetIndex
                CompactStudioCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.studio_gradient), style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DialerCustomizationState.BUILT_IN_GRADIENTS.forEachIndexed { idx, colors ->
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(colors.map { Color(it) }))
                                        .then(
                                            if (idx == activeIdx) Modifier.border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            else Modifier
                                        )
                                        .clickable {
                                            scope.launch {
                                                if (contactOverrideNumber != null) {
                                                    container.customizationRepository.saveContactTheme(
                                                        rawNumber = contactOverrideNumber,
                                                        backgroundType = CallBackgroundType.GRADIENT,
                                                        mediaPath = contactTheme?.mediaPath,
                                                        mediaIsVideo = false,
                                                        accentHex = contactTheme?.accentHex,
                                                        dimPercent = contactTheme?.dimPercent ?: state.callBackgroundDimPercent,
                                                        blurDp = contactTheme?.blurDp ?: state.callBackgroundBlurDp,
                                                        gradientPresetIndex = idx,
                                                        vignettePercent = contactTheme?.vignettePercent ?: state.callBackgroundVignettePercent
                                                    )
                                                } else {
                                                    container.customizationRepository.update {
                                                        it.copy(callBackgroundType = CallBackgroundType.GRADIENT, callGradientPresetIndex = idx)
                                                    }
                                                }
                                            }
                                        }
                                )
                            }
                        }
                    }
                }
            }

            item(key = "media_picker") {
                CompactStudioCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                )
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(OneDialIcons.vector(OneDialIcons.PhotoLibrary), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(stringResource(R.string.studio_pick_media), style = MaterialTheme.typography.titleSmall)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.studio_browse),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            item(key = "sliders") {
                val dimVal = contactTheme?.dimPercent ?: state.callBackgroundDimPercent
                val blurVal = contactTheme?.blurDp ?: state.callBackgroundBlurDp
                val vignetteVal = contactTheme?.vignettePercent ?: state.callBackgroundVignettePercent
                CompactStudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_dim), style = MaterialTheme.typography.titleSmall)
                            Text("$dimVal%", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = dimVal.toFloat(),
                            onValueChange = { v ->
                                scope.launch {
                                    if (contactOverrideNumber != null) {
                                        container.customizationRepository.saveContactTheme(
                                            rawNumber = contactOverrideNumber,
                                            backgroundType = contactTheme?.backgroundType ?: state.callBackgroundType,
                                            mediaPath = contactTheme?.mediaPath,
                                            mediaIsVideo = contactTheme?.mediaIsVideo ?: false,
                                            accentHex = contactTheme?.accentHex,
                                            dimPercent = v.toInt(),
                                            blurDp = blurVal,
                                            gradientPresetIndex = contactTheme?.gradientPresetIndex ?: state.callGradientPresetIndex,
                                            vignettePercent = vignetteVal
                                        )
                                    } else {
                                        container.customizationRepository.update { it.copy(callBackgroundDimPercent = v.toInt()) }
                                    }
                                }
                            },
                            valueRange = 0f..80f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_blur), style = MaterialTheme.typography.titleSmall)
                            Text("${blurVal}dp", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = blurVal.toFloat(),
                            onValueChange = { v ->
                                scope.launch {
                                    if (contactOverrideNumber != null) {
                                        container.customizationRepository.saveContactTheme(
                                            rawNumber = contactOverrideNumber,
                                            backgroundType = contactTheme?.backgroundType ?: state.callBackgroundType,
                                            mediaPath = contactTheme?.mediaPath,
                                            mediaIsVideo = contactTheme?.mediaIsVideo ?: false,
                                            accentHex = contactTheme?.accentHex,
                                            dimPercent = dimVal,
                                            blurDp = v.toInt(),
                                            gradientPresetIndex = contactTheme?.gradientPresetIndex ?: state.callGradientPresetIndex,
                                            vignettePercent = vignetteVal
                                        )
                                    } else {
                                        container.customizationRepository.update { it.copy(callBackgroundBlurDp = v.toInt()) }
                                    }
                                }
                            },
                            valueRange = 0f..24f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_vignette), style = MaterialTheme.typography.titleSmall)
                            Text("$vignetteVal%", style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = vignetteVal.toFloat(),
                            onValueChange = { v ->
                                scope.launch {
                                    if (contactOverrideNumber != null) {
                                        container.customizationRepository.saveContactTheme(
                                            rawNumber = contactOverrideNumber,
                                            backgroundType = contactTheme?.backgroundType ?: state.callBackgroundType,
                                            mediaPath = contactTheme?.mediaPath,
                                            mediaIsVideo = contactTheme?.mediaIsVideo ?: false,
                                            accentHex = contactTheme?.accentHex,
                                            dimPercent = dimVal,
                                            blurDp = blurVal,
                                            gradientPresetIndex = contactTheme?.gradientPresetIndex ?: state.callGradientPresetIndex,
                                            vignettePercent = v.toInt()
                                        )
                                    } else {
                                        container.customizationRepository.update { it.copy(callBackgroundVignettePercent = v.toInt()) }
                                    }
                                }
                            },
                            valueRange = 0f..80f,
                            modifier = Modifier.testTag("studio_vignette_slider")
                        )
                    }
                }
            }

            if (contactOverrideNumber == null) {
                item(key = "layouts") {
                    CompactStudioCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StudioPillRow(
                                label = stringResource(R.string.studio_answer_style),
                                options = CallAnswerStyle.entries,
                                selected = state.callAnswerStyle,
                                labelFor = {
                                    when (it) {
                                        CallAnswerStyle.ONE_UI_SWIPE -> "Swipe"
                                        CallAnswerStyle.HORIZONTAL_SLIDER -> "Slider"
                                        CallAnswerStyle.DUAL_BUTTONS -> "Dual"
                                    }
                                },
                                onSelect = { style -> scope.launch { container.customizationRepository.update { it.copy(callAnswerStyle = style) } } }
                            )
                            StudioPillRow(
                                label = stringResource(R.string.studio_avatar_layout),
                                options = CallAvatarLayout.entries,
                                selected = state.callAvatarLayout,
                                labelFor = {
                                    when (it) {
                                        CallAvatarLayout.LARGE_CIRCLE -> "Large"
                                        CallAvatarLayout.FULL_BLEED -> "Bleed"
                                        CallAvatarLayout.COMPACT_TOP -> "Top"
                                        CallAvatarLayout.HIDDEN -> "Hide"
                                    }
                                },
                                onSelect = { layout -> scope.launch { container.customizationRepository.update { it.copy(callAvatarLayout = layout) } } }
                            )
                            StudioPillRow(
                                label = stringResource(R.string.studio_button_grid),
                                options = OngoingButtonGrid.entries,
                                selected = state.ongoingButtonGrid,
                                labelFor = {
                                    when (it) {
                                        OngoingButtonGrid.GRID_3X2 -> "3×2"
                                        OngoingButtonGrid.BAR_4_PILL -> "4-Pill"
                                        OngoingButtonGrid.FLOATING_DOCK -> "Dock"
                                    }
                                },
                                onSelect = { grid -> scope.launch { container.customizationRepository.update { it.copy(ongoingButtonGrid = grid) } } }
                            )
                            StudioPillRow(
                                label = stringResource(R.string.studio_button_shape),
                                options = CallButtonShape.entries,
                                selected = state.callButtonShape,
                                labelFor = {
                                    when (it) {
                                        CallButtonShape.CIRCLE -> "Circle"
                                        CallButtonShape.SQUIRCLE -> "Squircle"
                                        CallButtonShape.PILL -> "Pill"
                                    }
                                },
                                onSelect = { shape -> scope.launch { container.customizationRepository.update { it.copy(callButtonShape = shape) } } }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.studio_caller_notes), style = MaterialTheme.typography.titleSmall)
                                Switch(
                                    checked = state.showCallerNotesOnScreen,
                                    onCheckedChange = { enabled ->
                                        scope.launch { container.customizationRepository.update { it.copy(showCallerNotesOnScreen = enabled) } }
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.studio_video_audio), style = MaterialTheme.typography.titleSmall)
                                Switch(
                                    checked = state.callVideoAudioAsRingtone,
                                    onCheckedChange = { enabled ->
                                        scope.launch { container.customizationRepository.update { it.copy(callVideoAudioAsRingtone = enabled) } }
                                    }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(stringResource(R.string.studio_contrast_guard), style = MaterialTheme.typography.titleSmall)
                                Switch(
                                    checked = state.autoContrastGuard,
                                    onCheckedChange = { enabled ->
                                        scope.launch { container.customizationRepository.update { it.copy(autoContrastGuard = enabled) } }
                                    },
                                    modifier = Modifier.testTag("studio_contrast_guard_switch")
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CompactStudioCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            content()
        }
    }
}

@Composable
private fun <T> StudioPillRow(
    label: String,
    options: List<T>,
    selected: T,
    labelFor: (T) -> String,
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
                    Text(
                        text = labelFor(option),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp)
                    )
                }
            }
        }
    }
}
