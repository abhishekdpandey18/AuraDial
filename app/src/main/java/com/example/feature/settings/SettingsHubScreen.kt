package com.example.feature.settings

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.BottomBarStyle
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.ContactSortOrder
import com.example.core.domain.CustomizationLayer
import com.example.core.domain.DefaultSimPreference
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.RowDensity
import com.example.ui.theme.ThemeMode

private data class LayerTile(
    val layer: CustomizationLayer,
    val titleRes: Int,
    val iconRes: Int,
    val tint: Color,
    val badge: String
)

/**
 * Zero-Clutter 2-column compact icon-led Settings Hub for AuraDial's 10 Customization Layers.
 */
@Composable
fun SettingsHubScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onOpenLayer: (CustomizationLayer) -> Unit,
    onOpenCallerStudio: () -> Unit,
    onOpenSpeedDial: () -> Unit,
    onOpenDiagnostics: () -> Unit
) {
    val state by container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = DialerCustomizationState()
    )
    val lifecycleOwner = LocalLifecycleOwner.current
    var isDefaultDialer by remember { mutableStateOf(container.dialerController.isDefaultDialer()) }
    var searchQuery by remember { mutableStateOf("") }
    var bannerDismissed by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultDialer = container.dialerController.isDefaultDialer()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val tiles = listOf(
        LayerTile(
            CustomizationLayer.THEME,
            R.string.layer_theme,
            OneDialIcons.Palette,
            Color(0xFF7C3AED),
            when (state.themeMode) {
                ThemeMode.SYSTEM -> "System"
                ThemeMode.LIGHT -> "Light"
                ThemeMode.DARK -> "Dark"
                ThemeMode.AMOLED_BLACK -> "AMOLED"
            }
        ),
        LayerTile(
            CustomizationLayer.CALLER_STUDIO,
            R.string.layer_caller,
            OneDialIcons.AutoAwesome,
            Color(0xFF1C7DF7),
            when (state.callBackgroundType) {
                CallBackgroundType.GRADIENT -> "Grad"
                CallBackgroundType.IMAGE -> "Photo"
                CallBackgroundType.VIDEO -> "Video"
                CallBackgroundType.DEFAULT -> "Dark"
            }
        ),
        LayerTile(
            CustomizationLayer.KEYPAD,
            R.string.layer_keypad,
            OneDialIcons.Dialpad,
            Color(0xFF00B755),
            "${state.keypadDigitSizeSp}sp"
        ),
        LayerTile(
            CustomizationLayer.RECENTS,
            R.string.layer_recents,
            OneDialIcons.History,
            Color(0xFF0891B2),
            when (state.recentsDensity) {
                RowDensity.COMPACT -> "Compact"
                RowDensity.DEFAULT -> "Default"
                RowDensity.COMFORTABLE -> "Comfy"
            }
        ),
        LayerTile(
            CustomizationLayer.SWIPE,
            R.string.layer_swipe,
            OneDialIcons.Swipe,
            Color(0xFFEA580C),
            "${state.swipeTriggerPercent}%"
        ),
        LayerTile(
            CustomizationLayer.NAVIGATION,
            R.string.layer_navigation,
            OneDialIcons.ViewCarousel,
            Color(0xFF4F46E5),
            when (state.bottomBarStyle) {
                BottomBarStyle.DOCKED -> "Docked"
                BottomBarStyle.FLOATING_PILL -> "Pill"
                BottomBarStyle.MINIMAL_ICONS -> "Icons"
            }
        ),
        LayerTile(
            CustomizationLayer.CONTACTS,
            R.string.layer_contacts,
            OneDialIcons.Contacts,
            Color(0xFF059669),
            when (state.contactSortOrder) {
                ContactSortOrder.FIRST_NAME -> "First"
                ContactSortOrder.LAST_NAME -> "Last"
            }
        ),
        LayerTile(
            CustomizationLayer.SIM_BEHAVIOR,
            R.string.layer_sim,
            OneDialIcons.SimCard,
            Color(0xFF2563EB),
            when (state.defaultSimPreference) {
                DefaultSimPreference.ASK_EVERY_TIME -> "Ask"
                DefaultSimPreference.SIM_1 -> "SIM 1"
                DefaultSimPreference.SIM_2 -> "SIM 2"
            }
        ),
        LayerTile(
            CustomizationLayer.PROTECTION,
            R.string.layer_protection,
            OneDialIcons.Shield,
            Color(0xFFE53935),
            if (state.blockUnknownNumbers || state.contactsOnlyMode || state.quietHoursEnabled) "ON" else "OFF"
        ),
        LayerTile(
            CustomizationLayer.PRESETS,
            R.string.layer_presets,
            OneDialIcons.Tune,
            Color(0xFFDB2777),
            "5+"
        )
    )

    val q = searchQuery.trim().lowercase()
    val filteredTiles = if (q.isEmpty()) tiles else {
        tiles.filter { tile ->
            stringResource(tile.titleRes).lowercase().contains(q) ||
                tile.layer.name.lowercase().contains(q) ||
                tile.badge.lowercase().contains(q)
        }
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
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onOpenDiagnostics) {
                Icon(OneDialIcons.vector(OneDialIcons.BugReport), contentDescription = stringResource(R.string.diag_title))
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.settings_search_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Search), contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(OneDialIcons.vector(OneDialIcons.Close), contentDescription = stringResource(R.string.action_clear))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("settings_search_input")
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Dismissible Default Dialer Role top strip
            if (!bannerDismissed) {
                item(span = { GridItemSpan(2) }) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onRequestDefaultDialer)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(OneDialIcons.vector(OneDialIcons.PhoneInTalk), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(stringResource(R.string.settings_default_dialer), style = MaterialTheme.typography.labelLarge, maxLines = 1)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(
                                    color = if (isDefaultDialer) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(50.dp)
                                ) {
                                    Text(
                                        text = stringResource(if (isDefaultDialer) R.string.settings_default_dialer_active else R.string.settings_default_dialer_inactive),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                if (!isDefaultDialer) {
                                    IconButton(onClick = { bannerDismissed = true }) {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.Close),
                                            contentDescription = stringResource(R.string.action_dismiss),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 10-Layer 2-column compact cards
            items(filteredTiles, key = { it.layer.name }) { tile ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .clickable {
                            if (tile.layer == CustomizationLayer.CALLER_STUDIO) onOpenCallerStudio()
                            else onOpenLayer(tile.layer)
                        }
                        .testTag("settings_layer_${tile.layer.name.lowercase()}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(tile.tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = OneDialIcons.vector(tile.iconRes),
                                    contentDescription = null,
                                    tint = tile.tint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(50.dp)
                            ) {
                                Text(
                                    text = tile.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(tile.titleRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom quick utility rows
            item(span = { GridItemSpan(2) }) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenSpeedDial)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(OneDialIcons.vector(OneDialIcons.Speed), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(stringResource(R.string.speed_dial_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text("2–9", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
