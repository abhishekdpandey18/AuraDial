package com.example.feature.recents

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.domain.CallLogGrouper
import com.example.core.domain.CallLogModel
import com.example.core.domain.CallTypeCompat
import com.example.core.ui.ContactAvatar
import com.example.core.ui.OneDialIcons
import com.example.core.ui.amoledHairlineBorder
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.groupedItemShape
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Full per-contact call timeline sheet with CSV and plain-text export via Android share sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallHistorySheet(
    displayName: String,
    phoneNumber: String,
    initials: String,
    colorIndex: Int,
    photoUri: String?,
    entries: List<CallLogModel>,
    onCall: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val extended = OneDialThemeTokens.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateTimeFmt = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }
    val totalDuration = remember(entries) { entries.sumOf { it.durationSeconds } }
    val formattedTotal = remember(totalDuration) { CallLogGrouper.formatDuration(totalDuration) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ContactAvatar(
                    initials = initials,
                    colorIndex = colorIndex,
                    photoUri = photoUri,
                    size = 48.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName.ifBlank { phoneNumber },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.recents_history_summary, entries.size, formattedTotal),
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onCall,
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier.testTag("history_call_button")
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Call),
                        contentDescription = stringResource(R.string.action_call),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_call))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val csv = buildCsvExport(displayName, phoneNumber, entries, dateTimeFmt)
                        shareText(context, "$displayName - Call History CSV", csv, "text/csv")
                    },
                    enabled = entries.isNotEmpty(),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_export_csv_button")
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Download),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.recents_export_csv), maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        val plain = buildTextExport(displayName, phoneNumber, entries, dateTimeFmt)
                        shareText(context, "$displayName - Call History", plain, "text/plain")
                    },
                    enabled = entries.isNotEmpty(),
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("history_export_text_button")
                ) {
                    Icon(
                        imageVector = OneDialIcons.vector(OneDialIcons.Share),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.recents_export_text), maxLines = 1)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            if (entries.isEmpty()) {
                Text(
                    text = stringResource(R.string.recents_history_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        items = entries,
                        key = { _, item -> "hist_${item.callId}" },
                        contentType = { _, _ -> "history_row" }
                    ) { index, item ->
                        val shape = groupedItemShape(
                            isFirst = index == 0,
                            isLast = index == entries.lastIndex,
                            outerRadius = extended.cardCornerRadius
                        )
                        val (iconRes, tint, labelRes) = when (item.callType) {
                            CallTypeCompat.OUTGOING -> Triple(OneDialIcons.CallMade, extended.callGreen, R.string.recents_type_outgoing)
                            CallTypeCompat.MISSED -> Triple(OneDialIcons.CallMissed, extended.missedRed, R.string.recents_type_missed)
                            CallTypeCompat.REJECTED -> Triple(OneDialIcons.CallMissed, extended.missedRed, R.string.recents_type_rejected)
                            CallTypeCompat.BLOCKED -> Triple(OneDialIcons.Block, extended.missedRed, R.string.recents_type_blocked)
                            else -> Triple(OneDialIcons.CallReceived, extended.messageBlue, R.string.recents_type_incoming)
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = shape,
                            border = amoledHairlineBorder(),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(tint.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = OneDialIcons.vector(iconRes),
                                        contentDescription = null,
                                        tint = tint,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tint,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = dateTimeFmt.format(Date(item.timestampUtcMillis)),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    item.notePreview?.takeIf { it.isNotBlank() }?.let { note ->
                                        Text(
                                            text = note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = extended.noteAmber,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = if (item.durationSeconds > 0L) {
                                            CallLogGrouper.formatDuration(item.durationSeconds)
                                        } else {
                                            stringResource(R.string.recents_duration_zero)
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    item.simLabel?.let { sim ->
                                        Text(
                                            text = sim,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

private fun callTypeName(type: Int): String = when (type) {
    CallTypeCompat.INCOMING -> "Incoming"
    CallTypeCompat.OUTGOING -> "Outgoing"
    CallTypeCompat.MISSED -> "Missed"
    CallTypeCompat.REJECTED -> "Rejected"
    CallTypeCompat.BLOCKED -> "Blocked"
    else -> "Call"
}

private fun buildCsvExport(
    name: String,
    number: String,
    entries: List<CallLogModel>,
    dateTimeFmt: SimpleDateFormat
): String = buildString {
    appendLine("Name,Number,Type,Date,DurationSeconds,SIM,Note")
    val safeName = name.replace("\"", "\"\"")
    val safeNumber = number.replace("\"", "\"\"")
    entries.forEach { e ->
        val date = dateTimeFmt.format(Date(e.timestampUtcMillis)).replace("\"", "\"\"")
        val sim = (e.simLabel ?: "").replace("\"", "\"\"")
        val note = (e.notePreview ?: "").replace("\n", " ").replace("\"", "\"\"")
        appendLine("\"$safeName\",\"$safeNumber\",${callTypeName(e.callType)},\"$date\",${e.durationSeconds},\"$sim\",\"$note\"")
    }
}

private fun buildTextExport(
    name: String,
    number: String,
    entries: List<CallLogModel>,
    dateTimeFmt: SimpleDateFormat
): String = buildString {
    appendLine("$name ($number)")
    appendLine("Calls: ${entries.size}")
    appendLine("---")
    entries.forEach { e ->
        val date = dateTimeFmt.format(Date(e.timestampUtcMillis))
        val dur = if (e.durationSeconds > 0L) CallLogGrouper.formatDuration(e.durationSeconds) else "Unanswered"
        append("[$date] ${callTypeName(e.callType)} • $dur")
        e.simLabel?.let { append(" • $it") }
        e.notePreview?.takeIf { it.isNotBlank() }?.let { append(" — $it") }
        appendLine()
    }
}

private fun shareText(context: android.content.Context, subject: String, body: String, mimeType: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, subject))
    }
}
