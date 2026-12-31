package com.example.feature.studio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.ContactCallThemeModel
import com.example.core.domain.ContactModel
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.ui.ContactAvatar
import com.example.core.ui.OneDialIcons

/**
 * Dedicated per-contact Call Screen override manager inside Caller Studio (Layer 2).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactCallScreensSheet(
    overrides: List<ContactCallThemeModel>,
    contacts: List<ContactModel>,
    onDismiss: () -> Unit,
    onEditOverride: (number: String, displayName: String) -> Unit,
    onDeleteOverride: (number: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showPicker by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val contactsByNormalized = remember(contacts) {
        contacts.associateBy { it.normalizedNumber }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (showPicker) stringResource(R.string.studio_pick_contact) else stringResource(R.string.studio_contact_screens),
                    style = MaterialTheme.typography.titleLarge
                )
                if (showPicker) {
                    TextButton(onClick = { showPicker = false; searchQuery = "" }) {
                        Text(stringResource(R.string.action_back))
                    }
                } else {
                    Button(
                        onClick = { showPicker = true },
                        shape = RoundedCornerShape(50.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("studio_assign_contact_button")
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Add),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.studio_assign_contact))
                    }
                }
            }

            if (showPicker) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.contacts_search_hint)) },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Search), contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                val filtered = remember(contacts, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) contacts
                    else contacts.filter {
                        it.displayName.lowercase().contains(q) || it.phoneNumber.contains(q)
                    }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.contacts_empty_title),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(filtered, key = { "pick_${it.contactId}_${it.normalizedNumber}" }) { contact ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onEditOverride(contact.phoneNumber, contact.displayName)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ContactAvatar(
                                        initials = contact.initials,
                                        colorIndex = contact.colorIndex,
                                        photoUri = contact.photoUri,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = PhoneNumberNormalizer.formatForDisplay(contact.phoneNumber),
                                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Icon(
                                        imageVector = OneDialIcons.vector(OneDialIcons.AutoAwesome),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (overrides.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = OneDialIcons.vector(OneDialIcons.PhotoLibrary),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.studio_no_overrides),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(overrides, key = { "ovr_${it.normalizedNumber}" }) { theme ->
                            val contact = contactsByNormalized[theme.normalizedNumber]
                            val label = contact?.displayName ?: PhoneNumberNormalizer.formatForDisplay(theme.normalizedNumber)
                            val badge = when (theme.backgroundType) {
                                CallBackgroundType.VIDEO -> stringResource(R.string.studio_bg_video)
                                CallBackgroundType.IMAGE -> stringResource(R.string.studio_bg_photo)
                                CallBackgroundType.GRADIENT -> stringResource(R.string.studio_gradient)
                                CallBackgroundType.DEFAULT -> stringResource(R.string.studio_bg_dark)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onEditOverride(contact?.phoneNumber ?: theme.normalizedNumber, label)
                                        onDismiss()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ContactAvatar(
                                        initials = contact?.initials ?: label.take(2),
                                        colorIndex = contact?.colorIndex ?: kotlin.math.abs(theme.normalizedNumber.hashCode()),
                                        photoUri = contact?.photoUri,
                                        size = 40.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "$badge • ${theme.zoomPercent}% • ${theme.rotationDeg}°",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(onClick = { onDeleteOverride(theme.normalizedNumber) }) {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.DeleteOutline),
                                            contentDescription = stringResource(R.string.action_delete),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
