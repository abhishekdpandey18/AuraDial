package com.example.feature.contacts

import android.content.Intent
import android.media.RingtoneManager
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.CallNoteModel
import com.example.core.domain.ContactCallThemeModel
import com.example.core.domain.ContactModel
import com.example.core.domain.DialerCustomizationState
import com.example.core.ui.ConnectedButtonGroup
import com.example.core.ui.ConnectedButtonOption
import com.example.core.ui.ContactAvatar
import com.example.core.ui.OneDialIcons
import com.example.ui.theme.OneDialThemeTokens

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContactProfileSheet(
    contact: ContactModel,
    notes: List<CallNoteModel>,
    preferredSim: Int?,
    customTheme: ContactCallThemeModel?,
    sim1Label: String,
    sim2Label: String,
    onSetPreferredSim: (Int?) -> Unit,
    onToggleEmergency: () -> Unit,
    onShowQr: () -> Unit,
    onShareVCard: () -> Unit,
    onDismiss: () -> Unit,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onWhatsApp: () -> Unit,
    onAddNote: () -> Unit,
    onCallScreen: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: () -> Unit
) {
    val extended = OneDialThemeTokens.colors
    val context = LocalContext.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (contact.isEmergency) {
                        Surface(
                            color = extended.missedRed.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.contacts_ice_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.missedRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (contact.isWorkProfile) {
                        Surface(
                            color = extended.messageBlue.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.contacts_work_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.messageBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onToggleEmergency) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Shield),
                            contentDescription = stringResource(R.string.contacts_ice_badge),
                            tint = if (contact.isEmergency) extended.missedRed else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = OneDialIcons.vector(if (contact.isStarred) OneDialIcons.Star else OneDialIcons.StarBorder),
                            contentDescription = stringResource(
                                if (contact.isStarred) R.string.contacts_favorite_remove else R.string.contacts_favorite_add
                            ),
                            tint = if (contact.isStarred) extended.noteAmber else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Edit),
                            contentDescription = stringResource(R.string.action_edit_contact)
                        )
                    }
                }
            }

            ContactAvatar(
                initials = contact.initials,
                colorIndex = contact.colorIndex,
                photoUri = contact.photoUri,
                size = 78.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(text = contact.displayName, style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum"),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 4.dp)
            ) {
                contact.label?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                contact.eventLabel?.takeIf { it.isNotBlank() }?.let { event ->
                    Surface(
                        color = extended.noteAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = event,
                            style = MaterialTheme.typography.labelSmall,
                            color = extended.noteAmber,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Primary circular action bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ProfileActionCircle(OneDialIcons.Call, stringResource(R.string.action_call), extended.callGreen, onCall)
                ProfileActionCircle(OneDialIcons.Chat, stringResource(R.string.action_message), extended.messageBlue, onMessage)
                ProfileActionCircle(OneDialIcons.Chat, stringResource(R.string.action_whatsapp), extended.whatsappGreen, onWhatsApp)
                ProfileActionCircle(OneDialIcons.EditNote, stringResource(R.string.action_add_note), extended.noteAmber, onAddNote)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Compact feature chips: Call Screen (w/ thumbnail swatch), QR, vCard, Ringtone
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AssistChip(
                    onClick = onCallScreen,
                    label = {
                        Text(
                            if (customTheme != null) {
                                stringResource(R.string.contacts_call_theme_assigned)
                            } else {
                                stringResource(R.string.contacts_call_screen_chip)
                            }
                        )
                    },
                    leadingIcon = {
                        if (customTheme != null) {
                            val palette = DialerCustomizationState.BUILT_IN_GRADIENTS
                                .getOrElse(customTheme.gradientPresetIndex) {
                                    DialerCustomizationState.BUILT_IN_GRADIENTS.first()
                                }
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(listOf(Color(palette[0]), Color(palette[1])))
                                    )
                            )
                        } else {
                            Icon(
                                imageVector = OneDialIcons.vector(OneDialIcons.AutoAwesome),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("contact_call_screen_chip")
                )
                AssistChip(
                    onClick = onShowQr,
                    label = { Text(stringResource(R.string.contacts_qr_share)) },
                    leadingIcon = {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Upload),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("contact_qr_chip")
                )
                AssistChip(
                    onClick = onShareVCard,
                    label = { Text(stringResource(R.string.contacts_vcard_share)) },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("contact_vcard_share_chip")
                )
                AssistChip(
                    onClick = {
                        val ringtoneIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(ringtoneIntent) }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_SOUND_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                        }
                    },
                    label = { Text(stringResource(R.string.contacts_ringtone_shortcut)) },
                    leadingIcon = {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.RingVolume),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(50.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preferred SIM selector pill (Auto | SIM 1 | SIM 2)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.contacts_preferred_sim),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                val options: List<ConnectedButtonOption<Int?>> = listOf(
                    ConnectedButtonOption(null, stringResource(R.string.contacts_sim_auto)),
                    ConnectedButtonOption(0, sim1Label),
                    ConnectedButtonOption(1, sim2Label)
                )
                ConnectedButtonGroup(
                    options = options,
                    selected = preferredSim,
                    onSelect = onSetPreferredSim
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.contacts_notes_header),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (notes.isEmpty()) {
                    Text(
                        text = stringResource(R.string.contacts_no_notes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    notes.take(3).forEach { note ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                        ) {
                            Text(
                                text = note.noteText,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileActionCircle(
    @DrawableRes iconRes: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = OneDialIcons.vector(iconRes), contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun CreateContactDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, label: String, eventLabel: String, isEmergency: Boolean, isWorkProfile: Boolean) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("Mobile") }
    var eventLabel by remember { mutableStateOf("") }
    var isEmergency by remember { mutableStateOf(false) }
    var isWorkProfile by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.contacts_new_contact_sheet)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.contacts_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(stringResource(R.string.contacts_phone_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.contacts_label_field)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eventLabel,
                    onValueChange = { eventLabel = it },
                    label = { Text(stringResource(R.string.contacts_event_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.contacts_ice_badge), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isEmergency, onCheckedChange = { isEmergency = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.contacts_work_badge), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isWorkProfile, onCheckedChange = { isWorkProfile = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, label, eventLabel, isEmergency, isWorkProfile) },
                enabled = name.isNotBlank() && phone.isNotBlank()
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun DuplicateContactsDialog(
    duplicates: List<Pair<String, List<ContactModel>>>,
    onSelectContact: (ContactModel) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.contacts_duplicates_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                duplicates.take(8).forEach { (number, items) ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = number,
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.primary
                            )
                            items.forEach { contact ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectContact(contact) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = contact.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = contact.label ?: "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}
