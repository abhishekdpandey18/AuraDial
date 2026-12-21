package com.example.feature.recents

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import com.example.core.ui.OneDialMotion
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.layout.LazyLayoutCacheWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.BlockMatchType
import com.example.core.domain.CallLogDateSection
import com.example.core.domain.CallLogGroupItem
import com.example.core.domain.CallLogGrouper
import com.example.core.domain.CallLogModel
import com.example.core.domain.CallTypeCompat
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.HeaderCollapseMode
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.RecentsAvatarStyle
import com.example.core.domain.RecentsFilter
import com.example.core.domain.RecentsTapAction
import com.example.core.domain.RowDensity
import com.example.core.domain.RowGroupPosition
import com.example.core.domain.SwipeAction
import com.example.core.domain.UserPreferences
import com.example.core.telecom.CallbackReminderScheduler
import com.example.core.ui.AnimatedEmptyState
import com.example.core.ui.ConnectedButtonGroup
import com.example.core.ui.ConnectedButtonOption
import com.example.core.ui.ContactAvatar
import com.example.core.ui.EmptyPermissionStateCard
import com.example.core.ui.OneDialHaptics
import com.example.core.ui.OneDialIcons
import com.example.core.ui.OneDialOverflowMenu
import com.example.core.ui.ShimmerSkeletonRow
import com.example.core.ui.SwipeableOneUiRow
import com.example.core.ui.amoledHairlineBorder
import com.example.core.ui.isAnimatorScaleEnabled
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.groupedItemShape
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentSetOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableSet
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class RecentsUiState(
    val sections: ImmutableList<CallLogDateSection> = persistentListOf(),
    val selectedFilter: RecentsFilter = RecentsFilter.ALL,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val expandedGroupId: String? = null,
    val selectedGroupIds: ImmutableSet<String> = persistentSetOf(),
    val missedCount: Int = 0,
    val hasAnyLogs: Boolean = false,
    val hasPermission: Boolean = false,
    val hasDualSim: Boolean = false,
    val isLoading: Boolean = true,
    val prefs: UserPreferences = UserPreferences(),
    val customization: DialerCustomizationState = DialerCustomizationState()
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class RecentsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val container: AppContainer
) : ViewModel() {

    private val searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_SEARCH).orEmpty())
    private val isSearchActive = MutableStateFlow(false)
    private val selectedFilter = MutableStateFlow(RecentsFilter.ALL)
    private val expandedGroupId = MutableStateFlow<String?>(null)
    private val selectedGroupIds = MutableStateFlow<Set<String>>(emptySet())
    private val pendingDeletedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val permissionGranted = MutableStateFlow(container.systemSyncer.hasCallLogPermission())
    private val hasDualSim = MutableStateFlow(false)
    private val allLogsSnapshot = MutableStateFlow<List<CallLogModel>>(emptyList())

    init {
        refreshSims()
    }

    private val debouncedQueryFlow = searchQuery
        .debounce { q -> if (q.isEmpty()) 0L else 200L }
        .flatMapLatest { q -> flowOf(q.trim().lowercase()) }

    val uiState: StateFlow<RecentsUiState> = combine(
        container.callLogRepository.callLogsFlow,
        debouncedQueryFlow,
        selectedFilter,
        expandedGroupId,
        pendingDeletedIds,
        container.customizationRepository.stateFlow,
        isSearchActive,
        permissionGranted,
        selectedGroupIds,
        hasDualSim
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allLogs = values[0] as List<CallLogModel>
        val query = values[1] as String
        val filter = values[2] as RecentsFilter
        val expanded = values[3] as String?
        @Suppress("UNCHECKED_CAST")
        val hiddenIds = values[4] as Set<Long>
        val cust = values[5] as DialerCustomizationState
        val searching = values[6] as Boolean
        val hasPerm = values[7] as Boolean
        @Suppress("UNCHECKED_CAST")
        val selected = values[8] as Set<String>
        val dualSim = values[9] as Boolean

        val visibleLogs = allLogs.filterNot { it.callId in hiddenIds }
        allLogsSnapshot.value = visibleLogs

        val missedTotal = visibleLogs.count {
            it.callType == CallTypeCompat.MISSED || it.callType == CallTypeCompat.REJECTED
        }

        val filtered = visibleLogs.filter { log ->
            val matchesFilter = when (filter) {
                RecentsFilter.ALL -> true
                RecentsFilter.MISSED -> log.callType == CallTypeCompat.MISSED || log.callType == CallTypeCompat.REJECTED
                RecentsFilter.INCOMING -> log.callType == CallTypeCompat.INCOMING
                RecentsFilter.OUTGOING -> log.callType == CallTypeCompat.OUTGOING
                RecentsFilter.WITH_NOTES -> log.hasNote
                RecentsFilter.BLOCKED -> log.callType == CallTypeCompat.BLOCKED
                RecentsFilter.SIM_1 -> log.simSlotIndex == 0
                RecentsFilter.SIM_2 -> log.simSlotIndex == 1
            }
            val matchesQuery = query.isEmpty() ||
                log.displayName.lowercase().contains(query) ||
                log.number.lowercase().contains(query) ||
                log.notePreview.orEmpty().lowercase().contains(query)
            matchesFilter && matchesQuery
        }

        val sections = CallLogGrouper.groupByDateAndConsecutive(
            calls = filtered,
            groupConsecutive = cust.groupConsecutiveCalls,
            todayLabel = "Today",
            yesterdayLabel = "Yesterday",
            timeFormatMode = cust.recentsTimeFormat,
            thisWeekLabel = "This Week",
            earlierLabel = "Earlier"
        ).toImmutableList()

        RecentsUiState(
            sections = sections,
            selectedFilter = filter,
            searchQuery = searchQuery.value,
            isSearchActive = searching,
            expandedGroupId = expanded,
            selectedGroupIds = selected.toImmutableSet(),
            missedCount = missedTotal,
            hasAnyLogs = visibleLogs.isNotEmpty(),
            hasPermission = hasPerm,
            hasDualSim = dualSim,
            isLoading = false,
            prefs = UserPreferences(
                themeMode = cust.themeMode,
                useDynamicColor = cust.useDynamicColor,
                swipeRightAction = cust.swipeRightAction,
                swipeLeftAction = cust.swipeLeftAction,
                hapticFeedbackEnabled = cust.swipeHapticTick,
                dtmfTonesEnabled = cust.dtmfTonesEnabled,
                groupConsecutiveCalls = cust.groupConsecutiveCalls,
                confirmBeforeSwipeCall = cust.confirmBeforeSwipeCall,
                defaultSimPreference = cust.defaultSimPreference,
                sampleDataEnabled = cust.sampleDataEnabled
            ),
            customization = cust
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = RecentsUiState(isLoading = true)
    )

    fun refreshSims() {
        viewModelScope.launch {
            hasDualSim.value = container.dualSimManager.getActiveSims().size >= 2
        }
    }

    fun refreshPermissionState() {
        val granted = container.systemSyncer.hasCallLogPermission()
        permissionGranted.value = granted
        refreshSims()
        if (granted) {
            viewModelScope.launch {
                container.callLogRepository.syncSystemCallLogs()
            }
        }
    }

    fun selectFilter(filter: RecentsFilter) {
        selectedFilter.value = filter
        expandedGroupId.value = null
    }

    fun toggleSearch(active: Boolean) {
        isSearchActive.value = active
        if (!active) updateSearchQuery("")
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
        savedStateHandle[KEY_SEARCH] = query
    }

    fun toggleExpand(groupId: String) {
        expandedGroupId.value = if (expandedGroupId.value == groupId) null else groupId
    }

    fun toggleSelect(groupId: String) {
        val current = selectedGroupIds.value
        selectedGroupIds.value = if (groupId in current) current - groupId else current + groupId
    }

    fun clearSelection() {
        selectedGroupIds.value = emptySet()
    }

    fun selectedItems(): List<CallLogGroupItem> {
        val ids = selectedGroupIds.value
        if (ids.isEmpty()) return emptyList()
        return uiState.value.sections.flatMap { it.items }.filter { it.groupId in ids }
    }

    fun historyForNumber(rawNumber: String): List<CallLogModel> {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        return allLogsSnapshot.value
            .filter {
                (normalized.isNotEmpty() && it.normalizedNumber == normalized) || it.number == rawNumber
            }
            .sortedByDescending { it.timestampUtcMillis }
    }

    fun stageDelete(callIds: List<Long>) {
        pendingDeletedIds.value = pendingDeletedIds.value + callIds
        expandedGroupId.value = null
    }

    fun undoDelete(callIds: List<Long>) {
        pendingDeletedIds.value = pendingDeletedIds.value - callIds.toSet()
    }

    fun commitDelete(callIds: List<Long>) {
        viewModelScope.launch {
            container.callLogRepository.deleteEntries(callIds)
            pendingDeletedIds.value = pendingDeletedIds.value - callIds.toSet()
        }
    }

    fun blockNumber(number: String, label: String?) {
        viewModelScope.launch {
            container.powerToolsRepository.addBlockRule(
                pattern = number,
                matchType = BlockMatchType.EXACT,
                label = label ?: "Blocked from Recents"
            )
        }
    }

    fun blockBatch(items: List<CallLogGroupItem>) {
        viewModelScope.launch {
            items.distinctBy { it.primaryCall.normalizedNumber.ifEmpty { it.primaryCall.number } }.forEach { item ->
                container.powerToolsRepository.addBlockRule(
                    pattern = item.primaryCall.number,
                    matchType = BlockMatchType.EXACT,
                    label = item.primaryCall.displayName
                )
            }
        }
    }

    /**
     * Deep swipe right (>65%): calls via Secondary SIM when available, otherwise falls back to WhatsApp.
     */
    fun executeDeepRightAction(number: String) {
        viewModelScope.launch {
            val sims = container.dualSimManager.getActiveSims()
            val secondaryHandle = sims.getOrNull(1)?.phoneAccountHandle
            if (secondaryHandle != null) {
                if (uiState.value.customization.perContactSimMemory) {
                    container.customizationRepository.rememberSimForContact(number, 1)
                }
                container.dialerController.placeCall(number, secondaryHandle)
            } else {
                container.dialerController.openWhatsApp(number)
            }
        }
    }

    fun executeAction(action: SwipeAction, number: String, onOpenNote: (String) -> Unit) {
        val cust = uiState.value.customization
        when (action) {
            SwipeAction.CALL -> viewModelScope.launch {
                val sims = container.dualSimManager.getActiveSims()
                val remembered = if (cust.perContactSimMemory && sims.size >= 2) {
                    container.customizationRepository.getRememberedSim(number)
                } else null
                val handle = remembered?.let { sims.getOrNull(it)?.phoneAccountHandle }
                container.dialerController.placeCall(number, handle)
            }
            SwipeAction.SIM_1_CALL -> viewModelScope.launch {
                if (cust.perContactSimMemory) container.customizationRepository.rememberSimForContact(number, 0)
                val handle = container.dualSimManager.getActiveSims().getOrNull(0)?.phoneAccountHandle
                container.dialerController.placeCall(number, handle)
            }
            SwipeAction.SIM_2_CALL -> viewModelScope.launch {
                if (cust.perContactSimMemory) container.customizationRepository.rememberSimForContact(number, 1)
                val handle = container.dualSimManager.getActiveSims().getOrNull(1)?.phoneAccountHandle
                container.dialerController.placeCall(number, handle)
            }
            SwipeAction.MESSAGE -> container.dialerController.sendSms(number)
            SwipeAction.WHATSAPP -> container.dialerController.openWhatsApp(number)
            SwipeAction.CALL_NOTE -> onOpenNote(number)
            SwipeAction.DISABLED -> Unit
        }
    }

    companion object {
        private const val KEY_SEARCH = "recents_search"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecentsScreen(
    viewModel: RecentsViewModel,
    scrollToTopTrigger: Int = 0,
    onClearMissedBadge: () -> Unit = {},
    onRequestPermissions: () -> Unit,
    onShowUndoSnackbar: (message: String, actionLabel: String, onUndo: () -> Unit, onCommit: () -> Unit) -> Unit,
    onShowSnackbar: (String) -> Unit,
    onOpenNoteForNumber: (number: String, displayName: String) -> Unit,
    onOpenInsights: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenBlocklist: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val extended = OneDialThemeTokens.colors
    val animateMotion = remember(context) { isAnimatorScaleEnabled(context) }

    val cacheWindow = remember { LazyLayoutCacheWindow(aheadFraction = 0.7f) }
    val listState = rememberLazyListState(cacheWindow = cacheWindow)

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) {
            listState.animateScrollToItem(0)
        }
    }

    val showCompactTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120 }
    }
    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 4 }
    }
    val headerCollapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 160f).coerceIn(0f, 1f)
        }
    }

    val inMultiSelect = state.selectedGroupIds.isNotEmpty()
    var swipeConfirmTarget by remember { mutableStateOf<Pair<SwipeAction, CallLogGroupItem>?>(null) }
    var historyTarget by remember { mutableStateOf<CallLogGroupItem?>(null) }
    var remindTarget by remember { mutableStateOf<CallLogGroupItem?>(null) }

    val deletedMsg = stringResource(R.string.recents_deleted_snackbar)
    val batchDeletedTemplate = stringResource(R.string.recents_batch_deleted_snackbar)
    val batchBlockedTemplate = stringResource(R.string.recents_batch_blocked)
    val undoLabel = stringResource(R.string.action_undo)
    val blockedToastTemplate = stringResource(R.string.recents_blocked_toast)
    val copiedMsg = stringResource(R.string.keypad_copied)
    val reminderTemplate = stringResource(R.string.postcall_reminder_set)
    val deepLabel = stringResource(if (state.hasDualSim) R.string.recents_deep_sim2 else R.string.recents_deep_whatsapp)
    val deepIconRes = if (state.hasDualSim) OneDialIcons.SimCard else OneDialIcons.Chat
    val deepColor = if (state.hasDualSim) extended.messageBlue else extended.whatsappGreen

    val filterOptions = listOf(
        ConnectedButtonOption(RecentsFilter.ALL, stringResource(R.string.recents_filter_all), "recents_filter_all"),
        ConnectedButtonOption(RecentsFilter.MISSED, stringResource(R.string.recents_filter_missed), "recents_filter_missed"),
        ConnectedButtonOption(RecentsFilter.INCOMING, stringResource(R.string.recents_filter_incoming), "recents_filter_incoming"),
        ConnectedButtonOption(RecentsFilter.OUTGOING, stringResource(R.string.recents_filter_outgoing), "recents_filter_outgoing"),
        ConnectedButtonOption(RecentsFilter.WITH_NOTES, stringResource(R.string.recents_filter_notes), "recents_filter_notes"),
        ConnectedButtonOption(RecentsFilter.BLOCKED, stringResource(R.string.recents_filter_blocked), "recents_filter_blocked"),
        ConnectedButtonOption(
            RecentsFilter.SIM_1,
            state.customization.sim1Label.ifBlank { stringResource(R.string.recents_filter_sim1) },
            "recents_filter_sim1"
        ),
        ConnectedButtonOption(
            RecentsFilter.SIM_2,
            state.customization.sim2Label.ifBlank { stringResource(R.string.recents_filter_sim2) },
            "recents_filter_sim2"
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact pinned top bar (switches cleanly to multi-select header)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = if (inMultiSelect) 8.dp else 20.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (inMultiSelect) {
                    IconButton(onClick = viewModel::clearSelection) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Close),
                            contentDescription = stringResource(R.string.action_close)
                        )
                    }
                    Text(
                        text = stringResource(R.string.recents_batch_selected, state.selectedGroupIds.size),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Text(
                        text = if (showCompactTitle) stringResource(R.string.recents_title) else "",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = { viewModel.toggleSearch(!state.isSearchActive) },
                        modifier = Modifier.testTag("recents_search_toggle")
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(if (state.isSearchActive) OneDialIcons.Close else OneDialIcons.Search),
                            contentDescription = stringResource(R.string.action_search)
                        )
                    }
                    OneDialOverflowMenu(
                        onOpenInsights = onOpenInsights,
                        onOpenNotes = onOpenNotes,
                        onOpenBlocklist = onOpenBlocklist,
                        onOpenSpeedDial = onOpenSpeedDial,
                        onOpenSettings = onOpenSettings
                    )
                }
            }

            AnimatedVisibility(visible = state.isSearchActive && !inMultiSelect) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text(stringResource(R.string.recents_search_hint_extended)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Search), contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(
                                    imageVector = OneDialIcons.vector(OneDialIcons.Close),
                                    contentDescription = stringResource(R.string.action_clear)
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("recents_search_input")
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(bottom = if (inMultiSelect) 112.dp else 96.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                val headerMode = state.customization.headerCollapseMode
                if (headerMode != HeaderCollapseMode.OFF && !inMultiSelect) {
                    item(key = "oneui_header", contentType = "header") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    alpha = 1f - headerCollapseFraction * 0.85f
                                    val s = 1f - headerCollapseFraction * 0.08f
                                    scaleX = s
                                    scaleY = s
                                    translationY = -headerCollapseFraction * 24f
                                }
                                .padding(
                                    horizontal = 24.dp,
                                    vertical = if (headerMode == HeaderCollapseMode.COMPACT) 10.dp else 20.dp
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stringResource(R.string.recents_title),
                                style = if (headerMode == HeaderCollapseMode.COMPACT) {
                                    MaterialTheme.typography.headlineMedium
                                } else {
                                    MaterialTheme.typography.displaySmall
                                },
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.missedCount > 0) {
                                    pluralStringResource(R.plurals.recents_missed_subtitle, state.missedCount, state.missedCount)
                                } else {
                                    stringResource(R.string.recents_all_caught_up)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (state.missedCount > 0) extended.missedRed else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Connected M3 Expressive 8-filter strip
                if (!inMultiSelect) {
                    item(key = "filters", contentType = "filters") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                        ) {
                            item(key = "connected_filter_group") {
                                ConnectedButtonGroup(
                                    options = filterOptions,
                                    selected = state.selectedFilter,
                                    onSelect = { filter ->
                                        OneDialHaptics.tick(haptic, state.customization.swipeHapticTick)
                                        viewModel.selectFilter(filter)
                                    }
                                )
                            }
                        }
                    }
                }

                when {
                    state.isLoading -> {
                        itemsIndexed(
                            items = List(6) { it },
                            key = { _, i -> "skeleton_$i" },
                            contentType = { _, _ -> "skeleton" }
                        ) { index, _ ->
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp)) {
                                ShimmerSkeletonRow(
                                    isFirst = index == 0,
                                    isLast = index == 5,
                                    animate = animateMotion && !listState.isScrollInProgress
                                )
                            }
                        }
                    }
                    !state.hasAnyLogs -> {
                        item(key = "empty_state", contentType = "empty") {
                            EmptyPermissionStateCard(
                                iconRes = OneDialIcons.History,
                                title = stringResource(R.string.recents_empty_title),
                                subtitle = stringResource(R.string.recents_empty_subtitle),
                                showPermissionButton = !state.hasPermission,
                                onGrantPermission = onRequestPermissions
                            )
                        }
                    }
                    state.sections.isEmpty() -> {
                        item(key = "empty_filtered", contentType = "empty") {
                            AnimatedEmptyState(
                                iconRes = OneDialIcons.History,
                                title = stringResource(
                                    R.string.recents_empty_filter,
                                    state.selectedFilter.name.lowercase().replace('_', ' ')
                                ),
                                ctaLabel = if (state.selectedFilter != RecentsFilter.ALL) {
                                    stringResource(R.string.recents_clear_filter)
                                } else null,
                                onCtaClick = if (state.selectedFilter != RecentsFilter.ALL) {
                                    { viewModel.selectFilter(RecentsFilter.ALL) }
                                } else null
                            )
                        }
                    }
                    else -> {
                        state.sections.forEach { section ->
                            item(key = section.headerKey, contentType = "date_header") {
                                Text(
                                    text = section.headerLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 6.dp)
                                        .semantics { heading() }
                                )
                            }

                            itemsIndexed(
                                items = section.items,
                                key = { _, item -> item.groupId },
                                contentType = { _, _ -> "call_row" }
                            ) { _, item ->
                                val isFirst = item.position == RowGroupPosition.TOP || item.position == RowGroupPosition.SINGLE
                                val isLast = item.position == RowGroupPosition.BOTTOM || item.position == RowGroupPosition.SINGLE
                                val shape = groupedItemShape(isFirst, isLast, extended.cardCornerRadius)
                                val isExpanded = !inMultiSelect && state.expandedGroupId == item.groupId
                                val isSelected = item.groupId in state.selectedGroupIds
                                val rowBg = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }

                                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp)) {
                                    SwipeableOneUiRow(
                                        rightAction = if (inMultiSelect) SwipeAction.DISABLED else state.customization.swipeRightAction,
                                        leftAction = if (inMultiSelect) SwipeAction.DISABLED else state.customization.swipeLeftAction,
                                        hapticsEnabled = state.customization.swipeHapticTick,
                                        triggerFraction = state.customization.swipeTriggerPercent / 100f,
                                        shape = shape,
                                        containerColor = rowBg,
                                        haptic = haptic,
                                        onRightAction = {
                                            val action = state.customization.swipeRightAction
                                            if (state.customization.confirmBeforeSwipeCall && isCallAction(action)) {
                                                swipeConfirmTarget = action to item
                                            } else {
                                                viewModel.executeAction(action, item.primaryCall.number) { num ->
                                                    onOpenNoteForNumber(num, item.primaryCall.displayName)
                                                }
                                            }
                                        },
                                        onDeepRightAction = if (inMultiSelect) null else {
                                            { viewModel.executeDeepRightAction(item.primaryCall.number) }
                                        },
                                        deepRightLabel = deepLabel,
                                        deepRightColor = deepColor,
                                        deepRightIconRes = deepIconRes,
                                        onLeftAction = {
                                            val action = state.customization.swipeLeftAction
                                            if (state.customization.confirmBeforeSwipeCall && isCallAction(action)) {
                                                swipeConfirmTarget = action to item
                                            } else {
                                                viewModel.executeAction(action, item.primaryCall.number) { num ->
                                                    onOpenNoteForNumber(num, item.primaryCall.displayName)
                                                }
                                            }
                                        },
                                        onAddNoteAccessibilityAction = {
                                            onOpenNoteForNumber(item.primaryCall.number, item.primaryCall.displayName)
                                        }
                                    ) {
                                        RecentsRowContent(
                                            item = item,
                                            density = state.customization.recentsDensity,
                                            avatarStyle = state.customization.recentsAvatarStyle,
                                            showDurationAndSim = state.customization.showCallDurationAndSim,
                                            isExpanded = isExpanded,
                                            isSelected = isSelected,
                                            inMultiSelect = inMultiSelect,
                                            haptic = haptic,
                                            hapticsEnabled = state.customization.swipeHapticTick,
                                            onRowClick = {
                                                if (inMultiSelect) {
                                                    viewModel.toggleSelect(item.groupId)
                                                } else {
                                                    when (state.customization.recentsTapAction) {
                                                        RecentsTapAction.EXPAND_ACTIONS -> viewModel.toggleExpand(item.groupId)
                                                        RecentsTapAction.CALL_IMMEDIATELY -> viewModel.executeAction(SwipeAction.CALL, item.primaryCall.number) {}
                                                        RecentsTapAction.OPEN_DETAILS -> historyTarget = item
                                                    }
                                                }
                                            },
                                            onRowLongClick = {
                                                OneDialHaptics.confirm(haptic, state.customization.swipeHapticTick)
                                                viewModel.toggleSelect(item.groupId)
                                            },
                                            onCopyNumber = {
                                                copyToClipboard(context, item.primaryCall.number)
                                                onShowSnackbar(copiedMsg)
                                            },
                                            onCall = { viewModel.executeAction(SwipeAction.CALL, item.primaryCall.number) {} },
                                            onMessage = { viewModel.executeAction(SwipeAction.MESSAGE, item.primaryCall.number) {} },
                                            onWhatsApp = { viewModel.executeAction(SwipeAction.WHATSAPP, item.primaryCall.number) {} },
                                            onNote = { onOpenNoteForNumber(item.primaryCall.number, item.primaryCall.displayName) },
                                            onRemind = { remindTarget = item },
                                            onTimeline = { historyTarget = item },
                                            onBlock = {
                                                viewModel.blockNumber(item.primaryCall.number, item.primaryCall.displayName)
                                                onShowSnackbar(blockedToastTemplate.format(item.primaryCall.displayName))
                                            },
                                            onDelete = {
                                                viewModel.stageDelete(item.callIds)
                                                onShowUndoSnackbar(
                                                    deletedMsg,
                                                    undoLabel,
                                                    { viewModel.undoDelete(item.callIds) },
                                                    { viewModel.commitDelete(item.callIds) }
                                                )
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Scroll-to-top FAB
        AnimatedVisibility(
            visible = showScrollTop && !inMultiSelect,
            enter = fadeIn(animationSpec = OneDialMotion.tabTween()),
            exit = fadeOut(animationSpec = OneDialMotion.tabTween()),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp)
        ) {
            SmallFloatingActionButton(
                onClick = { scope.launch { listState.animateScrollToItem(0) } },
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Icon(
                    imageVector = OneDialIcons.vector(OneDialIcons.KeyboardArrowUp),
                    contentDescription = stringResource(R.string.action_scroll_to_top)
                )
            }
        }

        // Floating multi-select batch toolbar
        AnimatedVisibility(
            visible = inMultiSelect,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.inverseSurface,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            val items = viewModel.selectedItems()
                            val ids = items.flatMap { it.callIds }
                            viewModel.clearSelection()
                            if (ids.isNotEmpty()) {
                                viewModel.stageDelete(ids)
                                onShowUndoSnackbar(
                                    batchDeletedTemplate.format(items.size),
                                    undoLabel,
                                    { viewModel.undoDelete(ids) },
                                    { viewModel.commitDelete(ids) }
                                )
                            }
                        },
                        modifier = Modifier.testTag("recents_batch_delete_button")
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.DeleteOutline),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.action_delete),
                            color = MaterialTheme.colorScheme.inverseOnSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            val items = viewModel.selectedItems()
                            viewModel.clearSelection()
                            if (items.isNotEmpty()) {
                                viewModel.blockBatch(items)
                                onShowSnackbar(batchBlockedTemplate.format(items.size))
                            }
                        },
                        modifier = Modifier.testTag("recents_batch_block_button")
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Block),
                            contentDescription = null,
                            tint = extended.missedRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            stringResource(R.string.action_block),
                            color = extended.missedRed
                        )
                    }
                }
            }
        }
    }

    historyTarget?.let { target ->
        val entries = remember(target.primaryCall.number, state.sections) {
            viewModel.historyForNumber(target.primaryCall.number)
        }
        CallHistorySheet(
            displayName = target.primaryCall.displayName,
            phoneNumber = target.primaryCall.number,
            initials = target.initials,
            colorIndex = target.colorIndex,
            photoUri = target.primaryCall.photoUri,
            entries = entries,
            onCall = {
                historyTarget = null
                viewModel.executeAction(SwipeAction.CALL, target.primaryCall.number) {}
            },
            onDismiss = { historyTarget = null }
        )
    }

    remindTarget?.let { target ->
        QuickReminderDialog(
            callerName = target.primaryCall.displayName,
            onDismiss = { remindTarget = null },
            onSelectMinutes = { minutes ->
                CallbackReminderScheduler.schedule(
                    context = context,
                    displayName = target.primaryCall.displayName,
                    number = target.primaryCall.number,
                    delayMinutes = minutes
                )
                remindTarget = null
                onShowSnackbar(reminderTemplate.format(minutes))
            }
        )
    }

    swipeConfirmTarget?.let { (action, item) ->
        AlertDialog(
            onDismissRequest = { swipeConfirmTarget = null },
            title = { Text(stringResource(R.string.recents_swipe_confirm_title)) },
            text = { Text(stringResource(R.string.recents_swipe_confirm_body, item.primaryCall.displayName)) },
            confirmButton = {
                Button(onClick = {
                    swipeConfirmTarget = null
                    viewModel.executeAction(action, item.primaryCall.number) { num ->
                        onOpenNoteForNumber(num, item.primaryCall.displayName)
                    }
                }) {
                    Text(stringResource(R.string.action_call))
                }
            },
            dismissButton = {
                TextButton(onClick = { swipeConfirmTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentsRowContent(
    item: CallLogGroupItem,
    density: RowDensity,
    avatarStyle: RecentsAvatarStyle,
    showDurationAndSim: Boolean,
    isExpanded: Boolean,
    isSelected: Boolean,
    inMultiSelect: Boolean,
    haptic: HapticFeedback,
    hapticsEnabled: Boolean,
    onRowClick: () -> Unit,
    onRowLongClick: () -> Unit,
    onCopyNumber: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onWhatsApp: () -> Unit,
    onNote: () -> Unit,
    onRemind: () -> Unit,
    onTimeline: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    val extended = OneDialThemeTokens.colors
    val call = item.primaryCall
    val titleColor = if (item.isMissedOrRejected) extended.missedRed else MaterialTheme.colorScheme.onSurface
    val displayTitle = if (item.count > 1) {
        stringResource(R.string.recents_call_count, call.displayName, item.count)
    } else {
        call.displayName.ifBlank { stringResource(R.string.recents_unknown_caller) }
    }
    val isUnknownCaller = call.displayName.isBlank() || call.displayName == call.number
    val rowVerticalPadding = when (density) {
        RowDensity.COMPACT -> 8.dp
        RowDensity.DEFAULT -> 12.dp
        RowDensity.COMFORTABLE -> 16.dp
    }
    val avatarSize = when (density) {
        RowDensity.COMPACT -> 38.dp
        RowDensity.DEFAULT -> 44.dp
        RowDensity.COMFORTABLE -> 48.dp
    }

    val typeIconRes: Int
    val typeTint: Color
    when (call.callType) {
        CallTypeCompat.OUTGOING -> {
            typeIconRes = OneDialIcons.CallMade
            typeTint = extended.callGreen
        }
        CallTypeCompat.MISSED, CallTypeCompat.REJECTED -> {
            typeIconRes = OneDialIcons.CallMissed
            typeTint = extended.missedRed
        }
        CallTypeCompat.BLOCKED -> {
            typeIconRes = OneDialIcons.Block
            typeTint = extended.missedRed
        }
        else -> {
            typeIconRes = OneDialIcons.CallReceived
            typeTint = extended.messageBlue
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = OneDialMotion.fluidSpatialSpring())
            .combinedClickable(
                onClick = onRowClick,
                onLongClick = onRowLongClick
            )
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = 16.dp, vertical = rowVerticalPadding)
            .testTag("recents_row_${call.callId}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (inMultiSelect) {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .then(
                            if (!isSelected) Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            } else if (avatarStyle != RecentsAvatarStyle.HIDDEN) {
                val avatarModifier = if (avatarStyle == RecentsAvatarStyle.SQUIRCLE) {
                    Modifier.clip(RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
                ContactAvatar(
                    initials = item.initials,
                    colorIndex = item.colorIndex,
                    photoUri = if (avatarStyle == RecentsAvatarStyle.INITIALS_ONLY) null else call.photoUri,
                    size = avatarSize,
                    modifier = avatarModifier
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(typeIconRes),
                        contentDescription = null,
                        tint = typeTint,
                        modifier = Modifier.size(14.dp)
                    )
                    if (showDurationAndSim) {
                        item.simBadge?.let { sim ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = sim,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = when {
                                call.durationSeconds > 0L -> item.formattedDuration
                                call.callType == CallTypeCompat.BLOCKED -> stringResource(R.string.recents_type_blocked)
                                else -> stringResource(R.string.recents_duration_zero)
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (call.hasNote && item.notePreview.isNullOrBlank()) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.EditNote),
                            contentDescription = stringResource(R.string.recents_note_badge),
                            tint = extended.noteAmber,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
                item.notePreview?.takeIf { it.isNotBlank() }?.let { note ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.EditNote),
                            contentDescription = null,
                            tint = extended.noteAmber,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = note,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.noteAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isUnknownCaller && !inMultiSelect && call.number.isNotBlank()) {
                IconButton(
                    onClick = {
                        OneDialHaptics.tick(haptic, hapticsEnabled)
                        onCopyNumber()
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.ContentCopy),
                        contentDescription = stringResource(R.string.action_copy),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = item.formattedTime,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!inMultiSelect) {
                IconButton(onClick = onCall) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Call),
                        contentDescription = stringResource(R.string.action_call),
                        tint = extended.callGreen,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        if (isExpanded) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ExpandedRowAction(OneDialIcons.Call, stringResource(R.string.action_call), extended.callGreen, onCall)
                ExpandedRowAction(OneDialIcons.Chat, stringResource(R.string.action_message), extended.messageBlue, onMessage)
                ExpandedRowAction(OneDialIcons.Chat, stringResource(R.string.action_whatsapp), extended.whatsappGreen, onWhatsApp)
                ExpandedRowAction(OneDialIcons.EditNote, stringResource(R.string.action_add_note), extended.noteAmber, onNote)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ExpandedRowAction(OneDialIcons.Alarm, stringResource(R.string.recents_remind), MaterialTheme.colorScheme.primary, onRemind)
                ExpandedRowAction(OneDialIcons.History, stringResource(R.string.recents_timeline), MaterialTheme.colorScheme.onSurface, onTimeline)
                ExpandedRowAction(OneDialIcons.Block, stringResource(R.string.action_block), extended.missedRed, onBlock)
                ExpandedRowAction(OneDialIcons.DeleteOutline, stringResource(R.string.action_delete), MaterialTheme.colorScheme.onSurfaceVariant, onDelete)
            }
        }
    }
}

@Composable
private fun ExpandedRowAction(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = OneDialIcons.vector(iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickReminderDialog(
    callerName: String,
    onDismiss: () -> Unit,
    onSelectMinutes: (Int) -> Unit
) {
    var customInput by remember { mutableStateOf("30") }
    val parsed = customInput.toIntOrNull()?.takeIf { it in 1..1440 }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recents_remind_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = callerName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSelectMinutes(15) },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.postcall_remind_15m), maxLines = 1) }
                    OutlinedButton(
                        onClick = { onSelectMinutes(60) },
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text(stringResource(R.string.postcall_remind_1h), maxLines = 1) }
                }
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it.filter(Char::isDigit).take(4) },
                    label = { Text(stringResource(R.string.postcall_custom_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { parsed?.let(onSelectMinutes) },
                enabled = parsed != null
            ) {
                Text(stringResource(R.string.action_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

private fun isCallAction(action: SwipeAction): Boolean {
    return action == SwipeAction.CALL || action == SwipeAction.SIM_1_CALL || action == SwipeAction.SIM_2_CALL
}

private fun copyToClipboard(context: Context, text: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("phone", text))
}
