package com.example.core.domain

import androidx.compose.runtime.Immutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class RowGroupPosition {
    TOP,
    MIDDLE,
    BOTTOM,
    SINGLE
}

@Immutable
data class CallLogModel(
    val callId: Long,
    val number: String,
    val normalizedNumber: String,
    val displayName: String,
    val callType: Int,
    val timestampUtcMillis: Long,
    val durationSeconds: Long,
    val simSlotIndex: Int,
    val simLabel: String?,
    val photoUri: String? = null,
    val hasNote: Boolean = false,
    val notePreview: String? = null
)

@Immutable
data class CallLogGroupItem(
    val groupId: String,
    val primaryCall: CallLogModel,
    val callIds: ImmutableList<Long> = persistentListOf(),
    val count: Int,
    val initials: String,
    val colorIndex: Int,
    val formattedTime: String,
    val formattedDuration: String,
    val isMissedOrRejected: Boolean,
    val notePreview: String? = null,
    val simBadge: String? = null,
    val position: RowGroupPosition = RowGroupPosition.SINGLE
)

@Immutable
data class CallLogDateSection(
    val headerKey: String,
    val headerLabel: String,
    val items: ImmutableList<CallLogGroupItem> = persistentListOf()
)

@Immutable
data class ContactModel(
    val contactId: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumber: String,
    val normalizedNumber: String,
    val t9Key: String,
    val photoUri: String?,
    val isStarred: Boolean,
    val label: String?,
    val initials: String,
    val colorIndex: Int,
    val sectionLetter: String,
    val favoriteOrder: Int = 0,
    val eventLabel: String? = null,
    val isEmergency: Boolean = false,
    val isWorkProfile: Boolean = false
)

@Immutable
data class CallNoteModel(
    val id: Long,
    val normalizedNumber: String,
    val callId: Long?,
    val displayTitle: String,
    val noteText: String,
    val createdAtUtc: Long,
    val updatedAtUtc: Long
)

@Immutable
data class SpeedDialModel(
    val digit: Int,
    val contactId: Long,
    val phoneNumber: String,
    val displayName: String
)

@Immutable
data class BlockedRuleModel(
    val id: Long,
    val pattern: String,
    val matchType: BlockMatchType,
    val label: String?,
    val blockedCount: Int,
    val createdAtUtc: Long
)

enum class BlockMatchType {
    EXACT,
    PREFIX,
    UNKNOWN
}

object CallTypeCompat {
    const val INCOMING = 1
    const val OUTGOING = 2
    const val MISSED = 3
    const val VOICEMAIL = 4
    const val REJECTED = 5
    const val BLOCKED = 6
}

enum class RecentsFilter {
    ALL,
    MISSED,
    INCOMING,
    OUTGOING,
    WITH_NOTES,
    BLOCKED,
    SIM_1,
    SIM_2
}

enum class SwipeAction {
    CALL,
    SIM_1_CALL,
    SIM_2_CALL,
    MESSAGE,
    WHATSAPP,
    CALL_NOTE,
    DISABLED
}

enum class DefaultSimPreference {
    ASK_EVERY_TIME,
    SIM_1,
    SIM_2
}

@Immutable
data class UserPreferences(
    val themeMode: com.example.ui.theme.ThemeMode = com.example.ui.theme.ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = false,
    val swipeRightAction: SwipeAction = SwipeAction.CALL,
    val swipeLeftAction: SwipeAction = SwipeAction.MESSAGE,
    val hapticFeedbackEnabled: Boolean = true,
    val dtmfTonesEnabled: Boolean = true,
    val groupConsecutiveCalls: Boolean = true,
    val confirmBeforeSwipeCall: Boolean = false,
    val defaultSimPreference: DefaultSimPreference = DefaultSimPreference.ASK_EVERY_TIME,
    val sampleDataEnabled: Boolean = false
)

@Immutable
data class TopContactStat(
    val normalizedNumber: String,
    val displayName: String,
    val callCount: Int,
    val totalDurationSeconds: Long,
    val initials: String,
    val colorIndex: Int
)

@Immutable
data class DailyMissedStat(
    val dayLabel: String,
    val count: Int
)

@Immutable
data class CallInsightsModel(
    val totalCalls: Int,
    val incomingCount: Int,
    val outgoingCount: Int,
    val missedCount: Int,
    val blockedCount: Int,
    val totalDurationSeconds: Long,
    val avgDurationSeconds: Long,
    val topContacts: List<TopContactStat>,
    val missedLast7Days: List<DailyMissedStat>,
    val peakHours: List<Int> = List(24) { 0 }
)

@Immutable
data class BlockedCallAuditModel(
    val id: Long,
    val rawNumber: String,
    val normalizedNumber: String,
    val reason: String,
    val actionTaken: String,
    val timestampUtcMillis: Long
)

