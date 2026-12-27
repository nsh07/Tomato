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

package org.nsh07.pomodoro.ui.focusGuard

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import org.nsh07.pomodoro.focusGuard.FocusGuardViewModel
import org.nsh07.pomodoro.ui.performToggle
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.CustomColors.switchColors
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.arrow_forward_big
import tomato.shared.generated.resources.check
import tomato.shared.generated.resources.clear
import tomato.shared.generated.resources.focus_guard
import tomato.shared.generated.resources.focus_guard_block_apps
import tomato.shared.generated.resources.focus_guard_block_apps_desc
import tomato.shared.generated.resources.focus_guard_configure
import tomato.shared.generated.resources.focus_guard_desc
import tomato.shared.generated.resources.focus_guard_session_summary_active
import tomato.shared.generated.resources.focus_guard_session_summary_active_one
import tomato.shared.generated.resources.focus_guard_session_summary_inactive
import tomato.shared.generated.resources.focus_guard_suppress_notifications
import tomato.shared.generated.resources.focus_guard_suppress_notifications_desc
import tomato.shared.generated.resources.shield

actual val isFocusGuardSupported: Boolean = true

@Composable
actual fun FocusGuardSettingsEntry(
    selected: Boolean,
    showTrailingArrow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier
) {
    SegmentedListItem(
        leadingContent = {
            Icon(painterResource(Res.drawable.shield), null)
        },
        supportingContent = {
            Text(
                stringResource(Res.string.focus_guard_desc),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        trailingContent = if (showTrailingArrow) {
            { Icon(painterResource(Res.drawable.arrow_forward_big), null) }
        } else null,
        selected = selected,
        shapes = segmentedListItemShapes(0, 1),
        colors = listItemColors,
        onClick = onClick,
        modifier = modifier
    ) { Text(stringResource(Res.string.focus_guard)) }
}

private sealed interface FocusGuardRoute {
    data object Settings : FocusGuardRoute
    data object Groups : FocusGuardRoute
    data class AppPicker(val groupId: Long) : FocusGuardRoute
}

@Composable
actual fun FocusGuardScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    modifier: Modifier
) {
    val viewModel: FocusGuardViewModel = koinViewModel()
    var route by remember { mutableStateOf<FocusGuardRoute>(FocusGuardRoute.Settings) }

    BackHandler(enabled = route !is FocusGuardRoute.Settings) {
        route = when (route) {
            is FocusGuardRoute.AppPicker -> FocusGuardRoute.Groups
            is FocusGuardRoute.Groups -> FocusGuardRoute.Settings
            is FocusGuardRoute.Settings -> FocusGuardRoute.Settings
        }
    }

    AnimatedContent(targetState = route) { current ->
        when (current) {
            FocusGuardRoute.Settings -> FocusGuardSettingsScreen(
                viewModel = viewModel,
                contentPadding = contentPadding,
                onManageGroups = { route = FocusGuardRoute.Groups },
                onBack = onBack,
                modifier = modifier
            )

            FocusGuardRoute.Groups -> FocusGuardGroupsScreen(
                viewModel = viewModel,
                contentPadding = contentPadding,
                onSelectGroup = { groupId -> route = FocusGuardRoute.AppPicker(groupId) },
                onBack = { route = FocusGuardRoute.Settings },
                modifier = modifier
            )

            is FocusGuardRoute.AppPicker -> FocusGuardAppPickerScreen(
                groupId = current.groupId,
                viewModel = viewModel,
                contentPadding = contentPadding,
                onBack = { route = FocusGuardRoute.Groups },
                modifier = modifier
            )
        }
    }
}

@Composable
actual fun FocusGuardSessionSection(
    onOpenFocusGuardSettings: () -> Unit,
    modifier: Modifier
) {
    val viewModel: FocusGuardViewModel = koinViewModel()
    val haptic = LocalHapticFeedback.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()

    val validActiveCount = remember(config.activeGroupIds, groups) {
        val existingIds = groups.mapTo(mutableSetOf()) { it.group.id }
        config.activeGroupIds.count { it in existingIds }
    }

    val summary = when {
        !config.enabled || validActiveCount == 0 ->
            stringResource(Res.string.focus_guard_session_summary_inactive)

        validActiveCount == 1 ->
            stringResource(Res.string.focus_guard_session_summary_active_one)

        else ->
            stringResource(Res.string.focus_guard_session_summary_active, validActiveCount)
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = modifier) {
        SegmentedListItem(
            onClick = onOpenFocusGuardSettings,
            leadingContent = { Icon(painterResource(Res.drawable.shield), null) },
            supportingContent = { Text(summary) },
            trailingContent = {
                Text(stringResource(Res.string.focus_guard_configure))
            },
            shapes = segmentedListItemShapes(0, if (config.enabled) 3 else 1),
            colors = listItemColors
        ) { Text(stringResource(Res.string.focus_guard)) }

        if (config.enabled) {
            SegmentedListItem(
                onClick = {
                    haptic.performToggle(!config.blockApps)
                    viewModel.setBlockApps(!config.blockApps)
                },
                supportingContent = {
                    Text(stringResource(Res.string.focus_guard_block_apps_desc))
                },
                trailingContent = {
                    Switch(
                        checked = config.blockApps,
                        onCheckedChange = {
                            haptic.performToggle(it)
                            viewModel.setBlockApps(it)
                        },
                        thumbContent = {
                            Icon(
                                painterResource(if (config.blockApps) Res.drawable.check else Res.drawable.clear),
                                null,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        },
                        colors = switchColors
                    )
                },
                shapes = segmentedListItemShapes(1, 3),
                colors = listItemColors
            ) { Text(stringResource(Res.string.focus_guard_block_apps)) }

            SegmentedListItem(
                onClick = {
                    haptic.performToggle(!config.suppressNotifications)
                    viewModel.setSuppressNotifications(!config.suppressNotifications)
                },
                supportingContent = {
                    Text(stringResource(Res.string.focus_guard_suppress_notifications_desc))
                },
                trailingContent = {
                    Switch(
                        checked = config.suppressNotifications,
                        onCheckedChange = {
                            haptic.performToggle(it)
                            viewModel.setSuppressNotifications(it)
                        },
                        thumbContent = {
                            Icon(
                                painterResource(if (config.suppressNotifications) Res.drawable.check else Res.drawable.clear),
                                null,
                                modifier = Modifier.size(SwitchDefaults.IconSize)
                            )
                        },
                        colors = switchColors
                    )
                },
                shapes = segmentedListItemShapes(2, 3),
                colors = listItemColors
            ) { Text(stringResource(Res.string.focus_guard_suppress_notifications)) }
        }
    }
}
