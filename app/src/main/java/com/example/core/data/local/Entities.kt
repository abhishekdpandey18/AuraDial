package com.example.core.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cached_contacts",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["t9Key"]),
        Index(value = ["displayName"]),
        Index(value = ["isStarred"])
    ]
)
data class CachedContactEntity(
    @PrimaryKey val contactId: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val t9Key: String,
    val photoUri: String?,
    val isStarred: Boolean,
    val label: String?,
    val isSample: Boolean = false,
    val favoriteOrder: Int = 0,
    val eventLabel: String? = null,
    val isEmergency: Boolean = false,
    val isWorkProfile: Boolean = false
)

@Entity(
    tableName = "cached_call_logs",
    indices = [
        Index(value = ["timestampUtcMillis"]),
        Index(value = ["normalizedNumber"]),
        Index(value = ["callType"])
    ]
)
data class CachedCallLogEntity(
    @PrimaryKey val callId: Long,
    val number: String,
    val normalizedNumber: String,
    val cachedName: String?,
    val callType: Int,
    val timestampUtcMillis: Long,
    val durationSeconds: Long,
    val simSlotIndex: Int,
    val simLabel: String?,
    val isSample: Boolean = false
)

@Entity(
    tableName = "call_notes",
    indices = [
        Index(value = ["normalizedNumber"]),
        Index(value = ["updatedAtUtc"])
    ]
)
data class CallNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedNumber: String,
    val callId: Long?,
    val noteText: String,
    val createdAtUtc: Long,
    val updatedAtUtc: Long,
    val isSample: Boolean = false
)

@Entity(tableName = "speed_dials")
data class SpeedDialEntity(
    @PrimaryKey val digit: Int,
    val contactId: Long,
    val phoneNumber: String,
    val displayName: String
)

@Entity(
    tableName = "blocked_rules",
    indices = [
        Index(value = ["pattern"]),
        Index(value = ["matchType"])
    ]
)
data class BlockedRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val matchType: String,
    val label: String?,
    val blockedCount: Int = 0,
    val createdAtUtc: Long,
    val isSample: Boolean = false
)

@Entity(tableName = "contact_call_themes")
data class ContactCallThemeEntity(
    @PrimaryKey val normalizedNumber: String,
    val backgroundType: String,
    val mediaPath: String?,
    val mediaIsVideo: Boolean,
    val accentHex: String?,
    val dimPercent: Int,
    val blurDp: Int,
    val gradientPresetIndex: Int = 0,
    val vignettePercent: Int = 25,
    val scaleMode: String = "FILL",
    val zoomPercent: Int = 100,
    val panX: Int = 0,
    val panY: Int = 0,
    val rotationDeg: Int = 0,
    val mirror: Boolean = false,
    val brightnessPercent: Int = 0,
    val contrastPercent: Int = 100,
    val saturationPercent: Int = 100,
    val playbackSpeed: Float = 1.0f,
    val videoAudioMode: String = "MUTE",
    val loopStartPercent: Int = 0,
    val loopEndPercent: Int = 100
)

@Entity(tableName = "theme_presets")
data class ThemePresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val payloadJson: String,
    val createdAtUtc: Long
)

@Entity(tableName = "reject_templates")
data class RejectTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val message: String,
    val sortOrder: Int = 0
)

@Entity(tableName = "contact_sim_memory")
data class ContactSimMemoryEntity(
    @PrimaryKey val normalizedNumber: String,
    val simSlotIndex: Int,
    val updatedAtUtc: Long
)

@Entity(
    tableName = "blocked_call_audit",
    indices = [
        Index(value = ["timestampUtcMillis"]),
        Index(value = ["normalizedNumber"])
    ]
)
data class BlockedCallAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val rawNumber: String,
    val normalizedNumber: String,
    val reason: String,
    val actionTaken: String,
    val timestampUtcMillis: Long
)

data class PeriodSummaryProjection(
    val totalCalls: Int,
    val totalDurationSeconds: Long,
    val incomingCount: Int,
    val outgoingCount: Int,
    val missedCount: Int,
    val blockedCount: Int
)

data class TopContactProjection(
    val normalizedNumber: String,
    val rawNumber: String,
    val cachedName: String?,
    val callCount: Int,
    val totalDurationSeconds: Long
)

