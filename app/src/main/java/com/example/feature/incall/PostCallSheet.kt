package com.example.feature.incall

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.OneDialThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostCallSheet(
    displayName: String,
    phoneNumber: String,
    onDismiss: () -> Unit,
    onSaveContact: () -> Unit,
    onAddNote: () -> Unit,
    onRemindMinutes: (Int) -> Unit,
    onWhatsApp: () -> Unit,
    onBlock: () -> Unit
) {
    val extended = OneDialThemeTokens.colors
    var showCustomDialog by remember { mutableStateOf(false) }
    var minutesInput by remember { mutableStateOf("30") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.postcall_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = displayName.ifBlank { phoneNumber },
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (displayName.isNotBlank() && displayName != phoneNumber) {
                Text(
                    text = phoneNumber,
                    style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                PostCallAction(
                    icon = OneDialIcons.vector(OneDialIcons.PersonAdd),
                    label = stringResource(R.string.action_save),
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = onSaveContact,
                    testTag = "postcall_save"
                )
                PostCallAction(
                    icon = OneDialIcons.vector(OneDialIcons.EditNote),
                    label = stringResource(R.string.action_add_note),
                    tint = extended.noteAmber,
                    onClick = onAddNote,
                    testTag = "postcall_note"
                )
                PostCallAction(
                    icon = OneDialIcons.vector(OneDialIcons.Chat),
                    label = stringResource(R.string.action_whatsapp),
                    tint = extended.whatsappGreen,
                    onClick = onWhatsApp,
                    testTag = "postcall_whatsapp"
                )
                PostCallAction(
                    icon = OneDialIcons.vector(OneDialIcons.Block),
                    label = stringResource(R.string.action_block),
                    tint = extended.missedRed,
                    onClick = onBlock,
                    testTag = "postcall_block"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = { onRemindMinutes(15) },
                    label = { Text(stringResource(R.string.postcall_remind_15m)) },
                    leadingIcon = {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Alarm),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("postcall_remind_15m")
                )
                FilterChip(
                    selected = false,
                    onClick = { onRemindMinutes(60) },
                    label = { Text(stringResource(R.string.postcall_remind_1h)) },
                    leadingIcon = {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.Alarm),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("postcall_remind_1h")
                )
                FilterChip(
                    selected = false,
                    onClick = { showCustomDialog = true },
                    label = { Text(stringResource(R.string.postcall_remind_custom)) },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("postcall_remind_custom")
                )
            }
        }
    }

    if (showCustomDialog) {
        val parsedMinutes = minutesInput.trim().toIntOrNull()
        val isValid = parsedMinutes != null && parsedMinutes in 1..1440
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            title = { Text(stringResource(R.string.postcall_custom_title)) },
            text = {
                OutlinedTextField(
                    value = minutesInput,
                    onValueChange = { raw ->
                        if (raw.length <= 4 && raw.all { it.isDigit() }) {
                            minutesInput = raw
                        }
                    },
                    label = { Text(stringResource(R.string.postcall_custom_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("postcall_custom_minutes_input")
                )
            },
            confirmButton = {
                Button(
                    enabled = isValid,
                    onClick = {
                        val mins = parsedMinutes ?: return@Button
                        showCustomDialog = false
                        onRemindMinutes(mins)
                    },
                    modifier = Modifier.testTag("postcall_custom_confirm")
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PostCallAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
