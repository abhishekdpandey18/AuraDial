package com.example.feature.settings

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.annotation.DrawableRes
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.BottomBarStyle
import com.example.core.domain.BuiltInThemePresets
import com.example.core.domain.ContactSortOrder
import com.example.core.domain.CustomizationLayer
import com.example.core.domain.DefaultSimPreference
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.DialerTabId
import com.example.core.domain.FastScrollerPosition
import com.example.core.domain.FavoritesLayout
import com.example.core.domain.HapticStrength
import com.example.core.domain.HeaderCollapseMode
import com.example.core.domain.KeypadHeightMode
import com.example.core.domain.KeypadKeyShape
import com.example.core.domain.RecentsAvatarStyle
import com.example.core.domain.RecentsTapAction
import com.example.core.domain.RecentsTimeFormat
import com.example.core.domain.RowDensity
import com.example.core.domain.StartTabOption
import com.example.core.domain.SurfaceStyle
import com.example.core.domain.SwipeAction
import com.example.core.domain.T9HighlightStyle
import com.example.core.domain.parseHexColorLong
import com.example.core.ui.swipeActionShortLabel
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Compact Zero-Clutter Detail Screen for each customization layer (1, 3–10).
 * Strict format: [Icon] [1–3 Word Label] [Compact Control / Value Pill]. Zero paragraphs.
 */
