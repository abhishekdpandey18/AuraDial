package com.example.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.ui.OneDialIcons
import com.example.core.ui.amoledHairlineBorder
import com.example.ui.theme.groupedItemShape
import kotlinx.coroutines.withContext

@Composable
fun DiagnosticsScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val contactsCount by container.contactsRepository.countFlow.collectAsStateWithLifecycle(initialValue = 0)
    val callsCount by container.callLogRepository.countFlow.collectAsStateWithLifecycle(initialValue = 0)
    val notesCount by container.powerToolsRepository.notesCountFlow.collectAsStateWithLifecycle(initialValue = 0)
    val blockCount by container.powerToolsRepository.blockedCountFlow.collectAsStateWithLifecycle(initialValue = 0)
    val slowFrames by container.slowFrameTracker.slowFrameCount.collectAsStateWithLifecycle()
    val lastFrameMs by container.slowFrameTracker.lastFrameMs.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    var dbSizeKb by remember { mutableLongStateOf(0L) }
    var isDefaultDialer by remember { mutableStateOf(container.dialerController.isDefaultDialer()) }
    var hasContactsPerm by remember { mutableStateOf(container.systemSyncer.hasContactsPermission()) }
    var hasCallLogPerm by remember { mutableStateOf(container.systemSyncer.hasCallLogPermission()) }
    var hasCallPhonePerm by remember { mutableStateOf(container.dialerController.hasCallPhonePermission()) }

    LaunchedEffect(contactsCount, callsCount, notesCount, blockCount) {
        dbSizeKb = withContext(container.dispatchers.io) {
            container.databaseSizeBytes() / 1024L
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDefaultDialer = container.dialerController.isDefaultDialer()
                hasContactsPerm = container.systemSyncer.hasContactsPermission()
                hasCallLogPerm = container.systemSyncer.hasCallLogPermission()
                hasCallPhonePerm = container.dialerController.hasCallPhonePermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val memoryMb = remember {
        val rt = Runtime.getRuntime()
        val used = (rt.totalMemory() - rt.freeMemory()) / (1024L * 1024L)
        val max = rt.maxMemory() / (1024L * 1024L)
        "$used MB / $max MB"
    }

    val rows = listOf(
        stringResource(R.string.diag_app_version) to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        stringResource(R.string.diag_default_dialer) to stringResource(
            if (isDefaultDialer) R.string.diag_role_granted else R.string.diag_role_not_granted
        ),
        stringResource(R.string.diag_db_size) to "$dbSizeKb KB",
        stringResource(R.string.diag_contacts_cached) to contactsCount.toString(),
        stringResource(R.string.diag_calls_cached) to callsCount.toString(),
        stringResource(R.string.diag_notes_count) to notesCount.toString(),
        stringResource(R.string.diag_block_rules) to blockCount.toString(),
        stringResource(R.string.diag_memory) to memoryMb,
        stringResource(R.string.diag_low_ram) to stringResource(
            if (container.isLowRamDevice) R.string.diag_yes else R.string.diag_no
        ),
        stringResource(R.string.diag_slow_frames) to slowFrames.toString(),
        stringResource(R.string.diag_last_frame_ms) to "%.1f ms".format(lastFrameMs),
        stringResource(R.string.diag_perm_contacts) to stringResource(
            if (hasContactsPerm) R.string.diag_perm_granted else R.string.diag_perm_denied
        ),
        stringResource(R.string.diag_perm_call_log) to stringResource(
            if (hasCallLogPerm) R.string.diag_perm_granted else R.string.diag_perm_denied
        ),
        stringResource(R.string.diag_perm_call_phone) to stringResource(
            if (hasCallPhonePerm) R.string.diag_perm_granted else R.string.diag_perm_denied
        )
    )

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
            Text(stringResource(R.string.diag_title), style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            itemsIndexed(rows) { index, (label, value) ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = groupedItemShape(index == 0, index == rows.lastIndex),
                    border = amoledHairlineBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = { container.slowFrameTracker.reset() },
                    shape = RoundedCornerShape(50.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diag_reset_frames_button")
                ) {
                    Text(stringResource(R.string.diag_reset_frames))
                }
            }
        }
    }
}
