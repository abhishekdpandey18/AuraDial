package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.DispatcherProvider
import com.example.core.data.local.CustomizationDataStore
import com.example.core.data.local.OneDialDatabase
import com.example.core.data.local.SettingsDataStore
import com.example.core.data.repository.BackupManager
import com.example.core.data.repository.PowerToolsRepository
import com.example.core.data.system.SystemDataSyncer
import com.example.core.domain.DialerCustomizationState
import com.example.core.telecom.CallbackReminderScheduler
import com.example.core.telecom.MissedCallActionReceiver
import com.example.core.telecom.MissedCallEvent
import com.example.core.telecom.MissedCallNotificationManager
import com.example.core.telecom.SimulatedCallController
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RuntimeAuditRegressionTest {

    private lateinit var context: Context
    private lateinit var db: OneDialDatabase

    private val testDispatchers = object : DispatcherProvider {
        override val io: CoroutineDispatcher = Dispatchers.Unconfined
        override val default: CoroutineDispatcher = Dispatchers.Unconfined
        override val main: CoroutineDispatcher = Dispatchers.Unconfined
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, OneDialDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        SimulatedCallController.clearActiveAndPending()
        db.close()
    }

    @Test
    fun reminderScheduler_requestCodesAvoidDelayCollisionsAndStayPositive() {
        val codeA = CallbackReminderScheduler.computeRequestCode("100", 15)
        val codeB = CallbackReminderScheduler.computeRequestCode("100", 5)
        val codeC = CallbackReminderScheduler.computeRequestCode("110", 5)
        assertTrue(codeA >= 0)
        assertTrue(codeB >= 0)
        assertTrue(codeC >= 0)
        assertNotEquals(codeA, codeB)
        assertNotEquals(codeB, codeC)
        assertEquals(
            CallbackReminderScheduler.computeRequestCode("100", 1),
            CallbackReminderScheduler.computeRequestCode("100", 0)
        )
    }

    @Test
    fun reminderScheduler_showNotificationWithoutPermission_doesNotCrash() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        CallbackReminderScheduler.showNotification(context, "Alice", "+14155550101")
        assertFalse(CallbackReminderScheduler.hasNotificationPermission(context))
    }

    @Test
    fun missedCallActionReceiver_sanitizesDialAndWhatsAppTargets() {
        assertNull(MissedCallActionReceiver.sanitizeWhatsAppDigits(""))
        assertNull(MissedCallActionReceiver.sanitizeWhatsAppDigits("   ---  "))
        assertNull(MissedCallActionReceiver.sanitizeWhatsAppDigits("*#06#"))
        assertEquals("14155550199", MissedCallActionReceiver.sanitizeWhatsAppDigits("+1 (415) 555-0199"))

        assertNull(MissedCallActionReceiver.sanitizeDialTarget("abc"))
        assertEquals("+14155550199", MissedCallActionReceiver.sanitizeDialTarget("tel:+1 (415) 555-0199"))
    }

    @Test
    fun missedCallNotificationManager_cancelByIdClearsTrackedCount() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val manager = MissedCallNotificationManager(context)
        val event = MissedCallEvent(rawNumber = "+14155550188", displayName = "Bob")

        manager.showMissedCall(event, DialerCustomizationState())
        manager.showMissedCall(event, DialerCustomizationState())
        assertEquals(2, manager.getTrackedCount("+14155550188"))

        val nm = context.getSystemService(android.app.NotificationManager::class.java)
        val postedId = nm.activeNotifications.firstOrNull { it.id >= 5100 }?.id
        assertTrue(postedId != null)
        manager.cancelById(postedId ?: return)
        assertEquals(0, manager.getTrackedCount("+14155550188"))
    }

    @Test
    fun simulatedCallController_clearActiveAndPendingResetsFlag() {
        SimulatedCallController.scheduleTestCall(context, delaySeconds = 30, callerName = "Preview", callerNumber = "555")
        SimulatedCallController.clearActiveAndPending()
        assertFalse(SimulatedCallController.isSimulatedCall.value)
    }

    @Test
    fun systemDataSyncer_matchesSubscriptionIdUsesBoundaryCheck() {
        assertTrue(SystemDataSyncer.matchesSubscriptionId("1", "1"))
        assertTrue(SystemDataSyncer.matchesSubscriptionId("slot_1", "1"))
        assertTrue(SystemDataSyncer.matchesSubscriptionId("sim-2", "2"))
        assertFalse(SystemDataSyncer.matchesSubscriptionId("slot_11", "1"))
        assertFalse(SystemDataSyncer.matchesSubscriptionId("slot_21", "1"))
        assertFalse(SystemDataSyncer.matchesSubscriptionId("", "1"))
    }

    @Test
    fun powerToolsRepository_notesForNonDigitHandleRoundTrip() = runBlocking {
        val repo = PowerToolsRepository(
            callNoteDao = db.callNoteDao(),
            speedDialDao = db.speedDialDao(),
            blockedRuleDao = db.blockedRuleDao(),
            contactsDao = db.contactsDao(),
            dispatchers = testDispatchers,
            blockedCallAuditDao = db.blockedCallAuditDao()
        )
        repo.saveNote("Voicemail", "PIN reset reminder")
        val notes = repo.observeNotesForNumber("Voicemail").first()
        assertEquals(1, notes.size)
        assertEquals("PIN reset reminder", notes.first().noteText)
    }

    @Test
    fun backupManager_rejectsOversizedAndMalformedFilesWithoutMutatingState() = runBlocking {
        val customizationStore = CustomizationDataStore(context)
        val settingsStore = SettingsDataStore(context)
        customizationStore.applyState(DialerCustomizationState(themeMode = ThemeMode.AMOLED_BLACK))
        settingsStore.setThemeMode(ThemeMode.AMOLED_BLACK)

        val backupManager = BackupManager(
            context = context,
            callNoteDao = db.callNoteDao(),
            speedDialDao = db.speedDialDao(),
            blockedRuleDao = db.blockedRuleDao(),
            themePresetDao = db.themePresetDao(),
            rejectTemplateDao = db.rejectTemplateDao(),
            customizationDataStore = customizationStore,
            settingsDataStore = settingsStore,
            dispatchers = testDispatchers
        )

        val tempDir = File(context.cacheDir, "audit_backup_${System.nanoTime()}").apply { mkdirs() }
        try {
            val oversized = File(tempDir, "huge.json")
            oversized.writeText("x".repeat(5_000_005))
            assertTrue(backupManager.importFromUri(Uri.fromFile(oversized)).isFailure)
            assertEquals(ThemeMode.AMOLED_BLACK, settingsStore.getSnapshot().themeMode)

            val malformed = File(tempDir, "bad.json")
            malformed.writeText("""{"formatVersion":2,"customization":{"themeMode":"LIGHT"},"notes": [BROKEN""")
            assertTrue(backupManager.importFromUri(Uri.fromFile(malformed)).isFailure)
            assertEquals(ThemeMode.AMOLED_BLACK, settingsStore.getSnapshot().themeMode)
        } finally {
            tempDir.deleteRecursively()
        }
    }
}
