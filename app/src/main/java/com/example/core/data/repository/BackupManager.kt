package com.example.core.data.repository

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import com.example.core.common.DispatcherProvider
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.util.UUID
import com.example.core.data.local.BlockedRuleDao
import com.example.core.data.local.BlockedRuleEntity
import com.example.core.data.local.CallNoteDao
import com.example.core.data.local.CallNoteEntity
import com.example.core.data.local.CustomizationDataStore
import com.example.core.data.local.RejectTemplateDao
import com.example.core.data.local.RejectTemplateEntity
import com.example.core.data.local.SettingsDataStore
import com.example.core.data.local.SpeedDialDao
import com.example.core.data.local.SpeedDialEntity
import com.example.core.data.local.ThemePresetDao
import com.example.core.data.local.ThemePresetEntity
import com.example.core.domain.BlockMatchType
import com.example.core.domain.DialerCustomizationState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class BackupManager(
    private val context: Context,
    private val callNoteDao: CallNoteDao,
    private val speedDialDao: SpeedDialDao,
    private val blockedRuleDao: BlockedRuleDao,
    private val themePresetDao: ThemePresetDao,
    private val rejectTemplateDao: RejectTemplateDao,
    private val customizationDataStore: CustomizationDataStore,
    private val settingsDataStore: SettingsDataStore,
    private val dispatchers: DispatcherProvider
) {
    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(dispatchers.io) {
        try {
            val customization = customizationDataStore.getSnapshot()
            val notes = callNoteDao.getAllSnapshot()
            val speedDials = speedDialDao.getAllSnapshot()
            val rules = blockedRuleDao.getAllSnapshot()
            val presets = themePresetDao.getAllSnapshot()
            val templates = rejectTemplateDao.getAllSnapshot()

            val root = JSONObject().apply {
                put("formatVersion", BACKUP_FORMAT_VERSION)
                put("exportedAtUtc", System.currentTimeMillis())
                put("customization", customization.toJson())
                put("notes", JSONArray().apply {
                    notes.forEach { note ->
                        put(JSONObject().apply {
                            put("normalizedNumber", note.normalizedNumber)
                            put("callId", note.callId ?: JSONObject.NULL)
                            put("noteText", note.noteText)
                            put("createdAtUtc", note.createdAtUtc)
                            put("updatedAtUtc", note.updatedAtUtc)
                        })
                    }
                })
                put("speedDials", JSONArray().apply {
                    speedDials.forEach { sd ->
                        put(JSONObject().apply {
                            put("digit", sd.digit)
                            put("contactId", sd.contactId)
                            put("phoneNumber", sd.phoneNumber)
                            put("displayName", sd.displayName)
                        })
                    }
                })
                put("blockedRules", JSONArray().apply {
                    rules.forEach { rule ->
                        put(JSONObject().apply {
                            put("pattern", rule.pattern)
                            put("matchType", rule.matchType)
                            put("label", rule.label ?: JSONObject.NULL)
                            put("blockedCount", rule.blockedCount)
                            put("createdAtUtc", rule.createdAtUtc)
                        })
                    }
                })
                put("presets", JSONArray().apply {
                    presets.forEach { preset ->
                        put(JSONObject().apply {
                            put("name", preset.name)
                            put("payloadJson", preset.payloadJson)
                            put("createdAtUtc", preset.createdAtUtc)
                        })
                    }
                })
                put("rejectTemplates", JSONArray().apply {
                    templates.forEach { t ->
                        put(JSONObject().apply {
                            put("message", t.message)
                            put("sortOrder", t.sortOrder)
                        })
                    }
                })
            }

            val payloadBytes = root.toString(2).toByteArray(Charsets.UTF_8)
            val stagingFile = File(context.cacheDir, "auradial_backup_staging_${UUID.randomUUID()}.json")
            val atomicFile = AtomicFile(stagingFile)
            try {
                val stageOut = atomicFile.startWrite()
                try {
                    stageOut.write(payloadBytes)
                    atomicFile.finishWrite(stageOut)
                } catch (writeErr: Exception) {
                    atomicFile.failWrite(stageOut)
                    return@withContext Result.failure(writeErr)
                }

                val outputStream = context.contentResolver.openOutputStream(uri, "wt")
                    ?: return@withContext Result.failure(IllegalStateException("Unable to open destination file"))

                outputStream.use { out ->
                    atomicFile.openRead().use { stagedIn ->
                        stagedIn.copyTo(out)
                    }
                    out.flush()
                }
                Result.success(Unit)
            } finally {
                atomicFile.delete()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Unit> = withContext(dispatchers.io) {
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open backup file"))

            val jsonText = inputStream.use { stream ->
                readBoundedUtf8(stream, MAX_BACKUP_CHARS)
            } ?: return@withContext Result.failure(IllegalArgumentException("Backup file exceeds maximum allowed size"))
            if (jsonText.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Invalid backup file size"))
            }

            val root = JSONObject(jsonText)
            val version = root.optInt("formatVersion", -1)
            if (version != 1 && version != BACKUP_FORMAT_VERSION) {
                return@withContext Result.failure(IllegalArgumentException("Unsupported backup version"))
            }

            // Parse & validate all sections in memory BEFORE mutating preferences or Room tables.
            val currentCustomization = customizationDataStore.getSnapshot()
            val restoredCustomization = root.optJSONObject("customization")?.let { custJson ->
                DialerCustomizationState.fromJson(custJson, currentCustomization)
            }

            val notesArr = root.optJSONArray("notes")
            val speedDialsArr = root.optJSONArray("speedDials")
            val rulesArr = root.optJSONArray("blockedRules")
            val presetsArr = root.optJSONArray("presets")
            val templatesArr = root.optJSONArray("rejectTemplates")

            val parsedNotes = notesArr?.let { arr ->
                val list = mutableListOf<CallNoteEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("noteText").trim()
                    val num = obj.optString("normalizedNumber").trim()
                    if (text.isEmpty() || num.isEmpty()) continue
                    val callId = if (obj.isNull("callId")) null else obj.optLong("callId")
                    val createdAt = obj.optLong("createdAtUtc", System.currentTimeMillis())
                    list.add(
                        CallNoteEntity(
                            normalizedNumber = num,
                            callId = callId,
                            noteText = text,
                            createdAtUtc = createdAt,
                            updatedAtUtc = obj.optLong("updatedAtUtc", System.currentTimeMillis()),
                            isSample = false
                        )
                    )
                }
                list
            }.orEmpty()

            val parsedSpeedDials = speedDialsArr?.let { arr ->
                val list = mutableListOf<SpeedDialEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val digit = obj.optInt("digit", -1)
                    val phone = obj.optString("phoneNumber").trim()
                    val name = obj.optString("displayName").trim()
                    if (digit !in 2..9 || phone.isEmpty()) continue
                    list.add(
                        SpeedDialEntity(
                            digit = digit,
                            contactId = obj.optLong("contactId", 0L),
                            phoneNumber = phone,
                            displayName = name.ifEmpty { phone }
                        )
                    )
                }
                list
            }.orEmpty()

            val parsedRules = rulesArr?.let { arr ->
                val list = mutableListOf<BlockedRuleEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pattern = obj.optString("pattern").trim()
                    val matchType = obj.optString("matchType")
                        .let { runCatching { BlockMatchType.valueOf(it) }.getOrDefault(BlockMatchType.EXACT) }
                    if (pattern.isEmpty() && matchType != BlockMatchType.UNKNOWN) continue
                    val resolvedPattern = pattern.ifEmpty { "UNKNOWN" }
                    val label = if (obj.isNull("label")) null else obj.optString("label").takeIf { it.isNotBlank() }
                    list.add(
                        BlockedRuleEntity(
                            pattern = resolvedPattern,
                            matchType = matchType.name,
                            label = label,
                            blockedCount = obj.optInt("blockedCount", 0).coerceAtLeast(0),
                            createdAtUtc = obj.optLong("createdAtUtc", System.currentTimeMillis()),
                            isSample = false
                        )
                    )
                }
                list
            }.orEmpty()

            val parsedPresets = presetsArr?.let { arr ->
                val list = mutableListOf<ThemePresetEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val name = obj.optString("name").trim()
                    val payload = obj.optString("payloadJson").trim()
                    if (name.isEmpty() || payload.isEmpty()) continue
                    list.add(
                        ThemePresetEntity(
                            name = name,
                            payloadJson = payload,
                            createdAtUtc = obj.optLong("createdAtUtc", System.currentTimeMillis())
                        )
                    )
                }
                list
            }.orEmpty()

            val parsedTemplates = templatesArr?.let { arr ->
                val list = mutableListOf<RejectTemplateEntity>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val message = obj.optString("message").trim()
                    if (message.isEmpty()) continue
                    list.add(
                        RejectTemplateEntity(
                            message = message,
                            sortOrder = obj.optInt("sortOrder", i)
                        )
                    )
                }
                list
            }.orEmpty()

            // Apply validated payload only after full parsing succeeds.
            if (restoredCustomization != null) {
                customizationDataStore.applyState(restoredCustomization)
                settingsDataStore.setThemeMode(restoredCustomization.themeMode)
                settingsDataStore.setUseDynamicColor(restoredCustomization.useDynamicColor)
            }

            if (parsedNotes.isNotEmpty()) {
                val existingKeys = callNoteDao.getAllSnapshot().mapTo(HashSet()) {
                    Triple(it.normalizedNumber, it.noteText, it.createdAtUtc)
                }
                val newNotes = parsedNotes.filter {
                    existingKeys.add(Triple(it.normalizedNumber, it.noteText, it.createdAtUtc))
                }
                if (newNotes.isNotEmpty()) callNoteDao.upsertAll(newNotes)
            }

            if (parsedSpeedDials.isNotEmpty()) {
                speedDialDao.upsertAll(parsedSpeedDials)
            }

            if (parsedRules.isNotEmpty()) {
                val existingKeys = blockedRuleDao.getAllSnapshot().mapTo(HashSet()) {
                    it.pattern to it.matchType
                }
                val newRules = parsedRules.filter {
                    existingKeys.add(it.pattern to it.matchType)
                }
                if (newRules.isNotEmpty()) blockedRuleDao.upsertAll(newRules)
            }

            if (parsedPresets.isNotEmpty()) {
                val existingKeys = themePresetDao.getAllSnapshot().mapTo(HashSet()) {
                    it.name to it.payloadJson
                }
                val newPresets = parsedPresets.filter {
                    existingKeys.add(it.name to it.payloadJson)
                }
                if (newPresets.isNotEmpty()) themePresetDao.upsertAll(newPresets)
            }

            if (parsedTemplates.isNotEmpty()) {
                val existingMessages = rejectTemplateDao.getAllSnapshot().mapTo(HashSet()) { it.message }
                val newTemplates = parsedTemplates.filter {
                    existingMessages.add(it.message)
                }
                if (newTemplates.isNotEmpty()) rejectTemplateDao.upsertAll(newTemplates)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readBoundedUtf8(stream: InputStream, maxChars: Int): String? {
        val reader = InputStreamReader(stream, Charsets.UTF_8)
        val buffer = CharArray(8192)
        val sb = StringBuilder()
        var total = 0
        while (true) {
            val read = reader.read(buffer)
            if (read == -1) break
            total += read
            if (total > maxChars) return null
            sb.append(buffer, 0, read)
        }
        return sb.toString()
    }

    companion object {
        private const val BACKUP_FORMAT_VERSION = 2
        private const val MAX_BACKUP_CHARS = 5_000_000
    }
}
