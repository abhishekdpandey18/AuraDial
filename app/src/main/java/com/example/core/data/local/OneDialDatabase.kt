package com.example.core.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        CachedContactEntity::class,
        CachedCallLogEntity::class,
        CallNoteEntity::class,
        SpeedDialEntity::class,
        BlockedRuleEntity::class,
        ContactCallThemeEntity::class,
        ThemePresetEntity::class,
        RejectTemplateEntity::class,
        ContactSimMemoryEntity::class,
        BlockedCallAuditEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class OneDialDatabase : RoomDatabase() {
    abstract fun contactsDao(): ContactsDao
    abstract fun callLogDao(): CallLogDao
    abstract fun callNoteDao(): CallNoteDao
    abstract fun speedDialDao(): SpeedDialDao
    abstract fun blockedRuleDao(): BlockedRuleDao
    abstract fun contactCallThemeDao(): ContactCallThemeDao
    abstract fun themePresetDao(): ThemePresetDao
    abstract fun rejectTemplateDao(): RejectTemplateDao
    abstract fun contactSimMemoryDao(): ContactSimMemoryDao
    abstract fun blockedCallAuditDao(): BlockedCallAuditDao

    companion object {
        const val DATABASE_NAME = "onedial_offline.db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
                        PRIMARY KEY(`normalizedNumber`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `theme_presets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `createdAtUtc` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reject_templates` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `message` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `contact_sim_memory` (
                        `normalizedNumber` TEXT NOT NULL,
                        `simSlotIndex` INTEGER NOT NULL,
                        `updatedAtUtc` INTEGER NOT NULL,
                        PRIMARY KEY(`normalizedNumber`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `contact_call_themes` ADD COLUMN `vignettePercent` INTEGER NOT NULL DEFAULT 25"
                )
            }
        }

        val MIGRATION_3_4: Migration = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cached_contacts` ADD COLUMN `favoriteOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `cached_contacts` ADD COLUMN `eventLabel` TEXT")
                db.execSQL("ALTER TABLE `cached_contacts` ADD COLUMN `isEmergency` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `cached_contacts` ADD COLUMN `isWorkProfile` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blocked_call_audit` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `rawNumber` TEXT NOT NULL,
                        `normalizedNumber` TEXT NOT NULL,
                        `reason` TEXT NOT NULL,
                        `actionTaken` TEXT NOT NULL,
                        `timestampUtcMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blocked_call_audit_timestampUtcMillis` ON `blocked_call_audit` (`timestampUtcMillis`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blocked_call_audit_normalizedNumber` ON `blocked_call_audit` (`normalizedNumber`)")
            }
        }

        val MIGRATION_4_5: Migration = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `scaleMode` TEXT NOT NULL DEFAULT 'FILL'")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `zoomPercent` INTEGER NOT NULL DEFAULT 100")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `panX` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `panY` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `rotationDeg` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `mirror` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `brightnessPercent` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `contrastPercent` INTEGER NOT NULL DEFAULT 100")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `saturationPercent` INTEGER NOT NULL DEFAULT 100")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `playbackSpeed` REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `videoAudioMode` TEXT NOT NULL DEFAULT 'MUTE'")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `loopStartPercent` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `contact_call_themes` ADD COLUMN `loopEndPercent` INTEGER NOT NULL DEFAULT 100")
            }
        }

        fun create(context: Context): OneDialDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                OneDialDatabase::class.java,
                DATABASE_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                .build()
        }
    }
}
