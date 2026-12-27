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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.shapes
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.data.FocusAppGroup
import org.nsh07.pomodoro.focusGuard.FocusGuardViewModel
import org.nsh07.pomodoro.ui.mergePaddingValues
import org.nsh07.pomodoro.ui.theme.CustomColors.detailPaneTopBarColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.CustomColors.topBarColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.PANE_MAX_WIDTH
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import org.nsh07.pomodoro.ui.topBarWindowInsets
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.add
import tomato.shared.generated.resources.arrow_back
import tomato.shared.generated.resources.back
import tomato.shared.generated.resources.cancel
import tomato.shared.generated.resources.delete
import tomato.shared.generated.resources.edit
import tomato.shared.generated.resources.focus_guard
import tomato.shared.generated.resources.focus_guard_app_groups
import tomato.shared.generated.resources.focus_guard_create
import tomato.shared.generated.resources.focus_guard_create_group
import tomato.shared.generated.resources.focus_guard_delete
import tomato.shared.generated.resources.focus_guard_delete_group
import tomato.shared.generated.resources.focus_guard_delete_group_desc
import tomato.shared.generated.resources.focus_guard_group_app_count
import tomato.shared.generated.resources.focus_guard_group_app_count_one
import tomato.shared.generated.resources.focus_guard_group_name
import tomato.shared.generated.resources.focus_guard_group_name_empty
import tomato.shared.generated.resources.focus_guard_group_name_exists
import tomato.shared.generated.resources.focus_guard_group_uninstalled_count
import tomato.shared.generated.resources.focus_guard_no_groups
import tomato.shared.generated.resources.focus_guard_rename
import tomato.shared.generated.resources.focus_guard_rename_group
import tomato.shared.generated.resources.focus_guard_save
import tomato.shared.generated.resources.folder

