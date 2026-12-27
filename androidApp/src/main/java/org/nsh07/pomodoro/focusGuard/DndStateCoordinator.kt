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

import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Pure state machine interface for persisting and restoring the user's prior DND interruption
 * filter so Tomato never clobbers pre-existing system DND settings when a focus session ends.
 */
interface DndFilterStore {
    var hasSavedFilter: Boolean
    var savedFilter: Int
    fun clear()
}

class SharedPrefsDndFilterStore(context: Context) : DndFilterStore {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("tomato_dnd_state", Context.MODE_PRIVATE)

    override var hasSavedFilter: Boolean
        get() = prefs.getBoolean(KEY_HAS_SAVED, false)
        set(value) = prefs.edit(commit = true) { putBoolean(KEY_HAS_SAVED, value) }

    override var savedFilter: Int
        get() = prefs.getInt(KEY_SAVED_FILTER, NotificationManager.INTERRUPTION_FILTER_ALL)
        set(value) = prefs.edit(commit = true) { putInt(KEY_SAVED_FILTER, value) }

    override fun clear() {
        prefs.edit(commit = true) { clear() }
    }

    private companion object {
        const val KEY_HAS_SAVED = "has_saved_filter"
        const val KEY_SAVED_FILTER = "saved_filter"
    }
}

class DndStateCoordinator(
    private val store: DndFilterStore,
    private val hasPolicyAccess: () -> Boolean,
    private val getCurrentFilter: () -> Int,
    private val setInterruptionFilter: (Int) -> Unit,
    private val priorityFilter: Int = NotificationManager.INTERRUPTION_FILTER_PRIORITY
) {
    constructor(
        context: Context,
        notificationManager: NotificationManager
    ) : this(
        store = SharedPrefsDndFilterStore(context),
        hasPolicyAccess = { notificationManager.isNotificationPolicyAccessGranted },
        getCurrentFilter = { notificationManager.currentInterruptionFilter },
        setInterruptionFilter = { notificationManager.setInterruptionFilter(it) }
    )

    /**
     * Activates DND (when [topicDndEnabled] is true) while remembering the user's prior filter,
     * or restores the saved filter when [enable] is false.
     */
    fun applyDnd(enable: Boolean, topicDndEnabled: Boolean) {
        if (enable && topicDndEnabled) {
            if (!hasPolicyAccess()) return
            if (!store.hasSavedFilter) {
                store.savedFilter = getCurrentFilter()
                store.hasSavedFilter = true
            }
            if (getCurrentFilter() != priorityFilter) {
                setInterruptionFilter(priorityFilter)
            }
        } else {
            restoreIfSaved()
        }
    }

    /** Restores the user's prior DND interruption filter if Tomato had previously changed it. */
    fun restoreIfSaved() {
        if (!store.hasSavedFilter) return
        val filterToRestore = store.savedFilter
        store.clear()
        if (hasPolicyAccess() && getCurrentFilter() != filterToRestore) {
            setInterruptionFilter(filterToRestore)
        }
    }
}
