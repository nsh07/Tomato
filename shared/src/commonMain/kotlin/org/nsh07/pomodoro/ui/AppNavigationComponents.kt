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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.FloatingToolbarDefaults.ScreenOffset
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.motionScheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.ui.theme.CustomColors.topBarColors
import org.nsh07.pomodoro.ui.theme.SeededTheme
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.menu
import tomato.shared.generated.resources.menu_open
import tomato.shared.generated.resources.monitoring
import tomato.shared.generated.resources.monitoring_filled
import tomato.shared.generated.resources.settings
import tomato.shared.generated.resources.settings_filled
import tomato.shared.generated.resources.stats
import tomato.shared.generated.resources.timer
import tomato.shared.generated.resources.timer_filled
import tomato.shared.generated.resources.timer_outlined

@Composable
internal fun AppNavigationRail(
    railState: WideNavigationRailState,
    mainScreens: List<NavItem>,
    selectedRoute: Screen?,
    onSelectItem: (NavItem) -> Unit,
    windowInsets: WindowInsets,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val motionScheme = motionScheme
    val railExpanded = railState.targetValue == WideNavigationRailValue.Expanded
    val isHome = selectedRoute == Screen.Timer
    val defaultColors = WideNavigationRailDefaults.colors()
    val containerColor by animateColorAsState(
        targetValue = if (isHome) defaultColors.containerColor else topBarColors.containerColor,
        animationSpec = motionScheme.defaultEffectsSpec()
    )

    val headerContent: @Composable () -> Unit = {
        IconButton(
            onClick = {
                scope.launch {
                    if (railExpanded) railState.collapse()
                    else railState.expand()
                }
            },
            modifier = Modifier.padding(start = 24.dp)
        ) {
            Icon(
                painterResource(
                    if (railExpanded) Res.drawable.menu_open else Res.drawable.menu
                ),
                contentDescription = null
            )
        }
    }

    val railItems: @Composable () -> Unit = {
        mainScreens.fastForEach { item ->
            val selected = selectedRoute == item.route
            WideNavigationRailItem(
                selected = selected,
                onClick = { onSelectItem(item) },
                icon = {
                    Icon(
                        painterResource(if (selected) item.selectedIcon else item.unselectedIcon),
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(item.label)) },
                railExpanded = railExpanded
            )
        }
    }

    WideNavigationRail(
        state = railState,
        colors = WideNavigationRailDefaults.colors(
            containerColor = containerColor,
            contentColor = defaultColors.contentColor
        ),
        header = headerContent,
        windowInsets = windowInsets,
        modifier = modifier,
        content = railItems
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppFloatingNavigationBar(
    seedColor: Color,
    timerMode: TimerMode,
    mainScreens: List<NavItem>,
    selectedRoute: Screen?,
    onSelectItem: (NavItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val layoutDirection = LocalLayoutDirection.current
    val motionScheme = motionScheme
    val systemBarsInsets = WindowInsets.systemBars.asPaddingValues()
    val cutoutInsets = WindowInsets.displayCutout.asPaddingValues()

    SeededTheme(seedColor) {
        val colorScheme = colorScheme
        val focusFraction by animateFloatAsState(
            if (timerMode == TimerMode.FOCUS) 0f else 1f
        )
        val primary = lerp(colorScheme.primary, colorScheme.tertiary, focusFraction)
        val onPrimary = lerp(colorScheme.onPrimary, colorScheme.onTertiary, focusFraction)
        val primaryContainer =
            lerp(colorScheme.primaryContainer, colorScheme.tertiaryContainer, focusFraction)
        val onPrimaryContainer =
            lerp(colorScheme.onPrimaryContainer, colorScheme.onTertiaryContainer, focusFraction)

        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = cutoutInsets.calculateStartPadding(layoutDirection),
                    end = cutoutInsets.calculateEndPadding(layoutDirection)
                ),
            contentAlignment = Alignment.Center
        ) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(
                    toolbarContainerColor = primaryContainer,
                    toolbarContentColor = onPrimaryContainer
                ),
                modifier = Modifier
                    .padding(
                        top = ScreenOffset,
                        bottom = systemBarsInsets.calculateBottomPadding() + ScreenOffset
                    )
                    .zIndex(1f)
            ) {
                mainScreens.fastForEach { item ->
                    val selected = selectedRoute == item.route
                    TooltipBox(
                        positionProvider =
                            TooltipDefaults.rememberTooltipPositionProvider(
                                TooltipAnchorPosition.Above
                            ),
                        tooltip = { PlainTooltip { Text(stringResource(item.label)) } },
                        state = rememberTooltipState()
                    ) {
                        ToggleButton(
                            checked = selected,
                            onCheckedChange = { onSelectItem(item) },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = primaryContainer,
                                contentColor = onPrimaryContainer,
                                checkedContainerColor = primary,
                                checkedContentColor = onPrimary
                            ),
                            shapes = ToggleButtonShapes(
                                CircleShape,
                                CircleShape,
                                CircleShape
                            ),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painterResource(if (selected) item.selectedIcon else item.unselectedIcon),
                                    stringResource(item.label)
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = expandHorizontally(motionScheme.defaultSpatialSpec()),
                                    exit = shrinkHorizontally(motionScheme.defaultSpatialSpec())
                                ) {
                                    Text(
                                        text = stringResource(item.label),
                                        fontSize = 16.sp,
                                        lineHeight = 24.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip,
                                        modifier = Modifier.padding(start = ButtonDefaults.IconSpacing)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(
    name = "Navigation Rail Medium Collapsed",
    device = "spec:width=700dp,height=900dp,dpi=240"
)
@Composable
private fun AppNavigationRailMediumPreview() {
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
            ) {},
            NavItem(
                Screen.Settings.Main,
                Res.drawable.settings,
                Res.drawable.settings_filled,
                Res.string.settings
            ) {}
        )
    }
    TomatoTheme {
        Row(Modifier.fillMaxSize().background(colorScheme.surfaceContainer)) {
            AppNavigationRail(
                railState = rememberWideNavigationRailState(WideNavigationRailValue.Collapsed),
                mainScreens = mainScreens,
                selectedRoute = Screen.Timer,
                onSelectItem = {},
                windowInsets = WindowInsets(0)
            )
            Box(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Preview(name = "Navigation Rail Expanded", device = Devices.TABLET)
@Composable
private fun AppNavigationRailExpandedPreview() {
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
            ) {},
            NavItem(
                Screen.Settings.Main,
                Res.drawable.settings,
                Res.drawable.settings_filled,
                Res.string.settings
            ) {}
        )
    }
    TomatoTheme {
        Row(Modifier.fillMaxSize().background(colorScheme.surfaceContainer)) {
            AppNavigationRail(
                railState = rememberWideNavigationRailState(WideNavigationRailValue.Expanded),
                mainScreens = mainScreens,
                selectedRoute = Screen.Timer,
                onSelectItem = {},
                windowInsets = WindowInsets(0)
            )
            Box(Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Preview(name = "Floating Navigation Bar Compact", device = Devices.PIXEL_9_PRO)
@Composable
private fun AppFloatingNavigationBarCompactPreview() {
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
            ) {},
            NavItem(
                Screen.Settings.Main,
                Res.drawable.settings,
                Res.drawable.settings_filled,
                Res.string.settings
            ) {}
        )
    }
    TomatoTheme {
        Scaffold(
            bottomBar = {
                AppFloatingNavigationBar(
                    seedColor = Color.White,
                    timerMode = TimerMode.FOCUS,
                    mainScreens = mainScreens,
                    selectedRoute = Screen.Timer,
                    onSelectItem = {}
                )
            }
        ) { innerPadding ->
            Box(Modifier.fillMaxSize().padding(innerPadding))
        }
    }
}
