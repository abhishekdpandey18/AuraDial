package com.example.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactsDao {
    @Query("SELECT * FROM cached_contacts ORDER BY displayName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<CachedContactEntity>>

    @Query("SELECT * FROM cached_contacts WHERE isStarred = 1 ORDER BY favoriteOrder ASC, displayName COLLATE NOCASE ASC")
    fun observeStarred(): Flow<List<CachedContactEntity>>

    @Query("SELECT COUNT(*) FROM cached_contacts")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cached_contacts")
    suspend fun getCount(): Int

    @Query("SELECT * FROM cached_contacts WHERE isSample = 0 AND contactId > 0")
    suspend fun getRealSystemContacts(): List<CachedContactEntity>

    @Query("SELECT MIN(contactId) FROM cached_contacts WHERE contactId < 0")
    suspend fun getMinLocalContactId(): Long?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(contacts: List<CachedContactEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: CachedContactEntity)

    @Query("UPDATE cached_contacts SET isStarred = :starred WHERE contactId = :contactId")
    suspend fun setStarred(contactId: Long, starred: Boolean)

    @Query("UPDATE cached_contacts SET favoriteOrder = :order WHERE contactId = :contactId")
    suspend fun setFavoriteOrder(contactId: Long, order: Int)

    @Query("UPDATE cached_contacts SET isEmergency = :isEmergency WHERE contactId = :contactId")
    suspend fun setEmergency(contactId: Long, isEmergency: Boolean)

    @Query("UPDATE cached_contacts SET eventLabel = :eventLabel WHERE contactId = :contactId")
    suspend fun setEventLabel(contactId: Long, eventLabel: String?)

    @Query("SELECT COUNT(*) FROM cached_contacts WHERE normalizedNumber = :normalizedNumber")
    suspend fun existsByNormalizedNumber(normalizedNumber: String): Int

    @Query("DELETE FROM cached_contacts WHERE isSample = 0 AND contactId > 0")
    suspend fun deleteRealContacts()

    @Transaction
    suspend fun replaceRealSystemContacts(contacts: List<CachedContactEntity>) {
        deleteRealContacts()
        if (contacts.isNotEmpty()) {
            upsertAll(contacts)
        }
    }

    @Query("DELETE FROM cached_contacts WHERE isSample = 1")
    suspend fun deleteSampleContacts()
}

@Dao
interface CallLogDao {
    @Query("SELECT * FROM cached_call_logs ORDER BY timestampUtcMillis DESC")
    fun observeAll(): Flow<List<CachedCallLogEntity>>

    @Query("SELECT COUNT(*) FROM cached_call_logs")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM cached_call_logs")
    suspend fun getCount(): Int

    @Query("SELECT COUNT(*) FROM cached_call_logs WHERE normalizedNumber = :normalizedNumber")
    fun observeCountForNumber(normalizedNumber: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(logs: List<CachedCallLogEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: CachedCallLogEntity)

    @Query("SELECT MAX(callId) FROM cached_call_logs WHERE isSample = 0 AND callId > 0")
    suspend fun getMaxRealCallId(): Long?

    @Query("SELECT callId FROM cached_call_logs WHERE isSample = 0 AND callId > 0")
    suspend fun getRealCallIds(): List<Long>

    @Query("SELECT * FROM cached_call_logs WHERE callId < 0")
    suspend fun getSyntheticBlockedLogs(): List<CachedCallLogEntity>

    @Query(
        """
        SELECT COUNT(*) FROM cached_call_logs
        WHERE normalizedNumber = :normalizedNumber
        AND timestampUtcMillis >= :sinceMillis
        """
    )
    suspend fun countRecentCallsFromNumber(normalizedNumber: String, sinceMillis: Long): Int

    @Query(
        """
        SELECT
            COUNT(*) AS totalCalls,
            COALESCE(SUM(durationSeconds), 0) AS totalDurationSeconds,
            COALESCE(SUM(CASE WHEN callType = 1 THEN 1 ELSE 0 END), 0) AS incomingCount,
            COALESCE(SUM(CASE WHEN callType = 2 THEN 1 ELSE 0 END), 0) AS outgoingCount,
            COALESCE(SUM(CASE WHEN callType IN (3, 5) THEN 1 ELSE 0 END), 0) AS missedCount,
            COALESCE(SUM(CASE WHEN callType = 6 THEN 1 ELSE 0 END), 0) AS blockedCount
        FROM cached_call_logs
        WHERE timestampUtcMillis >= :sinceMillis
        """
    )
    fun observePeriodSummary(sinceMillis: Long): Flow<PeriodSummaryProjection>

    @Query(
        """
        SELECT
            normalizedNumber AS normalizedNumber,
            MAX(number) AS rawNumber,
            MAX(cachedName) AS cachedName,
            COUNT(*) AS callCount,
            COALESCE(SUM(durationSeconds), 0) AS totalDurationSeconds
        FROM cached_call_logs
        WHERE timestampUtcMillis >= :sinceMillis AND normalizedNumber != ''
        GROUP BY normalizedNumber
        ORDER BY totalDurationSeconds DESC, callCount DESC
        LIMIT 5
        """
    )
    fun observeTopContacts(sinceMillis: Long): Flow<List<TopContactProjection>>

    @Query("DELETE FROM cached_call_logs WHERE callId IN (:callIds)")
    suspend fun deleteByIds(callIds: List<Long>)

    @Query("DELETE FROM cached_call_logs WHERE isSample = 0")
    suspend fun deleteRealCallLogs()

    @Query("DELETE FROM cached_call_logs WHERE isSample = 1")
    suspend fun deleteSampleCallLogs()
}

@Dao
interface CallNoteDao {
    @Query("SELECT * FROM call_notes ORDER BY updatedAtUtc DESC")
    fun observeAll(): Flow<List<CallNoteEntity>>

    @Query("SELECT * FROM call_notes WHERE normalizedNumber = :normalizedNumber ORDER BY updatedAtUtc DESC")
    fun observeByNumber(normalizedNumber: String): Flow<List<CallNoteEntity>>

    @Query("SELECT COUNT(*) FROM call_notes")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM call_notes ORDER BY updatedAtUtc DESC")
    suspend fun getAllSnapshot(): List<CallNoteEntity>

    @Query("SELECT * FROM call_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CallNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: CallNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(notes: List<CallNoteEntity>)

    @Query("DELETE FROM call_notes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM call_notes WHERE isSample = 1")
    suspend fun deleteSampleNotes()
}

@Dao
interface SpeedDialDao {
    @Query("SELECT * FROM speed_dials ORDER BY digit ASC")
    fun observeAll(): Flow<List<SpeedDialEntity>>

    @Query("SELECT * FROM speed_dials WHERE digit = :digit LIMIT 1")
    suspend fun getByDigit(digit: Int): SpeedDialEntity?

    @Query("SELECT * FROM speed_dials ORDER BY digit ASC")
    suspend fun getAllSnapshot(): List<SpeedDialEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SpeedDialEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<SpeedDialEntity>)

    @Query("DELETE FROM speed_dials WHERE digit = :digit")
    suspend fun deleteByDigit(digit: Int)

    @Query("DELETE FROM speed_dials WHERE contactId < 0")
    suspend fun deleteSampleSpeedDials()
}

@Dao
interface BlockedRuleDao {
    @Query("SELECT * FROM blocked_rules ORDER BY createdAtUtc DESC")
    fun observeAll(): Flow<List<BlockedRuleEntity>>

    @Query("SELECT COUNT(*) FROM blocked_rules")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM blocked_rules ORDER BY createdAtUtc DESC")
    suspend fun getAllSnapshot(): List<BlockedRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: BlockedRuleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<BlockedRuleEntity>)

    @Query("UPDATE blocked_rules SET blockedCount = blockedCount + 1 WHERE id = :ruleId")
    suspend fun incrementBlockedCount(ruleId: Long)

    @Query("DELETE FROM blocked_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM blocked_rules WHERE isSample = 1")
    suspend fun deleteSampleRules()
}

@Dao
interface ContactCallThemeDao {
    @Query("SELECT * FROM contact_call_themes")
    fun observeAll(): Flow<List<ContactCallThemeEntity>>

    @Query("SELECT * FROM contact_call_themes WHERE normalizedNumber = :normalizedNumber LIMIT 1")
    fun observeByNumber(normalizedNumber: String): Flow<ContactCallThemeEntity?>

    @Query("SELECT * FROM contact_call_themes WHERE normalizedNumber = :normalizedNumber LIMIT 1")
    suspend fun getByNumber(normalizedNumber: String): ContactCallThemeEntity?

    @Query("SELECT * FROM contact_call_themes")
    suspend fun getAllSnapshot(): List<ContactCallThemeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContactCallThemeEntity)

    @Query("DELETE FROM contact_call_themes WHERE normalizedNumber = :normalizedNumber")
    suspend fun deleteByNumber(normalizedNumber: String)
}

