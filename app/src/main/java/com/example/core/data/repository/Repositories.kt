package com.example.core.data.repository

import com.example.core.common.DispatcherProvider
import com.example.core.data.local.BlockedRuleDao
import com.example.core.data.local.BlockedRuleEntity
import com.example.core.data.local.CallLogDao
import com.example.core.data.local.CallNoteDao
import com.example.core.data.local.CallNoteEntity
import com.example.core.data.local.CachedCallLogEntity
import com.example.core.data.local.CachedContactEntity
import com.example.core.data.local.ContactsDao
import com.example.core.data.local.CustomizationDataStore
import com.example.core.data.local.SettingsDataStore
import com.example.core.data.local.SpeedDialDao
import com.example.core.data.local.SpeedDialEntity
import com.example.core.data.system.SystemDataSyncer
import com.example.core.domain.BlockMatchType
import com.example.core.domain.BlockedRuleModel
import com.example.core.domain.CallLogModel
import com.example.core.domain.CallNoteModel
import com.example.core.domain.ContactModel
import com.example.core.domain.DefaultSimPreference
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.SpeedDialModel
import com.example.core.domain.SwipeAction
import com.example.core.domain.T9SearchEngine
import com.example.core.domain.UserPreferences
import com.example.ui.theme.AvatarPalette
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicLong

