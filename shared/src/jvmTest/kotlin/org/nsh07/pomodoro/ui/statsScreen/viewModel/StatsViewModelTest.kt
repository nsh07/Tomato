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

import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.yield
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.StatRepository
import org.nsh07.pomodoro.data.StatTime
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.data.TopicFocusTime
import org.nsh07.pomodoro.data.TopicShape
import org.nsh07.pomodoro.di.AppInfo
import org.nsh07.pomodoro.service.FakeTopicRepository
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class StatsViewModelTest {

    private val work = topic(id = 1L, name = "Work", color = Color.Red)
    private val reading = topic(id = 2L, name = "Reading", color = Color.Blue)
    private val exercise = topic(id = 3L, name = "Exercise", color = Color.Green)

    @Test
    fun `resolveSelectedTopicIds includes all topics when empty and falls back on empty intersection`() {
        val topics = listOf(work, reading)

        assertEquals(setOf(work.id, reading.id), resolveSelectedTopicIds(topics, emptySet()))
        assertEquals(setOf(work.id), resolveSelectedTopicIds(topics, setOf(work.id, 99L)))
        assertEquals(setOf(work.id, reading.id), resolveSelectedTopicIds(topics, setOf(99L)))
    }

    @Test
    fun `buildChartSeriesData zero-fills missing dates and orders dates ascending`() {
        val d1 = LocalDate.parse("2026-03-10")
        val d2 = LocalDate.parse("2026-03-11")
        val d3 = LocalDate.parse("2026-03-12")

        // Reading only has data on d2; Work has data on d1 and d3
        val rows = listOf(
            stat(d3, work.id, q1 = 30),
            stat(d2, reading.id, q2 = 20),
            stat(d1, work.id, q1 = 10)
        )

        val result = buildChartSeriesData(rows, listOf(reading, work))

        assertContentEquals(listOf(d1, d2, d3), result.dates)
        assertEquals(2, result.series.size)
        assertEquals(reading, result.series[0].first)
        assertContentEquals(listOf(0L, 20L, 0L), result.series[0].second)
        assertEquals(work, result.series[1].first)
        assertContentEquals(listOf(10L, 0L, 30L), result.series[1].second)
    }

    @Test
    fun `mergeStatsByDate keeps full date axis descending and sums only selected topics`() {
        val d1 = LocalDate.parse("2026-03-10")
        val d2 = LocalDate.parse("2026-03-11")

        val rows = listOf(
            stat(d1, work.id, q1 = 10, breakTime = 2),
            stat(d1, reading.id, q1 = 5, q2 = 15, breakTime = 3),
            stat(d2, reading.id, q3 = 40, breakTime = 6)
        )

        val merged = mergeStatsByDate(rows, setOf(work.id))

        assertContentEquals(listOf(d2, d1), merged.map { it.date })
        assertEquals(Stat.MERGED_TOPIC_ID, merged[0].topicId)
        assertEquals(0L, merged[0].totalFocusTime())
        assertEquals(0L, merged[0].breakTime)
        assertEquals(10L, merged[1].totalFocusTime())
        assertEquals(2L, merged[1].breakTime)
    }

    @Test
    fun `computeAverageBreakdown skips zero-focus days and respects limitDays`() {
        val mergedDesc = listOf(
            stat(LocalDate.parse("2026-03-13"), Stat.MERGED_TOPIC_ID, q1 = 10, breakTime = 4),
            stat(LocalDate.parse("2026-03-12"), Stat.MERGED_TOPIC_ID, q1 = 0, breakTime = 99),
            stat(LocalDate.parse("2026-03-11"), Stat.MERGED_TOPIC_ID, q1 = 20, breakTime = 8),
            // Excluded when limitDays = 3
            stat(LocalDate.parse("2026-03-10"), Stat.MERGED_TOPIC_ID, q1 = 1000, breakTime = 1000)
        )

        val (quarters, avgBreak) = computeAverageBreakdown(mergedDesc, limitDays = 3)

        assertContentEquals(listOf(15L, 0L, 0L, 0L), quarters)
        assertEquals(6L, avgBreak)

        val (emptyQuarters, emptyBreak) = computeAverageBreakdown(
            listOf(stat(LocalDate.parse("2026-03-12"), Stat.MERGED_TOPIC_ID)),
            limitDays = 7
        )
        assertContentEquals(listOf(0L, 0L, 0L, 0L), emptyQuarters)
        assertEquals(0L, emptyBreak)
    }

    @Test
    fun `toggleTopic filters derived stats and resets to all when last chip is toggled off`() =
        runBlocking {
            val today = LocalDate.now()
            val topicRepo = FakeTopicRepository(work, reading)
            val statRepo = TestStatsRepository(
                todayStats = listOf(
                    stat(today, work.id, q1 = 100, breakTime = 10),
                    stat(today, reading.id, q2 = 200, breakTime = 20)
                ),
                lastNDaysStats = listOf(
                    stat(today, work.id, q1 = 100, breakTime = 10),
                    stat(today, reading.id, q2 = 200, breakTime = 20)
                ),
                allTimeTotals = listOf(
                    TopicFocusTime(work.id, 1000L),
                    TopicFocusTime(reading.id, 2500L)
                )
            )
            val viewModel = StatsViewModel(statRepo, topicRepo, AppInfo(debug = false))

            val collector = launch {
                launch { viewModel.topics.collect() }
                launch { viewModel.selectedTopicIds.collect() }
                launch { viewModel.todayStat.collect() }
                launch { viewModel.allTimeTotalFocus.collect() }
                launch { viewModel.lastWeekFocusBreakdownValues.collect() }
            }

            try {
                // Default empty selection shows all topics
                awaitUntil("initial unfiltered stats") {
                    viewModel.selectedTopicIds.value.isEmpty() &&
                            viewModel.allTimeTotalFocus.value == 3500L &&
                            viewModel.todayStat.value?.totalFocusTime() == 300L
                }

                // Toggling Work from empty selection filters to only Work
                viewModel.toggleTopic(work.id)
                awaitUntil("stats filtered to Work") {
                    viewModel.selectedTopicIds.value == setOf(work.id) &&
                            viewModel.allTimeTotalFocus.value == 1000L &&
                            viewModel.todayStat.value?.totalFocusTime() == 100L &&
                            viewModel.lastWeekFocusBreakdownValues.value.first == listOf(
                        100L,
                        0L,
                        0L,
                        0L
                    )
                }

                // Selecting every remaining topic keeps them explicitly selected
                viewModel.toggleTopic(reading.id)
                awaitUntil("all topics explicitly selected") {
                    viewModel.selectedTopicIds.value == setOf(work.id, reading.id) &&
                            viewModel.allTimeTotalFocus.value == 3500L
                }

                // Toggling Work off leaves only Reading selected
                viewModel.toggleTopic(work.id)
                awaitUntil("filtered to Reading") {
                    viewModel.selectedTopicIds.value == setOf(reading.id) &&
                            viewModel.allTimeTotalFocus.value == 2500L
                }
                // Toggling the last selected topic resets back to empty (all topics)
                viewModel.toggleTopic(reading.id)
                awaitUntil("deselecting last chip resets to all") {
                    viewModel.selectedTopicIds.value.isEmpty() &&
                            viewModel.allTimeTotalFocus.value == 3500L
                }

                // Adding a third topic keeps empty selection showing all topics
                topicRepo.insertTopic(exercise)
                awaitUntil("new topic present while in all mode") {
                    viewModel.topics.value.size == 3 &&
                            viewModel.selectedTopicIds.value.isEmpty()
                }

                // Multi-select subset and clear via deselectAllTopics
                viewModel.toggleTopic(work.id)
                viewModel.toggleTopic(reading.id)
                awaitUntil("work and reading selected") {
                    viewModel.selectedTopicIds.value == setOf(work.id, reading.id)
                }

                viewModel.deselectAllTopics()
                awaitUntil("selection cleared") {
                    viewModel.selectedTopicIds.value.isEmpty()
                }
            } finally {
                collector.cancel()
            }
        }

    @Test
    fun `derived stats wait until topics load instead of emitting zero`() = runBlocking {
        val today = LocalDate.now()
        val topicRepo = FakeTopicRepository()
        val statRepo = TestStatsRepository(
            lastNDaysStats = listOf(stat(today, work.id, q1 = 100)),
            allTimeTotals = listOf(TopicFocusTime(work.id, 1000L))
        )
        val viewModel = StatsViewModel(statRepo, topicRepo, AppInfo(debug = false))

        val collector = launch {
            launch { viewModel.topics.collect() }
            launch { viewModel.allTimeTotalFocus.collect() }
            launch { viewModel.lastYearMaxFocus.collect() }
        }

        try {
            // Give Dispatchers.Default time to process the initial empty topics emission
            delay(100.milliseconds)
            assertEquals(null, viewModel.allTimeTotalFocus.value)
            assertEquals(Long.MAX_VALUE, viewModel.lastYearMaxFocus.value)

            topicRepo.insertTopic(work)
            awaitUntil("stats emitted after topics load") {
                viewModel.allTimeTotalFocus.value == 1000L &&
                        viewModel.lastYearMaxFocus.value == 100L
            }
        } finally {
            collector.cancel()
        }
    }

    @Test
    fun `lastYearMaxFocus falls back to Long MAX_VALUE when selected topic has zero focus time`() =
        runBlocking {
            val today = LocalDate.now()
            val topicRepo = FakeTopicRepository(work, reading)
            val statRepo = TestStatsRepository(
                lastNDaysStats = listOf(stat(today, work.id, q1 = 120))
            )
            val viewModel = StatsViewModel(statRepo, topicRepo, AppInfo(debug = false))

            val collector = launch {
                launch { viewModel.topics.collect() }
                launch { viewModel.selectedTopicIds.collect() }
                launch { viewModel.lastYearMaxFocus.collect() }
            }

            try {
                awaitUntil("initial max focus from Work") {
                    viewModel.lastYearMaxFocus.value == 120L
                }

                viewModel.toggleTopic(reading.id)
                awaitUntil("fallback max focus when Reading has zero focus") {
                    viewModel.selectedTopicIds.value == setOf(reading.id) &&
                            viewModel.lastYearMaxFocus.value == Long.MAX_VALUE
                }

                viewModel.deselectAllTopics()
                awaitUntil("max focus restored when selection cleared") {
                    viewModel.selectedTopicIds.value.isEmpty() &&
                            viewModel.lastYearMaxFocus.value == 120L
                }
            } finally {
                collector.cancel()
            }
        }

    private suspend fun awaitUntil(description: String, condition: () -> Boolean) {
        val met = withTimeoutOrNull(2000.milliseconds) {
            while (!condition()) yield()
            true
        } ?: false
        assertTrue(met, "Timed out waiting for $description")
    }

    private fun topic(id: Long, name: String, color: Color) = Topic(
        id = id,
        name = name,
        color = color,
        shape = TopicShape.CIRCLE,
        focusTime = 25 * 60 * 1000L,
        shortBreakTime = 5 * 60 * 1000L,
        longBreakTime = 15 * 60 * 1000L,
        sessionLength = 4,
        autostartNextSession = false,
        dndEnabled = false
    )

    private fun stat(
        date: LocalDate,
        topicId: Long,
        q1: Long = 0L,
        q2: Long = 0L,
        q3: Long = 0L,
        q4: Long = 0L,
        breakTime: Long = 0L
    ) = Stat(date, topicId, q1, q2, q3, q4, breakTime)

    private class TestStatsRepository(
        todayStats: List<Stat> = emptyList(),
        lastNDaysStats: List<Stat> = emptyList(),
        allTimeTotals: List<TopicFocusTime> = emptyList()
    ) : StatRepository {
        val todayStatsFlow = MutableStateFlow(todayStats)
        val lastNDaysStatsFlow = MutableStateFlow(lastNDaysStats)
        val allTimeTotalsFlow = MutableStateFlow(allTimeTotals)

        override suspend fun insertStat(stat: Stat) {}
        override suspend fun replaceStat(stat: Stat) {}
        override suspend fun addFocusTime(topicId: Long, focusTime: Long) {}
        override suspend fun addBreakTime(topicId: Long, breakTime: Long) {}
        override fun getTodayStat(): Flow<Stat?> = flowOf(null)
        override fun getTodayStatsByTopic(): Flow<List<Stat>> = todayStatsFlow
        override fun getLastNDaysStats(n: Int): Flow<List<Stat>> = flowOf(emptyList())
        override fun getLastNDaysTopicStats(n: Int): Flow<List<Stat>> = lastNDaysStatsFlow
        override fun getLastNDaysAverageFocusTimes(n: Int): Flow<StatTime?> = flowOf(null)
        override fun getAllTimeTotalFocusTime(): Flow<Long?> = flowOf(null)
        override fun getAllTimeFocusTimeByTopic(): Flow<List<TopicFocusTime>> = allTimeTotalsFlow
        override suspend fun getLastDate(): LocalDate? = null
        override suspend fun deleteAllStats() {}
    }
}
