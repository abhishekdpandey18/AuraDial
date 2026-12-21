package com.example.feature.speeddial

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.SpeedDialModel
import com.example.core.ui.ContactAvatar
import com.example.core.ui.OneDialIcons
import com.example.core.ui.amoledHairlineBorder
import com.example.ui.theme.OneDialThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpeedDialScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val speedDials by container.powerToolsRepository.speedDialsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val contacts by container.contactsRepository.contactsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val speedDialMap = remember(speedDials) { speedDials.associateBy { it.digit } }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var pickingForDigit by remember { mutableStateOf<Int?>(null) }
    var actionTarget by remember { mutableStateOf<SpeedDialModel?>(null) }

    val assignedTemplate = stringResource(R.string.speed_dial_assigned)
    val clearedTemplate = stringResource(R.string.speed_dial_cleared)
    val noAppMsg = stringResource(R.string.error_no_app_available)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(OneDialIcons.vector(OneDialIcons.ArrowBack), contentDescription = stringResource(R.string.action_back))
            }
            Column {
                Text(stringResource(R.string.speed_dial_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.speed_dial_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Visual 3x3 Speed Dial Grid (Slot 1 = Voicemail badge, 2–9 = Assignable slots)
        val gridRows = remember {
            listOf(
                listOf(1, 2, 3),
                listOf(4, 5, 6),
                listOf(7, 8, 9)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            gridRows.forEach { rowDigits ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowDigits.forEach { digit ->
                        if (digit == 1) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(22.dp),
                                border = amoledHairlineBorder(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(118.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "1",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum"),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Icon(
                                        imageVector = OneDialIcons.vector(OneDialIcons.RingVolume),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "VM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            val assigned = speedDialMap[digit]
                            Surface(
                                color = if (assigned != null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(22.dp),
                                border = amoledHairlineBorder(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(118.dp)
                                    .clickable {
                                        if (assigned != null) actionTarget = assigned else pickingForDigit = digit
                                    }
                                    .testTag("speed_dial_slot_$digit")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (assigned != null) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = digit.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                                fontWeight = FontWeight.Bold,
                                                color = if (assigned != null) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (assigned != null) {
                                            Icon(
                                                imageVector = OneDialIcons.vector(OneDialIcons.Call),
                                                contentDescription = null,
                                                tint = OneDialThemeTokens.colors.callGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    if (assigned != null) {
                                        Text(
                                            text = assigned.displayName.substringBefore(' '),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = assigned.phoneNumber,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.Add),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.speed_dial_unassigned),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    actionTarget?.let { slot ->
        AlertDialog(
            onDismissRequest = { actionTarget = null },
            title = { Text("${slot.digit} • ${slot.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = slot.phoneNumber,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AssistChip(
                            onClick = {
                                if (!container.dialerController.openWhatsApp(slot.phoneNumber)) {
                                    onShowSnackbar(noAppMsg)
                                }
                                actionTarget = null
                            },
                            label = { Text(stringResource(R.string.action_whatsapp)) }
                        )
                        AssistChip(
                            onClick = {
                                val digits = PhoneNumberNormalizer.sanitizeForDialpad(slot.phoneNumber)
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/$digits"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure { onShowSnackbar(noAppMsg) }
                                actionTarget = null
                            },
                            label = { Text(stringResource(R.string.speed_dial_telegram)) }
                        )
                        AssistChip(
                            onClick = {
                                val digits = PhoneNumberNormalizer.sanitizeForDialpad(slot.phoneNumber)
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("sgnl://signal.me/#p/$digits"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }.onFailure { onShowSnackbar(noAppMsg) }
                                actionTarget = null
                            },
                            label = { Text(stringResource(R.string.speed_dial_signal)) }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        container.dialerController.placeCall(slot.phoneNumber)
                        actionTarget = null
                    }
                ) {
                    Text(stringResource(R.string.action_call))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            scope.launch {
                                container.powerToolsRepository.clearSpeedDial(slot.digit)
                                onShowSnackbar(clearedTemplate.format(slot.digit))
                            }
                            actionTarget = null
                        }
                    ) {
                        Text(stringResource(R.string.action_clear))
                    }
                    TextButton(
                        onClick = {
                            pickingForDigit = slot.digit
                            actionTarget = null
                        }
                    ) {
                        Text(stringResource(R.string.speed_dial_change))
                    }
                }
            }
        )
    }

    pickingForDigit?.let { digit ->
        AlertDialog(
            onDismissRequest = { pickingForDigit = null },
            title = { Text(stringResource(R.string.speed_dial_pick_contact, digit)) },
            text = {
                if (contacts.isEmpty()) {
                    Text(
                        text = stringResource(R.string.contacts_empty_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                        items(contacts, key = { "pick_${it.contactId}_${it.normalizedNumber}" }) { contact ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            container.powerToolsRepository.assignSpeedDial(digit, contact)
                                            onShowSnackbar(assignedTemplate.format(contact.displayName, digit))
                                        }
                                        pickingForDigit = null
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContactAvatar(
                                    initials = contact.initials,
                                    colorIndex = contact.colorIndex,
                                    photoUri = contact.photoUri,
                                    size = 36.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(contact.displayName, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        contact.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingForDigit = null }) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}