@Composable
fun FocusGuardGroupsScreen(
    viewModel: FocusGuardViewModel,
    contentPadding: PaddingValues,
    onSelectGroup: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val installedPackageSet by viewModel.installedPackageSet.collectAsStateWithLifecycle()
    val nameError by viewModel.groupNameError.collectAsStateWithLifecycle()

    var showCreateDialog by remember { mutableStateOf(false) }
    var renamingGroup by remember { mutableStateOf<FocusAppGroup?>(null) }
    var deletingGroup by remember { mutableStateOf<FocusAppGroup?>(null) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)
    val barColors = if (widthExpanded) detailPaneTopBarColors else topBarColors

    if (showCreateDialog) {
        GroupNameDialog(
            title = stringResource(Res.string.focus_guard_create_group),
            initialName = "",
            confirmLabel = stringResource(Res.string.focus_guard_create),
            error = nameError,
            onClearError = viewModel::clearGroupNameError,
            onDismiss = {
                viewModel.clearGroupNameError()
                showCreateDialog = false
            },
            onConfirm = { name ->
                viewModel.createGroup(name) {
                    showCreateDialog = false
                }
            }
        )
    }

    renamingGroup?.let { target ->
        GroupNameDialog(
            title = stringResource(Res.string.focus_guard_rename_group),
            initialName = target.name,
            confirmLabel = stringResource(Res.string.focus_guard_save),
            error = nameError,
            onClearError = viewModel::clearGroupNameError,
            onDismiss = {
                viewModel.clearGroupNameError()
                renamingGroup = null
            },
            onConfirm = { newName ->
                viewModel.renameGroup(target.id, newName) {
                    renamingGroup = null
                }
            }
        )
    }

    deletingGroup?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingGroup = null },
            title = { Text(stringResource(Res.string.focus_guard_delete_group)) },
            text = {
                Text(stringResource(Res.string.focus_guard_delete_group_desc, target.name))
            },
            dismissButton = {
                TextButton(onClick = { deletingGroup = null }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteGroup(target.id)
                        deletingGroup = null
                    }
                ) {
                    Text(
                        stringResource(Res.string.focus_guard_delete),
                        color = colorScheme.error
                    )
                }
            }
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(barColors.containerColor)
    ) {
        Scaffold(
            topBar = {
                LargeFlexibleTopAppBar(
                    windowInsets = topBarWindowInsets(),
                    title = {
                        Text(
                            stringResource(Res.string.focus_guard_app_groups),
                            fontFamily = LocalAppFonts.current.topBarTitle
                        )
                    },
                    subtitle = { Text(stringResource(Res.string.focus_guard)) },
                    navigationIcon = {
                        FilledTonalIconButton(
                            onClick = onBack,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = listItemColors.containerColor
                            )
                        ) {
                            Icon(
                                painterResource(Res.drawable.arrow_back),
                                stringResource(Res.string.back)
                            )
                        }
                    },
                    colors = barColors,
                    scrollBehavior = scrollBehavior
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        viewModel.clearGroupNameError()
                        showCreateDialog = true
                    },
                    modifier = Modifier.padding(bottom = contentPadding.calculateBottomPadding())
                ) {
                    Icon(
                        painterResource(Res.drawable.add),
                        stringResource(Res.string.focus_guard_create_group)
                    )
                }
            },
            containerColor = barColors.containerColor,
            modifier = modifier
                .widthIn(max = PANE_MAX_WIDTH)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) { innerPadding ->
            val insets = mergePaddingValues(innerPadding, contentPadding)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                contentPadding = insets,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp)
            ) {
                item { Spacer(Modifier.height(8.dp)) }

                if (groups.isEmpty()) {
                    item {
                        Surface(
                            shape = shapes.large,
                            color = listItemColors.containerColor,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                stringResource(Res.string.focus_guard_no_groups),
                                style = typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(groups, key = { _, g -> g.group.id }) { index, groupWithPkgs ->
                        val totalCount = groupWithPkgs.packages.size
                        val uninstalledCount = remember(groupWithPkgs.packages, installedPackageSet) {
                            if (installedPackageSet.isEmpty()) 0
                            else groupWithPkgs.packages.count { it.packageName !in installedPackageSet }
                        }

                        SegmentedListItem(
                            leadingContent = {
                                Icon(painterResource(Res.drawable.folder), null)
                            },
                            supportingContent = {
                                val countLabel =
                                    if (totalCount == 1) stringResource(Res.string.focus_guard_group_app_count_one)
                                    else stringResource(Res.string.focus_guard_group_app_count, totalCount)
                                if (uninstalledCount > 0) {
                                    Text(
                                        "$countLabel · ${
                                            stringResource(
                                                Res.string.focus_guard_group_uninstalled_count,
                                                uninstalledCount
                                            )
                                        }"
                                    )
                                } else {
                                    Text(countLabel)
                                }
                            },
                            trailingContent = {
                                Row {
                                    IconButton(
                                        onClick = {
                                            viewModel.clearGroupNameError()
                                            renamingGroup = groupWithPkgs.group
                                        }
                                    ) {
                                        Icon(
                                            painterResource(Res.drawable.edit),
                                            stringResource(Res.string.focus_guard_rename)
                                        )
                                    }
                                    IconButton(
                                        onClick = { deletingGroup = groupWithPkgs.group }
                                    ) {
                                        Icon(
                                            painterResource(Res.drawable.delete),
                                            stringResource(Res.string.focus_guard_delete)
                                        )
                                    }
                                }
                            },
                            shapes = segmentedListItemShapes(index, groups.size),
                            colors = listItemColors,
                            onClick = { onSelectGroup(groupWithPkgs.group.id) }
                        ) { Text(groupWithPkgs.group.name) }
                    }
                }

                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun GroupNameDialog(
    title: String,
    initialName: String,
    confirmLabel: String,
    error: FocusGuardViewModel.GroupNameError?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (error != null) onClearError()
                    },
                    singleLine = true,
                    isError = error != null,
                    label = { Text(stringResource(Res.string.focus_guard_group_name)) },
                    supportingText = error?.let { err ->
                        {
                            Text(
                                when (err) {
                                    FocusGuardViewModel.GroupNameError.EMPTY ->
                                        stringResource(Res.string.focus_guard_group_name_empty)

                                    FocusGuardViewModel.GroupNameError.DUPLICATE ->
                                        stringResource(Res.string.focus_guard_group_name_exists)
                                }
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }) {
                Text(confirmLabel)
            }
        }
    )
}
