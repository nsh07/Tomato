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

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Android-only Focus Guard entry rendered inside Settings.
 * Renders nothing on Desktop.
 */
@Composable
expect fun FocusGuardSettingsEntry(
    selected: Boolean,
    showTrailingArrow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
)

/**
 * Android-only Focus Guard detail screen (Settings, App Groups, App Picker).
 * Renders nothing on Desktop.
 */
@Composable
expect fun FocusGuardScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
)

/**
 * Android-only inline Focus Guard session configuration section shown alongside DND in
 * Timer Settings. Renders nothing on Desktop.
 */
@Composable
expect fun FocusGuardSessionSection(
    onOpenFocusGuardSettings: () -> Unit,
    modifier: Modifier = Modifier
)

/**
 * Platform guard indicating whether Focus Guard UI should be shown.
 */
expect val isFocusGuardSupported: Boolean
