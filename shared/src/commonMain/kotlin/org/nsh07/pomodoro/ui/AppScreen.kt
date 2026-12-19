/*
 * Copyright (c) 2025-2026 Nishant Mishra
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

package org.nsh07.pomodoro.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import org.nsh07.pomodoro.di.FlavorUI
import org.nsh07.pomodoro.ui.settingsScreen.SettingsScreenRoot
import org.nsh07.pomodoro.ui.settingsScreen.components.CreateTopicBottomSheet
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsViewModel
import org.nsh07.pomodoro.ui.statsScreen.StatsScreenRoot
import org.nsh07.pomodoro.ui.statsScreen.viewModel.StatsViewModel
import org.nsh07.pomodoro.ui.timerScreen.AlarmDialog
import org.nsh07.pomodoro.ui.timerScreen.TimerScreen
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerAction
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerViewModel
import org.nsh07.pomodoro.utils.onBack
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.monitoring
import tomato.shared.generated.resources.monitoring_filled
import tomato.shared.generated.resources.settings
import tomato.shared.generated.resources.settings_filled
import tomato.shared.generated.resources.stats
import tomato.shared.generated.resources.timer
import tomato.shared.generated.resources.timer_filled
import tomato.shared.generated.resources.timer_outlined

@Composable
fun AppScreen(
    isAODEnabled: Boolean,
    modifier: Modifier = Modifier,
    flavorUI: FlavorUI = koinInject(),
    timerViewModel: TimerViewModel = koinViewModel(),
    settingsViewModel: SettingsViewModel = koinViewModel(),
    statsViewModel: StatsViewModel = koinViewModel()
) {
    val uiState by timerViewModel.timerState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.settingsState.collectAsStateWithLifecycle()
    val progress by timerViewModel.progress.collectAsStateWithLifecycle()
    val currentTopic by timerViewModel.currentTopic.collectAsStateWithLifecycle()
    val isPlus by settingsViewModel.isPlus.collectAsStateWithLifecycle()

    val motionScheme = motionScheme
    val windowSizeClass = currentWindowAdaptiveInfoV2().windowSizeClass
    val isMediumOrWider = windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val isLargeOrWider = windowSizeClass
        .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_LARGE_LOWER_BOUND)

    val backStack = timerViewModel.rootBackstack
    val currentRoute = backStack.lastOrNull()
    val isAod = currentRoute is Screen.AOD
    val showNavigationRail = isMediumOrWider && !isAod
    val showFloatingNavigationBar = !isMediumOrWider && !isAod

    val railState = rememberWideNavigationRailState(
        initialValue = if (isLargeOrWider) WideNavigationRailValue.Expanded
        else WideNavigationRailValue.Collapsed
    )
    var previousIsLargeOrWider by rememberSaveable { mutableStateOf(isLargeOrWider) }

    LaunchedEffect(isLargeOrWider) {
        if (previousIsLargeOrWider != isLargeOrWider) {
            previousIsLargeOrWider = isLargeOrWider
            railState.snapTo(
                if (isLargeOrWider) WideNavigationRailValue.Expanded
                else WideNavigationRailValue.Collapsed
            )
        }
    }

    val baseWindowInsets = LocalContentWindowInsets.current()
    val railWindowInsets =
        baseWindowInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
    val consumedRailWindowInsets = baseWindowInsets.only(WindowInsetsSides.Start)
    val contentWindowInsets = if (showNavigationRail) {
        baseWindowInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
    } else {
        baseWindowInsets
    }
    val provideContentWindowInsets = remember(contentWindowInsets) {
        @Composable { contentWindowInsets }
    }

    val mainScreens = remember {
        listOf(
            NavItem(
                Screen.Timer,
                Res.drawable.timer_outlined,
                Res.drawable.timer_filled,
                Res.string.timer
            ) {},
            NavItem(
                Screen.Stats.Main,
                Res.drawable.monitoring,
                Res.drawable.monitoring_filled,
                Res.string.stats
            ) { statsViewModel.backStack.removeRange(1, statsViewModel.backStack.size) },
            NavItem(
                Screen.Settings.Main,
                Res.drawable.settings,
                Res.drawable.settings_filled,
                Res.string.settings
            ) { settingsViewModel.backStack.removeRange(1, settingsViewModel.backStack.size) }
        )
    }

    val onSelectNavItem: (NavItem) -> Unit = remember(backStack) {
        { item ->
            val selected = backStack.lastOrNull() == item.route
            if (!selected) {
                if (item.route != Screen.Timer) { // Ensure the backstack does not accumulate screens
                    if (backStack.size < 2) backStack.add(item.route)
                    else backStack[1] = item.route
                } else {
                    if (backStack.size > 1) backStack.removeAt(1)
                }
            } else {
                item.onNavigateHome()
            }
        }
    }

    var showPaywall by remember { mutableStateOf(false) }
    val setShowPaywall = remember { { show: Boolean -> showPaywall = show } }

    CompositionLocalProvider(
        LocalIsPlus provides isPlus,
        LocalSetShowPaywall provides setShowPaywall
    ) {
        Row(modifier = modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = showNavigationRail,
                enter = expandHorizontally(motionScheme.slowSpatialSpec()) +
                        fadeIn(motionScheme.defaultEffectsSpec()),
                exit = shrinkHorizontally(motionScheme.slowSpatialSpec()) +
                        fadeOut(motionScheme.defaultEffectsSpec())
            ) {
                AppNavigationRail(
                    railState = railState,
                    mainScreens = mainScreens,
                    selectedRoute = currentRoute,
                    onSelectItem = onSelectNavItem,
                    windowInsets = railWindowInsets
                )
            }

            CompositionLocalProvider(
                LocalContentWindowInsets provides provideContentWindowInsets
            ) {
                Scaffold(
                    contentWindowInsets = contentWindowInsets,
                    bottomBar = {
                        AnimatedVisibility(
                            visible = showFloatingNavigationBar,
                            enter = slideInVertically(motionScheme.slowSpatialSpec()) { it },
                            exit = slideOutVertically(motionScheme.slowSpatialSpec()) { it }
                        ) {
                            AppFloatingNavigationBar(
                                seedColor = currentTopic.color,
                                timerMode = uiState.timerMode,
                                mainScreens = mainScreens,
                                selectedRoute = currentRoute,
                                onSelectItem = onSelectNavItem
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .let {
                            if (showNavigationRail) it.consumeWindowInsets(consumedRailWindowInsets)
                            else it
                        }
                ) { contentPadding ->
                    val aodInteractionSource = remember { MutableInteractionSource() }
                    SharedTransitionLayout {
                        NavDisplay(
                            backStack = backStack,
                            onBack = backStack::onBack,
                            transitionSpec = {
                                fadeIn(motionScheme.defaultEffectsSpec())
                                    .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()))
                            },
                            popTransitionSpec = {
                                fadeIn(motionScheme.defaultEffectsSpec())
                                    .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()))
                            },
                            predictivePopTransitionSpec = {
                                fadeIn(motionScheme.defaultEffectsSpec())
                                    .togetherWith(fadeOut(motionScheme.defaultEffectsSpec()))
                            },
                            entryProvider = entryProvider {
                                entry<Screen.Timer> {
                                    val topics by settingsViewModel.allTopics.collectAsStateWithLifecycle()
                                    var showCreateTopicSheet by remember { mutableStateOf(false) }

                                    if (showCreateTopicSheet) {
                                        CreateTopicBottomSheet(
                                            topics = topics,
                                            setShowSheet = { showCreateTopicSheet = it },
                                            onAction = settingsViewModel::onAction,
                                            setAsCurrent = true
                                        )
                                    }

                                    TimerScreen(
                                        timerState = uiState,
                                        topics = topics,
                                        currentTopic = currentTopic,
                                        contentPadding = contentPadding,
                                        progress = { progress },
                                        onAction = timerViewModel::onAction,
                                        onAddTopic = { showCreateTopicSheet = true },
                                        onOpenTopicSettings = {
                                            if (backStack.size < 2) backStack.add(Screen.Settings.Main)
                                            else backStack[1] = Screen.Settings.Main
                                            settingsViewModel.backStack.clear()
                                            settingsViewModel.backStack.add(Screen.Settings.Main)
                                            settingsViewModel.backStack.add(Screen.Settings.Topics)
                                        },
                                        modifier = if (isAODEnabled) Modifier
                                            .clickable(
                                                interactionSource = aodInteractionSource,
                                                onClick = {
                                                    if (!uiState.timerRunning)
                                                        timerViewModel.onAction(TimerAction.ToggleTimer)
                                                    if (backStack.size < 2)
                                                        backStack.add(Screen.AOD)
                                                }
                                            )
                                        else Modifier
                                    )
                                }

                                entry<Screen.AOD> {
                                    AlwaysOnDisplay(
                                        timerState = uiState,
                                        secureAod = settingsState.secureAod,
                                        progress = { progress },
                                        modifier = if (isAODEnabled) Modifier
                                            .clickable(
                                                interactionSource = aodInteractionSource,
                                                indication = null,
                                                onClick = { if (backStack.size > 1) backStack.removeLastOrNull() }
                                            )
                                            .hideCursor()
                                        else Modifier
                                    )
                                }

                                entry<Screen.Settings.Main> {
                                    SettingsScreenRoot(contentPadding = contentPadding)
                                }

                                entry<Screen.Stats.Main> {
                                    StatsScreenRoot(
                                        contentPadding = contentPadding,
                                        focusGoal = settingsState.focusGoal
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.alarmRinging,
            enter = fadeIn(motionScheme.defaultEffectsSpec()) + slideInVertically(motionScheme.slowSpatialSpec()) { -it },
            exit = fadeOut(motionScheme.defaultEffectsSpec()) + slideOutVertically(motionScheme.slowSpatialSpec()) { -it }
        ) {
            AlarmDialog {
                timerViewModel.onAction(TimerAction.StopAlarm)
            }
        }

        AnimatedVisibility(
            showPaywall,
            enter = slideInVertically { it },
            exit = slideOutVertically { it }
        ) {
            flavorUI.tomatoPlusPaywallDialog(isPlus) { showPaywall = false }
        }
    }
}

val LocalContentWindowInsets = compositionLocalOf {
    @Composable { ScaffoldDefaults.contentWindowInsets }
}

@Composable
fun topBarWindowInsets(): WindowInsets =
    LocalContentWindowInsets
        .current()
        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
