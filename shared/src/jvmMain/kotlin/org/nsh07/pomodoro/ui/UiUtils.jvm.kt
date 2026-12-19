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

package org.nsh07.pomodoro.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.WindowState
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.openFilePicker
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.parent
import io.github.vinceglb.filekit.path
import org.koin.compose.koinInject
import org.nsh07.pomodoro.ui.settingsScreen.viewModel.SettingsAction
import java.awt.Point
import java.awt.Toolkit
import java.awt.image.BufferedImage

@Composable
actual fun AodSystemBarsHandler(
    density: Density,
    windowInfo: WindowInfo,
    secureAod: Boolean
) {
    val windowState: WindowState = koinInject()

    DisposableEffect(Unit) {
        windowState.placement = WindowPlacement.Fullscreen

        onDispose {
            windowState.placement = WindowPlacement.Floating
        }
    }
}

actual fun Modifier.androidSystemGestureExclusion(): Modifier = this

// TODO: use a working implementation
actual fun htmlToAnnotatedString(html: String): AnnotatedString =
    AnnotatedString(html.replace("</?([a-z]+)>".toRegex(), ""))

@Composable
actual fun rememberRequestDndPermissionCallback(): (Boolean) -> Unit = {}

@Composable
actual fun rememberRequestNotificationPermissionCallback(): () -> Unit = {}

/** Paths handed out by the XDG document portal inside a Flatpak or Snap sandbox */
private val documentPortalPathRegex = Regex("""^/run/user/\d+/doc(/|$)""")

/**
 * The directory the alarm sound picker should open in, or `null` to let the picker decide.
 *
 * In a sandbox the previously picked sound lives in the document portal rather than where the user
 * keeps their music, so opening it there would show an opaque directory holding a single file.
 */
private fun alarmSoundPickerDirectory(alarmSoundFilePath: String?): PlatformFile? {
    val parent = alarmSoundFilePath?.let { PlatformFile(it).parent() } ?: return null
    if (documentPortalPathRegex.containsMatchIn(parent.path)) return null
    return parent.takeIf { it.exists() }
}

@Composable
actual fun rememberRingtonePickerLauncherCallback(
    alarmSoundFilePath: String?,
    onResult: (SettingsAction) -> Unit
): suspend () -> Unit = {
    // TODO: copy the file to the data directory and use its path instead, to avoid dependence on a file that the user may delete
    val file = FileKit.openFilePicker(
        type = FileKitType.File("mp3"),
        directory = alarmSoundPickerDirectory(alarmSoundFilePath)
    )
    file?.let { onResult(SettingsAction.SaveAlarmSound(it.path)) }
}

@Composable
actual fun rememberRingtoneNameProviderCallback(): suspend (String?) -> String = { path ->
    path?.let { PlatformFile(it).name } ?: "..."
}

actual fun Modifier.hideCursor(): Modifier {
    return pointerHoverIcon(
        PointerIcon(
            Toolkit.getDefaultToolkit().createCustomCursor(
                BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB),
                Point(0, 0),
                "Empty Cursor"
            )
        )
    )
}

actual fun blurredDialogProperties(
    dismissOnBackPress: Boolean,
    dismissOnClickOutside: Boolean,
    usePlatformDefaultWidth: Boolean,
    blurBehindRadius: Dp,
): DialogProperties = DialogProperties(
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    usePlatformDefaultWidth = usePlatformDefaultWidth
)