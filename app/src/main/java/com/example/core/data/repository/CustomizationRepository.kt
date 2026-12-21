package com.example.core.data.repository

import com.example.core.common.DispatcherProvider
import com.example.core.data.local.ContactCallThemeDao
import com.example.core.data.local.ContactCallThemeEntity
import com.example.core.data.local.ContactSimMemoryDao
import com.example.core.data.local.ContactSimMemoryEntity
import com.example.core.data.local.CustomizationDataStore
import com.example.core.data.local.RejectTemplateDao
import com.example.core.data.local.RejectTemplateEntity
import com.example.core.data.local.ThemePresetDao
import com.example.core.data.local.ThemePresetEntity
import com.example.core.domain.BuiltInThemePresets
import com.example.core.domain.CallBackgroundType
import com.example.core.domain.ContactCallThemeModel
import com.example.core.domain.CustomizationLayer
import com.example.core.domain.DialerCustomizationState
import com.example.core.domain.PhoneNumberNormalizer
import com.example.core.domain.RejectTemplateModel
import com.example.core.domain.ThemePresetModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject

class CustomizationRepository(
    private val dataStore: CustomizationDataStore,
    private val contactThemeDao: ContactCallThemeDao,
    private val presetDao: ThemePresetDao,
    private val rejectTemplateDao: RejectTemplateDao,
    private val simMemoryDao: ContactSimMemoryDao,
    private val mediaStorage: CallMediaStorageManager,
    private val dispatchers: DispatcherProvider
) {
    val stateFlow: Flow<DialerCustomizationState> = dataStore.stateFlow

    val customPresetsFlow: Flow<List<ThemePresetModel>> = presetDao.observeAll().map { entities ->
        entities.mapNotNull { entity ->
            runCatching {
                val parsed = DialerCustomizationState.fromJson(JSONObject(entity.payloadJson))
                ThemePresetModel(
                    id = entity.id,
                    name = entity.name,
                    isBuiltIn = false,
                    state = parsed
                )
            }.getOrNull()
        }
    }

    val contactThemesFlow: Flow<List<ContactCallThemeModel>> = contactThemeDao.observeAll().map { list ->
        list.map { it.toModel() }
    }

    val rejectTemplatesFlow: Flow<List<RejectTemplateModel>> = rejectTemplateDao.observeAll().map { list ->
        list.map { RejectTemplateModel(id = it.id, message = it.message) }
    }

    suspend fun getSnapshot(): DialerCustomizationState = dataStore.getSnapshot()

    suspend fun update(transform: (DialerCustomizationState) -> DialerCustomizationState) {
        dataStore.update(transform)
    }

    suspend fun applyPreset(preset: ThemePresetModel) {
        dataStore.applyState(preset.state)
    }

    suspend fun saveCustomPreset(name: String) = withContext(dispatchers.io) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) return@withContext
        val current = dataStore.getSnapshot()
        presetDao.upsert(
            ThemePresetEntity(
                name = cleanName,
                payloadJson = current.toJson().toString(),
                createdAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCustomPreset(id: Long) = withContext(dispatchers.io) {
        presetDao.deleteById(id)
    }

    suspend fun resetLayer(layer: CustomizationLayer) {
        if (layer == CustomizationLayer.CALLER_STUDIO) {
            val current = dataStore.getSnapshot()
            mediaStorage.deleteMedia(current.callMediaPath)
        }
        dataStore.resetLayer(layer)
    }

    suspend fun resetAll() {
        val current = dataStore.getSnapshot()
        mediaStorage.deleteMedia(current.callMediaPath)
        dataStore.resetAll()
    }

    fun observeContactTheme(rawNumber: String): Flow<ContactCallThemeModel?> {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        return contactThemeDao.observeByNumber(normalized).map { it?.toModel() }
    }

    suspend fun getContactTheme(rawNumber: String): ContactCallThemeModel? = withContext(dispatchers.io) {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        if (normalized.isEmpty()) return@withContext null
        contactThemeDao.getByNumber(normalized)?.toModel()
    }

    suspend fun saveContactTheme(
        rawNumber: String,
        backgroundType: CallBackgroundType,
        mediaPath: String?,
        mediaIsVideo: Boolean,
        accentHex: String?,
        dimPercent: Int,
        blurDp: Int,
        gradientPresetIndex: Int,
        vignettePercent: Int = 25
    ) = withContext(dispatchers.io) {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        if (normalized.isEmpty()) return@withContext
        contactThemeDao.upsert(
            ContactCallThemeEntity(
                normalizedNumber = normalized,
                backgroundType = backgroundType.name,
                mediaPath = mediaPath,
                mediaIsVideo = mediaIsVideo,
                accentHex = accentHex,
                dimPercent = dimPercent.coerceIn(0, 80),
                blurDp = blurDp.coerceIn(0, 24),
                gradientPresetIndex = gradientPresetIndex.coerceIn(0, DialerCustomizationState.BUILT_IN_GRADIENTS.lastIndex),
                vignettePercent = vignettePercent.coerceIn(0, 80)
            )
        )
    }

    suspend fun clearContactTheme(rawNumber: String) = withContext(dispatchers.io) {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        if (normalized.isEmpty()) return@withContext
        val existing = contactThemeDao.getByNumber(normalized)
        mediaStorage.deleteMedia(existing?.mediaPath)
        contactThemeDao.deleteByNumber(normalized)
    }

    suspend fun ensureDefaultRejectTemplates() = withContext(dispatchers.io) {
        if (rejectTemplateDao.getAllSnapshot().isEmpty()) {
            rejectTemplateDao.upsertAll(
                listOf(
                    RejectTemplateEntity(message = "Can't talk right now. Call you back soon.", sortOrder = 0),
                    RejectTemplateEntity(message = "In a meeting. Text me instead?", sortOrder = 1),
                    RejectTemplateEntity(message = "On my way!", sortOrder = 2)
                )
            )
        }
    }

    suspend fun addRejectTemplate(message: String) = withContext(dispatchers.io) {
        val trimmed = message.trim()
        if (trimmed.isEmpty()) return@withContext
        val nextOrder = rejectTemplateDao.getAllSnapshot().size
        rejectTemplateDao.upsert(RejectTemplateEntity(message = trimmed, sortOrder = nextOrder))
    }

    suspend fun deleteRejectTemplate(id: Long) = withContext(dispatchers.io) {
        rejectTemplateDao.deleteById(id)
    }

    suspend fun rememberSimForContact(rawNumber: String, simSlotIndex: Int) = withContext(dispatchers.io) {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        if (normalized.isEmpty()) return@withContext
        simMemoryDao.upsert(
            ContactSimMemoryEntity(
                normalizedNumber = normalized,
                simSlotIndex = simSlotIndex,
                updatedAtUtc = System.currentTimeMillis()
            )
        )
    }

    suspend fun getRememberedSim(rawNumber: String): Int? = withContext(dispatchers.io) {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        if (normalized.isEmpty()) return@withContext null
        simMemoryDao.getByNumber(normalized)?.simSlotIndex
    }

    suspend fun clearRememberedSim(rawNumber: String) = withContext(dispatchers.io) {
        val normalized = PhoneNumberNormalizer.normalize(rawNumber)
        if (normalized.isEmpty()) return@withContext
        simMemoryDao.deleteByNumber(normalized)
    }

    fun builtInPresets(): List<ThemePresetModel> = BuiltInThemePresets.ALL

    private fun ContactCallThemeEntity.toModel(): ContactCallThemeModel {
        return ContactCallThemeModel(
            normalizedNumber = normalizedNumber,
            backgroundType = runCatching { CallBackgroundType.valueOf(backgroundType) }.getOrDefault(CallBackgroundType.GRADIENT),
            mediaPath = mediaPath,
            mediaIsVideo = mediaIsVideo,
            accentHex = accentHex,
            dimPercent = dimPercent,
            blurDp = blurDp,
            gradientPresetIndex = gradientPresetIndex,
            vignettePercent = vignettePercent
        )
    }
}
