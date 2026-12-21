package com.example

import android.Manifest
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.CallLog
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.AppContainer
import com.example.core.common.DispatcherProvider
import com.example.core.data.local.BlockedRuleEntity
import com.example.core.data.local.CachedCallLogEntity
import com.example.core.data.local.CachedContactEntity
import com.example.core.data.local.CallNoteEntity
import com.example.core.data.local.CustomizationDataStore
import com.example.core.data.local.OneDialDatabase
import com.example.core.data.local.RejectTemplateEntity
import com.example.core.data.local.SettingsDataStore
import com.example.core.data.local.ThemePresetEntity
import com.example.core.data.repository.BackupManager
import com.example.core.data.repository.CallLogRepository
import com.example.core.data.repository.ContactsRepository
import com.example.core.data.repository.PowerToolsRepository
import com.example.core.data.system.SystemDataSyncer
import com.example.core.domain.PhoneNumberNormalizer
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BugFixRegressionTest {

    private lateinit var context: Context
    private lateinit var db: OneDialDatabase
    private lateinit var systemSyncer: SystemDataSyncer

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
        systemSyncer = SystemDataSyncer(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun callLogRepository_recordBlockedCall_usesNegativeIdsAndReconcilesOnSystemSync() = runBlocking {
        val callLogDao = db.callLogDao()
        val realCallId = 100L
        callLogDao.upsertAll(
            listOf(
                CachedCallLogEntity(
                    callId = realCallId,
                    number = "+14155550100",
                    normalizedNumber = "14155550100",
                    cachedName = "Alice",
                    callType = CallLog.Calls.INCOMING_TYPE,
                    timestampUtcMillis = 1_700_000_000_000L,
                    durationSeconds = 45L,
                    simSlotIndex = 0,
                    simLabel = null,
                    isSample = false
                )
            )
        )

        val repo = CallLogRepository(
            callLogDao = callLogDao,
            contactsDao = db.contactsDao(),
            callNoteDao = db.callNoteDao(),
            systemSyncer = systemSyncer,
            dispatchers = testDispatchers
        )

        repo.recordBlockedCall("+1 (415) 555-0199", simSlotIndex = 0)
        repo.recordBlockedCall("+1 (415) 555-0200", simSlotIndex = 1)

        // Synthetic blocked logs must not inflate getMaxRealCallId()
        assertEquals(realCallId, callLogDao.getMaxRealCallId())

        val syntheticsBefore = callLogDao.getSyntheticBlockedLogs()
        assertEquals(2, syntheticsBefore.size)
        assertTrue(syntheticsBefore.all { it.callId < 0L })
        assertEquals(2, syntheticsBefore.map { it.callId }.distinct().size)

        val blockedNorm1 = PhoneNumberNormalizer.normalize("+1 (415) 555-0199")
        val blockedNorm2 = PhoneNumberNormalizer.normalize("+1 (415) 555-0200")

        // Simulate system CallLog emitting the real blocked entry for blockedNorm1
        val matchingSynth = syntheticsBefore.first { it.normalizedNumber == blockedNorm1 }
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.READ_CALL_LOG)

        ShadowContentResolver.registerProviderInternal(
            CallLog.AUTHORITY,
            object : ContentProvider() {
                override fun onCreate() = true
                override fun query(
                    uri: Uri,
                    projection: Array<out String>?,
                    selection: String?,
                    selectionArgs: Array<out String>?,
                    sortOrder: String?
                ): Cursor {
                    val cols = projection ?: arrayOf(
                        CallLog.Calls._ID,
                        CallLog.Calls.NUMBER,
                        CallLog.Calls.CACHED_NAME,
                        CallLog.Calls.TYPE,
                        CallLog.Calls.DATE,
                        CallLog.Calls.DURATION
                    )
                    val cursor = MatrixCursor(cols)
                    val rows = listOf(
                        mapOf(
                            CallLog.Calls._ID to 100L,
                            CallLog.Calls.NUMBER to "+14155550100",
                            CallLog.Calls.CACHED_NAME to "Alice",
                            CallLog.Calls.TYPE to CallLog.Calls.INCOMING_TYPE,
                            CallLog.Calls.DATE to 1_700_000_000_000L,
                            CallLog.Calls.DURATION to 45L
                        ),
                        mapOf(
                            CallLog.Calls._ID to 501L,
                            CallLog.Calls.NUMBER to "+14155550199",
                            CallLog.Calls.CACHED_NAME to null,
                            CallLog.Calls.TYPE to CallLog.Calls.BLOCKED_TYPE,
                            CallLog.Calls.DATE to matchingSynth.timestampUtcMillis + 500L,
                            CallLog.Calls.DURATION to 0L
                        )
                    )
                    for (row in rows) {
                        cursor.addRow(Array<Any?>(cols.size) { idx -> row[cols[idx]] })
                    }
                    return cursor
                }

                override fun getType(uri: Uri): String? = null
                override fun insert(uri: Uri, values: ContentValues?): Uri? = null
                override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
                override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
            }
        )

        repo.syncSystemCallLogs()

        // The matched synthetic record should be reconciled away, while the unmatched synthetic remains
        val syntheticsAfter = callLogDao.getSyntheticBlockedLogs()
        assertEquals(1, syntheticsAfter.size)
        assertEquals(blockedNorm2, syntheticsAfter.first().normalizedNumber)
        assertEquals(501L, callLogDao.getMaxRealCallId())
        assertTrue(callLogDao.getRealCallIds().containsAll(listOf(100L, 501L)))
    }

    @Test
    fun contactsRepository_addLocalContact_assignsDistinctNegativeIdsAndSurvivesSync() = runBlocking {
        val contactsDao = db.contactsDao()
        contactsDao.upsertAll(
            listOf(
                CachedContactEntity(
                    contactId = 10L,
                    lookupKey = "sys-10",
                    displayName = "System Contact",
                    phoneNumber = "+14155550101",
                    normalizedNumber = "14155550101",
                    t9Key = "797836",
                    photoUri = null,
                    isStarred = false,
                    label = "Mobile",
                    isSample = false
                )
            )
        )

        val repo = ContactsRepository(
            contactsDao = contactsDao,
            systemSyncer = systemSyncer,
            dispatchers = testDispatchers
        )

        repo.addLocalContact("Local One", "+14155550111", "Home")
        repo.addLocalContact("Local Two", "+14155550112", "Work", eventLabel = "VIP", isEmergency = true)

        assertTrue((contactsDao.getMinLocalContactId() ?: 0L) <= -2L)

        // Replace system contacts via replaceRealSystemContacts — local (< 0) contacts must survive
        contactsDao.replaceRealSystemContacts(
            listOf(
                CachedContactEntity(
                    contactId = 20L,
                    lookupKey = "sys-20",
                    displayName = "Updated System",
                    phoneNumber = "+14155550102",
                    normalizedNumber = "14155550102",
                    t9Key = "873283",
                    photoUri = null,
                    isStarred = true,
                    label = "Mobile",
                    isSample = false
                )
            )
        )

        val allIds = mutableListOf<Long>()
        db.openHelper.readableDatabase.query("SELECT contactId FROM cached_contacts WHERE isSample = 0").use { c ->
            while (c.moveToNext()) {
                allIds.add(c.getLong(0))
            }
        }
        assertEquals(3, allIds.size)
        assertTrue(allIds.contains(20L))
        assertEquals(2, allIds.count { it < 0L })
        assertTrue(!allIds.contains(10L))
    }

    @Test
    fun powerToolsRepository_saveNote_preservesCreatedAtUtcOnUpdate() = runBlocking {
        val repo = PowerToolsRepository(
            callNoteDao = db.callNoteDao(),
            speedDialDao = db.speedDialDao(),
            blockedRuleDao = db.blockedRuleDao(),
            contactsDao = db.contactsDao(),
            dispatchers = testDispatchers,
            blockedCallAuditDao = db.blockedCallAuditDao()
        )

        repo.saveNote("+14155550123", "First draft")
        var noteId = 0L
        db.openHelper.readableDatabase.query("SELECT id FROM call_notes").use { c ->
            assertTrue(c.moveToFirst())
            noteId = c.getLong(0)
        }
        val original = db.callNoteDao().getById(noteId)
        assertNotNull(original)

        Thread.sleep(15)
        repo.saveNote("+14155550123", "Revised draft", existingId = noteId)

        val updated = db.callNoteDao().getById(noteId)
        assertNotNull(updated)
        assertEquals(original!!.createdAtUtc, updated!!.createdAtUtc)
        assertTrue(updated.updatedAtUtc >= original.updatedAtUtc)
        assertEquals("Revised draft", updated.noteText)
    }

    @Test
    fun backupManager_exportAndRepeatedImport_deduplicatesAndCleansStagingFiles() = runBlocking {
        db.callNoteDao().upsert(
            CallNoteEntity(
                normalizedNumber = "14155550155",
                callId = null,
                noteText = "Follow up tomorrow",
                createdAtUtc = 1000L,
                updatedAtUtc = 1000L
            )
        )
        db.blockedRuleDao().upsert(
            BlockedRuleEntity(
                pattern = "+1800555",
                matchType = "PREFIX",
                label = "Toll free",
                blockedCount = 3,
                createdAtUtc = 1000L
            )
        )
        db.themePresetDao().upsert(
            ThemePresetEntity(
                name = "Midnight",
                payloadJson = "{}",
                createdAtUtc = 1000L
            )
        )
        db.rejectTemplateDao().upsert(
            RejectTemplateEntity(
                message = "In a meeting",
                sortOrder = 0
            )
        )

        val backupManager = BackupManager(
            context = context,
            callNoteDao = db.callNoteDao(),
            speedDialDao = db.speedDialDao(),
            blockedRuleDao = db.blockedRuleDao(),
            themePresetDao = db.themePresetDao(),
            rejectTemplateDao = db.rejectTemplateDao(),
            customizationDataStore = CustomizationDataStore(context),
            settingsDataStore = SettingsDataStore(context),
            dispatchers = testDispatchers
        )

        val tempDir = File(context.cacheDir, "backup_test_${System.nanoTime()}").apply { mkdirs() }
        val backupFile = File(tempDir, "auradial_backup.json")
        try {
            val exportResult = backupManager.exportToUri(Uri.fromFile(backupFile))
            assertTrue(exportResult.isSuccess)
            assertTrue(backupFile.exists())
            assertEquals(listOf("auradial_backup.json"), tempDir.list()?.toList())

            assertTrue(backupManager.importFromUri(Uri.fromFile(backupFile)).isSuccess)
            assertTrue(backupManager.importFromUri(Uri.fromFile(backupFile)).isSuccess)

            assertEquals(1, countRows("call_notes"))
            assertEquals(1, countRows("blocked_rules"))
            assertEquals(1, countRows("theme_presets"))
            assertEquals(1, countRows("reject_templates"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun appContainer_wipeAllLocalData_clearsTablesAndReseedsDefaultTemplates() = runBlocking {
        val container = AppContainer(context)
        try {
            container.database.callNoteDao().upsert(
                CallNoteEntity(
                    normalizedNumber = "14155550177",
                    callId = null,
                    noteText = "Wipe test",
                    createdAtUtc = 1000L,
                    updatedAtUtc = 1000L
                )
            )
            container.settingsDataStore.setConfirmBeforeSwipeCall(true)

            container.wipeAllLocalData()

            var notesCount = -1
            container.database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM call_notes").use { c ->
                c.moveToFirst()
                notesCount = c.getInt(0)
            }
            assertEquals(0, notesCount)

            var templatesCount = 0
            container.database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM reject_templates").use { c ->
                c.moveToFirst()
                templatesCount = c.getInt(0)
            }
            assertTrue(templatesCount >= 1)
        } finally {
            container.database.close()
        }
    }

    private fun countRows(table: String): Int {
        db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use { c ->
            c.moveToFirst()
            return c.getInt(0)
        }
    }
}
