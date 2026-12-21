package com.example.feature.contacts

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.ContactCallThemeModel
import com.example.core.domain.ContactModel
import com.example.core.domain.ContactSortOrder
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.FastScrollerPosition
import com.example.core.domain.FavoritesLayout
import com.example.core.domain.HeaderCollapseMode
import com.example.core.domain.SwipeAction
import com.example.core.domain.UserPreferences
import com.example.core.ui.ContactAvatar
import com.example.core.ui.EmptyPermissionStateCard
import com.example.core.ui.OneDialIcons
import com.example.core.ui.OneDialOverflowMenu
import com.example.core.ui.SwipeableOneUiRow
import com.example.core.ui.amoledHairlineBorder
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.groupedItemShape
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class ContactSection(
    val letter: String,
    val contacts: List<ContactModel>
)

@Immutable
data class ContactsUiState(
    val totalCount: Int = 0,
    val favorites: List<ContactModel> = emptyList(),
    val emergencyContacts: List<ContactModel> = emptyList(),
    val duplicates: List<Pair<String, List<ContactModel>>> = emptyList(),
    val sections: List<ContactSection> = emptyList(),
    val sectionIndexMap: Map<String, Int> = emptyMap(),
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val hasPermission: Boolean = false,
    val prefs: UserPreferences = UserPreferences(),
    val customization: DialerCustomizationState = DialerCustomizationState()
)

