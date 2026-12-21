package com.example

import com.example.core.domain.CallLogGrouper
import com.example.core.domain.CallLogModel
import com.example.core.domain.CallTypeCompat
import com.example.core.domain.RowGroupPosition
import org.junit.Assert.assertEquals
import org.junit.Test

class CallLogGrouperTest {

    @Test
    fun groupByDateAndConsecutive_mergesConsecutiveSameTypeCallsAndSetsPositions() {
        val now = 1_700_000_000_000L
        val calls = listOf(
            CallLogModel(1L, "+919876511209", "9876511209", "Ananya", CallTypeCompat.MISSED, now - 10_000L, 0, 0, "SIM 1", notePreview = "Call back"),
            CallLogModel(2L, "+919876511209", "9876511209", "Ananya", CallTypeCompat.MISSED, now - 20_000L, 0, 0, "SIM 1"),
            CallLogModel(3L, "+919811273840", "9811273840", "Abhishek", CallTypeCompat.INCOMING, now - 30_000L, 120, 0, "SIM 1")
        )

        val grouped = CallLogGrouper.groupByDateAndConsecutive(
            calls = calls,
            groupConsecutive = true,
            todayLabel = "Today",
            yesterdayLabel = "Yesterday",
            nowMillis = now
        )

        assertEquals(1, grouped.size)
        assertEquals(2, grouped.first().items.size)
        assertEquals(2, grouped.first().items.first().count)
        assertEquals(RowGroupPosition.TOP, grouped.first().items.first().position)
        assertEquals("Call back", grouped.first().items.first().notePreview)
        assertEquals(1, grouped.first().items.last().count)
        assertEquals(RowGroupPosition.BOTTOM, grouped.first().items.last().position)
    }

    @Test
    fun groupByDateAndConsecutive_bucketsThisWeekAndEarlier() {
        val now = 1_700_000_000_000L
        val dayMs = 86_400_000L
        val calls = listOf(
            CallLogModel(1L, "111", "111", "Today Caller", CallTypeCompat.INCOMING, now - 1_000L, 60, 0, "SIM 1"),
            CallLogModel(2L, "222", "222", "Week Caller", CallTypeCompat.OUTGOING, now - 3 * dayMs, 30, 0, "SIM 1"),
            CallLogModel(3L, "333", "333", "Old Caller", CallTypeCompat.MISSED, now - 15 * dayMs, 0, 1, "SIM 2")
        )

        val grouped = CallLogGrouper.groupByDateAndConsecutive(
            calls = calls,
            groupConsecutive = false,
            todayLabel = "Today",
            yesterdayLabel = "Yesterday",
            nowMillis = now,
            thisWeekLabel = "This Week",
            earlierLabel = "Earlier"
        )

        assertEquals(listOf("Today", "This Week", "Earlier"), grouped.map { it.headerLabel })
    }

    @Test
    fun computeInsights_calculatesTotalsAndTopContacts() {
        val now = 1_700_000_000_000L
        val calls = listOf(
            CallLogModel(1L, "111", "111", "Alice", CallTypeCompat.OUTGOING, now - 1000L, 100, 0, "SIM 1"),
            CallLogModel(2L, "111", "111", "Alice", CallTypeCompat.INCOMING, now - 2000L, 200, 0, "SIM 1"),
            CallLogModel(3L, "222", "222", "Bob", CallTypeCompat.MISSED, now - 3000L, 0, 1, "SIM 2")
        )

        val stats = CallLogGrouper.computeInsights(calls, periodDays = 7, nowMillis = now)
        assertEquals(3, stats.totalCalls)
        assertEquals(1, stats.incomingCount)
        assertEquals(1, stats.outgoingCount)
        assertEquals(1, stats.missedCount)
        assertEquals(300L, stats.totalDurationSeconds)
        assertEquals(150L, stats.avgDurationSeconds)
        assertEquals("Alice", stats.topContacts.first().displayName)
    }
}
