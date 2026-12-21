package com.example.feature.keypad

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.telephony.PhoneNumberUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.CallTypeCompat
import com.example.core.domain.DefaultSimPreference
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.HapticStrength
import com.example.core.domain.KeypadHeightMode
import com.example.core.domain.KeypadKeyShape
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.SpeedDialModel
import com.example.core.domain.T9HighlightStyle
import com.example.core.domain.T9MatchResult
import com.example.core.domain.T9SearchEngine
import com.example.core.domain.UserPreferences
import com.example.core.telecom.ActionResult
import com.example.core.telecom.SimAccountInfo
import com.example.core.ui.ContactAvatar
import com.example.core.ui.OneDialHaptics
import com.example.core.ui.OneDialIcons
import com.example.core.ui.OneDialMotion
import com.example.core.ui.OneDialOverflowMenu
import com.example.core.ui.amoledHairlineBorder
import com.example.ui.theme.DialpadDigitStyle
import com.example.ui.theme.DialpadInputStyle
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.groupedItemShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private enum class KeypadOneHandMode { FULL, LEFT, RIGHT }

@Immutable
data class DialedRecallItem(
    val number: String,
    val displayName: String
)

@Immutable
data class KeypadUiState(
    val input: String = "",
    val formattedInput: String = "",
    val matches: ImmutableList<T9MatchResult> = persistentListOf(),
    val lastDialed: ImmutableList<DialedRecallItem> = persistentListOf(),
    val speedDialInitials: ImmutableMap<Int, String> = persistentMapOf(),
    val activeSims: ImmutableList<SimAccountInfo> = persistentListOf(),
    val selectedSimIndex: Int = 0,
    val speedDials: ImmutableList<SpeedDialModel> = persistentListOf(),
    val prefs: UserPreferences = UserPreferences(),
    val customization: DialerCustomizationState = DialerCustomizationState(),
    val emptySpeedDialPromptDigit: Int? = null
)

