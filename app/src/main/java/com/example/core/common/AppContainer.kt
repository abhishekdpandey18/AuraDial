package com.example.core.common

import android.app.ActivityManager
import android.content.Context
import coil.ImageLoader
import coil.memory.MemoryCache
import com.example.core.data.local.CustomizationDataStore
import com.example.core.data.local.OneDialDatabase
import com.example.core.data.local.SettingsDataStore
import com.example.core.data.repository.BackupManager
import com.example.core.data.repository.CallLogRepository
import com.example.core.data.repository.CallMediaStorageManager
import com.example.core.data.repository.ContactsRepository
import com.example.core.data.repository.CustomizationRepository
import com.example.core.data.repository.PowerToolsRepository
import com.example.core.data.repository.SettingsRepository
import com.example.core.data.system.SystemDataSyncer
import com.example.core.telecom.CallerFastCache
import com.example.core.telecom.DialerController
import com.example.core.telecom.DtmfTonePlayer
import com.example.core.telecom.DualSimManager
import com.example.core.telecom.SmartCallSensors
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.withContext

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        android.util.Log.e("AuraDial", "Unhandled coroutine error", throwable)
    }

    val slowFrameTracker: SlowFrameTracker = SlowFrameTracker()
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + dispatchersSafe() + exceptionHandler)

    private fun dispatchersSafe() = DefaultDispatcherProvider().io

    val dispatchers: DispatcherProvider = DefaultDispatcherProvider()
    val database: OneDialDatabase = OneDialDatabase.create(appContext)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)
    val customizationDataStore: CustomizationDataStore = CustomizationDataStore(appContext)
    val systemSyncer: SystemDataSyncer = SystemDataSyncer(appContext)
    val mediaStorage: CallMediaStorageManager = CallMediaStorageManager(appContext, dispatchers)

    val contactsRepository: ContactsRepository = ContactsRepository(
        contactsDao = database.contactsDao(),
        systemSyncer = systemSyncer,
        dispatchers = dispatchers
    )

    val callLogRepository: CallLogRepository = CallLogRepository(
        callLogDao = database.callLogDao(),
        contactsDao = database.contactsDao(),
        callNoteDao = database.callNoteDao(),
        systemSyncer = systemSyncer,
        dispatchers = dispatchers
    )

    val powerToolsRepository: PowerToolsRepository = PowerToolsRepository(
        callNoteDao = database.callNoteDao(),
        speedDialDao = database.speedDialDao(),
        blockedRuleDao = database.blockedRuleDao(),
        contactsDao = database.contactsDao(),
        dispatchers = dispatchers,
        blockedCallAuditDao = database.blockedCallAuditDao()
    )

    val customizationRepository: CustomizationRepository = CustomizationRepository(
        dataStore = customizationDataStore,
        contactThemeDao = database.contactCallThemeDao(),
        presetDao = database.themePresetDao(),
        rejectTemplateDao = database.rejectTemplateDao(),
        simMemoryDao = database.contactSimMemoryDao(),
        mediaStorage = mediaStorage,
        dispatchers = dispatchers
    )

    val settingsRepository: SettingsRepository = SettingsRepository(
        dataStore = settingsDataStore,
        contactsRepository = contactsRepository,
        callLogRepository = callLogRepository,
        powerToolsRepository = powerToolsRepository,
        customizationDataStore = customizationDataStore
    )

    val backupManager: BackupManager = BackupManager(
        context = appContext,
        callNoteDao = database.callNoteDao(),
        speedDialDao = database.speedDialDao(),
        blockedRuleDao = database.blockedRuleDao(),
        themePresetDao = database.themePresetDao(),
        rejectTemplateDao = database.rejectTemplateDao(),
        customizationDataStore = customizationDataStore,
        settingsDataStore = settingsDataStore,
        dispatchers = dispatchers
    )

    val dialerController: DialerController = DialerController(appContext)
    val dualSimManager: DualSimManager = DualSimManager(appContext)
    val dtmfTonePlayer: DtmfTonePlayer = DtmfTonePlayer(appContext)
    val smartCallSensors: SmartCallSensors = SmartCallSensors(appContext)
    val missedCallNotificationManager: com.example.core.telecom.MissedCallNotificationManager =
        com.example.core.telecom.MissedCallNotificationManager(appContext)

    val isLowRamDevice: Boolean = runCatching {
        appContext.getSystemService(ActivityManager::class.java)?.isLowRamDevice ?: false
    }.getOrDefault(false)

    val imageLoader: ImageLoader = ImageLoader.Builder(appContext)
        .memoryCache {
            MemoryCache.Builder(appContext)
                .maxSizePercent(if (isLowRamDevice) 0.10 else 0.15)
                .build()
        }
        .crossfade(false)
        .build()

    fun databaseSizeBytes(): Long {
        return runCatching {
            val dbFile = appContext.getDatabasePath(OneDialDatabase.DATABASE_NAME)
            val walFile = appContext.getDatabasePath("${OneDialDatabase.DATABASE_NAME}-wal")
            val shmFile = appContext.getDatabasePath("${OneDialDatabase.DATABASE_NAME}-shm")
            (if (dbFile.exists()) dbFile.length() else 0L) +
                (if (walFile.exists()) walFile.length() else 0L) +
                (if (shmFile.exists()) shmFile.length() else 0L)
        }.getOrDefault(0L)
    }

    suspend fun wipeAllLocalData() = withContext(dispatchers.io) {
        database.clearAllTables()
        mediaStorage.clearAllMedia()
        customizationDataStore.resetAll()
        settingsDataStore.resetAll()
        CallerFastCache.clear()
        customizationRepository.ensureDefaultRejectTemplates()
    }
}