@Dao
interface ThemePresetDao {
    @Query("SELECT * FROM theme_presets ORDER BY createdAtUtc DESC")
    fun observeAll(): Flow<List<ThemePresetEntity>>

    @Query("SELECT * FROM theme_presets ORDER BY createdAtUtc DESC")
    suspend fun getAllSnapshot(): List<ThemePresetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(preset: ThemePresetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(presets: List<ThemePresetEntity>)

    @Query("DELETE FROM theme_presets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface RejectTemplateDao {
    @Query("SELECT * FROM reject_templates ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<RejectTemplateEntity>>

    @Query("SELECT * FROM reject_templates ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllSnapshot(): List<RejectTemplateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(template: RejectTemplateEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(templates: List<RejectTemplateEntity>)

    @Query("DELETE FROM reject_templates WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ContactSimMemoryDao {
    @Query("SELECT * FROM contact_sim_memory")
    fun observeAll(): Flow<List<ContactSimMemoryEntity>>

    @Query("SELECT * FROM contact_sim_memory WHERE normalizedNumber = :normalizedNumber LIMIT 1")
    suspend fun getByNumber(normalizedNumber: String): ContactSimMemoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContactSimMemoryEntity)

    @Query("DELETE FROM contact_sim_memory WHERE normalizedNumber = :normalizedNumber")
    suspend fun deleteByNumber(normalizedNumber: String)
}

@Dao
interface BlockedCallAuditDao {
    @Query("SELECT * FROM blocked_call_audit ORDER BY timestampUtcMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<BlockedCallAuditEntity>>

    @Query("SELECT COUNT(*) FROM blocked_call_audit")
    fun observeCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: BlockedCallAuditEntity)

    @Query("DELETE FROM blocked_call_audit")
    suspend fun clearAll()
}

