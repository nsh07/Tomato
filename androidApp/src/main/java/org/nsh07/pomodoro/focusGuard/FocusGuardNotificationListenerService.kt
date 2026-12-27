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

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Selectively dismisses notifications from apps in active Focus Guard App Groups during a running
 * Focus session.
 *
 * Privacy guarantee: inspects only `sbn.packageName` and `sbn.key`. Never reads, stores, or
 * transmits notification extras, titles, or text content.
 */
class FocusGuardNotificationListenerService : NotificationListenerService(), KoinComponent {

    private val safetyAllowlist: FocusGuardSafetyAllowlist by inject()
    private val controller: AndroidFocusGuardController by inject()

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        controller.onSweepExistingNotifications = ::dismissMatchingActiveNotifications
        // Handle mid-session Notification Access grants when initial sweep is enabled
        if (controller.effectiveState.value.shouldDismissExistingOnStart) {
            dismissMatchingActiveNotifications()
        }
    }

    override fun onListenerDisconnected() {
        isConnected = false
        controller.onSweepExistingNotifications = null
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        isConnected = false
        controller.onSweepExistingNotifications = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        val key = sbn.key ?: return

        val effective = FocusGuardSnapshotStore.load(this)
        if (!effective.isFocusSessionEnforced || !effective.shouldSuppressNotifications) return
        if (pkg !in effective.targetPackages) return
        if (safetyAllowlist.isProtected(pkg)) return

        runCatching { cancelNotification(key) }
    }

    private fun dismissMatchingActiveNotifications() {
        val effective = FocusGuardSnapshotStore.load(this)
        if (!effective.isFocusSessionEnforced || !effective.shouldSuppressNotifications) return
        val protected = safetyAllowlist.getProtectedPackages()
        val current = runCatching { activeNotifications }.getOrNull() ?: return

        for (sbn in current) {
            val pkg = sbn.packageName ?: continue
            val key = sbn.key ?: continue
            if (pkg in effective.targetPackages && pkg !in protected) {
                runCatching { cancelNotification(key) }
            }
        }
    }

    companion object {
        @Volatile
        var isConnected: Boolean = false
            private set
    }
}