@OptIn(FlowPreview::class)
class ContactsViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val container: AppContainer
) : ViewModel() {

    private val searchQuery = MutableStateFlow(savedStateHandle.get<String>(KEY_SEARCH).orEmpty())
    private val isSearchActive = MutableStateFlow(false)
    private val permissionGranted = MutableStateFlow(container.systemSyncer.hasContactsPermission())

    val uiState: StateFlow<ContactsUiState> = combine(
        container.contactsRepository.contactsFlow,
        searchQuery.debounce { q -> if (q.isEmpty()) 0L else 180L },
        container.customizationRepository.stateFlow,
        isSearchActive,
        permissionGranted
    ) { contacts, rawQuery, cust, searching, hasPerm ->
        val query = rawQuery.trim().lowercase()
        val filtered = if (query.isEmpty()) {
            contacts
        } else {
            contacts.filter {
                it.displayName.lowercase().contains(query) ||
                    it.phoneNumber.lowercase().contains(query)
            }
        }
        val favorites = if (query.isEmpty()) {
            contacts.filter { it.isStarred }.sortedWith(
                compareBy<ContactModel> { it.favoriteOrder }.thenBy { it.displayName.lowercase() }
            )
        } else {
            emptyList()
        }
        val emergencyContacts = if (query.isEmpty() && cust.showIceBanner) {
            contacts.filter { it.isEmergency }
        } else {
            emptyList()
        }

        val duplicates = if (query.isEmpty()) {
            contacts
                .filter { it.normalizedNumber.isNotEmpty() }
                .groupBy { it.normalizedNumber }
                .filterValues { it.size > 1 }
                .entries
                .map { (norm, list) -> (list.firstOrNull()?.phoneNumber ?: norm) to list }
        } else {
            emptyList()
        }

        val sortedFiltered = when (cust.contactSortOrder) {
            ContactSortOrder.FIRST_NAME -> filtered.sortedBy { it.displayName.lowercase() }
            ContactSortOrder.LAST_NAME -> filtered.sortedBy {
                it.displayName.trim().substringAfterLast(' ').lowercase()
            }
        }

        val grouped = sortedFiltered
            .groupBy { contact ->
                val keySource = if (cust.contactSortOrder == ContactSortOrder.LAST_NAME) {
                    contact.displayName.trim().substringAfterLast(' ')
                } else {
                    contact.displayName.trim()
                }
                val ch = keySource.firstOrNull()?.uppercaseChar()
                if (ch != null && ch in 'A'..'Z') ch.toString() else "#"
            }
            .toSortedMap(compareBy { if (it == "#") "ZZZ" else it })
            .map { (letter, list) -> ContactSection(letter, list) }

        val indexMap = mutableMapOf<String, Int>()
        var cursor = if (cust.headerCollapseMode != HeaderCollapseMode.OFF) 1 else 0
        if (duplicates.isNotEmpty()) cursor += 1
        if (emergencyContacts.isNotEmpty()) cursor += 1
        if (favorites.isNotEmpty() && cust.favoritesLayout != FavoritesLayout.HIDDEN) cursor += 1
        grouped.forEach { section ->
            indexMap[section.letter] = cursor
            cursor += 1 + section.contacts.size
        }

        ContactsUiState(
            totalCount = contacts.size,
            favorites = favorites,
            emergencyContacts = emergencyContacts,
            duplicates = duplicates,
            sections = grouped,
            sectionIndexMap = indexMap,
            searchQuery = searchQuery.value,
            isSearchActive = searching,
            hasPermission = hasPerm,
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
        initialValue = ContactsUiState()
    )

    fun refreshPermissionState() {
        val granted = container.systemSyncer.hasContactsPermission()
        permissionGranted.value = granted
        if (granted) {
            viewModelScope.launch { container.contactsRepository.syncSystemContacts() }
        }
    }

    fun toggleSearch(active: Boolean) {
        isSearchActive.value = active
        if (!active) updateSearchQuery("")
    }

    fun updateSearchQuery(value: String) {
        searchQuery.value = value
        savedStateHandle[KEY_SEARCH] = value
    }

    fun toggleSortOrder() {
        viewModelScope.launch {
            val next = if (uiState.value.customization.contactSortOrder == ContactSortOrder.FIRST_NAME) {
                ContactSortOrder.LAST_NAME
            } else {
                ContactSortOrder.FIRST_NAME
            }
            container.customizationRepository.update { it.copy(contactSortOrder = next) }
        }
    }

    fun toggleFavorite(contact: ContactModel) {
        viewModelScope.launch {
            container.contactsRepository.setStarred(contact.contactId, !contact.isStarred)
        }
    }

    fun toggleEmergency(contact: ContactModel) {
        viewModelScope.launch {
            container.contactsRepository.setEmergency(contact.contactId, !contact.isEmergency)
        }
    }

    fun moveFavorite(index: Int, delta: Int) {
        val current = uiState.value.favorites.toMutableList()
        val target = index + delta
        if (index !in current.indices || target !in current.indices) return
        val moved = current.removeAt(index)
        current.add(target, moved)
        viewModelScope.launch {
            container.contactsRepository.reorderFavorites(current.map { it.contactId })
        }
    }

    fun addLocalContact(
        name: String,
        phone: String,
        label: String,
        eventLabel: String,
        isEmergency: Boolean,
        isWorkProfile: Boolean
    ) {
        viewModelScope.launch {
            container.contactsRepository.addLocalContact(
                name = name,
                phone = phone,
                label = label,
                eventLabel = eventLabel,
                isEmergency = isEmergency,
                isWorkProfile = isWorkProfile
            )
        }
    }

    fun editContact(contact: ContactModel) {
        if (!container.dialerController.openEditContact(contact.contactId, contact.lookupKey)) {
            container.dialerController.openCreateContact(contact.phoneNumber, contact.displayName)
        }
    }

    fun observeNotesFor(number: String) = container.powerToolsRepository.observeNotesForNumber(number)

    fun observeCallThemeFor(number: String): Flow<ContactCallThemeModel?> =
        container.customizationRepository.observeContactTheme(number)

    fun getPreferredSimFlow(number: String): Flow<Int?> = flow {
        emit(container.customizationRepository.getRememberedSim(number))
    }

    fun setPreferredSim(number: String, slotIndex: Int?) {
        viewModelScope.launch {
            if (slotIndex == null) {
                container.customizationRepository.clearRememberedSim(number)
            } else {
                container.customizationRepository.rememberSimForContact(number, slotIndex)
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
        private const val KEY_SEARCH = "contacts_search"
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ContactsScreen(
    viewModel: ContactsViewModel,
    scrollToTopTrigger: Int = 0,
    onRequestPermissions: () -> Unit,
    onOpenNoteForNumber: (number: String, displayName: String) -> Unit,
    onOpenInsights: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenBlocklist: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenContactCallScreen: (number: String, displayName: String) -> Unit = { _, _ -> }
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cacheWindow = remember { LazyLayoutCacheWindow(aheadFraction = 0.7f) }
    val listState = rememberLazyListState(cacheWindow = cacheWindow)
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val extended = OneDialThemeTokens.colors
    val primaryColor = MaterialTheme.colorScheme.primary

    LaunchedEffect(scrollToTopTrigger) {
        if (scrollToTopTrigger > 0) listState.animateScrollToItem(0)
    }

    var selectedContact by remember { mutableStateOf<ContactModel?>(null) }
    var qrContact by remember { mutableStateOf<ContactModel?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showDuplicatesDialog by remember { mutableStateOf(false) }
    var reorderFavoritesMode by remember { mutableStateOf(false) }
    var activeFastScrollLetter by remember { mutableStateOf<String?>(null) }
    var swipeConfirmTarget by remember { mutableStateOf<Pair<SwipeAction, ContactModel>?>(null) }

    val showCompactTitle by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120 }
    }
    val headerCollapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 160f).coerceIn(0f, 1f)
        }
    }
    val bubbleScale by animateFloatAsState(
        targetValue = if (activeFastScrollLetter != null) 1f else 0.75f,
        animationSpec = com.example.core.ui.OneDialMotion.fastSnapSpring(),
        label = "fast_scroll_bubble_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact pinned top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showCompactTitle) stringResource(R.string.contacts_title) else "",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("contacts_add_button")
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Add),
                        contentDescription = stringResource(R.string.contacts_new_contact_sheet)
                    )
                }
                IconButton(
                    onClick = { viewModel.toggleSearch(!state.isSearchActive) },
                    modifier = Modifier.testTag("contacts_search_toggle")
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

            AnimatedVisibility(visible = state.isSearchActive) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::updateSearchQuery,
                    placeholder = { Text(stringResource(R.string.contacts_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Search), contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(OneDialIcons.vector(OneDialIcons.Close), contentDescription = stringResource(R.string.action_clear))
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("contacts_search_input")
                )
            }

            Box(modifier = Modifier.weight(1f)) {
                val scrollerPos = state.customization.fastScrollerPosition
                val showScroller = state.sections.size >= 4 && scrollerPos != FastScrollerPosition.HIDDEN
                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(
                        start = if (showScroller && scrollerPos == FastScrollerPosition.LEFT) 28.dp else 0.dp,
                        end = if (showScroller && scrollerPos == FastScrollerPosition.RIGHT) 28.dp else 16.dp,
                        bottom = 96.dp
                    ),
                    modifier = Modifier.fillMaxSize()
                ) {
                    val headerMode = state.customization.headerCollapseMode
                    if (headerMode != HeaderCollapseMode.OFF) {
                        item(key = "contacts_header", contentType = "header") {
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
                                        start = 24.dp,
                                        top = if (headerMode == HeaderCollapseMode.COMPACT) 8.dp else 20.dp,
                                        bottom = if (headerMode == HeaderCollapseMode.COMPACT) 8.dp else 14.dp
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = stringResource(R.string.contacts_title),
                                    style = if (headerMode == HeaderCollapseMode.COMPACT) {
                                        MaterialTheme.typography.headlineMedium
                                    } else {
                                        MaterialTheme.typography.displaySmall
                                    },
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.contacts_count_subtitle,
                                            state.totalCount,
                                            state.totalCount
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val sortLabel = stringResource(
                                        if (state.customization.contactSortOrder == ContactSortOrder.FIRST_NAME) {
                                            R.string.contacts_sort_first
                                        } else {
                                            R.string.contacts_sort_last
                                        }
                                    )
                                    AssistChip(
                                        onClick = viewModel::toggleSortOrder,
                                        label = { Text(stringResource(R.string.contacts_sort_toggle, sortLabel)) },
                                        shape = RoundedCornerShape(50.dp),
                                        modifier = Modifier.testTag("contacts_sort_toggle_chip")
                                    )
                                }
                            }
                        }
                    }

                    // Smart duplicate-number banner
                    if (state.duplicates.isNotEmpty()) {
                        item(key = "dup_banner", contentType = "banner") {
                            Surface(
                                color = extended.noteAmber.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(18.dp),
                                border = amoledHairlineBorder(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .clickable { showDuplicatesDialog = true }
                                    .testTag("contacts_duplicates_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = OneDialIcons.vector(OneDialIcons.Contacts),
                                        contentDescription = null,
                                        tint = extended.noteAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.contacts_duplicates_banner, state.duplicates.size),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = stringResource(R.string.contacts_duplicates_review),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extended.noteAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Optional ICE / Emergency banner
                    if (state.emergencyContacts.isNotEmpty()) {
                        item(key = "ice_banner", contentType = "banner") {
                            Surface(
                                color = extended.missedRed.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(18.dp),
                                border = amoledHairlineBorder(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("contacts_ice_banner")
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.Shield),
                                            contentDescription = null,
                                            tint = extended.missedRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.contacts_ice_banner),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = extended.missedRed,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        itemsIndexed(
                                            items = state.emergencyContacts,
                                            key = { _, ice -> "ice_${ice.contactId}" }
                                        ) { _, ice ->
                                            AssistChip(
                                                onClick = { viewModel.executeAction(SwipeAction.CALL, ice.phoneNumber) {} },
                                                label = { Text(ice.displayName) },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = OneDialIcons.vector(OneDialIcons.Call),
                                                        contentDescription = null,
                                                        tint = extended.missedRed,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                },
                                                shape = RoundedCornerShape(50.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Favorites strip with optional reorder controls
                    if (state.favorites.isNotEmpty() && state.customization.favoritesLayout != FavoritesLayout.HIDDEN) {
                        item(key = "favorites_strip", contentType = "favorites") {
                            Column(modifier = Modifier.padding(bottom = 10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.contacts_favorites),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.semantics { heading() }
                                    )
                                    if (state.favorites.size >= 2 && state.customization.favoritesLayout == FavoritesLayout.HORIZONTAL) {
                                        TextButton(onClick = { reorderFavoritesMode = !reorderFavoritesMode }) {
                                            Text(
                                                if (reorderFavoritesMode) stringResource(R.string.action_save)
                                                else stringResource(R.string.contacts_fav_reorder)
                                            )
                                        }
                                    }
                                }
                                if (state.customization.favoritesLayout == FavoritesLayout.GRID) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        state.favorites.chunked(3).forEach { chunk ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                chunk.forEach { fav ->
                                                    FavoriteCard(
                                                        fav = fav,
                                                        reorderMode = false,
                                                        canMoveEarlier = false,
                                                        canMoveLater = false,
                                                        onMoveEarlier = {},
                                                        onMoveLater = {},
                                                        onClick = { selectedContact = fav },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                repeat(3 - chunk.size) { Spacer(modifier = Modifier.weight(1f)) }
                                            }
                                        }
                                    }
                                } else {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(
                                            items = state.favorites,
                                            key = { _, it -> "fav_${it.contactId}_${it.normalizedNumber}" }
                                        ) { idx, fav ->
                                            FavoriteCard(
                                                fav = fav,
                                                reorderMode = reorderFavoritesMode,
                                                canMoveEarlier = idx > 0,
                                                canMoveLater = idx < state.favorites.lastIndex,
                                                onMoveEarlier = { viewModel.moveFavorite(idx, -1) },
                                                onMoveLater = { viewModel.moveFavorite(idx, 1) },
                                                onClick = { selectedContact = fav },
                                                modifier = Modifier.width(if (reorderFavoritesMode) 118.dp else 96.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.totalCount == 0) {
                        item(key = "contacts_empty", contentType = "empty") {
                            EmptyPermissionStateCard(
                                iconRes = OneDialIcons.Contacts,
                                title = stringResource(R.string.contacts_empty_title),
                                subtitle = stringResource(R.string.contacts_empty_subtitle),
                                showPermissionButton = !state.hasPermission,
                                onGrantPermission = onRequestPermissions
                            )
                        }
                    } else if (state.sections.isEmpty()) {
                        item(key = "contacts_no_results", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.contacts_no_results, state.searchQuery),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        state.sections.forEach { section ->
                            item(key = "sec_${section.letter}", contentType = "letter_header") {
                                Text(
                                    text = section.letter,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(start = 24.dp, top = 12.dp, bottom = 4.dp)
                                        .semantics { heading() }
                                )
                            }
                            itemsIndexed(
                                items = section.contacts,
                                key = { _, c -> "c_${c.contactId}_${c.normalizedNumber}" },
                                contentType = { _, _ -> "contact_row" }
                            ) { index, contact ->
                                val shape = groupedItemShape(
                                    index == 0,
                                    index == section.contacts.lastIndex,
                                    extended.cardCornerRadius
                                )
                                Box(
                                    modifier = Modifier.padding(
                                        start = if (showScroller && scrollerPos == FastScrollerPosition.LEFT) 4.dp else 16.dp,
                                        top = 1.dp,
                                        bottom = 1.dp
                                    )
                                ) {
                                    SwipeableOneUiRow(
                                        rightAction = state.customization.swipeRightAction,
                                        leftAction = state.customization.swipeLeftAction,
                                        hapticsEnabled = state.customization.swipeHapticTick,
                                        triggerFraction = state.customization.swipeTriggerPercent / 100f,
                                        shape = shape,
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        onRightAction = {
                                            val action = state.customization.swipeRightAction
                                            if (state.customization.confirmBeforeSwipeCall && isContactCallAction(action)) {
                                                swipeConfirmTarget = action to contact
                                            } else {
                                                viewModel.executeAction(action, contact.phoneNumber) { num ->
                                                    onOpenNoteForNumber(num, contact.displayName)
                                                }
                                            }
                                        },
                                        onLeftAction = {
                                            val action = state.customization.swipeLeftAction
                                            if (state.customization.confirmBeforeSwipeCall && isContactCallAction(action)) {
                                                swipeConfirmTarget = action to contact
                                            } else {
                                                viewModel.executeAction(action, contact.phoneNumber) { num ->
                                                    onOpenNoteForNumber(num, contact.displayName)
                                                }
                                            }
                                        },
                                        onAddNoteAccessibilityAction = {
                                            onOpenNoteForNumber(contact.phoneNumber, contact.displayName)
                                        }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { selectedContact = contact }
                                                .semantics(mergeDescendants = true) {}
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            ContactAvatar(
                                                initials = contact.initials,
                                                colorIndex = contact.colorIndex,
                                                photoUri = contact.photoUri,
                                                size = 42.dp
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = highlightMatch(contact.displayName, state.searchQuery, primaryColor),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    if (contact.isWorkProfile) {
                                                        Surface(
                                                            color = extended.messageBlue.copy(alpha = 0.14f),
                                                            shape = RoundedCornerShape(6.dp)
                                                        ) {
                                                            Text(
                                                                text = stringResource(R.string.contacts_work_badge),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = extended.messageBlue,
                                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                val sub = buildString {
                                                    contact.label?.let { append(it).append(" • ") }
                                                    append(contact.phoneNumber)
                                                    contact.eventLabel?.takeIf { it.isNotBlank() }?.let { append(" • ").append(it) }
                                                }
                                                Text(
                                                    text = highlightMatch(sub, state.searchQuery, primaryColor),
                                                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (contact.isEmergency) {
                                                Icon(
                                                    imageVector = OneDialIcons.vector(OneDialIcons.Shield),
                                                    contentDescription = stringResource(R.string.contacts_ice_badge),
                                                    tint = extended.missedRed,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                            }
                                            if (contact.isStarred) {
                                                Icon(
                                                    imageVector = OneDialIcons.vector(OneDialIcons.Star),
                                                    contentDescription = null,
                                                    tint = extended.noteAmber,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Canvas-drawn A-Z Fast Scroller (zero recomposition lag during scrub)
                if (showScroller) {
                    val letters = remember(state.sections) { state.sections.map { it.letter } }
                    CanvasAlphabetFastScroller(
                        letters = letters,
                        activeLetter = activeFastScrollLetter,
                        onLetterSelected = { letter ->
                            if (activeFastScrollLetter != letter) {
                                activeFastScrollLetter = letter
                                if (state.customization.swipeHapticTick) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                state.sectionIndexMap[letter]?.let { idx ->
                                    scope.launch { listState.scrollToItem(idx) }
                                }
                            }
                        },
                        onDragEnd = { activeFastScrollLetter = null },
                        modifier = Modifier
                            .align(if (scrollerPos == FastScrollerPosition.LEFT) Alignment.CenterStart else Alignment.CenterEnd)
                            .padding(
                                start = if (scrollerPos == FastScrollerPosition.LEFT) 2.dp else 0.dp,
                                end = if (scrollerPos == FastScrollerPosition.RIGHT) 2.dp else 0.dp,
                                top = 48.dp,
                                bottom = 96.dp
                            )
                    )
                }

                // Spring-animated floating letter bubble
                if (state.customization.showFastScrollerBubble && activeFastScrollLetter != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer {
                                scaleX = bubbleScale
                                scaleY = bubbleScale
                            }
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = activeFastScrollLetter.orEmpty(),
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    selectedContact?.let { selected ->
        val contact = remember(selected.contactId, state.sections, state.favorites) {
            state.favorites.firstOrNull { it.contactId == selected.contactId }
                ?: state.sections.asSequence().flatMap { it.contacts.asSequence() }.firstOrNull { it.contactId == selected.contactId }
                ?: selected
        }
        val notes by remember(contact.phoneNumber) {
            viewModel.observeNotesFor(contact.phoneNumber)
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val customTheme by remember(contact.phoneNumber) {
            viewModel.observeCallThemeFor(contact.phoneNumber)
        }.collectAsStateWithLifecycle(initialValue = null)
        val initialPreferredSim by remember(contact.phoneNumber) {
            viewModel.getPreferredSimFlow(contact.phoneNumber)
        }.collectAsStateWithLifecycle(initialValue = null)
        var preferredSim by remember(contact.phoneNumber, initialPreferredSim) { mutableStateOf(initialPreferredSim) }

        ContactProfileSheet(
            contact = contact,
            notes = notes,
            preferredSim = preferredSim,
            customTheme = customTheme,
            sim1Label = state.customization.sim1Label,
            sim2Label = state.customization.sim2Label,
            onSetPreferredSim = { slot ->
                preferredSim = slot
                viewModel.setPreferredSim(contact.phoneNumber, slot)
            },
            onToggleEmergency = {
                viewModel.toggleEmergency(contact)
                selectedContact = contact.copy(isEmergency = !contact.isEmergency)
            },
            onShowQr = {
                qrContact = contact
            },
            onShareVCard = {
                shareContactAsVCard(context, contact)
            },
            onDismiss = { selectedContact = null },
            onCall = { viewModel.executeAction(SwipeAction.CALL, contact.phoneNumber) {} },
            onMessage = { viewModel.executeAction(SwipeAction.MESSAGE, contact.phoneNumber) {} },
            onWhatsApp = { viewModel.executeAction(SwipeAction.WHATSAPP, contact.phoneNumber) {} },
            onAddNote = {
                selectedContact = null
                onOpenNoteForNumber(contact.phoneNumber, contact.displayName)
            },
            onCallScreen = {
                selectedContact = null
                onOpenContactCallScreen(contact.phoneNumber, contact.displayName)
            },
            onToggleFavorite = {
                viewModel.toggleFavorite(contact)
                selectedContact = contact.copy(isStarred = !contact.isStarred)
            },
            onEdit = {
                selectedContact = null
                viewModel.editContact(contact)
            }
        )
    }

    qrContact?.let { contact ->
        ContactVCardQrDialog(
            contact = contact,
            onShareVCard = { shareContactAsVCard(context, contact) },
            onDismiss = { qrContact = null }
        )
    }

    if (showCreateDialog) {
        CreateContactDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, phone, label, eventLabel, isEmergency, isWorkProfile ->
                viewModel.addLocalContact(name, phone, label, eventLabel, isEmergency, isWorkProfile)
                showCreateDialog = false
            }
        )
    }

    if (showDuplicatesDialog) {
        DuplicateContactsDialog(
            duplicates = state.duplicates,
            onSelectContact = { contact ->
                showDuplicatesDialog = false
                selectedContact = contact
            },
            onDismiss = { showDuplicatesDialog = false }
        )
    }

    swipeConfirmTarget?.let { (action, contact) ->
        AlertDialog(
            onDismissRequest = { swipeConfirmTarget = null },
            title = { Text(stringResource(R.string.recents_swipe_confirm_title)) },
            text = { Text(stringResource(R.string.recents_swipe_confirm_body, contact.displayName)) },
            confirmButton = {
                Button(onClick = {
                    swipeConfirmTarget = null
                    viewModel.executeAction(action, contact.phoneNumber) { num ->
                        onOpenNoteForNumber(num, contact.displayName)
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

private fun isContactCallAction(action: SwipeAction): Boolean {
    return action == SwipeAction.CALL || action == SwipeAction.SIM_1_CALL || action == SwipeAction.SIM_2_CALL
}

@Composable
private fun FavoriteCard(
    fav: ContactModel,
    reorderMode: Boolean,
    canMoveEarlier: Boolean,
    canMoveLater: Boolean,
    onMoveEarlier: () -> Unit,
    onMoveLater: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(OneDialThemeTokens.colors.cardCornerRadius),
        border = amoledHairlineBorder(),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ContactAvatar(
                initials = fav.initials,
                colorIndex = fav.colorIndex,
                photoUri = fav.photoUri,
                size = 44.dp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = fav.displayName.substringBefore(' '),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (reorderMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onMoveEarlier,
                        enabled = canMoveEarlier
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.ArrowBack),
                            contentDescription = stringResource(R.string.contacts_fav_move_left),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onMoveLater,
                        enabled = canMoveLater
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.ArrowDownward),
                            contentDescription = stringResource(R.string.contacts_fav_move_right),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CanvasAlphabetFastScroller(
    letters: List<String>,
    activeLetter: String?,
    onLetterSelected: (String) -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val defaultColor = MaterialTheme.colorScheme.onSurfaceVariant
    val activeColor = MaterialTheme.colorScheme.primary
    val baseStyle = MaterialTheme.typography.labelSmall.copy(
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold
    )
    val measured = remember(letters, textMeasurer, baseStyle) {
        letters.map { textMeasurer.measure(it, style = baseStyle) }
    }
    var heightPx by remember { mutableStateOf(1f) }

    Canvas(
        modifier = modifier
            .width(24.dp)
            .fillMaxHeight()
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.y / heightPx).coerceIn(0f, 0.999f)
                        val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                        onLetterSelected(letters[idx])
                    },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.y / heightPx).coerceIn(0f, 0.999f)
                        val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                        onLetterSelected(letters[idx])
                    }
                )
            }
    ) {
        if (letters.isEmpty()) return@Canvas
        val slotH = size.height / letters.size.toFloat()
        measured.forEachIndexed { idx, layout ->
            val isActive = letters[idx] == activeLetter
            val x = (size.width - layout.size.width) * 0.5f
            val y = idx * slotH + (slotH - layout.size.height) * 0.5f
            drawText(
                textLayoutResult = layout,
                color = if (isActive) activeColor else defaultColor,
                topLeft = Offset(x, y)
            )
        }
    }
}

private fun highlightMatch(text: String, query: String, highlightColor: Color): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    val startIdx = text.indexOf(q, ignoreCase = true)
    if (startIdx < 0) return AnnotatedString(text)
    return buildAnnotatedString {
        append(text)
        addStyle(
            style = SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold),
            start = startIdx,
            end = (startIdx + q.length).coerceAtMost(text.length)
        )
    }
}
