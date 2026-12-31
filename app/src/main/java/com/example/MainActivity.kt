package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.annotation.DrawableRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.core.telecom.CallerFastCache
import com.example.core.ui.OneDialIcons
import com.example.core.ui.OneDialMotion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.common.AppContainer
import com.example.core.domain.BlockMatchType
import com.example.core.domain.BottomBarStyle
import com.example.core.domain.CustomizationLayer
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.DialerTabId
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.RecentsFilter
import com.example.core.domain.StartTabOption
import com.example.core.telecom.CallbackReminderScheduler
import com.example.core.telecom.SimulatedCallController
import com.example.feature.blocklist.BlocklistScreen
import com.example.feature.contacts.ContactsScreen
import com.example.feature.contacts.ContactsViewModel
import com.example.feature.incall.PostCallSheet
import com.example.feature.keypad.KeypadScreen
import com.example.feature.keypad.KeypadViewModel
import com.example.feature.notes.CallNotesScreen
import com.example.feature.notes.NoteEditorDialog
import com.example.feature.recents.RecentsScreen
import com.example.feature.recents.RecentsViewModel
import com.example.feature.settings.DiagnosticsScreen
import com.example.feature.settings.LayerDetailScreen
import com.example.feature.settings.SettingsHubScreen
import com.example.feature.speeddial.SpeedDialScreen
import com.example.feature.stats.CallStatsScreen
import com.example.feature.studio.CallerStudioScreen
import com.example.ui.theme.OneDialTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private object Routes {
    const val KEYPAD = "keypad"
    const val RECENTS = "recents"
    const val CONTACTS = "contacts"
    const val STATS = "stats"
    const val NOTES = "notes"
    const val BLOCKLIST = "blocklist"
    const val SPEED_DIAL = "speed_dial"
    const val SETTINGS = "settings"
    const val LAYER_DETAIL = "layer/{layerName}"
    const val CALLER_STUDIO = "caller_studio"
    const val CALLER_STUDIO_CONTACT = "caller_studio_contact"
    const val DIAGNOSTICS = "diagnostics"

    fun layerDetail(layer: CustomizationLayer): String = "layer/${layer.name}"
}

private data class TopTab(
    val id: DialerTabId,
    val route: String,
    val labelRes: Int,
    @DrawableRes val iconRes: Int
)

private val ALL_TOP_TABS: Map<DialerTabId, TopTab> = mapOf(
    DialerTabId.KEYPAD to TopTab(DialerTabId.KEYPAD, Routes.KEYPAD, R.string.tab_keypad, OneDialIcons.Dialpad),
    DialerTabId.RECENTS to TopTab(DialerTabId.RECENTS, Routes.RECENTS, R.string.tab_recents, OneDialIcons.History),
    DialerTabId.CONTACTS to TopTab(DialerTabId.CONTACTS, Routes.CONTACTS, R.string.tab_contacts, OneDialIcons.Contacts),
    DialerTabId.STATS to TopTab(DialerTabId.STATS, Routes.STATS, R.string.tab_stats, OneDialIcons.Analytics)
)

private fun DialerTabId.toRoute(): String = when (this) {
    DialerTabId.KEYPAD -> Routes.KEYPAD
    DialerTabId.RECENTS -> Routes.RECENTS
    DialerTabId.CONTACTS -> Routes.CONTACTS
    DialerTabId.STATS -> Routes.STATS
}

private fun String.toTabIdOrNull(): DialerTabId? = when (this) {
    Routes.KEYPAD -> DialerTabId.KEYPAD
    Routes.RECENTS -> DialerTabId.RECENTS
    Routes.CONTACTS -> DialerTabId.CONTACTS
    Routes.STATS -> DialerTabId.STATS
    else -> null
}

class MainActivity : ComponentActivity() {

    private val pendingTelNumber = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        OneDialMotion.requestHighestRefreshRate(window)

        handleIncomingIntent(intent)
        val app = application as OneDialApp