@Composable
fun LayerDetailScreen(
    layer: CustomizationLayer,
    container: AppContainer,
    onBack: () -> Unit,
    onOpenBlocklist: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val state by container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = DialerCustomizationState()
    )
    val customPresets by container.customizationRepository.customPresetsFlow.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val rejectTemplates by container.customizationRepository.rejectTemplatesFlow.collectAsStateWithLifecycle(
        initialValue = emptyList()
    )
    val scope = rememberCoroutineScope()

    var showResetAllDialog by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showHexDialog by remember { mutableStateOf(false) }
    var showAddTemplateDialog by remember { mutableStateOf(false) }

    val exportedMsg = stringResource(R.string.settings_backup_exported)
    val importedMsg = stringResource(R.string.settings_backup_imported)
    val failedTemplate = stringResource(R.string.settings_backup_failed)
    val presetAppliedTemplate = stringResource(R.string.settings_preset_applied)
    val presetSavedMsg = stringResource(R.string.settings_preset_saved)
    val testAlertSentMsg = stringResource(R.string.missed_notif_sent)
    val updateState: ((DialerCustomizationState) -> DialerCustomizationState) -> Unit = { transform ->
        scope.launch { container.customizationRepository.update(transform) }
    }

    LaunchedEffect(layer) {
        if (layer == CustomizationLayer.PROTECTION) {
            container.customizationRepository.ensureDefaultRejectTemplates()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = container.backupManager.exportToUri(uri)
                onShowSnackbar(res.fold({ exportedMsg }, { failedTemplate.format(it.message ?: "error") }))
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val res = container.backupManager.importFromUri(uri)
                onShowSnackbar(res.fold({ importedMsg }, { failedTemplate.format(it.message ?: "error") }))
            }
        }
    }

    val titleRes = when (layer) {
        CustomizationLayer.THEME -> R.string.layer_theme
        CustomizationLayer.CALLER_STUDIO -> R.string.layer_caller
        CustomizationLayer.KEYPAD -> R.string.layer_keypad
        CustomizationLayer.RECENTS -> R.string.layer_recents
        CustomizationLayer.SWIPE -> R.string.layer_swipe
        CustomizationLayer.NAVIGATION -> R.string.layer_navigation
        CustomizationLayer.CONTACTS -> R.string.layer_contacts
        CustomizationLayer.SIM_BEHAVIOR -> R.string.layer_sim
        CustomizationLayer.PROTECTION -> R.string.layer_protection
        CustomizationLayer.PRESETS -> R.string.layer_presets
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(OneDialIcons.vector(OneDialIcons.ArrowBack), contentDescription = stringResource(R.string.action_back))
            }
            Text(stringResource(titleRes), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (layer != CustomizationLayer.PRESETS) {
                IconButton(onClick = { scope.launch { container.customizationRepository.resetLayer(layer) } }) {
                    Icon(OneDialIcons.vector(OneDialIcons.RestartAlt), contentDescription = stringResource(R.string.settings_reset_layer))
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (layer) {
                CustomizationLayer.THEME -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_theme_mode),
                            options = ThemeMode.entries,
                            selected = state.themeMode,
                            labelFor = {
                                when (it) {
                                    ThemeMode.SYSTEM -> "System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                    ThemeMode.AMOLED_BLACK -> "AMOLED"
                                }
                            },
                            onSelect = { mode -> scope.launch { container.customizationRepository.update { it.copy(themeMode = mode) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_dynamic_color),
                            checked = state.useDynamicColor,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(useDynamicColor = v) } } }
                        )
                    }
                    item {
                        CompactCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.settings_accent_color), style = MaterialTheme.typography.titleSmall)
                                    TextButton(onClick = { showHexDialog = true }) {
                                        Icon(OneDialIcons.vector(OneDialIcons.Palette), contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(state.accentHex, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    DialerCustomizationState.ACCENT_PRESETS.forEach { hex ->
                                        val selected = state.accentHex.equals(hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color(parseHexColorLong(hex)))
                                                .then(
                                                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                                    else Modifier
                                                )
                                                .clickable {
                                                    scope.launch { container.customizationRepository.update { it.copy(accentHex = hex) } }
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        SliderCard(
                            label = stringResource(R.string.settings_corner_radius),
                            value = state.cardCornerRadiusDp,
                            unit = "dp",
                            range = 8f..32f,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(cardCornerRadiusDp = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_surface_style),
                            options = SurfaceStyle.entries,
                            selected = state.surfaceStyle,
                            labelFor = {
                                when (it) {
                                    SurfaceStyle.FLAT -> "Flat"
                                    SurfaceStyle.ELEVATED -> "Elevated"
                                    SurfaceStyle.OUTLINED -> "Outlined"
                                }
                            },
                            onSelect = { s -> scope.launch { container.customizationRepository.update { it.copy(surfaceStyle = s) } } }
                        )
                    }
                    themeExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.KEYPAD -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_keypad_height),
                            options = KeypadHeightMode.entries,
                            selected = state.keypadHeight,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(keypadHeight = v) } } }
                        )
                    }
                    item {
                        SliderCard(
                            label = stringResource(R.string.settings_digit_size),
                            value = state.keypadDigitSizeSp,
                            unit = "sp",
                            range = 24f..38f,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(keypadDigitSizeSp = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_key_shape),
                            options = KeypadKeyShape.entries,
                            selected = state.keypadKeyShape,
                            labelFor = {
                                when (it) {
                                    KeypadKeyShape.NONE -> "None"
                                    KeypadKeyShape.CIRCLE -> "Circle"
                                    KeypadKeyShape.ROUNDED_BOX -> "Box"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(keypadKeyShape = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_sub_labels),
                            checked = state.showKeypadSubLabels,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(showKeypadSubLabels = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_t9_highlight),
                            options = T9HighlightStyle.entries,
                            selected = state.t9HighlightStyle,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(t9HighlightStyle = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_dtmf),
                            checked = state.dtmfTonesEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(dtmfTonesEnabled = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_haptics),
                            options = HapticStrength.entries,
                            selected = state.hapticStrength,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(hapticStrength = v) } } }
                        )
                    }
                    keypadExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.RECENTS -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_row_density),
                            options = RowDensity.entries,
                            selected = state.recentsDensity,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(recentsDensity = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_avatar_style),
                            options = RecentsAvatarStyle.entries,
                            selected = state.recentsAvatarStyle,
                            labelFor = {
                                when (it) {
                                    RecentsAvatarStyle.CIRCLE -> "Circle"
                                    RecentsAvatarStyle.SQUIRCLE -> "Squircle"
                                    RecentsAvatarStyle.INITIALS_ONLY -> "Initials"
                                    RecentsAvatarStyle.HIDDEN -> "Hide"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(recentsAvatarStyle = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_time_format),
                            options = RecentsTimeFormat.entries,
                            selected = state.recentsTimeFormat,
                            labelFor = {
                                when (it) {
                                    RecentsTimeFormat.RELATIVE -> "Relative"
                                    RecentsTimeFormat.CLOCK_12H -> "12h"
                                    RecentsTimeFormat.CLOCK_24H -> "24h"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(recentsTimeFormat = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_group_calls),
                            checked = state.groupConsecutiveCalls,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(groupConsecutiveCalls = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_duration_sim),
                            checked = state.showCallDurationAndSim,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(showCallDurationAndSim = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_tap_action),
                            options = RecentsTapAction.entries,
                            selected = state.recentsTapAction,
                            labelFor = {
                                when (it) {
                                    RecentsTapAction.EXPAND_ACTIONS -> "Expand"
                                    RecentsTapAction.CALL_IMMEDIATELY -> "Call"
                                    RecentsTapAction.OPEN_DETAILS -> "Details"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(recentsTapAction = v) } } }
                        )
                    }
                    recentsExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.SWIPE -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_swipe_right),
                            options = listOf(SwipeAction.CALL, SwipeAction.SIM_1_CALL, SwipeAction.SIM_2_CALL, SwipeAction.MESSAGE, SwipeAction.WHATSAPP, SwipeAction.DISABLED),
                            selected = state.swipeRightAction,
                            labelFor = { swipeActionShortLabel(it).ifEmpty { "Off" } },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(swipeRightAction = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_swipe_left),
                            options = listOf(SwipeAction.MESSAGE, SwipeAction.WHATSAPP, SwipeAction.CALL, SwipeAction.CALL_NOTE, SwipeAction.DISABLED),
                            selected = state.swipeLeftAction,
                            labelFor = { swipeActionShortLabel(it).ifEmpty { "Off" } },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(swipeLeftAction = v) } } }
                        )
                    }
                    item {
                        SliderCard(
                            label = stringResource(R.string.settings_trigger_dist),
                            value = state.swipeTriggerPercent,
                            unit = "%",
                            range = 20f..45f,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(swipeTriggerPercent = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_swipe_tick),
                            checked = state.swipeHapticTick,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(swipeHapticTick = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_confirm_swipe_call),
                            checked = state.confirmBeforeSwipeCall,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(confirmBeforeSwipeCall = v) } } }
                        )
                    }
                    swipeExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.NAVIGATION -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_header_mode),
                            options = HeaderCollapseMode.entries,
                            selected = state.headerCollapseMode,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(headerCollapseMode = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_start_tab),
                            options = StartTabOption.entries,
                            selected = state.startTab,
                            labelFor = {
                                when (it) {
                                    StartTabOption.KEYPAD -> "Keypad"
                                    StartTabOption.RECENTS -> "Recents"
                                    StartTabOption.CONTACTS -> "Contacts"
                                    StartTabOption.LAST_USED -> "Last"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(startTab = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_bar_style),
                            options = BottomBarStyle.entries,
                            selected = state.bottomBarStyle,
                            labelFor = {
                                when (it) {
                                    BottomBarStyle.DOCKED -> "Docked"
                                    BottomBarStyle.FLOATING_PILL -> "Pill"
                                    BottomBarStyle.MINIMAL_ICONS -> "Minimal"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(bottomBarStyle = v) } } }
                        )
                    }
                    item {
                        CompactCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.settings_tab_visibility), style = MaterialTheme.typography.titleSmall)
                                state.tabOrder.forEachIndexed { idx, tab ->
                                    val visible = tab !in state.hiddenTabs
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val tabLabelRes = when (tab) {
                                            DialerTabId.KEYPAD -> R.string.tab_keypad
                                            DialerTabId.RECENTS -> R.string.tab_recents
                                            DialerTabId.CONTACTS -> R.string.tab_contacts
                                            DialerTabId.STATS -> R.string.tab_stats
                                        }
                                        Text(
                                            text = stringResource(tabLabelRes),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                scope.launch {
                                                    container.customizationRepository.update { curr ->
                                                        val list = curr.tabOrder.toMutableList()
                                                        val temp = list[idx - 1]
                                                        list[idx - 1] = list[idx]
                                                        list[idx] = temp
                                                        curr.copy(tabOrder = list)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(OneDialIcons.vector(OneDialIcons.ArrowUpward), contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        IconButton(
                                            enabled = idx < state.tabOrder.lastIndex,
                                            onClick = {
                                                scope.launch {
                                                    container.customizationRepository.update { curr ->
                                                        val list = curr.tabOrder.toMutableList()
                                                        val temp = list[idx + 1]
                                                        list[idx + 1] = list[idx]
                                                        list[idx] = temp
                                                        curr.copy(tabOrder = list)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(OneDialIcons.vector(OneDialIcons.ArrowDownward), contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                        Switch(
                                            checked = visible,
                                            onCheckedChange = { checked ->
                                                scope.launch {
                                                    container.customizationRepository.update { curr ->
                                                        val nextHidden = curr.hiddenTabs.toMutableSet()
                                                        if (checked) nextHidden.remove(tab)
                                                        else if (curr.tabOrder.size - nextHidden.size > 1) nextHidden.add(tab)
                                                        curr.copy(hiddenTabs = nextHidden)
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    navigationExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.CONTACTS -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_sort_by),
                            options = ContactSortOrder.entries,
                            selected = state.contactSortOrder,
                            labelFor = { if (it == ContactSortOrder.FIRST_NAME) "First Name" else "Last Name" },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(contactSortOrder = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_favorites_layout),
                            options = FavoritesLayout.entries,
                            selected = state.favoritesLayout,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(favoritesLayout = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_fast_scroller),
                            options = FastScrollerPosition.entries,
                            selected = state.fastScrollerPosition,
                            labelFor = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(fastScrollerPosition = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_scroller_bubble),
                            checked = state.showFastScrollerBubble,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(showFastScrollerBubble = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.contacts_ice_badge),
                            checked = state.showIceBanner,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(showIceBanner = v) } } }
                        )
                    }
                    contactsExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.SIM_BEHAVIOR -> {
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_default_sim),
                            options = DefaultSimPreference.entries,
                            selected = state.defaultSimPreference,
                            labelFor = {
                                when (it) {
                                    DefaultSimPreference.ASK_EVERY_TIME -> "Ask"
                                    DefaultSimPreference.SIM_1 -> "SIM 1"
                                    DefaultSimPreference.SIM_2 -> "SIM 2"
                                }
                            },
                            onSelect = { v -> scope.launch { container.customizationRepository.update { it.copy(defaultSimPreference = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_sim_memory),
                            checked = state.perContactSimMemory,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(perContactSimMemory = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_postcall_sheet),
                            checked = state.postCallQuickSheetEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(postCallQuickSheetEnabled = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_flip_silence),
                            checked = state.flipToSilenceEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(flipToSilenceEnabled = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_auto_speaker),
                            checked = state.autoSpeakerFlatEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(autoSpeakerFlatEnabled = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_connect_vibrate),
                            checked = state.vibrateOnCallConnectEnd,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(vibrateOnCallConnectEnd = v) } } }
                        )
                    }
                    item {
                        var sim1Draft by remember(state.sim1Label) { mutableStateOf(state.sim1Label) }
                        var sim2Draft by remember(state.sim2Label) { mutableStateOf(state.sim2Label) }
                        LaunchedEffect(sim1Draft) {
                            if (sim1Draft != state.sim1Label) {
                                delay(300L)
                                container.customizationRepository.update { it.copy(sim1Label = sim1Draft.take(12)) }
                            }
                        }
                        LaunchedEffect(sim2Draft) {
                            if (sim2Draft != state.sim2Label) {
                                delay(300L)
                                container.customizationRepository.update { it.copy(sim2Label = sim2Draft.take(12)) }
                            }
                        }
                        CompactCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = sim1Draft,
                                    onValueChange = { txt -> sim1Draft = txt.take(12) },
                                    label = { Text(stringResource(R.string.settings_sim1_label)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = sim2Draft,
                                    onValueChange = { txt -> sim2Draft = txt.take(12) },
                                    label = { Text(stringResource(R.string.settings_sim2_label)) },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                    simExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.PROTECTION -> {
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_block_unknown),
                            checked = state.blockUnknownNumbers,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(blockUnknownNumbers = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_contacts_only),
                            checked = state.contactsOnlyMode,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(contactsOnlyMode = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_silent_drop),
                            checked = state.silentDropBlocked,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(silentDropBlocked = v) } } }
                        )
                    }
                    item {
                        ActionCard(
                            label = stringResource(R.string.action_blocklist),
                            iconRes = OneDialIcons.Block,
                            onClick = onOpenBlocklist
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_quiet_hours),
                            checked = state.quietHoursEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(quietHoursEnabled = v) } } }
                        )
                    }
                    if (state.quietHoursEnabled) {
                        item {
                            SliderCard(
                                label = stringResource(R.string.settings_quiet_start),
                                value = state.quietHoursStartHour,
                                unit = ":00",
                                range = 0f..23f,
                                onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(quietHoursStartHour = v) } } }
                            )
                        }
                        item {
                            SliderCard(
                                label = stringResource(R.string.settings_quiet_end),
                                value = state.quietHoursEndHour,
                                unit = ":00",
                                range = 0f..23f,
                                onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(quietHoursEndHour = v) } } }
                            )
                        }
                        item {
                            ToggleCard(
                                label = stringResource(R.string.settings_quiet_vip),
                                checked = state.quietHoursAllowStarred,
                                onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(quietHoursAllowStarred = v) } } }
                            )
                        }
                        item {
                            ToggleCard(
                                label = stringResource(R.string.settings_quiet_repeat),
                                checked = state.quietHoursAllowRepeat,
                                onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(quietHoursAllowRepeat = v) } } }
                            )
                        }
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_flag_secure),
                            checked = state.flagSecureEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(flagSecureEnabled = v) } } }
                        )
                    }
                    item {
                        ToggleCard(
                            label = stringResource(R.string.settings_privacy_lock),
                            checked = state.privacyLockEnabled,
                            onChange = { v -> scope.launch { container.customizationRepository.update { it.copy(privacyLockEnabled = v) } } }
                        )
                    }
                    item {
                        PillSelectorCard(
                            label = stringResource(R.string.settings_language),
                            options = listOf("", "en"),
                            selected = state.appLocaleTag,
                            labelFor = { if (it.isEmpty()) "System" else "English" },
                            onSelect = { tag ->
                                scope.launch {
                                    container.customizationRepository.update { it.copy(appLocaleTag = tag) }
                                }
                            }
                        )
                    }
                    item {
                        CompactCard {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.settings_reject_templates), style = MaterialTheme.typography.titleSmall)
                                    IconButton(onClick = { showAddTemplateDialog = true }) {
                                        Icon(OneDialIcons.vector(OneDialIcons.Add), contentDescription = stringResource(R.string.action_add))
                                    }
                                }
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(rejectTemplates, key = { "tpl_${it.id}" }) { tpl ->
                                        InputChip(
                                            selected = false,
                                            onClick = {},
                                            label = { Text(tpl.message, maxLines = 1) },
                                            trailingIcon = {
                                                IconButton(
                                                    onClick = {
                                                        scope.launch { container.customizationRepository.deleteRejectTemplate(tpl.id) }
                                                    },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(
                                                        OneDialIcons.vector(OneDialIcons.Close),
                                                        contentDescription = stringResource(R.string.action_delete),
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    missedCallNotificationSection(
                        state = state,
                        onUpdate = updateState,
                        onSendTestAlert = {
                            container.missedCallNotificationManager.showTestPreview(state)
                            onShowSnackbar(testAlertSentMsg)
                        }
                    )
                }

                CustomizationLayer.PRESETS -> {
                    item {
                        CompactCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(stringResource(R.string.settings_built_in_presets), style = MaterialTheme.typography.titleSmall)
                                BuiltInThemePresets.ALL.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        pair.forEach { preset ->
                                            val accent = Color(parseHexColorLong(preset.state.accentHex))
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(16.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clickable {
                                                        scope.launch {
                                                            container.customizationRepository.applyPreset(preset)
                                                            onShowSnackbar(presetAppliedTemplate.format(preset.name))
                                                        }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Box(Modifier.size(14.dp).clip(CircleShape).background(accent))
                                                    Text(preset.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                                }
                                            }
                                        }
                                        if (pair.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        ActionCard(
                            label = stringResource(R.string.settings_save_preset),
                            iconRes = OneDialIcons.Save,
                            onClick = { showSavePresetDialog = true }
                        )
                    }
                    if (customPresets.isNotEmpty()) {
                        items(customPresets, key = { "cp_${it.id}" }) { preset ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            container.customizationRepository.applyPreset(preset)
                                            onShowSnackbar(presetAppliedTemplate.format(preset.name))
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(parseHexColorLong(preset.state.accentHex))))
                                    Spacer(Modifier.width(12.dp))
                                    Text(preset.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { scope.launch { container.customizationRepository.deleteCustomPreset(preset.id) } }) {
                                        Icon(OneDialIcons.vector(OneDialIcons.DeleteOutline), contentDescription = stringResource(R.string.action_delete))
                                    }
                                }
                            }
                        }
                    }
                    item {
                        ActionCard(
                            label = stringResource(R.string.settings_backup_export),
                            iconRes = OneDialIcons.Upload,
                            onClick = { exportLauncher.launch("auradial_backup_v2.json") }
                        )
                    }
                    item {
                        ActionCard(
                            label = stringResource(R.string.settings_backup_import),
                            iconRes = OneDialIcons.Download,
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) }
                        )
                    }
                    item {
                        ActionCard(
                            label = stringResource(R.string.settings_wipe_local),
                            iconRes = OneDialIcons.DeleteOutline,
                            onClick = { showWipeConfirmDialog = true }
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = { showResetAllDialog = true },
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(OneDialIcons.vector(OneDialIcons.RestartAlt), contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.settings_reset_all))
                        }
                    }
                    presetsExtraControls(state = state, onUpdate = updateState)
                }

                CustomizationLayer.CALLER_STUDIO -> Unit
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showWipeConfirmDialog) {
        val wipedMsg = stringResource(R.string.settings_wiped_toast)
        AlertDialog(
            onDismissRequest = { showWipeConfirmDialog = false },
            title = { Text(stringResource(R.string.settings_wipe_local)) },
            text = { Text(stringResource(R.string.settings_wipe_confirm)) },
            confirmButton = {
                Button(onClick = {
                    showWipeConfirmDialog = false
                    scope.launch {
                        container.wipeAllLocalData()
                        onShowSnackbar(wipedMsg)
                    }
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showResetAllDialog) {
        AlertDialog(
            onDismissRequest = { showResetAllDialog = false },
            title = { Text(stringResource(R.string.settings_reset_all)) },
            text = { Text(stringResource(R.string.settings_reset_confirm)) },
            confirmButton = {
                Button(onClick = {
                    scope.launch { container.customizationRepository.resetAll() }
                    showResetAllDialog = false
                }) { Text(stringResource(R.string.action_reset)) }
            },
            dismissButton = { TextButton(onClick = { showResetAllDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showSavePresetDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSavePresetDialog = false },
            title = { Text(stringResource(R.string.settings_save_preset)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(R.string.settings_preset_name_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        container.customizationRepository.saveCustomPreset(name)
                        onShowSnackbar(presetSavedMsg)
                    }
                    showSavePresetDialog = false
                }, enabled = name.isNotBlank()) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = { TextButton(onClick = { showSavePresetDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showHexDialog) {
        var draftHex by remember { mutableStateOf(state.accentHex) }
        val normalizedHex = remember(draftHex) {
            val clean = draftHex.trim().removePrefix("#")
            if ((clean.length == 6 || clean.length == 8) && clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                "#${clean.uppercase()}"
            } else {
                null
            }
        }
        AlertDialog(
            onDismissRequest = { showHexDialog = false },
            title = { Text(stringResource(R.string.settings_accent_color)) },
            text = {
                OutlinedTextField(
                    value = draftHex,
                    onValueChange = { draftHex = it.take(9) },
                    placeholder = { Text(stringResource(R.string.settings_hex_hint)) },
                    isError = draftHex.isNotBlank() && normalizedHex == null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        normalizedHex?.let { validHex ->
                            scope.launch { container.customizationRepository.update { it.copy(accentHex = validHex) } }
                            showHexDialog = false
                        }
                    },
                    enabled = normalizedHex != null
                ) { Text(stringResource(R.string.action_apply)) }
            },
            dismissButton = { TextButton(onClick = { showHexDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }

    if (showAddTemplateDialog) {
        var msg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddTemplateDialog = false },
            title = { Text(stringResource(R.string.settings_reject_templates)) },
            text = {
                OutlinedTextField(
                    value = msg,
                    onValueChange = { msg = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch { container.customizationRepository.addRejectTemplate(msg) }
                    showAddTemplateDialog = false
                }, enabled = msg.isNotBlank()) { Text(stringResource(R.string.action_add)) }
            },
            dismissButton = { TextButton(onClick = { showAddTemplateDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
        )
    }
}

@Composable
private fun CompactCard(content: @Composable () -> Unit) {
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
private fun ToggleCard(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )
            Switch(checked = checked, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun ActionCard(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(OneDialIcons.vector(iconRes), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun SliderCard(
    label: String,
    value: Int,
    unit: String,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Int) -> Unit
) {
    var draftValue by remember(value) { mutableIntStateOf(value) }
    CompactCard {
        Column {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.titleSmall)
                Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(50.dp)) {
                    Text(
                        text = "$draftValue$unit",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Slider(
                value = draftValue.toFloat().coerceIn(range.start, range.endInclusive),
                onValueChange = { draftValue = it.toInt() },
                onValueChangeFinished = {
                    if (draftValue != value) onChange(draftValue)
                },
                valueRange = range
            )
        }
    }
}

@Composable
private fun <T> PillSelectorCard(
    label: String,
    options: List<T>,
    selected: T,
    labelFor: @Composable (T) -> String,
    onSelect: (T) -> Unit
) {
    CompactCard {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            if (options.size <= 4) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { option ->
                        val active = option == selected
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelect(option) }
                        ) {
                            Text(
                                text = labelFor(option),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(options) { option ->
                        val active = option == selected
                        Surface(
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier.clickable { onSelect(option) }
                        ) {
                            Text(
                                text = labelFor(option),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
