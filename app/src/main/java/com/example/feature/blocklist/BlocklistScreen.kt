package com.example.feature.blocklist

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.BlockMatchType
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.OneUiCardRadius
import com.example.ui.theme.groupedItemShape
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlocklistScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val rules by container.powerToolsRepository.blockedRulesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val auditLogs by container.powerToolsRepository.blockedAuditFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var showAddDialog by remember { mutableStateOf(false) }
    var isDefaultDialer by remember { mutableStateOf(container.dialerController.isDefaultDialer()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultDialer = container.dialerController.isDefaultDialer()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val addedMsg = stringResource(R.string.blocklist_rule_added)
    val removedMsg = stringResource(R.string.blocklist_rule_removed)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(OneDialIcons.vector(OneDialIcons.Add), contentDescription = stringResource(R.string.blocklist_add_rule))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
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
                    Text(stringResource(R.string.blocklist_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(R.string.blocklist_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isDefaultDialer) {
                Surface(
                    color = OneDialThemeTokens.colors.noteAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.blocklist_default_dialer_note),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (rules.isEmpty()) {
                    item(key = "rules_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(OneUiCardRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    OneDialIcons.vector(OneDialIcons.Block),
                                    contentDescription = null,
                                    tint = OneDialThemeTokens.colors.missedRed
                                )
                                Text(
                                    stringResource(R.string.blocklist_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(
                        items = rules,
                        key = { _, r -> "rule_${r.id}" }
                    ) { index, rule ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = groupedItemShape(index == 0, index == rules.lastIndex),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    OneDialIcons.vector(OneDialIcons.Block),
                                    contentDescription = null,
                                    tint = OneDialThemeTokens.colors.missedRed
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (rule.matchType == BlockMatchType.UNKNOWN) {
                                            stringResource(R.string.blocklist_type_unknown)
                                        } else {
                                            rule.pattern
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = when (rule.matchType) {
                                                BlockMatchType.EXACT -> stringResource(R.string.blocklist_type_exact)
                                                BlockMatchType.PREFIX -> stringResource(R.string.blocklist_type_prefix)
                                                BlockMatchType.UNKNOWN -> stringResource(R.string.blocklist_type_unknown)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        rule.label?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (rule.blockedCount > 0) {
                                            Text(
                                                text = stringResource(R.string.blocklist_blocked_count, rule.blockedCount),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = OneDialThemeTokens.colors.missedRed
                                            )
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        scope.launch {
                                            container.powerToolsRepository.removeBlockRule(rule.id)
                                            onShowSnackbar(removedMsg)
                                        }
                                    }
                                ) {
                                    Icon(
                                        OneDialIcons.vector(OneDialIcons.DeleteOutline),
                                        contentDescription = stringResource(R.string.action_unblock)
                                    )
                                }
                            }
                        }
                    }
                }

                // Local Blocked Call Audit Log
                item(key = "audit_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 18.dp, bottom = 6.dp, start = 4.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.settings_audit_log),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (auditLogs.isNotEmpty()) {
                            TextButton(onClick = { scope.launch { container.powerToolsRepository.clearBlockedAudit() } }) {
                                Text(stringResource(R.string.settings_audit_clear))
                            }
                        }
                    }
                }
                if (auditLogs.isEmpty()) {
                    item(key = "audit_empty") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(OneUiCardRadius),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = stringResource(R.string.settings_audit_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = auditLogs,
                        key = { _, a -> "audit_${a.id}" }
                    ) { index, audit ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = groupedItemShape(index == 0, index == auditLogs.lastIndex),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = audit.rawNumber,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = audit.reason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = audit.actionTaken,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OneDialThemeTokens.colors.missedRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var matchType by remember { mutableStateOf(BlockMatchType.PREFIX) }
        var pattern by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(stringResource(R.string.blocklist_add_rule)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            BlockMatchType.EXACT to R.string.blocklist_type_exact,
                            BlockMatchType.PREFIX to R.string.blocklist_type_prefix,
                            BlockMatchType.UNKNOWN to R.string.blocklist_type_unknown
                        ).forEach { (type, resId) ->
                            FilterChip(
                                selected = matchType == type,
                                onClick = { matchType = type },
                                label = { Text(stringResource(resId)) }
                            )
                        }
                    }
                    if (matchType != BlockMatchType.UNKNOWN) {
                        OutlinedTextField(
                            value = pattern,
                            onValueChange = { pattern = it },
                            label = { Text(stringResource(R.string.blocklist_pattern_hint)) },
                            supportingText = { Text(stringResource(R.string.blocklist_wildcard_hint)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(R.string.blocklist_label_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            container.powerToolsRepository.addBlockRule(pattern, matchType, label)
                            onShowSnackbar(addedMsg)
                        }
                        showAddDialog = false
                    },
                    enabled = matchType == BlockMatchType.UNKNOWN || pattern.isNotBlank()
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
