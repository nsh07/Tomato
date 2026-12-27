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

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Event-driven foreground app detector using `TYPE_WINDOW_STATE_CHANGED` only.
 * Does not poll in the background and does not inspect window content.
 */
class FocusGuardAccessibilityService : AccessibilityService(), KoinComponent {

    private val safetyAllowlist: FocusGuardSafetyAllowlist by inject()

    private var lastBlockedPackage: String? = null
    private var lastBlockLaunchElapsedMs: Long = 0L

    override fun onServiceConnected() {
        super.onServiceConnected()
        isConnected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val packageName = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        val effective = FocusGuardSnapshotStore.load(this)
        if (!effective.isFocusSessionEnforced || !effective.shouldBlockApps) return
        if (packageName !in effective.targetPackages) {
            // Reset debounce when user navigates away to a non-blocked app
            if (packageName != this.packageName) {
                lastBlockedPackage = null
            }
            return
        }

        if (safetyAllowlist.isProtected(packageName)) return

        val now = SystemClock.elapsedRealtime()
        if (packageName == lastBlockedPackage && now - lastBlockLaunchElapsedMs < BLOCK_DEBOUNCE_MS) {
            return
        }
        lastBlockedPackage = packageName
        lastBlockLaunchElapsedMs = now

        val blockIntent = Intent(this, FocusGuardBlockActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            )
            putExtra(FocusGuardBlockActivity.EXTRA_BLOCKED_PACKAGE, packageName)
        }
        runCatching { startActivity(blockIntent) }
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        isConnected = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        isConnected = false
        super.onDestroy()
    }

    companion object {
        private const val BLOCK_DEBOUNCE_MS = 750L

        @Volatile
        var isConnected: Boolean = false
            private set
    }
}
