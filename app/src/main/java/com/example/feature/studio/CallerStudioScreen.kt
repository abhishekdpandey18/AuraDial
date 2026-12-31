package com.example.feature.studio

import android.telecom.Call
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.CallAnswerStyle
import com.example.core.domain.CallAvatarLayout
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.CallButtonShape
import com.example.core.domain.CallerNamePosition
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.MediaFramingConfig
import com.example.core.domain.MediaScaleMode
import com.example.core.domain.OngoingButtonGrid
import com.example.core.domain.PulseRingStyle
import com.example.core.telecom.ActiveCallUiState
import com.example.core.telecom.SimulatedCallController
import com.example.core.ui.OneDialIcons
import com.example.feature.incall.InCallScreenContent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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

    var activeOverrideNumber by remember(contactOverrideNumber) { mutableStateOf(contactOverrideNumber) }
    var activeOverrideName by remember(contactOverrideName) { mutableStateOf(contactOverrideName) }
    var showContactScreensSheet by remember { mutableStateOf(false) }

    val state by container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = DialerCustomizationState()
    )
    val allOverrides by container.customizationRepository.contactThemesFlow.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val allContacts by container.contactsRepository.contactsFlow.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val contactTheme by remember(activeOverrideNumber) {
        val num = activeOverrideNumber
        if (!num.isNullOrBlank()) {
            container.customizationRepository.observeContactTheme(num)
        } else {
            flowOf(null)
        }
    }.collectAsStateWithLifecycle(initialValue = null)

    val handleBack: () -> Unit = {
        if (contactOverrideNumber == null && activeOverrideNumber != null) {
            activeOverrideNumber = null
            activeOverrideName = null
        } else {
            onBack()
        }
    }

    BackHandler(enabled = contactOverrideNumber == null && activeOverrideNumber != null) {
        activeOverrideNumber = null
        activeOverrideName = null
    }

    // 120fps local framing draft state (persisted on commit or gesture debounce)
    val sourceFraming = remember(activeOverrideNumber, contactTheme, state) {
        if (activeOverrideNumber != null) {
            contactTheme?.toFramingConfig() ?: state.toFramingConfig()
        } else {
            state.toFramingConfig()
        }
    }
    var draftFraming by remember { mutableStateOf(sourceFraming) }
    var hasPendingGestureSave by remember { mutableStateOf(false) }
    var gestureSaveTick by remember { mutableIntStateOf(0) }
    var previewSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(activeOverrideNumber) {
        hasPendingGestureSave = false
        draftFraming = sourceFraming
    }

    LaunchedEffect(sourceFraming) {
        if (!hasPendingGestureSave) {
            draftFraming = sourceFraming
        }
    }

    val latestOverrideNumber by rememberUpdatedState(activeOverrideNumber)
    val latestContactTheme by rememberUpdatedState(contactTheme)
    val latestGlobalState by rememberUpdatedState(state)

    suspend fun saveOverride(
        targetNumber: String,
        backgroundType: CallBackgroundType = latestContactTheme?.backgroundType ?: latestGlobalState.callBackgroundType,
        mediaPath: String? = latestContactTheme?.mediaPath,
        mediaIsVideo: Boolean = latestContactTheme?.mediaIsVideo ?: false,
        accentHex: String? = latestContactTheme?.accentHex,
        dimPercent: Int = latestContactTheme?.dimPercent ?: latestGlobalState.callBackgroundDimPercent,
        blurDp: Int = latestContactTheme?.blurDp ?: latestGlobalState.callBackgroundBlurDp,
        gradientPresetIndex: Int = latestContactTheme?.gradientPresetIndex ?: latestGlobalState.callGradientPresetIndex,
        vignettePercent: Int = latestContactTheme?.vignettePercent ?: latestGlobalState.callBackgroundVignettePercent,
        framing: MediaFramingConfig = draftFraming
    ) {
        container.customizationRepository.saveContactTheme(
            rawNumber = targetNumber,
            backgroundType = backgroundType,
            mediaPath = mediaPath,
            mediaIsVideo = mediaIsVideo,
            accentHex = accentHex,
            dimPercent = dimPercent,
            blurDp = blurDp,
            gradientPresetIndex = gradientPresetIndex,
            vignettePercent = vignettePercent,
            framing = framing
        )
    }

    suspend fun persistFraming(framing: MediaFramingConfig) {
        val overrideNum = latestOverrideNumber
        if (overrideNum != null) {
            saveOverride(targetNumber = overrideNum, framing = framing)
        } else {
            container.customizationRepository.update { cur ->
                cur.copy(
                    mediaScaleMode = framing.scaleMode,
                    mediaZoomPercent = framing.zoomPercent.coerceIn(100, 300),
                    mediaPanX = framing.panX.coerceIn(-100, 100),
                    mediaPanY = framing.panY.coerceIn(-100, 100),
                    mediaRotationDeg = framing.sanitizedRotation(),
                    mediaMirror = framing.mirror,
                    mediaBrightnessPercent = framing.brightnessPercent.coerceIn(-50, 50),
                    mediaContrastPercent = framing.contrastPercent.coerceIn(50, 150),
                    mediaSaturationPercent = framing.saturationPercent.coerceIn(0, 200),
                    videoPlaybackSpeed = framing.playbackSpeed.coerceIn(0.5f, 1.5f),
                    videoAudioMode = framing.videoAudioMode,
                    videoLoopStartPercent = framing.loopStartPercent.coerceIn(0, 90),
                    videoLoopEndPercent = framing.loopEndPercent.coerceIn(10, 100)
                )
            }
        }
    }

    LaunchedEffect(gestureSaveTick) {
        if (gestureSaveTick > 0) {
            delay(250L)
            persistFraming(draftFraming)
            hasPendingGestureSave = false
        }
    }

    var previewIncoming by remember { mutableStateOf(true) }
    var showDelayMenu by remember { mutableStateOf(false) }

    val savedMediaMsg = stringResource(R.string.studio_media_saved)
    val ringScheduledTemplate = stringResource(R.string.studio_test_ring_scheduled)
    val clearedMsg = stringResource(R.string.studio_override_cleared)

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val targetNum = latestOverrideNumber
                val prefix = if (targetNum != null) "contact" else "global"
                val result = container.mediaStorage.importMedia(uri, prefix)
                result.onSuccess { stored ->
                    val nextType = if (stored.isVideo) CallBackgroundType.VIDEO else CallBackgroundType.IMAGE
                    if (targetNum != null) {
                        saveOverride(
                            targetNumber = targetNum,
                            backgroundType = nextType,
                            mediaPath = stored.path,
                            mediaIsVideo = stored.isVideo,
                            framing = draftFraming
                        )
                    } else {
                        container.mediaStorage.deleteMedia(latestGlobalState.callMediaPath)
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

    val activeBgType = contactTheme?.backgroundType ?: state.callBackgroundType
    val activeIsVideo = if (activeOverrideNumber != null) {
        contactTheme?.mediaIsVideo ?: false
    } else {
        state.callMediaIsVideo
    }
    val hasEditableMedia = activeBgType == CallBackgroundType.IMAGE || activeBgType == CallBackgroundType.VIDEO

    val previewCallState = ActiveCallUiState(
        hasCall = true,
        displayName = activeOverrideName ?: stringResource(R.string.studio_test_caller_name),
        number = activeOverrideNumber ?: stringResource(R.string.studio_test_caller_number),
        state = if (previewIncoming) Call.STATE_RINGING else Call.STATE_ACTIVE,
        simLabel = stringResource(R.string.settings_sim_1)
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
            IconButton(
                onClick = handleBack,
                modifier = Modifier.testTag("studio_back_button")
            ) {
                Icon(
                    OneDialIcons.vector(OneDialIcons.ArrowBack),
                    contentDescription = stringResource(R.string.action_back)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = activeOverrideName ?: stringResource(R.string.studio_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1
                )
                if (activeOverrideNumber != null) {
                    Text(
                        text = stringResource(R.string.contacts_call_theme_assigned),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            if (activeOverrideNumber != null && contactTheme != null) {
                IconButton(
                    onClick = {
                        val numToClear = activeOverrideNumber ?: return@IconButton
                        scope.launch {
                            container.customizationRepository.clearContactTheme(numToClear)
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
                    Icon(
                        OneDialIcons.vector(OneDialIcons.RingVolume),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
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

        // Top 50% live interactive InCallScreen canvas with 120fps pinch-to-zoom & drag-to-pan
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.50f)
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
                .onSizeChanged { previewSize = it }
                .then(
                    if (hasEditableMedia) {
                        Modifier.pointerInput(activeOverrideNumber, previewSize) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val cur = draftFraming
                                val nextZoom = (cur.zoomPercent * zoom).roundToInt().coerceIn(100, 300)
                                val widthDenom = (previewSize.width * 0.45f).coerceAtLeast(1f)
                                val heightDenom = (previewSize.height * 0.45f).coerceAtLeast(1f)
                                val nextPanX = (cur.panX + (pan.x / widthDenom) * 100f).roundToInt().coerceIn(-100, 100)
                                val nextPanY = (cur.panY + (pan.y / heightDenom) * 100f).roundToInt().coerceIn(-100, 100)
                                val nextMode = if (nextZoom > 102 && cur.scaleMode != MediaScaleMode.STRETCH) {
                                    MediaScaleMode.ZOOM
                                } else {
                                    cur.scaleMode
                                }
                                hasPendingGestureSave = true
                                draftFraming = cur.copy(
                                    scaleMode = nextMode,
                                    zoomPercent = nextZoom,
                                    panX = nextPanX,
                                    panY = nextPanY
                                )
                                gestureSaveTick++
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            InCallScreenContent(
                state = previewCallState,
                customization = state,
                contactTheme = contactTheme,
                framingOverride = draftFraming,
                callerNotePreview = if (state.showCallerNotesOnScreen) {
                    stringResource(R.string.studio_caller_notes)
                } else {
                    null
                },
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

            // Top-left pinch hint / reset framing overlay
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (hasEditableMedia) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.studio_pinch_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                if (draftFraming != MediaFramingConfig.DEFAULT) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = {
                                hasPendingGestureSave = false
                                draftFraming = MediaFramingConfig.DEFAULT
                                scope.launch { persistFraming(MediaFramingConfig.DEFAULT) }
                            },
                            modifier = Modifier.testTag("studio_preview_reset_framing_button")
                        ) {
                            Icon(
                                imageVector = OneDialIcons.vector(OneDialIcons.RestartAlt),
                                contentDescription = stringResource(R.string.studio_reset_framing),
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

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
            if (activeOverrideNumber == null) {
                item(key = "contact_call_screens") {
                    CompactStudioCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showContactScreensSheet = true }
                                .testTag("studio_contact_screens_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = OneDialIcons.vector(OneDialIcons.Contacts),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.studio_contact_screens),
                                    style = MaterialTheme.typography.titleSmall
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.studio_override_count, allOverrides.size),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bg_type") {
                CompactStudioCard {
                    StudioPillRow(
                        label = stringResource(R.string.studio_bg_type),
                        options = CallBackgroundType.entries,
                        selected = activeBgType,
                        labelFor = {
                            when (it) {
                                CallBackgroundType.DEFAULT -> stringResource(R.string.studio_bg_dark)
                                CallBackgroundType.IMAGE -> stringResource(R.string.studio_bg_photo)
                                CallBackgroundType.VIDEO -> stringResource(R.string.studio_bg_video)
                                CallBackgroundType.GRADIENT -> stringResource(R.string.studio_gradient)
                            }
                        },
                        onSelect = { type ->
                            val targetNum = activeOverrideNumber
                            scope.launch {
                                if (targetNum != null) {
                                    saveOverride(targetNumber = targetNum, backgroundType = type)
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
                                            val targetNum = activeOverrideNumber
                                            scope.launch {
                                                if (targetNum != null) {
                                                    saveOverride(
                                                        targetNumber = targetNum,
                                                        backgroundType = CallBackgroundType.GRADIENT,
                                                        mediaIsVideo = false,
                                                        gradientPresetIndex = idx
                                                    )
                                                } else {
                                                    container.customizationRepository.update {
                                                        it.copy(
                                                            callBackgroundType = CallBackgroundType.GRADIENT,
                                                            callGradientPresetIndex = idx
                                                        )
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                OneDialIcons.vector(OneDialIcons.PhotoLibrary),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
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

            item(key = "framing_and_color") {
                CallerStudioFramingControls(
                    framing = draftFraming,
                    isVideo = activeIsVideo,
                    onChange = { next, commit ->
                        draftFraming = next
                        if (commit) {
                            hasPendingGestureSave = false
                            scope.launch { persistFraming(next) }
                        } else {
                            hasPendingGestureSave = true
                        }
                    },
                    onReset = {
                        hasPendingGestureSave = false
                        draftFraming = MediaFramingConfig.DEFAULT
                        scope.launch { persistFraming(MediaFramingConfig.DEFAULT) }
                    }
                )
            }

            item(key = "sliders") {
                val dimVal = contactTheme?.dimPercent ?: state.callBackgroundDimPercent
                val blurVal = contactTheme?.blurDp ?: state.callBackgroundBlurDp
                val vignetteVal = contactTheme?.vignettePercent ?: state.callBackgroundVignettePercent
                CompactStudioCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_dim), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$dimVal%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = dimVal.toFloat(),
                            onValueChange = { v ->
                                val targetNum = activeOverrideNumber
                                scope.launch {
                                    if (targetNum != null) {
                                        saveOverride(targetNumber = targetNum, dimPercent = v.toInt())
                                    } else {
                                        container.customizationRepository.update { it.copy(callBackgroundDimPercent = v.toInt()) }
                                    }
                                }
                            },
                            valueRange = 0f..80f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_blur), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${blurVal}dp",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = blurVal.toFloat(),
                            onValueChange = { v ->
                                val targetNum = activeOverrideNumber
                                scope.launch {
                                    if (targetNum != null) {
                                        saveOverride(targetNumber = targetNum, blurDp = v.toInt())
                                    } else {
                                        container.customizationRepository.update { it.copy(callBackgroundBlurDp = v.toInt()) }
                                    }
                                }
                            },
                            valueRange = 0f..24f
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(stringResource(R.string.studio_vignette), style = MaterialTheme.typography.titleSmall)
                            Text(
                                "$vignetteVal%",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = vignetteVal.toFloat(),
                            onValueChange = { v ->
                                val targetNum = activeOverrideNumber
                                scope.launch {
                                    if (targetNum != null) {
                                        saveOverride(targetNumber = targetNum, vignettePercent = v.toInt())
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

            if (activeOverrideNumber == null) {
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
                                        CallAvatarLayout.COMPACT_TOP -> stringResource(R.string.studio_pos_top)
                                        CallAvatarLayout.HIDDEN -> "Hide"
                                    }
                                },
                                onSelect = { layout -> scope.launch { container.customizationRepository.update { it.copy(callAvatarLayout = layout) } } }
                            )
                            // Caller Name Size slider (22..40sp)
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(stringResource(R.string.studio_name_size), style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${state.callerNameSizeSp}sp",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Slider(
                                    value = state.callerNameSizeSp.toFloat(),
                                    onValueChange = { v ->
                                        val sp = v.roundToInt().coerceIn(22, 40)
                                        scope.launch { container.customizationRepository.update { it.copy(callerNameSizeSp = sp) } }
                                    },
                                    valueRange = 22f..40f,
                                    modifier = Modifier.testTag("studio_name_size_slider")
                                )
                            }
                            StudioPillRow(
                                label = stringResource(R.string.studio_name_pos),
                                options = CallerNamePosition.entries,
                                selected = state.callerNamePosition,
                                labelFor = {
                                    when (it) {
                                        CallerNamePosition.TOP -> stringResource(R.string.studio_pos_top)
                                        CallerNamePosition.CENTER -> stringResource(R.string.studio_pos_center)
                                        CallerNamePosition.BOTTOM -> stringResource(R.string.studio_pos_bottom)
                                    }
                                },
                                onSelect = { pos -> scope.launch { container.customizationRepository.update { it.copy(callerNamePosition = pos) } } }
                            )
                            StudioPillRow(
                                label = stringResource(R.string.studio_pulse_ring),
                                options = PulseRingStyle.entries,
                                selected = state.pulseRingStyle,
                                labelFor = {
                                    when (it) {
                                        PulseRingStyle.OFF -> stringResource(R.string.studio_pulse_off)
                                        PulseRingStyle.SUBTLE -> stringResource(R.string.studio_pulse_subtle)
                                        PulseRingStyle.GLOW -> stringResource(R.string.studio_pulse_glow)
                                    }
                                },
                                onSelect = { ring -> scope.launch { container.customizationRepository.update { it.copy(pulseRingStyle = ring) } } }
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

    if (showContactScreensSheet) {
        ContactCallScreensSheet(
            overrides = allOverrides,
            contacts = allContacts,
            onDismiss = { showContactScreensSheet = false },
            onEditOverride = { number, displayName ->
                activeOverrideNumber = number
                activeOverrideName = displayName
            },
            onDeleteOverride = { number ->
                scope.launch {
                    container.customizationRepository.clearContactTheme(number)
                    onShowSnackbar(clearedMsg)
                }
            }
        )
    }
}

@Composable
private fun CompactStudioCard(content: @Composable () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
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
                    Text(
                        text = labelFor(option),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 7.dp)
                    )
                }
            }
        }
    }
}
