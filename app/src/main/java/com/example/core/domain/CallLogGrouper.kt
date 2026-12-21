package com.example.core.domain

import com.example.ui.theme.AvatarPalette
import kotlinx.collections.immutable.toImmutableList
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object CallLogGrouper {

    fun groupByDateAndConsecutive(
        calls: List<CallLogModel>,
        groupConsecutive: Boolean,
        todayLabel: String,
        yesterdayLabel: String,
        nowMillis: Long = System.currentTimeMillis(),
        timeFormatMode: RecentsTimeFormat = RecentsTimeFormat.CLOCK_12H,
        thisWeekLabel: String = "This Week",
        earlierLabel: String = "Earlier"
    ): List<CallLogDateSection> {
        if (calls.isEmpty()) return emptyList()

        val timeFormat = SimpleDateFormat(
            if (timeFormatMode == RecentsTimeFormat.CLOCK_24H) "HH:mm" else "h:mm a",
            Locale.getDefault()
        )
        val sortedCalls = calls.sortedByDescending { it.timestampUtcMillis }
        val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val yesterdayCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -1)
        }
        val weekStartMillis = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, -6)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val sections = linkedMapOf<String, Pair<String, MutableList<CallLogModel>>>()
        val callCal = Calendar.getInstance()

        for (call in sortedCalls) {
            callCal.timeInMillis = call.timestampUtcMillis
            val (bucketKey, label) = when {
                isSameDay(callCal, todayCal) -> "today" to todayLabel
                isSameDay(callCal, yesterdayCal) -> "yesterday" to yesterdayLabel
                call.timestampUtcMillis >= weekStartMillis -> "this_week" to thisWeekLabel
                else -> "earlier" to earlierLabel
            }
            val bucket = sections.getOrPut(bucketKey) { label to mutableListOf() }
            bucket.second.add(call)
        }

        return sections.map { (bucketKey, pair) ->
            val (label, dayCalls) = pair
            val rawGroups = mutableListOf<Pair<CallLogModel, List<Long>>>()

            if (groupConsecutive) {
                var i = 0
                while (i < dayCalls.size) {
                    val primary = dayCalls[i]
                    val ids = mutableListOf(primary.callId)
                    var j = i + 1
                    while (j < dayCalls.size && sameGroupIdentity(primary, dayCalls[j])) {
                        ids.add(dayCalls[j].callId)
                        j++
                    }
                    rawGroups.add(primary to ids)
                    i = j
                }
            } else {
                for (call in dayCalls) {
                    rawGroups.add(call to listOf(call.callId))
                }
            }

            val lastIdx = rawGroups.lastIndex
            val groupedItems = rawGroups.mapIndexed { idx, (primary, ids) ->
                val pos = when {
                    rawGroups.size == 1 -> RowGroupPosition.SINGLE
                    idx == 0 -> RowGroupPosition.TOP
                    idx == lastIdx -> RowGroupPosition.BOTTOM
                    else -> RowGroupPosition.MIDDLE
                }
                primary.toGroupItem(bucketKey, ids, timeFormat, timeFormatMode, nowMillis, pos)
            }.toImmutableList()

            CallLogDateSection(
                headerKey = "date_$bucketKey",
                headerLabel = label,
                items = groupedItems
            )
        }
    }

    private fun sameGroupIdentity(a: CallLogModel, b: CallLogModel): Boolean {
        val sameNumber = if (a.normalizedNumber.isNotEmpty() && b.normalizedNumber.isNotEmpty()) {
            a.normalizedNumber == b.normalizedNumber
        } else {
            a.number == b.number
        }
        return sameNumber && a.callType == b.callType
    }

    private fun CallLogModel.toGroupItem(
        bucketKey: String,
        ids: List<Long>,
        timeFormat: SimpleDateFormat,
        timeFormatMode: RecentsTimeFormat,
        nowMillis: Long,
        position: RowGroupPosition
    ): CallLogGroupItem {
        val displayKey = displayName.ifBlank { number }
        val formattedTime = if (timeFormatMode == RecentsTimeFormat.RELATIVE) {
            formatRelativeTime(timestampUtcMillis, nowMillis, timeFormat)
        } else {
            timeFormat.format(Date(timestampUtcMillis))
        }
        val cleanPreview = notePreview?.replace('\n', ' ')?.trim()?.take(60)?.ifBlank { null }
        return CallLogGroupItem(
            groupId = "${bucketKey}_${callId}_${ids.size}",
            primaryCall = this,
            callIds = ids.toImmutableList(),
            count = ids.size,
            initials = PhoneNumberNormalizer.initialsFor(displayKey),
            colorIndex = PhoneNumberNormalizer.avatarColorIndex(normalizedNumber.ifEmpty { number }, AvatarPalette.size),
            formattedTime = formattedTime,
            formattedDuration = formatDuration(durationSeconds),
            isMissedOrRejected = callType == CallTypeCompat.MISSED || callType == CallTypeCompat.REJECTED,
            notePreview = cleanPreview,
            simBadge = simLabel?.takeIf { it.isNotBlank() },
            position = position
        )
    }

    private fun formatRelativeTime(timestampMillis: Long, nowMillis: Long, fallback: SimpleDateFormat): String {
        val diffSeconds = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSeconds < 60L -> "Now"
            diffSeconds < 3600L -> "${diffSeconds / 60L}m ago"
            diffSeconds < 86_400L -> "${diffSeconds / 3600L}h ago"
            else -> fallback.format(Date(timestampMillis))
        }
    }

    fun formatDuration(seconds: Long): String {
        if (seconds <= 0L) return "0s"
        val hours = seconds / 3600
        val minutes = (seconds % 3600) / 60
        val secs = seconds % 60
        return when {
            hours > 0 -> "${hours}h ${minutes}m"
            minutes > 0 && secs > 0 -> "${minutes}m ${secs}s"
            minutes > 0 -> "${minutes}m"
            else -> "${secs}s"
        }
    }

    fun isSameDay(a: Calendar, b: Calendar): Boolean {
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }

    fun computeInsights(
        calls: List<CallLogModel>,
        periodDays: Int?,
        nowMillis: Long = System.currentTimeMillis()
    ): CallInsightsModel {
        val cutoff = if (periodDays != null) {
            nowMillis - periodDays.toLong() * 24L * 60L * 60L * 1000L
        } else {
            0L
        }
        val filtered = calls.filter { it.timestampUtcMillis >= cutoff }
        val total = filtered.size
        var incoming = 0
        var outgoing = 0
        var missed = 0
        var blocked = 0
        var totalDuration = 0L
        var answeredCount = 0

        val byContact = mutableMapOf<String, MutableList<CallLogModel>>()

        for (call in filtered) {
            when (call.callType) {
                CallTypeCompat.INCOMING -> incoming++
                CallTypeCompat.OUTGOING -> outgoing++
                CallTypeCompat.MISSED, CallTypeCompat.REJECTED -> missed++
                CallTypeCompat.BLOCKED -> blocked++
            }
            if (call.durationSeconds > 0) {
                totalDuration += call.durationSeconds
                answeredCount++
            }
            val key = call.normalizedNumber.ifEmpty { call.number }
            if (key.isNotEmpty() && call.callType != CallTypeCompat.BLOCKED) {
                byContact.getOrPut(key) { mutableListOf() }.add(call)
            }
        }

        val topContacts = byContact.entries
            .map { (key, list) ->
                val name = list.firstOrNull { it.displayName.isNotBlank() && it.displayName != it.number }?.displayName
                    ?: list.first().displayName.ifBlank { key }
                TopContactStat(
                    normalizedNumber = key,
                    displayName = name,
                    callCount = list.size,
                    totalDurationSeconds = list.sumOf { it.durationSeconds },
                    initials = PhoneNumberNormalizer.initialsFor(name),
                    colorIndex = PhoneNumberNormalizer.avatarColorIndex(key, AvatarPalette.size)
                )
            }
            .sortedWith(compareByDescending<TopContactStat> { it.callCount }.thenByDescending { it.totalDurationSeconds })
            .take(5)

        val dayLabelFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val dayBuckets = (6 downTo 0).map { daysAgo ->
            val startCal = Calendar.getInstance().apply {
                timeInMillis = nowMillis
                add(Calendar.DAY_OF_YEAR, -daysAgo)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMillis = startCal.timeInMillis
            val endMillis = Calendar.getInstance().apply {
                timeInMillis = startMillis
                add(Calendar.DAY_OF_YEAR, 1)
            }.timeInMillis
            Triple(startMillis, endMillis, dayLabelFormat.format(startCal.time).take(3))
        }
        val dayCounts = IntArray(7)
        for (call in calls) {
            if (call.callType != CallTypeCompat.MISSED && call.callType != CallTypeCompat.REJECTED) continue
            val ts = call.timestampUtcMillis
            for (idx in dayBuckets.indices) {
                val (start, end, _) = dayBuckets[idx]
                if (ts >= start && ts < end) {
                    dayCounts[idx]++
                    break
                }
            }
        }
        val missedLast7 = dayBuckets.mapIndexed { idx, (_, _, label) ->
            DailyMissedStat(dayLabel = label, count = dayCounts[idx])
        }

        val peakHours = IntArray(24)
        val hourCal = Calendar.getInstance()
        for (call in filtered) {
            hourCal.timeInMillis = call.timestampUtcMillis
            val h = hourCal.get(Calendar.HOUR_OF_DAY)
            if (h in 0..23) peakHours[h]++
        }

        return CallInsightsModel(
            totalCalls = total,
            incomingCount = incoming,
            outgoingCount = outgoing,
            missedCount = missed,
            blockedCount = blocked,
            totalDurationSeconds = totalDuration,
            avgDurationSeconds = if (answeredCount > 0) totalDuration / answeredCount else 0L,
            topContacts = topContacts,
            missedLast7Days = missedLast7,
            peakHours = peakHours.toList()
        )
    }
}
