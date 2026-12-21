package com.example.feature.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.core.ui.OneDialIcons
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.common.AppContainer
import com.example.core.domain.CallLogGrouper
import com.example.core.ui.ContactAvatar
import com.example.ui.theme.OneDialThemeTokens
import com.example.ui.theme.OneUiCardRadius
import com.example.ui.theme.TabularMetricStyle
import com.example.ui.theme.groupedItemShape

private enum class StatsPeriod(val days: Int?, val labelRes: Int) {
    WEEK(7, R.string.stats_period_week),
    MONTH(30, R.string.stats_period_month),
    ALL(null, R.string.stats_period_all)
}

@Composable
fun CallStatsScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val allLogs by container.callLogRepository.callLogsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val customization by container.customizationRepository.stateFlow.collectAsStateWithLifecycle(
        initialValue = com.example.core.domain.DialerCustomizationState()
    )
    var selectedPeriod by remember { mutableStateOf(StatsPeriod.MONTH) }
    val insights = remember(allLogs, selectedPeriod) {
        CallLogGrouper.computeInsights(allLogs, selectedPeriod.days)
    }
    val extended = OneDialThemeTokens.colors

    com.example.core.ui.PrivacyLockGate(enabled = customization.privacyLockEnabled) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(OneDialIcons.vector(OneDialIcons.ArrowBack), contentDescription = stringResource(R.string.action_back))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.stats_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "period_chips") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatsPeriod.entries.forEach { period ->
                        FilterChip(
                            selected = selectedPeriod == period,
                            onClick = { selectedPeriod = period },
                            label = { Text(stringResource(period.labelRes)) },
                            shape = RoundedCornerShape(50.dp)
                        )
                    }
                }
            }

            if (insights.totalCalls == 0) {
                item(key = "stats_empty") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(OneUiCardRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.stats_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(28.dp)
                        )
                    }
                }
            } else {
                // KPI grid
                item(key = "kpi_grid") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatKpiCard(
                                label = stringResource(R.string.stats_total_talk_time),
                                value = CallLogGrouper.formatDuration(insights.totalDurationSeconds),
                                accent = extended.callGreen,
                                modifier = Modifier.weight(1f)
                            )
                            StatKpiCard(
                                label = stringResource(R.string.stats_total_calls),
                                value = insights.totalCalls.toString(),
                                accent = extended.messageBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatKpiCard(
                                label = stringResource(R.string.stats_missed_calls),
                                value = insights.missedCount.toString(),
                                accent = extended.missedRed,
                                modifier = Modifier.weight(1f)
                            )
                            StatKpiCard(
                                label = stringResource(R.string.stats_avg_duration),
                                value = CallLogGrouper.formatDuration(insights.avgDurationSeconds),
                                accent = extended.noteAmber,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Call direction split stacked bar
                item(key = "direction_split") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(OneUiCardRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_direction_split),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val total = insights.totalCalls.toFloat().coerceAtLeast(1f)
                            val segments = listOf(
                                insights.incomingCount / total to extended.messageBlue,
                                insights.outgoingCount / total to extended.callGreen,
                                insights.missedCount / total to extended.missedRed,
                                insights.blockedCount / total to MaterialTheme.colorScheme.outline
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(16.dp)
                                    .clip(RoundedCornerShape(50.dp))
                            ) {
                                var startX = 0f
                                segments.forEach { (fraction, color) ->
                                    if (fraction > 0f) {
                                        val segW = size.width * fraction
                                        drawRect(
                                            color = color,
                                            topLeft = Offset(startX, 0f),
                                            size = Size(segW, size.height)
                                        )
                                        startX += segW
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                LegendItem(extended.messageBlue, stringResource(R.string.recents_type_incoming), insights.incomingCount)
                                LegendItem(extended.callGreen, stringResource(R.string.recents_type_outgoing), insights.outgoingCount)
                                LegendItem(extended.missedRed, stringResource(R.string.recents_type_missed), insights.missedCount)
                                LegendItem(MaterialTheme.colorScheme.outline, stringResource(R.string.recents_type_blocked), insights.blockedCount)
                            }
                        }
                    }
                }

                // 7-day missed trend bar chart
                item(key = "missed_trend") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(OneUiCardRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_missed_trend),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val maxCount = (insights.missedLast7Days.maxOfOrNull { it.count } ?: 1).coerceAtLeast(1)
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                insights.missedLast7Days.forEach { day ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (day.count > 0) day.count.toString() else "",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = extended.missedRed
                                        )
                                        Canvas(
                                            modifier = Modifier
                                                .width(22.dp)
                                                .height(80.dp)
                                        ) {
                                            drawRoundRect(
                                                color = trackColor,
                                                cornerRadius = CornerRadius(12f, 12f),
                                                size = size
                                            )
                                            if (day.count > 0) {
                                                val h = (day.count.toFloat() / maxCount) * size.height
                                                drawRoundRect(
                                                    color = extended.missedRed,
                                                    topLeft = Offset(0f, size.height - h),
                                                    size = Size(size.width, h),
                                                    cornerRadius = CornerRadius(12f, 12f)
                                                )
                                            }
                                        }
                                        Text(
                                            text = day.dayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 24h Peak Hours Canvas bar chart (zero charting library bloat)
                item(key = "peak_hours_chart") {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(OneUiCardRadius),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.stats_peak_hours),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val peakMax = (insights.peakHours.maxOrNull() ?: 1).coerceAtLeast(1)
                            val barColor = MaterialTheme.colorScheme.primary
                            val trackColor = MaterialTheme.colorScheme.surfaceVariant
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                            ) {
                                val count = 24
                                val gap = 3.dp.toPx()
                                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                                for (hour in 0 until count) {
                                    val x = hour * (barW + gap)
                                    drawRoundRect(
                                        color = trackColor,
                                        topLeft = Offset(x, 0f),
                                        size = Size(barW, size.height),
                                        cornerRadius = CornerRadius(6f, 6f)
                                    )
                                    val v = insights.peakHours.getOrElse(hour) { 0 }
                                    if (v > 0) {
                                        val h = (v.toFloat() / peakMax) * size.height
                                        drawRoundRect(
                                            color = barColor,
                                            topLeft = Offset(x, size.height - h),
                                            size = Size(barW, h),
                                            cornerRadius = CornerRadius(6f, 6f)
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf("00", "06", "12", "18", "23").forEach { lbl ->
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Top contacts
                if (insights.topContacts.isNotEmpty()) {
                    item(key = "top_header") {
                        Text(
                            text = stringResource(R.string.stats_top_contacts),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    itemsIndexed(
                        items = insights.topContacts,
                        key = { _, stat -> "top_${stat.normalizedNumber}" }
                    ) { index, stat ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = groupedItemShape(index == 0, index == insights.topContacts.lastIndex),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ContactAvatar(
                                    initials = stat.initials,
                                    colorIndex = stat.colorIndex,
                                    photoUri = null,
                                    size = 40.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stat.displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.stats_calls_count, stat.callCount),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CallLogGrouper.formatDuration(stat.totalDurationSeconds),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    color = extended.callGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
    }
}

@Composable
private fun StatKpiCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = TabularMetricStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LegendItem(color: Color, label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