sealed interface KeypadEvent {
    data class ShowMessage(val message: String) : KeypadEvent
    data class RequestSpeedDialAssign(val digit: Int) : KeypadEvent
    data object NeedsCallPermission : KeypadEvent
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class KeypadViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val container: AppContainer
) : ViewModel() {

    private val rawInput = MutableStateFlow(savedStateHandle.get<String>(KEY_INPUT).orEmpty())
    private val selectedSimIndex = MutableStateFlow(savedStateHandle.get<Int>(KEY_SIM) ?: 0)
    private val emptySpeedDialDigit = MutableStateFlow<Int?>(null)
    private val activeSims = MutableStateFlow<List<SimAccountInfo>>(emptyList())

    private val _events = MutableSharedFlow<KeypadEvent>()
    val events = _events.asSharedFlow()

    // Frequency & recency stats derived off the main thread for T9 ranking
    private val callStatsFlow = container.callLogRepository.callLogsFlow
        .map { logs ->
            val map = mutableMapOf<String, Pair<Int, Long>>()
            for (log in logs) {
                val key = log.normalizedNumber
                if (key.isEmpty()) continue
                val prev = map[key]
                if (prev == null) {
                    map[key] = 1 to log.timestampUtcMillis
                } else {
                    map[key] = (prev.first + 1) to maxOf(prev.second, log.timestampUtcMillis)
                }
            }
            map
        }
        .flowOn(container.dispatchers.default)

    private val lastDialedFlow = container.callLogRepository.callLogsFlow
        .map { logs ->
            val seen = HashSet<String>()
            logs
                .asSequence()
                .filter { it.callType == CallTypeCompat.OUTGOING && it.number.isNotBlank() }
                .sortedByDescending { it.timestampUtcMillis }
                .filter { seen.add(it.normalizedNumber.ifEmpty { it.number }) }
                .take(3)
                .map { DialedRecallItem(number = it.number, displayName = it.displayName.ifBlank { it.number }) }
                .toImmutableList()
        }
        .flowOn(container.dispatchers.default)

    private val debouncedQueryFlow = rawInput
        .debounce { q -> if (q.isEmpty()) 0L else 120L }
        .flatMapLatest { q -> flowOf(q) }

    private val t9MatchesFlow = combine(
        debouncedQueryFlow,
        container.contactsRepository.contactsFlow,
        callStatsFlow
    ) { query, contacts, stats ->
        if (query.isEmpty()) {
            persistentListOf()
        } else {
            T9SearchEngine.search(
                query = query,
                contacts = contacts,
                callStats = stats
            ).toImmutableList()
        }
    }

    val uiState: StateFlow<KeypadUiState> = combine(
        rawInput,
        t9MatchesFlow,
        activeSims,
        selectedSimIndex,
        container.powerToolsRepository.speedDialsFlow,
        container.customizationRepository.stateFlow,
        emptySpeedDialDigit,
        lastDialedFlow
    ) { values ->
        val input = values[0] as String
        @Suppress("UNCHECKED_CAST")
        val matches = values[1] as ImmutableList<T9MatchResult>
        @Suppress("UNCHECKED_CAST")
        val sims = values[2] as List<SimAccountInfo>
        val simIdx = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val speedDials = values[4] as List<SpeedDialModel>
        val cust = values[5] as DialerCustomizationState
        val promptDigit = values[6] as Int?
        @Suppress("UNCHECKED_CAST")
        val lastDialed = values[7] as ImmutableList<DialedRecallItem>

        val speedInitials = speedDials.associate { sd ->
            sd.digit to PhoneNumberNormalizer.initialsFor(sd.displayName).take(2)
        }.toImmutableMap()

        KeypadUiState(
            input = input,
            formattedInput = formatInputLocaleAware(input),
            matches = matches,
            lastDialed = lastDialed,
            speedDialInitials = speedInitials,
            activeSims = sims.toImmutableList(),
            selectedSimIndex = simIdx.coerceAtLeast(0),
            speedDials = speedDials.toImmutableList(),
            prefs = UserPreferences(
                themeMode = cust.themeMode,
                useDynamicColor = cust.useDynamicColor,
                swipeRightAction = cust.swipeRightAction,
                swipeLeftAction = cust.swipeLeftAction,
                hapticFeedbackEnabled = cust.hapticStrength != HapticStrength.OFF,
                dtmfTonesEnabled = cust.dtmfTonesEnabled,
                groupConsecutiveCalls = cust.groupConsecutiveCalls,
                confirmBeforeSwipeCall = cust.confirmBeforeSwipeCall,
                defaultSimPreference = cust.defaultSimPreference,
                sampleDataEnabled = cust.sampleDataEnabled
            ),
            customization = cust,
            emptySpeedDialPromptDigit = promptDigit
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = KeypadUiState()
    )

    init {
        refreshSims()
    }

    fun refreshSims() {
        viewModelScope.launch(container.dispatchers.io) {
            activeSims.value = container.dualSimManager.getActiveSims()
        }
    }

    fun setInputFromIntent(raw: String) {
        val cleaned = PhoneNumberNormalizer.sanitizeForDialpad(raw)
        if (cleaned.isNotEmpty()) {
            updateInput(cleaned)
        }
    }

    fun appendDigit(digit: Char) {
        container.dtmfTonePlayer.playDigit(digit, uiState.value.prefs.dtmfTonesEnabled)
        updateInput(rawInput.value + digit)
    }

    fun backspace() {
        val current = rawInput.value
        if (current.isNotEmpty()) {
            updateInput(current.dropLast(1))
        }
    }

    fun clearAll() {
        updateInput("")
    }

    fun pasteNumber(raw: String) {
        val sanitized = PhoneNumberNormalizer.sanitizeForDialpad(raw)
        if (sanitized.isNotEmpty()) {
            updateInput(sanitized)
        }
    }

    fun cycleSim() {
        val count = activeSims.value.size
        if (count >= 2) {
            val next = (selectedSimIndex.value + 1) % count
            selectedSimIndex.value = next
            savedStateHandle[KEY_SIM] = next
        }
    }

    fun onLongPressDigit(digit: Char) {
        when (digit) {
            '0' -> appendDigit('+')
            '*' -> appendDigit(',') // Dial pause
            '#' -> appendDigit(';') // Dial wait
            '1' -> {
                viewModelScope.launch {
                    val vm = withContext(container.dispatchers.io) {
                        container.dualSimManager.getVoicemailNumber()
                    }
                    if (vm != null) {
                        placeCall(vm)
                    } else {
                        _events.emit(KeypadEvent.ShowMessage("No voicemail number configured on this device"))
                    }
                }
            }
            in '2'..'9' -> {
                val slot = digit.digitToInt()
                viewModelScope.launch {
                    val assigned = container.powerToolsRepository.getSpeedDial(slot)
                    if (assigned != null) {
                        placeCall(assigned.phoneNumber)
                    } else {
                        emptySpeedDialDigit.value = slot
                    }
                }
            }
        }
    }

    fun dismissSpeedDialPrompt() {
        emptySpeedDialDigit.value = null
    }

    fun confirmAssignSpeedDial(digit: Int) {
        emptySpeedDialDigit.value = null
        viewModelScope.launch {
            _events.emit(KeypadEvent.RequestSpeedDialAssign(digit))
        }
    }

    fun placeCall(number: String = rawInput.value, simIndexOverride: Int? = null) {
        val target = number.ifBlank { return }

        // USSD/MMI passthrough (e.g., *#06# or *123#)
        if (isUssdOrMmi(target)) {
            viewModelScope.launch {
                val encoded = Uri.encode(target)
                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$encoded")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val handled = runCatching { container.appContext.startActivity(intent) }.isSuccess
                if (!handled) {
                    _events.emit(KeypadEvent.ShowMessage("Unable to open dial code"))
                }
            }
            return
        }

        val cust = uiState.value.customization
        val sims = activeSims.value
        viewModelScope.launch {
            val rememberedSim = if (simIndexOverride == null && cust.perContactSimMemory && sims.size >= 2) {
                container.customizationRepository.getRememberedSim(target)
            } else {
                null
            }
            val resolvedSimIdx = simIndexOverride ?: rememberedSim ?: when (cust.defaultSimPreference) {
                DefaultSimPreference.SIM_1 -> 0
                DefaultSimPreference.SIM_2 -> 1
                DefaultSimPreference.ASK_EVERY_TIME -> selectedSimIndex.value
            }
            if (simIndexOverride != null && cust.perContactSimMemory) {
                container.customizationRepository.rememberSimForContact(target, simIndexOverride)
            }
            val handle = sims.getOrNull(resolvedSimIdx)?.phoneAccountHandle
            when (container.dialerController.placeCall(target, handle)) {
                ActionResult.Success -> Unit
                ActionResult.NeedsCallPermission -> _events.emit(KeypadEvent.NeedsCallPermission)
                ActionResult.Failed -> _events.emit(KeypadEvent.ShowMessage("Unable to place call"))
            }
        }
    }

    fun sendSms(number: String = rawInput.value) {
        container.dialerController.sendSms(number)
    }

    fun openWhatsApp(number: String = rawInput.value) {
        container.dialerController.openWhatsApp(number)
    }

    fun createContact(number: String = rawInput.value) {
        container.dialerController.openCreateContact(number)
    }

    private fun updateInput(value: String) {
        val capped = value.take(MAX_INPUT_LENGTH)
        rawInput.value = capped
        savedStateHandle[KEY_INPUT] = capped
    }

    private fun formatInputLocaleAware(input: String): String {
        if (input.isEmpty()) return ""
        if (input.any { it == '*' || it == '#' || it == ',' || it == ';' }) return input
        val country = Locale.getDefault().country.ifBlank { "US" }
        return runCatching {
            PhoneNumberUtils.formatNumber(input, country)
        }.getOrNull() ?: PhoneNumberNormalizer.formatForDisplay(input)
    }

    private fun isUssdOrMmi(input: String): Boolean {
        return (input.startsWith("*") || input.startsWith("#")) && input.endsWith("#")
    }

    companion object {
        private const val KEY_INPUT = "keypad_input"
        private const val KEY_SIM = "keypad_sim_index"
        private const val MAX_INPUT_LENGTH = 28
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun KeypadScreen(
    viewModel: KeypadViewModel,
    onShowSnackbar: (String) -> Unit,
    onRequestCallPermission: () -> Unit,
    onOpenInsights: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenBlocklist: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val extended = OneDialThemeTokens.colors
    val haptic = LocalHapticFeedback.current
    val clipboard = LocalClipboard.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var keypadExpanded by remember { mutableStateOf(true) }
    var oneHandMode by remember { mutableStateOf(KeypadOneHandMode.FULL) }
    var showCallChooser by remember { mutableStateOf(false) }
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var resumeTick by remember { mutableIntStateOf(0) }
    var clipboardSanitized by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(state.input.isEmpty(), resumeTick) {
        clipboardSanitized = if (state.input.isEmpty()) {
            val clipData = runCatching { clipboard.getClipEntry()?.clipData }.getOrNull()
            val clipText = if (clipData != null && clipData.itemCount > 0) {
                clipData.getItemAt(0)?.text?.toString().orEmpty()
            } else {
                ""
            }
            PhoneNumberNormalizer.sanitizeForDialpad(clipText).takeIf { it.length >= 4 }
        } else {
            null
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is KeypadEvent.ShowMessage -> onShowSnackbar(event.message)
                is KeypadEvent.RequestSpeedDialAssign -> onOpenSpeedDial()
                KeypadEvent.NeedsCallPermission -> onRequestCallPermission()
            }
        }
    }

    val copiedMessage = stringResource(R.string.keypad_copied)
    val topMatch = state.matches.firstOrNull()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact One UI top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.keypad_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                // One-hand 85% shift toggle
                if (keypadExpanded) {
                    TextButton(
                        onClick = {
                            oneHandMode = when (oneHandMode) {
                                KeypadOneHandMode.FULL -> KeypadOneHandMode.LEFT
                                KeypadOneHandMode.LEFT -> KeypadOneHandMode.RIGHT
                                KeypadOneHandMode.RIGHT -> KeypadOneHandMode.FULL
                            }
                            OneDialHaptics.tick(haptic, state.prefs.hapticFeedbackEnabled)
                        },
                        modifier = Modifier.testTag("keypad_one_hand_toggle")
                    ) {
                        Text(
                            text = when (oneHandMode) {
                                KeypadOneHandMode.FULL -> "100%"
                                KeypadOneHandMode.LEFT -> "◀ 85%"
                                KeypadOneHandMode.RIGHT -> "85% ▶"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                OneDialOverflowMenu(
                    onOpenInsights = onOpenInsights,
                    onOpenNotes = onOpenNotes,
                    onOpenBlocklist = onOpenBlocklist,
                    onOpenSpeedDial = onOpenSpeedDial,
                    onOpenSettings = onOpenSettings
                )
            }

            // Upper predictive T9 results zone
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (state.input.isNotEmpty() && state.matches.isNotEmpty()) {
                    val matchCountText = if (state.matches.size == 1) {
                        stringResource(R.string.keypad_match_count, 1)
                    } else {
                        stringResource(R.string.keypad_matches_count, state.matches.size)
                    }
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item(key = "match_header", contentType = "header") {
                            Text(
                                text = matchCountText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        itemsIndexed(
                            items = state.matches,
                            key = { _, match -> "t9_${match.contact.contactId}_${match.contact.normalizedNumber}" },
                            contentType = { _, _ -> "t9_match" }
                        ) { index, match ->
                            T9MatchRow(
                                match = match,
                                isFirst = index == 0,
                                isLast = index == state.matches.lastIndex,
                                highlightColor = extended.callGreen,
                                highlightStyle = state.customization.t9HighlightStyle,
                                onCall = { viewModel.placeCall(match.contact.phoneNumber) },
                                onSelectNumber = { viewModel.pasteNumber(match.contact.phoneNumber) }
                            )
                        }
                    }
                } else if (state.input.isNotEmpty()) {
                    // One-tap Add / SMS / WhatsApp bar for unsaved number
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AssistChip(
                                onClick = { viewModel.createContact() },
                                label = { Text(stringResource(R.string.keypad_add_number)) },
                                leadingIcon = {
                                    Icon(
                                        OneDialIcons.vector(OneDialIcons.PersonAdd),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("keypad_add_contact_chip")
                            )
                            AssistChip(
                                onClick = { viewModel.sendSms() },
                                label = { Text(stringResource(R.string.keypad_send_sms)) },
                                leadingIcon = {
                                    Icon(
                                        OneDialIcons.vector(OneDialIcons.Chat),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("keypad_sms_chip")
                            )
                            AssistChip(
                                onClick = { viewModel.openWhatsApp() },
                                label = { Text(stringResource(R.string.action_whatsapp)) },
                                leadingIcon = {
                                    Icon(
                                        OneDialIcons.vector(OneDialIcons.Chat),
                                        contentDescription = null,
                                        tint = extended.whatsappGreen,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("keypad_whatsapp_chip")
                            )
                        }
                    }
                } else {
                    // Empty input: smart clipboard paste pill + last-3 dialed recall chips
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        clipboardSanitized?.let { sanitized ->
                            AssistChip(
                                onClick = { viewModel.pasteNumber(sanitized) },
                                label = { Text(stringResource(R.string.keypad_paste_chip, sanitized.take(14))) },
                                leadingIcon = {
                                    Icon(
                                        OneDialIcons.vector(OneDialIcons.ContentPaste),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("keypad_paste_chip")
                            )
                        }
                        if (state.lastDialed.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(state.lastDialed, key = { "last_${it.number}" }) { item ->
                                    AssistChip(
                                        onClick = { viewModel.pasteNumber(item.number) },
                                        label = { Text(item.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        leadingIcon = {
                                            Icon(
                                                OneDialIcons.vector(OneDialIcons.History),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        modifier = Modifier.testTag("keypad_last_dialed_chip")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Inline #1 Top-Match Banner directly above the keypad
            AnimatedVisibility(visible = topMatch != null && state.input.isNotEmpty()) {
                topMatch?.let { match ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(18.dp),
                        border = amoledHairlineBorder(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clickable { viewModel.placeCall(match.contact.phoneNumber) }
                            .testTag("keypad_top_match_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = extended.callGreen,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = "#1",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = match.contact.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = match.contact.phoneNumber,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Icon(
                                imageVector = OneDialIcons.vector(OneDialIcons.Call),
                                contentDescription = stringResource(R.string.action_call),
                                tint = extended.callGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Collapsible keypad surface with swipe-down handle
            AnimatedVisibility(
                visible = keypadExpanded,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = when (oneHandMode) {
                        KeypadOneHandMode.FULL -> Alignment.CenterHorizontally
                        KeypadOneHandMode.LEFT -> Alignment.Start
                        KeypadOneHandMode.RIGHT -> Alignment.End
                    }
                ) {
                    // Swipe-down drag handle to collapse keypad
                    val collapseThresholdPx = with(density) { 24.dp.toPx() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(22.dp)
                            .pointerInput(collapseThresholdPx) {
                                detectVerticalDragGestures(
                                    onDragStart = { dragAccum = 0f },
                                    onDragEnd = {
                                        if (dragAccum > collapseThresholdPx) keypadExpanded = false
                                        dragAccum = 0f
                                    },
                                    onDragCancel = { dragAccum = 0f },
                                    onVerticalDrag = { _, amount ->
                                        if (amount > 0f) dragAccum += amount
                                    }
                                )
                            }
                            .clickable { keypadExpanded = false }
                            .semantics { contentDescription = "Collapse keypad" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }

                    val widthFraction = if (oneHandMode == KeypadOneHandMode.FULL) 1f else 0.85f
                    Column(
                        modifier = Modifier.fillMaxWidth(widthFraction)
                    ) {
                        // Number display bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (state.input.isNotEmpty()) {
                                val copyInput: () -> Unit = {
                                    scope.launch {
                                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("phone", state.input)))
                                        onShowSnackbar(copiedMessage)
                                    }
                                }
                                Text(
                                    text = state.formattedInput,
                                    style = DialpadInputStyle.copy(
                                        fontSize = when {
                                            state.formattedInput.length > 16 -> 22.sp
                                            state.formattedInput.length > 12 -> 28.sp
                                            else -> 34.sp
                                        }
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable(onClick = copyInput)
                                        .testTag("keypad_number_display")
                                )
                                IconButton(onClick = copyInput) {
                                    Icon(
                                        imageVector = OneDialIcons.vector(OneDialIcons.ContentCopy),
                                        contentDescription = stringResource(R.string.action_copy),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.keypad_placeholder),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                )
                            }
                        }

                        // Subtle SIM switcher chip if Dual-SIM detected
                        if (state.activeSims.size >= 2) {
                            val activeSim = state.activeSims.getOrNull(state.selectedSimIndex)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                AssistChip(
                                    onClick = { viewModel.cycleSim() },
                                    label = {
                                        Text(
                                            stringResource(
                                                R.string.keypad_sim_switch,
                                                activeSim?.displayName ?: "SIM ${state.selectedSimIndex + 1}"
                                            )
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            OneDialIcons.vector(OneDialIcons.SimCard),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }

                        // One UI ergonomic 3x4 keypad surface
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val keypadRows = remember {
                                listOf(
                                    listOf('1' to R.string.keypad_sub_1, '2' to R.string.keypad_sub_2, '3' to R.string.keypad_sub_3),
                                    listOf('4' to R.string.keypad_sub_4, '5' to R.string.keypad_sub_5, '6' to R.string.keypad_sub_6),
                                    listOf('7' to R.string.keypad_sub_7, '8' to R.string.keypad_sub_8, '9' to R.string.keypad_sub_9),
                                    listOf('*' to R.string.keypad_sub_star, '0' to R.string.keypad_sub_0, '#' to R.string.keypad_sub_hash)
                                )
                            }
                            val keyHeight = when (state.customization.keypadHeight) {
                                KeypadHeightMode.COMPACT -> 52.dp
                                KeypadHeightMode.STANDARD -> 62.dp
                                KeypadHeightMode.TALL -> 72.dp
                            }
                            val tapHapticType = when (state.customization.hapticStrength) {
                                HapticStrength.OFF -> null
                                HapticStrength.LIGHT -> HapticFeedbackType.TextHandleMove
                                HapticStrength.CRISP -> HapticFeedbackType.LongPress
                            }
                            keypadRows.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    row.forEach { (digit, subLabelRes) ->
                                        val speedInitials = if (digit in '2'..'9') {
                                            state.speedDialInitials[digit.digitToInt()]
                                        } else null
                                        KeypadKey(
                                            digit = digit,
                                            subLabel = stringResource(subLabelRes),
                                            speedDialInitials = speedInitials,
                                            showSubLabel = state.customization.showKeypadSubLabels,
                                            digitSizeSp = state.customization.keypadDigitSizeSp,
                                            keyHeight = keyHeight,
                                            keyShape = state.customization.keypadKeyShape,
                                            onFirstDownHaptic = {
                                                tapHapticType?.let { haptic.performHapticFeedback(it) }
                                            },
                                            onTap = { viewModel.appendDigit(digit) },
                                            onLongPress = {
                                                if (state.customization.hapticStrength != HapticStrength.OFF) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                }
                                                viewModel.onLongPressDigit(digit)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Call action row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                if (state.input.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.sendSms() }) {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.Chat),
                                            contentDescription = stringResource(R.string.action_message),
                                            tint = extended.messageBlue,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            if (state.activeSims.size >= 2) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    state.activeSims.take(2).forEachIndexed { idx, sim ->
                                        Surface(
                                            color = extended.callGreen,
                                            shape = RoundedCornerShape(50.dp),
                                            modifier = Modifier
                                                .height(60.dp)
                                                .clip(RoundedCornerShape(50.dp))
                                                .combinedClickable(
                                                    onClick = { viewModel.placeCall(simIndexOverride = idx) },
                                                    onLongClick = { showCallChooser = true }
                                                )
                                                .testTag("keypad_call_sim_${idx + 1}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 18.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Icon(
                                                    imageVector = OneDialIcons.vector(OneDialIcons.Call),
                                                    contentDescription = stringResource(R.string.keypad_call_sim_desc, sim.displayName),
                                                    tint = Color.White,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                                Text(
                                                    text = "${idx + 1}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                val callDesc = stringResource(R.string.keypad_call_desc)
                                Box(
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(CircleShape)
                                        .background(extended.callGreen)
                                        .combinedClickable(
                                            onClick = {
                                                OneDialHaptics.confirm(haptic, state.prefs.hapticFeedbackEnabled)
                                                viewModel.placeCall()
                                            },
                                            onLongClick = {
                                                OneDialHaptics.confirm(haptic, state.prefs.hapticFeedbackEnabled)
                                                if (state.input.isNotBlank()) showCallChooser = true
                                            }
                                        )
                                        .semantics { contentDescription = callDesc }
                                        .testTag("keypad_call_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = OneDialIcons.vector(OneDialIcons.Call),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }

                            Box(modifier = Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                if (state.input.isNotEmpty()) {
                                    val backspaceDesc = stringResource(R.string.keypad_backspace)
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .combinedClickable(
                                                onClick = { viewModel.backspace() },
                                                onLongClick = {
                                                    OneDialHaptics.confirm(haptic, state.prefs.hapticFeedbackEnabled)
                                                    viewModel.clearAll()
                                                }
                                            )
                                            .semantics { contentDescription = backspaceDesc }
                                            .testTag("keypad_backspace_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.Backspace),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Expand FAB when keypad is collapsed
        AnimatedVisibility(
            visible = !keypadExpanded,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            FloatingActionButton(
                onClick = { keypadExpanded = true },
                containerColor = extended.callGreen,
                contentColor = Color.White,
                modifier = Modifier.testTag("keypad_expand_fab")
            ) {
                Icon(
                    imageVector = OneDialIcons.vector(OneDialIcons.Dialpad),
                    contentDescription = stringResource(R.string.keypad_expand)
                )
            }
        }
    }

    if (showCallChooser && state.input.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { showCallChooser = false },
            title = { Text(stringResource(R.string.keypad_choose_call_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showCallChooser = false
                            viewModel.placeCall(simIndexOverride = 0)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.keypad_sim_label, 1)) }
                    OutlinedButton(
                        onClick = {
                            showCallChooser = false
                            viewModel.placeCall(simIndexOverride = 1)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.keypad_sim_label, 2)) }
                    OutlinedButton(
                        onClick = {
                            showCallChooser = false
                            viewModel.openWhatsApp()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(stringResource(R.string.action_whatsapp)) }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCallChooser = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    state.emptySpeedDialPromptDigit?.let { digit ->
        AlertDialog(
            onDismissRequest = { viewModel.dismissSpeedDialPrompt() },
            title = { Text(stringResource(R.string.speed_dial_title)) },
            text = { Text(stringResource(R.string.keypad_speed_dial_empty, digit)) },
            confirmButton = {
                Button(onClick = { viewModel.confirmAssignSpeedDial(digit) }) {
                    Text(stringResource(R.string.keypad_assign_speed_dial))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissSpeedDialPrompt() }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeypadKey(
    digit: Char,
    subLabel: String,
    speedDialInitials: String?,
    showSubLabel: Boolean,
    digitSizeSp: Int,
    keyHeight: Dp,
    keyShape: KeypadKeyShape,
    onFirstDownHaptic: () -> Unit,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val desc = stringResource(R.string.keypad_digit_desc, digit.toString(), subLabel)
    val interactionSource = remember { MutableInteractionSource() }
    val interactionPressed by interactionSource.collectIsPressedAsState()
    var touchDownPressed by remember { mutableStateOf(false) }
    val pressed = touchDownPressed || interactionPressed

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = OneDialMotion.fastSnapSpring(),
        label = "key_scale"
    )
    val baseCorner = when (keyShape) {
        KeypadKeyShape.NONE -> 32.dp
        KeypadKeyShape.CIRCLE -> 36.dp
        KeypadKeyShape.ROUNDED_BOX -> 18.dp
    }
    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) 14.dp else baseCorner,
        animationSpec = OneDialMotion.fastSnapSpring(),
        label = "key_corner"
    )
    val shape = RoundedCornerShape(cornerRadius)
    val keyBg = when {
        pressed -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        keyShape == KeypadKeyShape.NONE -> Color.Transparent
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    Box(
        modifier = modifier
            .height(keyHeight)
            .padding(horizontal = 4.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .background(keyBg)
            .pointerInput(onFirstDownHaptic) {
                awaitPointerEventScope {
                    while (true) {
                        awaitFirstDown(requireUnconsumed = false)
                        touchDownPressed = true
                        onFirstDownHaptic()
                        waitForUpOrCancellation()
                        touchDownPressed = false
                    }
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onTap,
                onLongClick = onLongPress
            )
            .semantics { contentDescription = desc }
            .testTag("keypad_key_$digit"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = digit.toString(),
                style = DialpadDigitStyle.copy(fontSize = digitSizeSp.sp),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (showSubLabel && (speedDialInitials != null || subLabel.isNotBlank())) {
                Text(
                    text = speedDialInitials ?: subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (speedDialInitials != null) FontWeight.Bold else FontWeight.Normal,
                    color = if (speedDialInitials != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    letterSpacing = 1.sp
                )
            }
        }
    }
}

@Composable
private fun T9MatchRow(
    match: T9MatchResult,
    isFirst: Boolean,
    isLast: Boolean,
    highlightColor: Color,
    highlightStyle: T9HighlightStyle,
    onCall: () -> Unit,
    onSelectNumber: () -> Unit
) {
    val shape = groupedItemShape(isFirst, isLast, OneDialThemeTokens.colors.cardCornerRadius)
    val nameAnnotated = remember(match.contact.displayName, match.matchedNameRanges, highlightColor, highlightStyle) {
        buildHighlightedString(match.contact.displayName, match.matchedNameRanges, highlightColor, highlightStyle)
    }
    val numAnnotated = remember(match.contact.phoneNumber, match.matchedNumberRanges, highlightColor, highlightStyle) {
        buildHighlightedString(match.contact.phoneNumber, match.matchedNumberRanges, highlightColor, highlightStyle)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
        border = amoledHairlineBorder(),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelectNumber)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ContactAvatar(
                initials = match.contact.initials,
                colorIndex = match.contact.colorIndex,
                photoUri = match.contact.photoUri,
                size = 40.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = nameAnnotated,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = numAnnotated,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onCall) {
                Icon(
                    imageVector = OneDialIcons.vector(OneDialIcons.Call),
                    contentDescription = stringResource(R.string.action_call),
                    tint = highlightColor
                )
            }
        }
    }
}

private fun buildHighlightedString(
    text: String,
    ranges: List<IntRange>,
    highlightColor: Color,
    highlightStyle: T9HighlightStyle
): AnnotatedString {
    val span = when (highlightStyle) {
        T9HighlightStyle.ACCENT -> SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)
        T9HighlightStyle.BOLD -> SpanStyle(fontWeight = FontWeight.ExtraBold)
        T9HighlightStyle.UNDERLINE -> SpanStyle(
            color = highlightColor,
            fontWeight = FontWeight.SemiBold,
            textDecoration = TextDecoration.Underline
        )
    }
    return buildAnnotatedString {
        append(text)
        ranges.forEach { range ->
            val start = range.first.coerceIn(0, text.length)
            val end = (range.last + 1).coerceIn(start, text.length)
            if (start < end) {
                addStyle(style = span, start = start, end = end)
            }
        }
    }
}
