package com.example.feature.settings

import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.CustomizationLayer
import com.example.core.ui.OneDialIcons
import com.example.ui.theme.OneDialThemeTokens

private data class SettingsRowItem(
    val id: String,
    val titleRes: Int,
    val subtitleRes: Int,
    @DrawableRes val iconRes: Int,
    val badgeColor: Color,
    val keywords: String,
    val testTag: String,
    val onClick: () -> Unit
)

private data class SettingsSection(
    val titleRes: Int,
    val items: List<SettingsRowItem>
)

/**
 * Grouped vertical Settings hub inspired by clean modern dark Android settings:
 * pill search bar, uppercase tinted section headers, unified rounded cards,
 * vibrant rounded-square icon badges, concise subtitles, and right chevrons.
 */
@Composable
fun SettingsHubScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onOpenLayer: (CustomizationLayer) -> Unit,
    onOpenCallerStudio: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenInsights: () -> Unit = {},
    onOpenBlocklist: () -> Unit = {}
) {
    val extended = OneDialThemeTokens.colors
    val isDefaultDialer = remember { container.dialerController.isDefaultDialer() }
    var searchQuery by remember { mutableStateOf("") }
    var bannerDismissed by remember { mutableStateOf(false) }

    val sections = remember(
        onOpenLayer,
        onOpenCallerStudio,
        onOpenSpeedDial,
        onOpenDiagnostics,
        onOpenInsights,
        onOpenBlocklist
    ) {
        listOf(
            SettingsSection(
                titleRes = R.string.settings_sec_display,
                items = listOf(
                    SettingsRowItem(
                        id = "theme",
                        titleRes = R.string.settings_appearance_title,
                        subtitleRes = R.string.settings_appearance_sub,
                        iconRes = OneDialIcons.Palette,
                        badgeColor = Color(0xFF2D8CFF),
                        keywords = "theme dark light amoled dynamic color accent font border radius ripple contrast",
                        testTag = "settings_layer_theme",
                        onClick = { onOpenLayer(CustomizationLayer.THEME) }
                    ),
                    SettingsRowItem(
                        id = "caller_studio",
                        titleRes = R.string.layer_caller,
                        subtitleRes = R.string.settings_studio_sub,
                        iconRes = OneDialIcons.AutoAwesome,
                        badgeColor = Color(0xFF8B5CF6),
                        keywords = "caller studio video photo gradient zoom pan rotate mirror brightness contrast loop ring",
                        testTag = "settings_layer_caller_studio",
                        onClick = onOpenCallerStudio
                    ),
                    SettingsRowItem(
                        id = "navigation",
                        titleRes = R.string.layer_navigation,
                        subtitleRes = R.string.settings_nav_sub,
                        iconRes = OneDialIcons.ViewCarousel,
                        badgeColor = Color(0xFF0EA5E9),
                        keywords = "navigation header tab bar pill margin startup labels transition indicator stats",
                        testTag = "settings_layer_navigation",
                        onClick = { onOpenLayer(CustomizationLayer.NAVIGATION) }
                    )
                )
            ),
            SettingsSection(
                titleRes = R.string.settings_sec_dialer,
                items = listOf(
                    SettingsRowItem(
                        id = "keypad",
                        titleRes = R.string.layer_keypad,
                        subtitleRes = R.string.settings_keypad_sub,
                        iconRes = OneDialIcons.Dialpad,
                        badgeColor = Color(0xFF10B981),
                        keywords = "keypad dialpad digits t9 dtmf haptics paste shift spacing sublabel height shape",
                        testTag = "settings_layer_keypad",
                        onClick = { onOpenLayer(CustomizationLayer.KEYPAD) }
                    ),
                    SettingsRowItem(
                        id = "recents",
                        titleRes = R.string.layer_recents,
                        subtitleRes = R.string.settings_recents_sub,
                        iconRes = OneDialIcons.History,
                        badgeColor = Color(0xFF14B8A6),
                        keywords = "recents history density avatar time format grouping missed badge date dividers note",
                        testTag = "settings_layer_recents",
                        onClick = { onOpenLayer(CustomizationLayer.RECENTS) }
                    ),
                    SettingsRowItem(
                        id = "contacts",
                        titleRes = R.string.layer_contacts,
                        subtitleRes = R.string.settings_contacts_sub,
                        iconRes = OneDialIcons.Contacts,
                        badgeColor = Color(0xFF06B6D4),
                        keywords = "contacts sort favorites scroller bubble ice badge work count search highlight",
                        testTag = "settings_layer_contacts",
                        onClick = { onOpenLayer(CustomizationLayer.CONTACTS) }
                    )
                )
            ),
            SettingsSection(
                titleRes = R.string.settings_sec_controls,
                items = listOf(
                    SettingsRowItem(
                        id = "swipe",
                        titleRes = R.string.layer_swipe,
                        subtitleRes = R.string.settings_swipe_sub,
                        iconRes = OneDialIcons.Swipe,
                        badgeColor = Color(0xFFEC4899),
                        keywords = "swipe gesture right left deep flick haptic confirm color label scroll top",
                        testTag = "settings_layer_swipe",
                        onClick = { onOpenLayer(CustomizationLayer.SWIPE) }
                    ),
                    SettingsRowItem(
                        id = "sim",
                        titleRes = R.string.layer_sim,
                        subtitleRes = R.string.settings_sim_sub,
                        iconRes = OneDialIcons.SimCard,
                        badgeColor = Color(0xFFF59E0B),
                        keywords = "sim dual call memory post call sheet flip silence speaker vibrate proximity banner",
                        testTag = "settings_layer_sim_behavior",
                        onClick = { onOpenLayer(CustomizationLayer.SIM_BEHAVIOR) }
                    ),
                    SettingsRowItem(
                        id = "protection",
                        titleRes = R.string.settings_protection_title,
                        subtitleRes = R.string.settings_protection_sub,
                        iconRes = OneDialIcons.Shield,
                        badgeColor = Color(0xFFEF4444),
                        keywords = "protection block unknown quiet hours missed notification stealth privacy alert vibration",
                        testTag = "settings_layer_protection",
                        onClick = { onOpenLayer(CustomizationLayer.PROTECTION) }
                    )
                )
            ),
            SettingsSection(
                titleRes = R.string.settings_sec_tools,
                items = listOf(
                    SettingsRowItem(
                        id = "presets",
                        titleRes = R.string.layer_presets,
                        subtitleRes = R.string.settings_presets_sub,
                        iconRes = OneDialIcons.Tune,
                        badgeColor = Color(0xFF6366F1),
                        keywords = "presets backup export import json reset motion animation speed video fallback frame",
                        testTag = "settings_layer_presets",
                        onClick = { onOpenLayer(CustomizationLayer.PRESETS) }
                    ),
                    SettingsRowItem(
                        id = "speed_dial",
                        titleRes = R.string.speed_dial_title,
                        subtitleRes = R.string.settings_speed_dial_sub,
                        iconRes = OneDialIcons.Speed,
                        badgeColor = Color(0xFFA855F7),
                        keywords = "speed dial slots long press quick assign",
                        testTag = "settings_tool_speed_dial",
                        onClick = onOpenSpeedDial
                    ),
                    SettingsRowItem(
                        id = "insights",
                        titleRes = R.string.settings_insights_title,
                        subtitleRes = R.string.settings_insights_sub,
                        iconRes = OneDialIcons.Analytics,
                        badgeColor = Color(0xFF3B82F6),
                        keywords = "insights stats analytics talk time missed trend peak hours",
                        testTag = "settings_tool_insights",
                        onClick = onOpenInsights
                    ),
                    SettingsRowItem(
                        id = "blocklist",
                        titleRes = R.string.blocklist_title,
                        subtitleRes = R.string.settings_blocklist_sub,
                        iconRes = OneDialIcons.Block,
                        badgeColor = Color(0xFFF97316),
                        keywords = "blocklist spam rules prefix audit log screening",
                        testTag = "settings_tool_blocklist",
                        onClick = onOpenBlocklist
                    ),
                    SettingsRowItem(
                        id = "diagnostics",
                        titleRes = R.string.diag_title,
                        subtitleRes = R.string.settings_diag_sub,
                        iconRes = OneDialIcons.BugReport,
                        badgeColor = Color(0xFF64748B),
                        keywords = "diagnostics version memory database permissions slow frame fps",
                        testTag = "settings_tool_diagnostics",
                        onClick = onOpenDiagnostics
                    )
                )
            )
        )
    }

    val query = searchQuery.trim().lowercase()
    val filteredSections = if (query.isEmpty()) {
        sections
    } else {
        sections.mapNotNull { section ->
            val matched = section.items.filter { item ->
                stringResource(item.titleRes).lowercase().contains(query) ||
                    stringResource(item.subtitleRes).lowercase().contains(query) ||
                    item.keywords.contains(query)
            }
            if (matched.isEmpty()) null else section.copy(items = matched)
        }
    }

    val headerTint = if (extended.isDark) Color(0xFF6BA6FF) else MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Clean bold header matching reference layout
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = OneDialIcons.vector(OneDialIcons.ArrowBack),
                    contentDescription = stringResource(R.string.action_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.settings_header_title),
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Sleek full-width pill search bar
        SettingsPillSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onClear = { searchQuery = "" },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (!isDefaultDialer && !bannerDismissed && query.isEmpty()) {
                item(key = "default_dialer_strip") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 0.8.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable(onClick = onRequestDefaultDialer)
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = OneDialIcons.vector(OneDialIcons.PhoneInTalk),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.settings_default_dialer),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.settings_default_dialer_inactive),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(onClick = { bannerDismissed = true }) {
                                Icon(
                                    imageVector = OneDialIcons.vector(OneDialIcons.Close),
                                    contentDescription = stringResource(R.string.action_dismiss),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (filteredSections.isEmpty()) {
                item(key = "empty_search") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.settings_no_matches),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                filteredSections.forEach { section ->
                    item(key = "sec_${section.titleRes}") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(section.titleRes),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = headerTint,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        width = if (extended.isAmoled || extended.highContrastOutlines) 0.8.dp else 0.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                                            alpha = if (extended.isDark) 0.25f else 0.45f
                                        ),
                                        shape = RoundedCornerShape(24.dp)
                                    )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    section.items.forEachIndexed { index, item ->
                                        SettingsGroupedRow(item = item)
                                        if (index < section.items.lastIndex) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                                thickness = 0.5.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun SettingsPillSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(50.dp),
        modifier = modifier
            .height(50.dp)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(50.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = OneDialIcons.vector(OneDialIcons.Search),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_search_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = onClear) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Close),
                        contentDescription = stringResource(R.string.action_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupedRow(item: SettingsRowItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = item.onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(item.testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(item.badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = OneDialIcons.vector(item.iconRes),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = stringResource(item.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(item.subtitleRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = OneDialIcons.vector(OneDialIcons.ChevronRight),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(20.dp)
        )
    }
}