        setContent {
            val customization by app.container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
                initialValue = DialerCustomizationState()
            )
            val incomingNumber by pendingTelNumber.collectAsStateWithLifecycle()
            val shortcutRoute by pendingShortcutRoute.collectAsStateWithLifecycle()
            val openMissedFilter by pendingOpenMissedFilter.collectAsStateWithLifecycle()

            LaunchedEffect(customization.flagSecureEnabled) {
                if (customization.flagSecureEnabled) {
                    window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            LaunchedEffect(customization.appLocaleTag) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val localeManager = getSystemService(android.app.LocaleManager::class.java)
                    val target = if (customization.appLocaleTag.isBlank()) {
                        android.os.LocaleList.getEmptyLocaleList()
                    } else {
                        android.os.LocaleList.forLanguageTags(customization.appLocaleTag)
                    }
                    if (localeManager != null && localeManager.applicationLocales != target) {
                        runCatching { localeManager.applicationLocales = target }
                    }
                }
            }

            OneDialTheme(
                themeMode = customization.themeMode,
                useDynamicColor = customization.useDynamicColor,
                accentHex = customization.accentHex,
                cardCornerRadiusDp = customization.cardCornerRadiusDp,
                surfaceStyle = customization.surfaceStyle,
                fontFamily = customization.fontFamily,
                cardBorderWidthDp = customization.cardBorderWidthDp,
                cardBorderOpacityPercent = customization.cardBorderOpacityPercent,
                dialogCornerRadiusDp = customization.dialogCornerRadiusDp,
                sheetScrimOpacityPercent = customization.sheetScrimOpacityPercent,
                highContrastOutlines = customization.highContrastOutlines
            ) {
                OneDialAppRoot(
                    container = app.container,
                    customization = customization,
                    incomingTelNumber = incomingNumber,
                    onConsumeIncomingNumber = { pendingTelNumber.value = null },
                    shortcutRoute = shortcutRoute,
                    onConsumeShortcutRoute = { pendingShortcutRoute.value = null },
                    openMissedFilter = openMissedFilter,
                    onConsumeOpenMissedFilter = { pendingOpenMissedFilter.value = false }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (application as? OneDialApp)?.container?.slowFrameTracker?.start()
    }

    override fun onPause() {
        (application as? OneDialApp)?.container?.slowFrameTracker?.stop()
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        when (intent.action) {
            ACTION_TEST_CALL -> {
                SimulatedCallController.scheduleTestCall(applicationContext, delaySeconds = 0)
                intent.action = null
                return
            }
            ACTION_OPEN_KEYPAD -> {
                pendingShortcutRoute.value = Routes.KEYPAD
                intent.action = null
                return
            }
            ACTION_OPEN_FAVORITES -> {
                pendingShortcutRoute.value = Routes.CONTACTS
                intent.action = null
                return
            }
            ACTION_OPEN_MISSED -> {
                pendingOpenMissedFilter.value = true
                pendingShortcutRoute.value = Routes.RECENTS
                intent.action = null
                return
            }
        }
        if (intent.action == Intent.ACTION_DIAL || intent.action == Intent.ACTION_VIEW) {
            val scheme = intent.data?.scheme
            if (scheme.equals("tel", ignoreCase = true)) {
                val raw = intent.data?.schemeSpecificPart.orEmpty()
                val sanitized = PhoneNumberNormalizer.sanitizeForDialpad(raw)
                if (sanitized.isNotEmpty()) {
                    pendingTelNumber.value = sanitized
                }
            }
        }
    }

    private val pendingShortcutRoute = MutableStateFlow<String?>(null)
    private val pendingOpenMissedFilter = MutableStateFlow(false)

    companion object {
        const val ACTION_TEST_CALL = "com.example.ACTION_TEST_CALL"
        const val ACTION_OPEN_KEYPAD = "com.example.ACTION_OPEN_KEYPAD"
        const val ACTION_OPEN_FAVORITES = "com.example.ACTION_OPEN_FAVORITES"
        const val ACTION_OPEN_MISSED = "com.example.ACTION_OPEN_MISSED"
    }
}

@Composable
private fun OneDialAppRoot(
    container: AppContainer,
    customization: DialerCustomizationState,
    incomingTelNumber: String?,
    onConsumeIncomingNumber: () -> Unit,
    shortcutRoute: String? = null,
    onConsumeShortcutRoute: () -> Unit = {},
    openMissedFilter: Boolean = false,
    onConsumeOpenMissedFilter: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val keypadViewModel: KeypadViewModel = viewModel(
        factory = savedStateViewModelFactory { handle -> KeypadViewModel(handle, container) }
    )
    val recentsViewModel: RecentsViewModel = viewModel(
        factory = savedStateViewModelFactory { handle -> RecentsViewModel(handle, container) }
    )
    val contactsViewModel: ContactsViewModel = viewModel(
        factory = savedStateViewModelFactory { handle -> ContactsViewModel(handle, container) }
    )

    var showPermissionRationale by remember { mutableStateOf(false) }
    var noteDialogTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var contactStudioTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var didApplyStartTab by rememberSaveable { mutableStateOf(false) }
    var recentsScrollTopTrigger by remember { mutableIntStateOf(0) }
    var contactsScrollTopTrigger by remember { mutableIntStateOf(0) }
    var dismissedMissedCount by remember { mutableIntStateOf(-1) }
    var hasContactsPerm by remember { mutableStateOf(container.systemSyncer.hasContactsPermission()) }
    var hasCallLogPerm by remember { mutableStateOf(container.systemSyncer.hasCallLogPermission()) }

    val recentsState by recentsViewModel.uiState.collectAsStateWithLifecycle()
    val rawMissedCount = recentsState.missedCount
    val missedBadgeCount = if (dismissedMissedCount == rawMissedCount || rawMissedCount <= 0) 0 else rawMissedCount

    val postCallSummary by SimulatedCallController.postCallSummary.collectAsStateWithLifecycle()

    val visibleTabs = remember(customization.tabOrder, customization.hiddenTabs, customization.showStatsTab) {
        customization.visibleTabsInOrder().mapNotNull { ALL_TOP_TABS[it] }
    }

    val requiredPermissions = remember {
        buildList {
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.WRITE_CALL_LOG)
            add(Manifest.permission.CALL_PHONE)
            add(Manifest.permission.READ_PHONE_STATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
    }

    val refreshPermissions: () -> Unit = {
        hasContactsPerm = container.systemSyncer.hasContactsPermission()
        hasCallLogPerm = container.systemSyncer.hasCallLogPermission()
        keypadViewModel.refreshSims()
        recentsViewModel.refreshPermissionState()
        contactsViewModel.refreshPermissionState()
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPermissions()
    }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        keypadViewModel.refreshSims()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { (context as? ComponentActivity)?.reportFullyDrawn() }
        container.customizationRepository.ensureDefaultRejectTemplates()
        // Warm RAM CallerFastCache off the main thread for sub-millisecond incoming-call wakes.
        launch(container.dispatchers.io) {
            combine(
                container.contactsRepository.contactsFlow,
                container.database.contactCallThemeDao().observeAll()
            ) { contacts, themes ->
                contacts to themes.mapTo(mutableSetOf()) { it.normalizedNumber }
            }
                .flowOn(container.dispatchers.io)
                .collect { (contacts, themeNumbers) ->
                    CallerFastCache.warmFromContacts(contacts, themeNumbers)
                }
        }
    }

    LaunchedEffect(hasContactsPerm) {
        if (hasContactsPerm) {
            container.contactsRepository.syncSystemContacts()
            container.systemSyncer.observeContactsChanges().collect {
                container.contactsRepository.syncSystemContacts()
            }
        }
    }

    LaunchedEffect(hasCallLogPerm) {
        if (hasCallLogPerm) {
            container.callLogRepository.syncSystemCallLogs()
            container.systemSyncer.observeCallLogChanges().collect {
                container.callLogRepository.syncSystemCallLogs()
            }
        }
    }

    // Resolve configured Start Tab once when persisted customization loads
    LaunchedEffect(Unit) {
        if (!didApplyStartTab) {
            val persisted = container.customizationRepository.stateFlow.first()
            val allowedRoutes = persisted.visibleTabsInOrder().map { it.toRoute() }
            val configuredRoute = when (persisted.startTab) {
                StartTabOption.KEYPAD -> Routes.KEYPAD
                StartTabOption.RECENTS -> Routes.RECENTS
                StartTabOption.CONTACTS -> Routes.CONTACTS
                StartTabOption.LAST_USED -> persisted.lastUsedTab.toRoute()
            }
            val targetRoute = if (configuredRoute in allowedRoutes) configuredRoute else allowedRoutes.first()
            if (targetRoute != Routes.KEYPAD && incomingTelNumber.isNullOrEmpty() && shortcutRoute.isNullOrEmpty()) {
                navController.navigate(targetRoute) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
            didApplyStartTab = true
        }
    }

    LaunchedEffect(incomingTelNumber) {
        if (!incomingTelNumber.isNullOrEmpty()) {
            keypadViewModel.setInputFromIntent(incomingTelNumber)
            navController.navigate(Routes.KEYPAD) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeIncomingNumber()
        }
    }

    LaunchedEffect(shortcutRoute, openMissedFilter) {
        if (openMissedFilter) {
            recentsViewModel.selectFilter(RecentsFilter.MISSED)
            onConsumeOpenMissedFilter()
        }
        if (!shortcutRoute.isNullOrEmpty()) {
            navController.navigate(shortcutRoute) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            onConsumeShortcutRoute()
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.KEYPAD
    val isTopTab = visibleTabs.any { it.route == currentRoute }

    LaunchedEffect(currentRoute, rawMissedCount) {
        if (currentRoute == Routes.RECENTS) {
            dismissedMissedCount = rawMissedCount
        }
    }

    val navigateToTab: (TopTab) -> Unit = { tab ->
        if (currentRoute == tab.route) {
            if (customization.tapActiveTabScrollTop) {
                when (tab.id) {
                    DialerTabId.RECENTS -> recentsScrollTopTrigger++
                    DialerTabId.CONTACTS -> contactsScrollTopTrigger++
                    else -> Unit
                }
            }
        } else {
            if (tab.id == DialerTabId.RECENTS && customization.autoClearMissedBadge) {
                dismissedMissedCount = rawMissedCount
                container.missedCallNotificationManager.cancelAll()
            }
            scope.launch {
                container.customizationRepository.update { it.copy(lastUsedTab = tab.id) }
            }
            navController.navigate(tab.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    val showUndoMessage: (String, String, () -> Unit, () -> Unit) -> Unit = { msg, actionLabel, onUndo, onCommit ->
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            var completed = false
            val autoDismissJob = launch {
                delay(4000L)
                snackbarHostState.currentSnackbarData?.dismiss()
            }
            try {
                val result = snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = actionLabel,
                    duration = SnackbarDuration.Indefinite
                )
                autoDismissJob.cancel()
                completed = true
                if (result == SnackbarResult.ActionPerformed) {
                    onUndo()
                } else {
                    onCommit()
                }
            } catch (e: CancellationException) {
                autoDismissJob.cancel()
                if (!completed) {
                    container.appScope.launch { onCommit() }
                }
                throw e
            }
        }
    }

    val requestDefaultDialer: () -> Unit = {
        val intent = container.dialerController.createRequestDefaultDialerIntent()
        if (intent != null) {
            runCatching { roleLauncher.launch(intent) }
        }
    }

    val noteSavedMsg = stringResource(R.string.notes_saved)
    val reminderTemplate = stringResource(R.string.postcall_reminder_set)
    val blockedToastTemplate = stringResource(R.string.recents_blocked_toast)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            bottomBar = {
                if (isTopTab && !useRail) {
                    AdaptiveBottomBar(
                        tabs = visibleTabs,
                        currentRoute = currentRoute,
                        style = customization.bottomBarStyle,
                        labelMode = customization.bottomBarLabels,
                        pillMarginDp = customization.floatingPillMarginDp,
                        missedBadgeCount = missedBadgeCount,
                        onSelectTab = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(innerPadding)
            ) {
                if (isTopTab && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        visibleTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        label = label,
                                        missedBadgeCount = if (tab.id == DialerTabId.RECENTS) missedBadgeCount else 0
                                    )
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val liveCall by com.example.core.telecom.CallStateHolder.callState.collectAsStateWithLifecycle()
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (liveCall.hasCall) {
                            val isPillBanner = customization.returnBannerStyle == com.example.core.domain.ReturnBannerStyle.PILL
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (isPillBanner) 16.dp else 0.dp, vertical = if (isPillBanner) 4.dp else 0.dp)
                            ) {
                                Surface(
                                    color = com.example.ui.theme.OneDialThemeTokens.colors.callGreen,
                                    shape = if (isPillBanner) RoundedCornerShape(50.dp) else RoundedCornerShape(0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(context, com.example.feature.incall.InCallActivity::class.java)
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                                )
                                            }
                                        }
                                        .testTag("return_to_call_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = OneDialIcons.vector(OneDialIcons.PhoneInTalk),
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.incall_return_banner),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val slidePx = with(LocalDensity.current) { OneDialMotion.TAB_SLIDE_DISTANCE.toPx() }
                            val activePrimaryRoute = when (currentRoute) {
                                Routes.KEYPAD, Routes.RECENTS, Routes.CONTACTS -> currentRoute
                                else -> null
                            }

                            // Keep top 3 primary tabs mounted in memory for instant 0ms switches & preserved scroll states.
                            val tabSlide = if (customization.tabTransitionStyle == com.example.core.domain.TabTransitionStyle.SLIDE) slidePx else 0f
                            PersistentPrimaryTabLayer(
                                active = activePrimaryRoute == Routes.KEYPAD,
                                slideOffsetPx = -tabSlide,
                                speedMode = customization.animationSpeed,
                                transitionStyle = customization.tabTransitionStyle
                            ) {
                                KeypadScreen(
                                    viewModel = keypadViewModel,
                                    onShowSnackbar = showMessage,
                                    onRequestCallPermission = { showPermissionRationale = true },
                                    onOpenInsights = { navController.navigate(Routes.STATS) },
                                    onOpenNotes = { navController.navigate(Routes.NOTES) },
                                    onOpenBlocklist = { navController.navigate(Routes.BLOCKLIST) },
                                    onOpenSpeedDial = { navController.navigate(Routes.SPEED_DIAL) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            PersistentPrimaryTabLayer(
                                active = activePrimaryRoute == Routes.RECENTS,
                                slideOffsetPx = tabSlide * 0.5f,
                                speedMode = customization.animationSpeed,
                                transitionStyle = customization.tabTransitionStyle
                            ) {
                                RecentsScreen(
                                    viewModel = recentsViewModel,
                                    scrollToTopTrigger = recentsScrollTopTrigger,
                                    onClearMissedBadge = {
                                        dismissedMissedCount = rawMissedCount
                                        container.missedCallNotificationManager.cancelAll()
                                    },
                                    onRequestPermissions = { showPermissionRationale = true },
                                    onShowUndoSnackbar = showUndoMessage,
                                    onShowSnackbar = showMessage,
                                    onOpenNoteForNumber = { number, displayName ->
                                        noteDialogTarget = number to displayName
                                    },
                                    onOpenInsights = { navController.navigate(Routes.STATS) },
                                    onOpenNotes = { navController.navigate(Routes.NOTES) },
                                    onOpenBlocklist = { navController.navigate(Routes.BLOCKLIST) },
                                    onOpenSpeedDial = { navController.navigate(Routes.SPEED_DIAL) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                                )
                            }

                            PersistentPrimaryTabLayer(
                                active = activePrimaryRoute == Routes.CONTACTS,
                                slideOffsetPx = tabSlide,
                                speedMode = customization.animationSpeed,
                                transitionStyle = customization.tabTransitionStyle
                            ) {
                                ContactsScreen(
                                    viewModel = contactsViewModel,
                                    scrollToTopTrigger = contactsScrollTopTrigger,
                                    onRequestPermissions = { showPermissionRationale = true },
                                    onOpenNoteForNumber = { number, displayName ->
                                        noteDialogTarget = number to displayName
                                    },
                                    onOpenInsights = { navController.navigate(Routes.STATS) },
                                    onOpenNotes = { navController.navigate(Routes.NOTES) },
                                    onOpenBlocklist = { navController.navigate(Routes.BLOCKLIST) },
                                    onOpenSpeedDial = { navController.navigate(Routes.SPEED_DIAL) },
                                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                    onOpenContactCallScreen = { number, displayName ->
                                        contactStudioTarget = number to displayName
                                        navController.navigate(Routes.CALLER_STUDIO_CONTACT)
                                    }
                                )
                            }

                            NavHost(
                                navController = navController,
                                startDestination = Routes.KEYPAD,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(if (activePrimaryRoute == null) 2f else 0f)
                            ) {
                                // Empty route anchors preserve NavController back stack, startTab, and shortcuts.
                                composable(Routes.KEYPAD) { }
                                composable(Routes.RECENTS) { }
                                composable(Routes.CONTACTS) { }

                        composable(Routes.STATS) {
                            val onStatsBack = {
                                if (!navController.popBackStack()) {
                                    val fallbackTab = visibleTabs.firstOrNull { it.route != Routes.STATS }
                                    if (fallbackTab != null) navigateToTab(fallbackTab)
                                }
                            }
                            PredictiveBackContainer(onBack = onStatsBack) {
                                CallStatsScreen(
                                    container = container,
                                    onBack = onStatsBack
                                )
                            }
                        }

                        composable(Routes.NOTES) {
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                CallNotesScreen(
                                    container = container,
                                    onBack = onBack,
                                    onShowSnackbar = showMessage
                                )
                            }
                        }

                        composable(Routes.BLOCKLIST) {
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                BlocklistScreen(
                                    container = container,
                                    onBack = onBack,
                                    onShowSnackbar = showMessage
                                )
                            }
                        }

                        composable(Routes.SPEED_DIAL) {
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                SpeedDialScreen(
                                    container = container,
                                    onBack = onBack,
                                    onShowSnackbar = showMessage
                                )
                            }
                        }

                        composable(Routes.SETTINGS) {
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                SettingsHubScreen(
                                    container = container,
                                    onBack = onBack,
                                    onRequestDefaultDialer = requestDefaultDialer,
                                    onOpenLayer = { layer ->
                                        navController.navigate(Routes.layerDetail(layer))
                                    },
                                    onOpenCallerStudio = {
                                        navController.navigate(Routes.CALLER_STUDIO)
                                    },
                                    onOpenSpeedDial = { navController.navigate(Routes.SPEED_DIAL) },
                                    onOpenInsights = { navController.navigate(Routes.STATS) },
                                    onOpenBlocklist = { navController.navigate(Routes.BLOCKLIST) },
                                    onOpenDiagnostics = { navController.navigate(Routes.DIAGNOSTICS) }
                                )
                            }
                        }

                        composable(
                            route = Routes.LAYER_DETAIL,
                            arguments = listOf(navArgument("layerName") { type = NavType.StringType })
                        ) { entry ->
                            val rawLayer = entry.arguments?.getString("layerName")
                            val layer = CustomizationLayer.entries.firstOrNull { it.name == rawLayer }
                                ?: CustomizationLayer.THEME
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                LayerDetailScreen(
                                    layer = layer,
                                    container = container,
                                    onBack = onBack,
                                    onOpenBlocklist = { navController.navigate(Routes.BLOCKLIST) },
                                    onShowSnackbar = showMessage
                                )
                            }
                        }

                        composable(Routes.CALLER_STUDIO) {
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                CallerStudioScreen(
                                    container = container,
                                    onBack = onBack,
                                    onShowSnackbar = showMessage
                                )
                            }
                        }

                        composable(Routes.CALLER_STUDIO_CONTACT) {
                            val target = contactStudioTarget
                            val onBack: () -> Unit = {
                                contactStudioTarget = null
                                navController.popBackStack()
                            }
                            PredictiveBackContainer(onBack = onBack) {
                                CallerStudioScreen(
                                    container = container,
                                    contactOverrideNumber = target?.first,
                                    contactOverrideName = target?.second,
                                    onBack = onBack,
                                    onShowSnackbar = showMessage
                                )
                            }
                        }

                        composable(Routes.DIAGNOSTICS) {
                            val onBack: () -> Unit = { navController.popBackStack() }
                            PredictiveBackContainer(onBack = onBack) {
                                DiagnosticsScreen(
                                    container = container,
                                    onBack = onBack
                                )
                            }
                        }
                    }
                    if (customization.showDiagnosticsFrameCounter) {
                        val lastMs by container.slowFrameTracker.lastFrameMs.collectAsStateWithLifecycle()
                        val slowCnt by container.slowFrameTracker.slowFrameCount.collectAsStateWithLifecycle()
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 12.dp)
                                .zIndex(10f)
                        ) {
                            Text(
                                text = stringResource(R.string.diag_overlay_label, lastMs, slowCnt),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
            }
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = { Text(stringResource(R.string.error_permission_rationale_title)) },
            text = { Text(stringResource(R.string.error_permission_rationale_body)) },
            confirmButton = {
                Button(onClick = {
                    showPermissionRationale = false
                    permissionsLauncher.launch(requiredPermissions)
                }) {
                    Text(stringResource(R.string.action_grant_permissions))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPermissionRationale = false
                    container.dialerController.openAppSettings()
                }) {
                    Text(stringResource(R.string.action_open_settings))
                }
            }
        )
    }

    noteDialogTarget?.let { (number, displayName) ->
        NoteEditorDialog(
            title = displayName,
            onDismiss = { noteDialogTarget = null },
            onSave = { text ->
                scope.launch {
                    container.powerToolsRepository.saveNote(rawNumber = number, noteText = text)
                    showMessage(noteSavedMsg)
                }
                noteDialogTarget = null
            }
        )
    }

    if (customization.postCallQuickSheetEnabled) {
        postCallSummary?.let { (number, displayName) ->
            PostCallSheet(
                displayName = displayName,
                phoneNumber = number,
                onDismiss = { SimulatedCallController.clearPostCall() },
                onSaveContact = {
                    SimulatedCallController.clearPostCall()
                    container.dialerController.openCreateContact(number, displayName.takeIf { it != number })
                },
                onAddNote = {
                    SimulatedCallController.clearPostCall()
                    noteDialogTarget = number to displayName
                },
                onRemindMinutes = { minutes ->
                    CallbackReminderScheduler.schedule(context, displayName, number, minutes)
                    SimulatedCallController.clearPostCall()
                    showMessage(reminderTemplate.format(minutes))
                },
                onWhatsApp = {
                    SimulatedCallController.clearPostCall()
                    container.dialerController.openWhatsApp(number)
                },
                onBlock = {
                    SimulatedCallController.clearPostCall()
                    scope.launch {
                        container.powerToolsRepository.addBlockRule(number, BlockMatchType.EXACT, displayName)
                        showMessage(blockedToastTemplate.format(displayName))
                    }
                }
            )
        }
    }
}

@Composable
private fun PersistentPrimaryTabLayer(
    active: Boolean,
    slideOffsetPx: Float,
    speedMode: com.example.core.domain.AnimationSpeedMode = com.example.core.domain.AnimationSpeedMode.NORMAL,
    transitionStyle: com.example.core.domain.TabTransitionStyle = com.example.core.domain.TabTransitionStyle.SLIDE,
    content: @Composable () -> Unit
) {
    val tabSpec = OneDialMotion.tabTweenFor(speedMode, transitionStyle)
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tabSpec,
        label = "primary_tab_alpha"
    )
    val shiftX by animateFloatAsState(
        targetValue = if (active) 0f else slideOffsetPx,
        animationSpec = tabSpec,
        label = "primary_tab_shift"
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(if (active) 1f else 0f)
            .layout { measurable, constraints ->
                if (alpha <= 0.001f && !active) {
                    layout(0, 0) {}
                } else {
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
            }
            .graphicsLayer {
                this.alpha = alpha
                this.translationX = shiftX
            }
    ) {
        content()
    }
}

@Composable
private fun PredictiveBackContainer(
    onBack: () -> Unit,
    content: @Composable () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    var swipeEdge by remember { mutableIntStateOf(0) }
    val currentOnBack by rememberUpdatedState(onBack)

    PredictiveBackHandler { backEvents: Flow<BackEventCompat> ->
        try {
            backEvents.collect { event ->
                progress = event.progress
                swipeEdge = event.swipeEdge
            }
            progress = 0f
            currentOnBack()
        } catch (_: kotlinx.coroutines.CancellationException) {
            progress = 0f
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (progress > 0f) {
                    val scale = 1f - 0.08f * progress
                    scaleX = scale
                    scaleY = scale
                    val dir = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                    translationX = dir * 24f * progress
                    alpha = 1f - 0.12f * progress
                }
            }
    ) {
        content()
    }
}

@Composable
private fun TabIconWithBadge(
    tab: TopTab,
    selected: Boolean,
    label: String,
    missedBadgeCount: Int,
    tint: androidx.compose.ui.graphics.Color? = null
) {
    val icon: @Composable () -> Unit = {
        if (tint != null) {
            Icon(
                imageVector = OneDialIcons.vector(tab.iconRes),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        } else {
            Icon(
                imageVector = OneDialIcons.vector(tab.iconRes),
                contentDescription = label
            )
        }
    }
    if (missedBadgeCount > 0 && !selected) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (missedBadgeCount > 99) "99+" else missedBadgeCount.toString())
                }
            }
        ) {
            icon()
        }
    } else {
        icon()
    }
}

