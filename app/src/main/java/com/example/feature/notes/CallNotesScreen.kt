package com.example.feature.notes

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.CallNoteModel
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.OneUiCardRadius
import com.example.ui.theme.groupedItemShape
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CallNotesScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val notes by container.powerToolsRepository.notesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val customization by container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = com.example.core.domain.DialerCustomizationState()
    )
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<CallNoteModel?>(null) }
    val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    val filtered = remember(notes, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) notes else notes.filter {
            it.noteText.lowercase().contains(q) ||
                it.displayTitle.lowercase().contains(q) ||
                it.normalizedNumber.contains(q)
        }
    }

    val savedMsg = stringResource(R.string.notes_saved)
    val deletedMsg = stringResource(R.string.notes_deleted)

    com.example.core.ui.PrivacyLockGate(enabled = customization.privacyLockEnabled) {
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
            Text(stringResource(R.string.notes_title), style = MaterialTheme.typography.titleLarge)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.notes_search_hint)) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            leadingIcon = { Icon(OneDialIcons.vector(OneDialIcons.Search), contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(OneDialIcons.vector(OneDialIcons.Close), contentDescription = stringResource(R.string.action_clear))
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(OneUiCardRadius),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = OneDialIcons.vector(OneDialIcons.EditNote),
                            contentDescription = null,
                            tint = OneDialThemeTokens.colors.noteAmber
                        )
                        Text(stringResource(R.string.notes_empty_title), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(R.string.notes_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = filtered,
                    key = { _, note -> "note_${note.id}" }
                ) { index, note ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = groupedItemShape(index == 0, index == filtered.lastIndex),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { editingNote = note }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = note.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OneDialThemeTokens.colors.noteAmber
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = note.noteText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = dateFormat.format(Date(note.updatedAtUtc)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    scope.launch {
                                        container.powerToolsRepository.deleteNote(note.id)
                                        onShowSnackbar(deletedMsg)
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = OneDialIcons.vector(OneDialIcons.DeleteOutline),
                                    contentDescription = stringResource(R.string.action_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingNote?.let { note ->
        NoteEditorDialog(
            title = note.displayTitle,
            initialText = note.noteText,
            onDismiss = { editingNote = null },
            onSave = { updatedText ->
                scope.launch {
                    container.powerToolsRepository.saveNote(
                        rawNumber = note.normalizedNumber,
                        noteText = updatedText,
                        callId = note.callId,
                        existingId = note.id
                    )
                    onShowSnackbar(savedMsg)
                }
                editingNote = null
            }
        )
    }
    }
}

@Composable
fun NoteEditorDialog(
    title: String,
    initialText: String = "",
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var draft by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.notes_for_number, title)) },
        text = {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(stringResource(R.string.notes_input_hint)) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(draft) },
                enabled = draft.isNotBlank()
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
