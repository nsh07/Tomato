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

package org.nsh07.pomodoro.focusGuard

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme.colorScheme
import androidx.compose.material3.MaterialTheme.typography
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.android.ext.android.inject
import org.nsh07.pomodoro.MainActivity
import org.nsh07.pomodoro.data.StateRepository
import org.nsh07.pomodoro.ui.theme.LocalAppFonts
import org.nsh07.pomodoro.ui.theme.SeededTheme
import org.nsh07.pomodoro.ui.theme.TomatoTheme
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import tomato.shared.generated.resources.Res
import tomato.shared.generated.resources.focus_guard_block_message
import tomato.shared.generated.resources.focus_guard_block_message_generic
import tomato.shared.generated.resources.focus_guard_block_title
import tomato.shared.generated.resources.focus_guard_return_to_focus
import tomato.shared.generated.resources.shield

class FocusGuardBlockActivity : ComponentActivity() {

    private val stateRepository: StateRepository by inject()
    private val installedAppProvider: InstalledAppProvider by inject()

    private var blockedAppLabelState by mutableStateOf<String?>(null)

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        updateBlockedPackage(intent)

        setContent {
            val blockedAppLabel = blockedAppLabelState
            val settingsState by stateRepository.settingsState.collectAsStateWithLifecycle()
            val timerState by stateRepository.timerState.collectAsStateWithLifecycle()
            val currentTopic by stateRepository.currentTopic.collectAsStateWithLifecycle()

            val darkTheme = when (settingsState.theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            // Close automatically if the focus session is paused, finished, or switched to break
            LaunchedEffect(timerState.timerRunning, timerState.timerMode) {
                if (!timerState.timerRunning || timerState.timerMode != TimerMode.FOCUS) {
                    finish()
                }
            }

            BackHandler {
                returnToFocus()
            }

            TomatoTheme(
                darkTheme = darkTheme,
                seedColor = settingsState.colorScheme,
                blackTheme = settingsState.blackTheme
            ) {
                SeededTheme(seedColor = currentTopic.color) {
                    Surface(
                        color = colorScheme.surfaceContainerLowest,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp)
                                .widthIn(max = 420.dp)
                        ) {
                            Icon(
                                painter = painterResource(Res.drawable.shield),
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = stringResource(Res.string.focus_guard_block_title),
                                style = typography.headlineLargeEmphasized.copy(
                                    fontFamily = LocalAppFonts.current.topBarTitle
                                ),
                                textAlign = TextAlign.Center,
                                color = colorScheme.onSurface
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (blockedAppLabel != null) {
                                    stringResource(Res.string.focus_guard_block_message, blockedAppLabel)
                                } else {
                                    stringResource(Res.string.focus_guard_block_message_generic)
                                },
                                style = typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                color = colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(24.dp))
                            Text(
                                text = timerState.timeStr,
                                style = typography.displayLargeEmphasized,
                                color = colorScheme.primary
                            )
                            Spacer(Modifier.height(32.dp))
                            Button(
                                onClick = ::returnToFocus,
                                shapes = ButtonDefaults.shapes(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                            ) {
                                Text(
                                    text = stringResource(Res.string.focus_guard_return_to_focus),
                                    style = typography.titleMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        updateBlockedPackage(intent)
    }

    private fun updateBlockedPackage(intent: Intent?) {
        val blockedPackage = intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE)
        blockedAppLabelState = blockedPackage?.let { installedAppProvider.getAppLabelOrNull(it) }
    }

    private fun returnToFocus() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
        finish()
    }

    companion object {
        const val EXTRA_BLOCKED_PACKAGE = "extra_blocked_package"
    }
}
