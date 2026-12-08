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

package org.nsh07.pomodoro.ui.settingsScreen.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.nsh07.pomodoro.ui.theme.CustomColors.listItemColors
import org.nsh07.pomodoro.ui.theme.TomatoShapeDefaults.segmentedListItemShapes
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.help_with_translation
import tomato.shared.generated.resources.help_with_translation_desc
import tomato.shared.generated.resources.open_in_browser
import tomato.shared.generated.resources.play_store
import tomato.shared.generated.resources.rate_on_google_play
import tomato.shared.generated.resources.rate_on_google_play_desc
import tomato.shared.generated.resources.weblate

@Composable
fun TopButton(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    SegmentedListItem(
        onClick = { uriHandler.openUri("https://hosted.weblate.org/engage/tomato/") },
        leadingContent = {
            Icon(
                painterResource(Res.drawable.weblate),
                tint = colorScheme.primary,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        },
        content = { Text(stringResource(Res.string.help_with_translation)) },
        supportingContent = { Text(stringResource(Res.string.help_with_translation_desc)) },
        trailingContent = { Icon(painterResource(Res.drawable.open_in_browser), null) },
        shapes = segmentedListItemShapes(0, 2),
        colors = listItemColors,
        modifier = modifier
    )
}

@Composable
fun BottomButton(modifier: Modifier = Modifier) {
    val uriHandler = LocalUriHandler.current
    SegmentedListItem(
        onClick = { uriHandler.openUri("https://play.google.com/store/apps/details?id=org.nsh07.pomodoro") },
        leadingContent = {
            Icon(
                painterResource(Res.drawable.play_store),
                tint = colorScheme.secondary,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        },
        content = { Text(stringResource(Res.string.rate_on_google_play)) },
        supportingContent = { Text(stringResource(Res.string.rate_on_google_play_desc)) },
        shapes = segmentedListItemShapes(1, 2),
        colors = listItemColors,
        modifier = modifier
    )
}