package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.example.core.data.local.BlockedCallAuditEntity
import com.example.core.data.local.CachedCallLogEntity
import com.example.core.data.local.CachedContactEntity
import com.example.core.data.local.OneDialDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationAndDaoTest {

    private lateinit var db: OneDialDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, OneDialDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun contactsDao_respectsFavoriteOrderAndNormalizedLookup() = runBlocking {
        val dao = db.contactsDao()
        dao.upsertAll(
            listOf(
                CachedContactEntity(
                    contactId = 1L,
                    lookupKey = "k1",
                    displayName = "Zara",
                    phoneNumber = "+14155550101",
                    normalizedNumber = "14155550101",
                    t9Key = "9272",
                    photoUri = null,
                    isStarred = true,
                    label = "Mobile",
                    favoriteOrder = 0
                ),
                CachedContactEntity(
                    contactId = 2L,
                    lookupKey = "k2",
                    displayName = "Aaron",
                    phoneNumber = "+14155550102",
                    normalizedNumber = "14155550102",
                    t9Key = "22766",
                    photoUri = null,
                    isStarred = true,
                    label = "Work",
                    favoriteOrder = 1,
                    isEmergency = true,
                    isWorkProfile = true,
                    eventLabel = "Birthday"
                )
            )
        )

        dao.setFavoriteOrder(1L, 5)
        dao.setFavoriteOrder(2L, 0)

        val starred = dao.observeStarred().first()
        assertEquals(listOf("Aaron", "Zara"), starred.map { it.displayName })
        assertTrue(starred.first().isEmergency)
        assertTrue(starred.first().isWorkProfile)
        assertEquals("Birthday", starred.first().eventLabel)
        assertEquals(1, dao.existsByNormalizedNumber("14155550101"))
        assertEquals(0, dao.existsByNormalizedNumber("19999999999"))
    }

    @Test
    fun callLogDao_computesPeriodSummaryTopContactsAndRecentCount() = runBlocking {
        val now = System.currentTimeMillis()
        val dao = db.callLogDao()
        dao.upsertAll(
            listOf(
                CachedCallLogEntity(1L, "+14155550101", "14155550101", "Alex", 1, now - 60_000L, 120, 0, "SIM 1"),
                CachedCallLogEntity(2L, "+14155550101", "14155550101", "Alex", 2, now - 30_000L, 180, 0, "SIM 1"),
                CachedCallLogEntity(3L, "+14155550102", "14155550102", "Maya", 3, now - 500_000L, 0, 1, "SIM 2"),
                CachedCallLogEntity(4L, "140999", "140999", null, 6, now - 900_000L, 0, 0, "SIM 1")
            )
        )

        val summary = dao.observePeriodSummary(now - 3_600_000L).first()
        assertEquals(4, summary.totalCalls)
        assertEquals(300L, summary.totalDurationSeconds)
        assertEquals(1, summary.incomingCount)
        assertEquals(1, summary.outgoingCount)
        assertEquals(1, summary.missedCount)
        assertEquals(1, summary.blockedCount)

        val top = dao.observeTopContacts(now - 3_600_000L).first()
        assertEquals("14155550101", top.first().normalizedNumber)
        assertEquals(300L, top.first().totalDurationSeconds)
        assertEquals(2, dao.countRecentCallsFromNumber("14155550101", now - 180_000L))
    }

    @Test
    fun blockedCallAuditDao_insertsNewestFirstAndClears() = runBlocking {
        val dao = db.blockedCallAuditDao()
        dao.insert(
            BlockedCallAuditEntity(
                rawNumber = "140888",
                normalizedNumber = "140888",
                reason = "Rule: 140*",
                actionTaken = "Rejected",
                timestampUtcMillis = 1000L
            )
        )
        dao.insert(
            BlockedCallAuditEntity(
                rawNumber = "+18005550100",
                normalizedNumber = "18005550100",
                reason = "Quiet Hours",
                actionTaken = "Silenced",
                timestampUtcMillis = 2000L
            )
        )

        val items = dao.observeRecent().first()
        assertEquals(2, items.size)
        assertEquals("Quiet Hours", items.first().reason)
        assertEquals(2, dao.observeCount().first())

        dao.clearAll()
        assertEquals(0, dao.observeCount().first())
    }

    @Test
    fun migration3To4_addsContactColumnsAndAuditTable() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_3_4.db")
        dbFile.delete()

        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_contacts` (
                        `contactId` INTEGER NOT NULL,
                        `lookupKey` TEXT NOT NULL,
                        `displayName` TEXT NOT NULL,
                        `phoneNumber` TEXT NOT NULL,
                        `normalizedNumber` TEXT NOT NULL,
                        `t9Key` TEXT NOT NULL,
                        `photoUri` TEXT,
                        `isStarred` INTEGER NOT NULL,
                        `label` TEXT,
                        `isSample` INTEGER NOT NULL,
                        PRIMARY KEY(`contactId`)
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.name)
                .callback(callback)
                .build()
        )
        val sqlite = helper.writableDatabase
        OneDialDatabase.MIGRATION_3_4.migrate(sqlite)

        val cols = mutableSetOf<String>()
        sqlite.query("PRAGMA table_info(`cached_contacts`)").use { cursor ->
            while (cursor.moveToNext()) {
                cols.add(cursor.getString(1))
            }
        }
        assertTrue(cols.contains("favoriteOrder"))
        assertTrue(cols.contains("eventLabel"))
        assertTrue(cols.contains("isEmergency"))
        assertTrue(cols.contains("isWorkProfile"))

        sqlite.query("SELECT name FROM sqlite_master WHERE type='table' AND name='blocked_call_audit'").use { cursor ->
            assertTrue(cursor.moveToFirst())
        }
        helper.close()
        SQLiteDatabase.deleteDatabase(dbFile)
    }

    @Test
    fun migration4To5_addsFramingColumnsToContactCallThemes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("migration_test_4_5.db")
        dbFile.delete()

        val callback = object : SupportSQLiteOpenHelper.Callback(4) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `contact_call_themes` (
                        `normalizedNumber` TEXT NOT NULL,
                        `backgroundType` TEXT NOT NULL,
                        `mediaPath` TEXT,
                        `mediaIsVideo` INTEGER NOT NULL,
                        `accentHex` TEXT,
                        `dimPercent` INTEGER NOT NULL,
                        `blurDp` INTEGER NOT NULL,
                        `gradientPresetIndex` INTEGER NOT NULL DEFAULT 0,
                        `vignettePercent` INTEGER NOT NULL DEFAULT 25,
                        PRIMARY KEY(`normalizedNumber`)
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbFile.name)
                .callback(callback)
                .build()
        )
        val sqlite = helper.writableDatabase
        OneDialDatabase.MIGRATION_4_5.migrate(sqlite)

        val cols = mutableSetOf<String>()
        sqlite.query("PRAGMA table_info(`contact_call_themes`)").use { cursor ->
            while (cursor.moveToNext()) {
                cols.add(cursor.getString(1))
            }
        }
        val expected = listOf(
            "scaleMode", "zoomPercent", "panX", "panY", "rotationDeg", "mirror",
            "brightnessPercent", "contrastPercent", "saturationPercent",
            "playbackSpeed", "videoAudioMode", "loopStartPercent", "loopEndPercent"
        )
        expected.forEach { col -> assertTrue("Missing column $col", cols.contains(col)) }
        helper.close()
        SQLiteDatabase.deleteDatabase(dbFile)
    }
}

