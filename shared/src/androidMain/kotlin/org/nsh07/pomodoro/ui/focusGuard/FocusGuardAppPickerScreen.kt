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

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_EXPANDED_LOWER_BOUND
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.focusGuard.FocusGuardViewModel
import org.nsh07.pomodoro.focusGuard.InstalledAppInfo
import org.nsh07.pomodoro.ui.mergePaddingValues
import org.nsh07.pomodoro.ui.theme.CustomColors.detailPaneTopBarColors
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.CustomColors.topBarColors
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.PANE_MAX_WIDTH
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import org.nsh07.pomodoro.ui.topBarWindowInsets
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.arrow_back
import tomato.shared.generated.resources.back
import tomato.shared.generated.resources.focus_guard_loading_apps
import tomato.shared.generated.resources.focus_guard_no_apps_found
import tomato.shared.generated.resources.focus_guard_pick_apps
import tomato.shared.generated.resources.focus_guard_save
import tomato.shared.generated.resources.focus_guard_search_apps
import tomato.shared.generated.resources.focus_guard_selected_count
import tomato.shared.generated.resources.focus_guard_uninstalled_badge
import tomato.shared.generated.resources.search
import tomato.shared.generated.resources.shield

@Composable
fun FocusGuardAppPickerScreen(
    groupId: Long,
    viewModel: FocusGuardViewModel,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()

    val currentGroup = remember(groups, groupId) { groups.find { it.group.id == groupId } }
    val initialSelected = remember(currentGroup?.group?.id) {
        currentGroup?.packageNames ?: emptySet()
    }

    var selectedPackages by remember(groupId, initialSelected) { mutableStateOf(initialSelected) }
    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (installedApps.isEmpty()) viewModel.refreshInstalledApps()
    }

    val allEntries = remember(installedApps, initialSelected) {
        val installedByPkg = installedApps.associateBy { it.packageName }
        val uninstalled = initialSelected
            .filter { it !in installedByPkg }
            .map { InstalledAppInfo(packageName = it, label = it, isInstalled = false) }
            .sortedBy { it.packageName.lowercase() }
        uninstalled + installedApps
    }

    val filteredEntries = remember(allEntries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) allEntries
        else allEntries.filter {
            it.label.contains(q, ignoreCase = true) ||
                it.packageName.contains(q, ignoreCase = true)
        }
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val widthExpanded = currentWindowAdaptiveInfoV2()
        .windowSizeClass
        .isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)
    val barColors = if (widthExpanded) detailPaneTopBarColors else topBarColors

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
                            currentGroup?.group?.name ?: stringResource(Res.string.focus_guard_pick_apps),
                            fontFamily = LocalAppFonts.current.topBarTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    subtitle = {
                        Text(
                            stringResource(
                                Res.string.focus_guard_selected_count,
                                selectedPackages.size
                            )
                        )
                    },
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
                    actions = {
                        TextButton(
                            onClick = {
                                viewModel.replaceGroupPackages(groupId, selectedPackages)
                                onBack()
                            }
                        ) {
                            Text(stringResource(Res.string.focus_guard_save))
                        }
                    },
                    colors = barColors,
                    scrollBehavior = scrollBehavior
                )
            },
            containerColor = barColors.containerColor,
            modifier = modifier
                .widthIn(max = PANE_MAX_WIDTH)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) { innerPadding ->
            val insets = mergePaddingValues(innerPadding, contentPadding)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = insets.calculateTopPadding())
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    leadingIcon = { Icon(painterResource(Res.drawable.search), null) },
                    placeholder = { Text(stringResource(Res.string.focus_guard_search_apps)) },
                    shape = shapes.extraLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                )

                if (appsLoading && installedApps.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text(
                                stringResource(Res.string.focus_guard_loading_apps),
                                style = typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else if (filteredEntries.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Surface(
                            shape = shapes.large,
                            color = listItemColors.containerColor,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Text(
                                stringResource(Res.string.focus_guard_no_apps_found),
                                style = typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            bottom = insets.calculateBottomPadding() + 16.dp
                        ),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        itemsIndexed(
                            filteredEntries,
                            key = { _, app -> app.packageName }
                        ) { index, app ->
                            val isSelected = app.packageName in selectedPackages
                            SegmentedListItem(
                                leadingContent = {
                                    if (app.isInstalled) {
                                        AppIconThumbnail(
                                            packageName = app.packageName,
                                            loadIcon = { viewModel.loadAppIcon(it) }
                                        )
                                    } else {
                                        Icon(
                                            painterResource(Res.drawable.shield),
                                            null,
                                            tint = colorScheme.error,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                },
                                supportingContent = {
                                    Column {
                                        Text(
                                            app.packageName,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!app.isInstalled) {
                                            Text(
                                                stringResource(Res.string.focus_guard_uninstalled_badge),
                                                style = typography.labelSmall,
                                                color = colorScheme.error
                                            )
                                        }
                                    }
                                },
                                trailingContent = {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = null
                                    )
                                },
                                shapes = segmentedListItemShapes(index, filteredEntries.size),
                                colors = listItemColors,
                                onClick = {
                                    selectedPackages = if (isSelected) {
                                        selectedPackages - app.packageName
                                    } else {
                                        selectedPackages + app.packageName
                                    }
                                }
                            ) {
                                Text(
                                    app.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        item { Spacer(Modifier.height(12.dp)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconThumbnail(
    packageName: String,
    loadIcon: suspend (String) -> ImageBitmap?
) {
    var icon by remember(packageName) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(packageName) {
        icon = loadIcon(packageName)
    }

    val loaded = icon
    if (loaded != null) {
        Image(
            bitmap = loaded,
            contentDescription = null,
            modifier = Modifier.size(36.dp)
        )
    } else {
        Box(modifier = Modifier.size(36.dp))
    }
}
