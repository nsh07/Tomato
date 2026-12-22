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

import androidx.compose.animation.core.spring
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.util.fastMaxBy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.patrykandpatrick.vico.compose.cartesian.AutoScrollCondition
import com.patrykandpatrick.vico.compose.cartesian.Scroll
import com.patrykandpatrick.vico.compose.cartesian.VicoScrollState
import com.patrykandpatrick.vico.compose.cartesian.VicoZoomState
import com.patrykandpatrick.vico.compose.cartesian.Zoom
import com.patrykandpatrick.vico.compose.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.compose.cartesian.data.columnModel
import com.patrykandpatrick.vico.compose.cartesian.data.lineModel
import com.patrykandpatrick.vico.compose.common.data.ExtraStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.nsh07.pomodoro.data.Stat
import org.nsh07.pomodoro.data.StatRepository
import org.nsh07.pomodoro.data.Topic
import org.nsh07.pomodoro.data.TopicRepository
import org.nsh07.pomodoro.di.AppInfo
import org.nsh07.pomodoro.ui.Screen
import org.nsh07.pomodoro.ui.settingsScreen.screens.sampleTopics
import org.nsh07.pomodoro.utils.OS
import org.nsh07.pomodoro.utils.currentOS
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class StatsViewModel(
    private val statRepository: StatRepository,
    private val topicRepository: TopicRepository,
    private val appInfo: AppInfo,
) : ViewModel() {
    val backStack = mutableStateListOf<Screen.Stats>(Screen.Stats.Main)

    /**
     * For the main screen only, the detail screens build their own. Two `CartesianChartHost`s
     * sharing one state object invalidate each other every frame for as long as both are composed,
     * as each writes width-derived values into it from its draw phase and reads them back there.
     */
    val summaryChartScrollStates = List(3) {
        VicoScrollState(
            scrollEnabled = true,
            initialScroll = Scroll.Absolute.End,
            autoScroll = Scroll.Absolute.End,
            autoScrollCondition = AutoScrollCondition.OnModelGrowth,
            autoScrollAnimationSpec = spring(0.8f, 380f)
        )
    }

    val summaryChartZoomStates = List(3) {
        VicoZoomState(
            zoomEnabled = currentOS == OS.ANDROID,
            initialZoom = Zoom.fixed(),
            minZoom = Zoom.min(Zoom.Content, Zoom.fixed()),
            maxZoom = Zoom.max(Zoom.fixed(10f), Zoom.Content)
        )
    }

    var summaryChartViewport = ChartViewport()
        private set

    fun captureSummaryChartViewport(screen: Screen.Stats) {
        val index = when (screen) {
            Screen.Stats.LastWeek -> 0
            Screen.Stats.LastMonth -> 1
            Screen.Stats.LastYear -> 2
            Screen.Stats.Main -> return
        }
        val scrollState = summaryChartScrollStates[index]
        val maxValue = scrollState.maxValue
        summaryChartViewport = ChartViewport(
            // A fraction because the detail chart is a different width
            scrollFraction = if (maxValue > 0f) (scrollState.value / maxValue).coerceIn(0f, 1f)
            else 1f,
            zoom = summaryChartZoomStates[index].value
        )
    }

    val topics: StateFlow<List<Topic>> = topicRepository
        .getAllTopics()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // Empty set == all topics are selected
    private val _selectedTopicIds = MutableStateFlow<Set<Long>>(emptySet())

    val selectedTopicIds: StateFlow<Set<Long>> = combine(
        topics,
        _selectedTopicIds
    ) { allTopics, selected ->
        if (selected.isEmpty()) emptySet()
        else {
            val allIds = allTopics.mapTo(linkedSetOf()) { it.id }
            selected.intersect(allIds) // removes any deleted topics that are still selected
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    private val effectiveTopicIdsFlow: Flow<Set<Long>> = combine(
        topics.filter { it.isNotEmpty() },
        _selectedTopicIds
    ) { allTopics, selected ->
        resolveSelectedTopicIds(allTopics, selected)
    }
        .distinctUntilChanged()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    private val selectedTopicsFlow: Flow<List<Topic>> = combine(
        topics.filter { it.isNotEmpty() },
        effectiveTopicIdsFlow
    ) { allTopics, effectiveIds ->
        allTopics.filter { it.id in effectiveIds }
    }
        .distinctUntilChanged()
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    fun toggleTopic(topicId: Long) {
        _selectedTopicIds.update { current ->
            if (topicId in current) current - topicId else current + topicId
        }
    }

    fun deselectAllTopics() {
        _selectedTopicIds.value = emptySet()
    }

    val lastWeekChartProducer = CartesianChartModelProducer()
    val lastWeekXLabelKey = ExtraStore.Key<List<String>>()
    val lastWeekTopicMetaKey = ExtraStore.Key<Map<Long, TopicChartMeta>>()

    val lastMonthChartProducer = CartesianChartModelProducer()
    val lastMonthXLabelKey = ExtraStore.Key<List<String>>()
    val lastMonthTopicMetaKey = ExtraStore.Key<Map<Long, TopicChartMeta>>()

    val lastYearChartProducer = CartesianChartModelProducer()
    val lastYearXLabelKey = ExtraStore.Key<List<String>>()
    val lastYearTopicMetaKey = ExtraStore.Key<Map<Long, TopicChartMeta>>()

    private val yearDayFormatter = DateTimeFormatter.ofPattern("d MMM")

    val todayStat: StateFlow<Stat?> = combine(
        statRepository.getTodayStatsByTopic(),
        effectiveTopicIdsFlow
    ) { rows, selectedIds ->
        val filtered = rows.filter { it.topicId in selectedIds }
        if (filtered.isEmpty()) null
        else Stat(
            date = filtered.first().date,
            topicId = Stat.MERGED_TOPIC_ID,
            focusTimeQ1 = filtered.sumOf { it.focusTimeQ1 },
            focusTimeQ2 = filtered.sumOf { it.focusTimeQ2 },
            focusTimeQ3 = filtered.sumOf { it.focusTimeQ3 },
            focusTimeQ4 = filtered.sumOf { it.focusTimeQ4 },
            breakTime = filtered.sumOf { it.breakTime }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val allTimeTotalFocus: StateFlow<Long?> = combine(
        statRepository.getAllTimeFocusTimeByTopic(),
        effectiveTopicIdsFlow
    ) { totals, selectedIds ->
        if (totals.isEmpty()) null
        else totals.filter { it.topicId in selectedIds }.sumOf { it.focusTime }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    private val lastWeekTopicStatsFlow = statRepository.getLastNDaysTopicStats(7)
        .filter { it.isNotEmpty() }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    private val lastMonthTopicStatsFlow = statRepository.getLastNDaysTopicStats(31)
        .filter { it.isNotEmpty() }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)
    private val lastYearTopicStatsFlow = statRepository.getLastNDaysTopicStats(365)
        .filter { it.isNotEmpty() }
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    private val lastWeekStatsFlow = combine(
        lastWeekTopicStatsFlow,
        effectiveTopicIdsFlow
    ) { rows, selectedIds ->
        mergeStatsByDate(rows, selectedIds)
    }.shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    private val lastMonthStatsFlow = combine(
        lastMonthTopicStatsFlow,
        effectiveTopicIdsFlow
    ) { rows, selectedIds ->
        mergeStatsByDate(rows, selectedIds)
    }
        .flowOn(Dispatchers.Default)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    private val lastYearStatsFlow = combine(
        lastYearTopicStatsFlow,
        effectiveTopicIdsFlow
    ) { rows, selectedIds ->
        mergeStatsByDate(rows, selectedIds)
    }
        .flowOn(Dispatchers.Default)
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5000), replay = 1)

    init {
        viewModelScope.launch(Dispatchers.Default) {
            combine(lastWeekTopicStatsFlow, selectedTopicsFlow) { rows, selectedTopics ->
                buildChartSeriesData(rows, selectedTopics)
            }.collect { data ->
                if (data.dates.isEmpty() || data.series.isEmpty()) return@collect
                val keys = data.dates.map {
                    it.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                }
                val topicMeta = buildTopicMetaMap(data.series.map { it.first })

                lastWeekChartProducer.runTransaction {
                    columnModel {
                        data.series.forEach { (topic, values) ->
                            series(y = values, key = topic.id)
                        }
                    }
                    extras {
                        it[lastWeekXLabelKey] = keys
                        it[lastWeekTopicMetaKey] = topicMeta
                    }
                }
            }
        }

        viewModelScope.launch(Dispatchers.Default) {
            combine(lastMonthTopicStatsFlow, selectedTopicsFlow) { rows, selectedTopics ->
                buildChartSeriesData(rows, selectedTopics)
            }.collect { data ->
                if (data.dates.isEmpty() || data.series.isEmpty()) return@collect
                val keys = data.dates.map { it.dayOfMonth.toString() }
                val topicMeta = buildTopicMetaMap(data.series.map { it.first })

                lastMonthChartProducer.runTransaction {
                    columnModel {
                        data.series.forEach { (topic, values) ->
                            series(y = values, key = topic.id)
                        }
                    }
                    extras {
                        it[lastMonthXLabelKey] = keys
                        it[lastMonthTopicMetaKey] = topicMeta
                    }
                }
            }
        }

        viewModelScope.launch(Dispatchers.Default) {
            combine(lastYearTopicStatsFlow, selectedTopicsFlow) { rows, selectedTopics ->
                buildChartSeriesData(rows, selectedTopics)
            }.collect { data ->
                if (data.dates.isEmpty() || data.series.isEmpty()) return@collect
                val keys = data.dates.map { it.format(yearDayFormatter) }
                val topicMeta = buildTopicMetaMap(data.series.map { it.first })

                lastYearChartProducer.runTransaction {
                    lineModel {
                        data.series.forEach { (topic, values) ->
                            series(y = values, key = topic.id)
                        }
                    }
                    extras {
                        it[lastYearXLabelKey] = keys
                        it[lastYearTopicMetaKey] = topicMeta
                    }
                }
            }
        }
    }

    val lastYearMaxFocus: StateFlow<Long> = lastYearStatsFlow
        .map { list ->
            list.fastMaxBy { it.totalFocusTime() }
                ?.totalFocusTime()
                ?.takeIf { it > 0L }
                ?: Long.MAX_VALUE
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = Long.MAX_VALUE
        )

    val lastWeekFocusHistoryValues: StateFlow<List<Pair<String, List<Long>>>> =
        lastWeekStatsFlow
            .map { value ->
                value.reversed().map {
                    Pair(
                        it.date.dayOfWeek.getDisplayName(
                            TextStyle.NARROW,
                            Locale.getDefault()
                        ),
                        listOf(it.focusTimeQ1, it.focusTimeQ2, it.focusTimeQ3, it.focusTimeQ4)
                    )
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    val lastWeekFocusBreakdownValues: StateFlow<Pair<List<Long>, Long>> =
        lastWeekStatsFlow
            .map { computeAverageBreakdown(it, limitDays = 7) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = Pair(listOf(0L, 0L, 0L, 0L), 0L)
            )

    val lastMonthCalendarData: StateFlow<List<Stat?>> =
        lastMonthStatsFlow
            .map { list ->
                if (list.isEmpty()) return@map emptyList()
                val reversedList = list.reversed()
                buildList {
                    repeat(reversedList.first().date.dayOfWeek.value - DayOfWeek.MONDAY.value) {
                        add(null)
                    }
                    addAll(reversedList)
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    val lastMonthFocusBreakdownValues: StateFlow<Pair<List<Long>, Long>> =
        lastMonthStatsFlow
            .map { computeAverageBreakdown(it, limitDays = 30) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = Pair(listOf(0L, 0L, 0L, 0L), 0L)
            )

    val lastYearFocusHeatmapData: StateFlow<List<Stat?>> =
        lastYearStatsFlow
            .map { list ->
                if (list.isEmpty()) return@map emptyList()
                val reversedList = list.reversed()
                buildList {
                    repeat(reversedList.first().date.dayOfWeek.value - DayOfWeek.MONDAY.value) {
                        add(null)
                    }
                    reversedList.indices.forEach {
                        if (it > 0 && reversedList[it].date.month != reversedList[it - 1].date.month) {
                            repeat(7) { add(null) }
                        }
                        add(reversedList[it])
                    }
                }
            }
            .flowOn(Dispatchers.Default)
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    val lastYearFocusBreakdownValues: StateFlow<Pair<List<Long>, Long>> =
        lastYearStatsFlow
            .map { computeAverageBreakdown(it, limitDays = 365) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = Pair(listOf(0L, 0L, 0L, 0L), 0L)
            )

    fun generateSampleData() {
        if (appInfo.debug) {
            viewModelScope.launch {
                sampleTopics.take(5).forEach { topic ->
                    topicRepository.insertTopic(topic)

                    val today = LocalDate.now().plusDays(1)
                    var it = today.minusDays(365)

                    while (it.isBefore(today)) {
                        if ((0..10).random() > 2) {
                            statRepository.replaceStat(
                                Stat(
                                    it,
                                    topic.id,
                                    (0..30 * 60 * 1000L).random(),
                                    (1 * 60 * 60 * 1000L..3 * 60 * 60 * 1000L).random(),
                                    (0..3 * 60 * 60 * 1000L).random(),
                                    (0..1 * 60 * 60 * 1000L).random(),
                                    (0..100 * 60 * 1000L).random()
                                )
                            )
                        }
                        it = it.plusDays(1)
                    }
                }
            }
        }
    }
}