class ContactsRepository(
    private val contactsDao: ContactsDao,
    private val systemSyncer: SystemDataSyncer,
    private val dispatchers: DispatcherProvider
) {
    val contactsFlow: Flow<List<ContactModel>> = contactsDao.observeAll()
        .map { entities -> entities.map { it.toModel() } }
        .flowOn(dispatchers.default)

    val starredContactsFlow: Flow<List<ContactModel>> = contactsDao.observeStarred()
        .map { entities -> entities.map { it.toModel() } }
        .flowOn(dispatchers.default)

    val countFlow: Flow<Int> = contactsDao.observeCount()

    suspend fun syncSystemContacts() = withContext(dispatchers.io) {
        if (!systemSyncer.hasContactsPermission()) return@withContext
        try {
            val fresh = systemSyncer.readSystemContacts()
            val existingById = contactsDao.getRealSystemContacts().associateBy { it.contactId }
            val merged = fresh.map { contact ->
                val prev = existingById[contact.contactId]
                if (prev != null) {
                    contact.copy(
                        favoriteOrder = prev.favoriteOrder,
                        eventLabel = prev.eventLabel,
                        isEmergency = prev.isEmergency,
                        isWorkProfile = prev.isWorkProfile
                    )
                } else {
                    contact
                }
            }
            contactsDao.replaceRealSystemContacts(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            // Permission revoked mid-sync; ignore safely
        }
    }

    suspend fun setStarred(contactId: Long, starred: Boolean) = withContext(dispatchers.io) {
        contactsDao.setStarred(contactId, starred)
    }

    suspend fun reorderFavorites(orderedContactIds: List<Long>) = withContext(dispatchers.io) {
        orderedContactIds.forEachIndexed { idx, id ->
            contactsDao.setFavoriteOrder(id, idx)
        }
    }

    suspend fun setEmergency(contactId: Long, isEmergency: Boolean) = withContext(dispatchers.io) {
        contactsDao.setEmergency(contactId, isEmergency)
    }

    suspend fun setEventLabel(contactId: Long, eventLabel: String?) = withContext(dispatchers.io) {
        contactsDao.setEventLabel(contactId, eventLabel?.trim()?.ifBlank { null })
    }

    suspend fun isKnownContactNumber(rawNumber: String): Boolean = withContext(dispatchers.io) {
        val norm = PhoneNumberNormalizer.normalize(rawNumber)
        if (norm.isEmpty()) return@withContext false
        contactsDao.existsByNormalizedNumber(norm) > 0
    }

    suspend fun addLocalContact(
        name: String,
        phone: String,
        label: String?,
        eventLabel: String? = null,
        isEmergency: Boolean = false,
        isWorkProfile: Boolean = false
    ) = withContext(dispatchers.io) {
        val cleanName = name.trim()
        val cleanPhone = phone.trim()
        if (cleanName.isEmpty() || cleanPhone.isEmpty()) return@withContext
        val minId = contactsDao.getMinLocalContactId() ?: 0L
        val newId = (minId.coerceAtMost(0L)) - 1L
        contactsDao.upsert(
            CachedContactEntity(
                contactId = newId,
                lookupKey = "local_$newId",
                displayName = cleanName,
                phoneNumber = cleanPhone,
                normalizedNumber = PhoneNumberNormalizer.normalize(cleanPhone),
                t9Key = T9SearchEngine.toT9Key(cleanName),
                photoUri = null,
                isStarred = isEmergency,
                label = label?.ifBlank { null },
                isSample = false,
                eventLabel = eventLabel?.trim()?.ifBlank { null },
                isEmergency = isEmergency,
                isWorkProfile = isWorkProfile
            )
        )
    }

    private fun CachedContactEntity.toModel(): ContactModel {
        val firstChar = displayName.trim().firstOrNull()?.uppercaseChar()
        val section = if (firstChar != null && firstChar in 'A'..'Z') firstChar.toString() else "#"
        return ContactModel(
            contactId = contactId,
            lookupKey = lookupKey,
            displayName = displayName,
            phoneNumber = phoneNumber,
            normalizedNumber = normalizedNumber,
            t9Key = t9Key,
            photoUri = photoUri,
            isStarred = isStarred,
            label = label,
            initials = PhoneNumberNormalizer.initialsFor(displayName),
            colorIndex = PhoneNumberNormalizer.avatarColorIndex(
                normalizedNumber.ifEmpty { displayName },
                AvatarPalette.size
            ),
            sectionLetter = section,
            favoriteOrder = favoriteOrder,
            eventLabel = eventLabel,
            isEmergency = isEmergency,
            isWorkProfile = isWorkProfile
        )
    }
}

class CallLogRepository(
    private val callLogDao: CallLogDao,
    private val contactsDao: ContactsDao,
    private val callNoteDao: CallNoteDao,
    private val systemSyncer: SystemDataSyncer,
    private val dispatchers: DispatcherProvider
) {
    val callLogsFlow: Flow<List<CallLogModel>> = combine(
        callLogDao.observeAll(),
        contactsDao.observeAll(),
        callNoteDao.observeAll()
    ) { logs, contacts, notes ->
        val contactByNumber = contacts.associateBy { it.normalizedNumber }
        val latestNoteByNumber = notes
            .sortedByDescending { it.updatedAtUtc }
            .groupBy { it.normalizedNumber }
            .mapValues { it.value.firstOrNull()?.noteText }
        logs.map { entity ->
            val matched = if (entity.normalizedNumber.isNotEmpty()) contactByNumber[entity.normalizedNumber] else null
            val displayName = matched?.displayName
                ?: entity.cachedName?.takeIf { it.isNotBlank() }
                ?: entity.number
            val latestNote = if (entity.normalizedNumber.isNotEmpty()) latestNoteByNumber[entity.normalizedNumber] else null
            CallLogModel(
                callId = entity.callId,
                number = entity.number,
                normalizedNumber = entity.normalizedNumber,
                displayName = displayName,
                callType = entity.callType,
                timestampUtcMillis = entity.timestampUtcMillis,
                durationSeconds = entity.durationSeconds,
                simSlotIndex = entity.simSlotIndex,
                simLabel = entity.simLabel,
                photoUri = matched?.photoUri,
                hasNote = !latestNote.isNullOrBlank(),
                notePreview = latestNote
            )
        }
    }.flowOn(dispatchers.default)

    val countFlow: Flow<Int> = callLogDao.observeCount()

    private val lastSyntheticId = AtomicLong(0L)

    suspend fun syncSystemCallLogs() = withContext(dispatchers.io) {
        if (!systemSyncer.hasCallLogPermission()) return@withContext
        try {
            val cachedMaxId = callLogDao.getMaxRealCallId()
            if (cachedMaxId == null || cachedMaxId <= 0L) {
                val fresh = systemSyncer.readSystemCallLogs()
                if (fresh.isNotEmpty()) {
                    callLogDao.upsertAll(fresh)
                    reconcileSyntheticBlockedCalls(fresh)
                }
                return@withContext
            }

            // Incremental fetch for newly inserted calls
            val newer = systemSyncer.readSystemCallLogsSince(cachedMaxId)
            if (newer.isNotEmpty()) {
                callLogDao.upsertAll(newer)
                reconcileSyntheticBlockedCalls(newer)
            }

            // Reconcile entries removed externally from Android's CallLog provider
            val systemIds = systemSyncer.readSystemCallLogIds()
            val cachedIds = callLogDao.getRealCallIds()
            val removedIds = cachedIds.filter { it !in systemIds }
            if (removedIds.isNotEmpty()) {
                removedIds.chunked(200).forEach { batch ->
                    callLogDao.deleteByIds(batch)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            // Permission revoked mid-sync
        }
    }

    private suspend fun reconcileSyntheticBlockedCalls(realEntries: List<CachedCallLogEntity>) {
        val realBlocked = realEntries.filter { it.callType == com.example.core.domain.CallTypeCompat.BLOCKED }
        if (realBlocked.isEmpty()) return
        val synthetic = callLogDao.getSyntheticBlockedLogs()
        if (synthetic.isEmpty()) return
        val duplicateIds = synthetic.filter { syn ->
            realBlocked.any { real ->
                real.normalizedNumber == syn.normalizedNumber &&
                    kotlin.math.abs(real.timestampUtcMillis - syn.timestampUtcMillis) <= 15_000L
            }
        }.map { it.callId }
        if (duplicateIds.isNotEmpty()) {
            callLogDao.deleteByIds(duplicateIds)
        }
    }

    suspend fun deleteEntries(callIds: List<Long>) = withContext(dispatchers.io) {
        callLogDao.deleteByIds(callIds)
        systemSyncer.deleteSystemCallLogByIds(callIds)
    }

    suspend fun recordBlockedCall(number: String, simSlotIndex: Int = 0) = withContext(dispatchers.io) {
        val now = System.currentTimeMillis()
        val syntheticId = lastSyntheticId.updateAndGet { prev ->
            val candidate = -now.coerceAtLeast(1L)
            if (candidate < prev) candidate else prev - 1L
        }
        callLogDao.upsert(
            CachedCallLogEntity(
                callId = syntheticId,
                number = number,
                normalizedNumber = PhoneNumberNormalizer.normalize(number),
                cachedName = null,
                callType = com.example.core.domain.CallTypeCompat.BLOCKED,
                timestampUtcMillis = now,
                durationSeconds = 0L,
                simSlotIndex = simSlotIndex,
                simLabel = "SIM ${simSlotIndex + 1}",
                isSample = false
            )
        )
    }

    suspend fun countRecentCallsFromNumber(rawNumber: String, windowMillis: Long): Int =
        withContext(dispatchers.io) {
            val normalized = PhoneNumberNormalizer.normalize(rawNumber)
            if (normalized.isEmpty()) return@withContext 0
            callLogDao.countRecentCallsFromNumber(
                normalizedNumber = normalized,
                sinceMillis = System.currentTimeMillis() - windowMillis
            )
        }
}

class PowerToolsRepository(
    private val callNoteDao: CallNoteDao,
    private val speedDialDao: SpeedDialDao,
    private val blockedRuleDao: BlockedRuleDao,
    private val contactsDao: ContactsDao,
    private val dispatchers: DispatcherProvider,
    private val blockedCallAuditDao: com.example.core.data.local.BlockedCallAuditDao? = null
) {
    val notesFlow: Flow<List<CallNoteModel>> = combine(
        callNoteDao.observeAll(),
        contactsDao.observeAll()
    ) { notes, contacts ->
        val contactMap = contacts.associateBy { it.normalizedNumber }
        notes.map { entity ->
            val title = contactMap[entity.normalizedNumber]?.displayName ?: entity.normalizedNumber
            CallNoteModel(
                id = entity.id,
                normalizedNumber = entity.normalizedNumber,
                callId = entity.callId,
                displayTitle = title,
                noteText = entity.noteText,
                createdAtUtc = entity.createdAtUtc,
                updatedAtUtc = entity.updatedAtUtc
            )
        }
    }.flowOn(dispatchers.default)

    val notesCountFlow: Flow<Int> = callNoteDao.observeCount()

    fun observeNotesForNumber(rawNumber: String): Flow<List<CallNoteModel>> {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber).ifEmpty { rawNumber.trim() }
        return callNoteDao.observeByNumber(normalized).map { list ->
            list.map {
                CallNoteModel(
                    id = it.id,
                    normalizedNumber = it.normalizedNumber,
                    callId = it.callId,
                    displayTitle = rawNumber,
                    noteText = it.noteText,
                    createdAtUtc = it.createdAtUtc,
                    updatedAtUtc = it.updatedAtUtc
                )
            }
        }
    }

    suspend fun saveNote(
        rawNumber: String,
        noteText: String,
        callId: Long? = null,
        existingId: Long = 0
    ) = withContext(dispatchers.io) {
        val trimmed = noteText.trim()
        if (trimmed.isEmpty()) return@withContext
        val normalized = PhoneNumberNormalizer.normalize(rawNumber).ifEmpty { rawNumber.trim() }
        val now = System.currentTimeMillis()
        val existingCreatedAt = if (existingId != 0L) callNoteDao.getById(existingId)?.createdAtUtc else null
        callNoteDao.upsert(
            CallNoteEntity(
                id = existingId,
                normalizedNumber = normalized,
                callId = callId,
                noteText = trimmed,
                createdAtUtc = existingCreatedAt ?: now,
                updatedAtUtc = now,
                isSample = false
            )
        )
    }

    suspend fun deleteNote(id: Long) = withContext(dispatchers.io) {
        callNoteDao.deleteById(id)
    }

    val speedDialsFlow: Flow<List<SpeedDialModel>> = speedDialDao.observeAll().map { list ->
        list.map {
            SpeedDialModel(
                digit = it.digit,
                contactId = it.contactId,
                phoneNumber = it.phoneNumber,
                displayName = it.displayName
            )
        }
    }

    suspend fun getSpeedDial(digit: Int): SpeedDialModel? = withContext(dispatchers.io) {
        speedDialDao.getByDigit(digit)?.let {
            SpeedDialModel(it.digit, it.contactId, it.phoneNumber, it.displayName)
        }
    }

    suspend fun assignSpeedDial(digit: Int, contact: ContactModel) = withContext(dispatchers.io) {
        if (digit !in 2..9) return@withContext
        speedDialDao.upsert(
            SpeedDialEntity(
                digit = digit,
                contactId = contact.contactId,
                phoneNumber = contact.phoneNumber,
                displayName = contact.displayName
            )
        )
    }

    suspend fun clearSpeedDial(digit: Int) = withContext(dispatchers.io) {
        speedDialDao.deleteByDigit(digit)
    }

    val blockedRulesFlow: Flow<List<BlockedRuleModel>> = blockedRuleDao.observeAll().map { list ->
        list.map {
            BlockedRuleModel(
                id = it.id,
                pattern = it.pattern,
                matchType = runCatching { BlockMatchType.valueOf(it.matchType) }.getOrDefault(BlockMatchType.EXACT),
                label = it.label,
                blockedCount = it.blockedCount,
                createdAtUtc = it.createdAtUtc
            )
        }
    }

    val blockedCountFlow: Flow<Int> = blockedRuleDao.observeCount()

    val blockedAuditFlow: Flow<List<com.example.core.domain.BlockedCallAuditModel>> =
        blockedCallAuditDao?.observeRecent()?.map { rows ->
            rows.map {
                com.example.core.domain.BlockedCallAuditModel(
                    id = it.id,
                    rawNumber = it.rawNumber,
                    normalizedNumber = it.normalizedNumber,
                    reason = it.reason,
                    actionTaken = it.actionTaken,
                    timestampUtcMillis = it.timestampUtcMillis
                )
            }
        } ?: kotlinx.coroutines.flow.flowOf(emptyList())

    suspend fun recordBlockedAudit(rawNumber: String, reason: String, actionTaken: String) =
        withContext(dispatchers.io) {
            blockedCallAuditDao?.insert(
                com.example.core.data.local.BlockedCallAuditEntity(
                    rawNumber = rawNumber.ifBlank { "Private" },
                    normalizedNumber = PhoneNumberNormalizer.normalize(rawNumber),
                    reason = reason,
                    actionTaken = actionTaken,
                    timestampUtcMillis = System.currentTimeMillis()
                )
            )
        }

    suspend fun clearBlockedAudit() = withContext(dispatchers.io) {
        blockedCallAuditDao?.clearAll()
    }

    suspend fun addBlockRule(pattern: String, matchType: BlockMatchType, label: String?) =
        withContext(dispatchers.io) {
            val trimmed = pattern.trim()
            val effectiveType = if (matchType == BlockMatchType.EXACT && trimmed.endsWith("*")) {
                BlockMatchType.PREFIX
            } else {
                matchType
            }
            val cleanedPattern = if (effectiveType == BlockMatchType.UNKNOWN) {
                "UNKNOWN"
            } else {
                PhoneNumberNormalizer.sanitizeForDialpad(trimmed.removeSuffix("*"))
            }
            if (cleanedPattern.isEmpty()) return@withContext
            blockedRuleDao.upsert(
                BlockedRuleEntity(
                    pattern = cleanedPattern,
                    matchType = effectiveType.name,
                    label = label?.trim()?.ifBlank { null },
                    blockedCount = 0,
                    createdAtUtc = System.currentTimeMillis(),
                    isSample = false
                )
            )
        }

    suspend fun removeBlockRule(id: Long) = withContext(dispatchers.io) {
        blockedRuleDao.deleteById(id)
    }

    suspend fun shouldBlockNumber(rawNumber: String): BlockedRuleEntity? = withContext(dispatchers.io) {
        val rules = blockedRuleDao.getAllSnapshot()
        val sanitized = PhoneNumberNormalizer.sanitizeForDialpad(rawNumber)
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        val isUnknown = sanitized.isEmpty()

        for (rule in rules) {
            val type = runCatching { BlockMatchType.valueOf(rule.matchType) }.getOrDefault(BlockMatchType.EXACT)
            val matched = when (type) {
                BlockMatchType.UNKNOWN -> isUnknown
                BlockMatchType.EXACT -> {
                    val ruleNorm = PhoneNumberNormalizer.normalize(rule.pattern)
                    sanitized == rule.pattern || (ruleNorm.isNotEmpty() && ruleNorm == normalized)
                }
                BlockMatchType.PREFIX -> {
                    val digitsOnly = sanitized.filter { it.isDigit() }
                    val ruleDigits = rule.pattern.filter { it.isDigit() }
                    ruleDigits.isNotEmpty() && (sanitized.startsWith(rule.pattern) || digitsOnly.startsWith(ruleDigits))
                }
            }
            if (matched) {
                blockedRuleDao.incrementBlockedCount(rule.id)
                return@withContext rule
            }
        }
        null
    }
}

class SettingsRepository(
    private val dataStore: SettingsDataStore,
    private val contactsRepository: ContactsRepository,
    private val callLogRepository: CallLogRepository,
    private val powerToolsRepository: PowerToolsRepository,
    private val customizationDataStore: CustomizationDataStore? = null
) {
    val preferencesFlow: Flow<UserPreferences> = dataStore.preferencesFlow

    suspend fun setThemeMode(mode: ThemeMode) = dataStore.setThemeMode(mode)
    suspend fun setUseDynamicColor(enabled: Boolean) = dataStore.setUseDynamicColor(enabled)
    suspend fun setSwipeRightAction(action: SwipeAction) = dataStore.setSwipeRightAction(action)
    suspend fun setSwipeLeftAction(action: SwipeAction) = dataStore.setSwipeLeftAction(action)
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = dataStore.setHapticFeedbackEnabled(enabled)
    suspend fun setDtmfTonesEnabled(enabled: Boolean) = dataStore.setDtmfTonesEnabled(enabled)
    suspend fun setGroupConsecutiveCalls(enabled: Boolean) = dataStore.setGroupConsecutiveCalls(enabled)
    suspend fun setConfirmBeforeSwipeCall(enabled: Boolean) = dataStore.setConfirmBeforeSwipeCall(enabled)
    suspend fun setDefaultSimPreference(pref: DefaultSimPreference) = dataStore.setDefaultSimPreference(pref)
}