@Composable
private fun AdaptiveBottomBar(
    tabs: List<TopTab>,
    currentRoute: String,
    style: BottomBarStyle,
    labelMode: com.example.core.domain.BottomBarLabelMode = com.example.core.domain.BottomBarLabelMode.ALWAYS,
    pillMarginDp: Int = 16,
    missedBadgeCount: Int,
    onSelectTab: (TopTab) -> Unit
) {
    val showAllLabels = labelMode == com.example.core.domain.BottomBarLabelMode.ALWAYS
    val showSelectedLabel = labelMode == com.example.core.domain.BottomBarLabelMode.SELECTED
    when (style) {
        BottomBarStyle.DOCKED -> {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        alwaysShowLabel = showAllLabels,
                        icon = {
                            TabIconWithBadge(
                                tab = tab,
                                selected = selected,
                                label = label,
                                missedBadgeCount = if (tab.id == DialerTabId.RECENTS) missedBadgeCount else 0
                            )
                        },
                        label = if (showAllLabels || (showSelectedLabel && selected)) {
                            { Text(label) }
                        } else null,
                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                    )
                }
            }
        }
        BottomBarStyle.FLOATING_PILL -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = pillMarginDp.coerceIn(8, 28).dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 6.dp,
                    shape = RoundedCornerShape(32.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val label = stringResource(tab.labelRes)
                            Surface(
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(24.dp))
                                    .clickable { onSelectTab(tab) }
                                    .testTag("nav_tab_${tab.route}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        label = label,
                                        missedBadgeCount = if (tab.id == DialerTabId.RECENTS) missedBadgeCount else 0,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (selected) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        BottomBarStyle.MINIMAL_ICONS -> {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    val label = stringResource(tab.labelRes)
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        alwaysShowLabel = false,
                        icon = {
                            TabIconWithBadge(
                                tab = tab,
                                selected = selected,
                                label = label,
                                missedBadgeCount = if (tab.id == DialerTabId.RECENTS) missedBadgeCount else 0
                            )
                        },
                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                    )
                }
            }
        }
    }
}

private inline fun <reified VM : ViewModel> savedStateViewModelFactory(
    crossinline create: (androidx.lifecycle.SavedStateHandle) -> VM
): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            return create(extras.createSavedStateHandle()) as T
        }
    }
}
