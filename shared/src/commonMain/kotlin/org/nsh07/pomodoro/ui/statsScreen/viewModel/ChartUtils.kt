/*
 * Copyright (c) 2026 Nishant Mishra
 *
 * This file is part of Tomato - a minimalist pomodoro timer for Android.
 *
 * Tomato is free software: you can redistribute it and/or modify it under the terms of the GNU
 * General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * Tomato is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even
 * the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with Tomato.
 * If not, see <https://www.gnu.org/licenses/>.
 */

package org.nsh07.pomodoro.ui.statsScreen.viewModel

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.Topic
import java.time.LocalDate

/** A chart's scroll offset, as a fraction of its maximum, and its zoom factor. */
data class ChartViewport(val scrollFraction: Float = 1f, val zoom: Float = 0f)

/** Display metadata stored alongside chart series so tooltips and colors stay in sync. */
@Immutable
data class TopicChartMeta(
    val name: String,
    val color: Color
)

internal data class TopicChartSeriesData(
    val dates: List<LocalDate>,
    val series: List<Pair<Topic, List<Long>>>
)

internal fun resolveSelectedTopicIds(
    allTopics: List<Topic>,
    selected: Set<Long>
): Set<Long> {
    val allIds = allTopics.mapTo(linkedSetOf()) { it.id }
    if (selected.isEmpty()) return allIds
    return selected.intersect(allIds).ifEmpty { allIds }
}

internal fun buildTopicMetaMap(topics: List<Topic>): Map<Long, TopicChartMeta> =
    topics.associate { it.id to TopicChartMeta(name = it.name, color = it.color) }

internal fun buildChartSeriesData(
    rows: List<Stat>,
    selectedTopics: List<Topic>
): TopicChartSeriesData {
    if (rows.isEmpty() || selectedTopics.isEmpty()) {
        return TopicChartSeriesData(emptyList(), emptyList())
    }

    val dates = rows.map { it.date }.distinct().sorted()
    val focusByDate = HashMap<LocalDate, HashMap<Long, Long>>(dates.size)
    rows.forEach { stat ->
        val topicMap = focusByDate.getOrPut(stat.date) { HashMap() }
        topicMap[stat.topicId] = (topicMap[stat.topicId] ?: 0L) + stat.totalFocusTime()
    }

    val series = selectedTopics.map { topic ->
        topic to dates.map { date -> focusByDate[date]?.get(topic.id) ?: 0L }
    }
    return TopicChartSeriesData(dates, series)
}

internal fun mergeStatsByDate(
    rows: List<Stat>,
    selectedTopicIds: Set<Long>
): List<Stat> {
    if (rows.isEmpty()) return emptyList()

    val byDate = rows.groupBy { it.date }
    return byDate.keys
        .sortedDescending()
        .map { date ->
            val dayRows = byDate[date].orEmpty().filter { it.topicId in selectedTopicIds }
            Stat(
                date = date,
                topicId = Stat.MERGED_TOPIC_ID,
                focusTimeQ1 = dayRows.sumOf { it.focusTimeQ1 },
                focusTimeQ2 = dayRows.sumOf { it.focusTimeQ2 },
                focusTimeQ3 = dayRows.sumOf { it.focusTimeQ3 },
                focusTimeQ4 = dayRows.sumOf { it.focusTimeQ4 },
                breakTime = dayRows.sumOf { it.breakTime }
            )
        }
}

internal fun computeAverageBreakdown(
    mergedDesc: List<Stat>,
    limitDays: Int
): Pair<List<Long>, Long> {
    val nonZeroDays = mergedDesc
        .take(limitDays)
        .filter { it.totalFocusTime() > 0L }

    if (nonZeroDays.isEmpty()) return Pair(listOf(0L, 0L, 0L, 0L), 0L)

    val count = nonZeroDays.size.toLong()
    return Pair(
        listOf(
            nonZeroDays.sumOf { it.focusTimeQ1 } / count,
            nonZeroDays.sumOf { it.focusTimeQ2 } / count,
            nonZeroDays.sumOf { it.focusTimeQ3 } / count,
            nonZeroDays.sumOf { it.focusTimeQ4 } / count
        ),
        nonZeroDays.sumOf { it.breakTime } / count
    )
}
