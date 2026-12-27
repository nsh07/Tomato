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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.nsh07.pomodoro.data.FocusAppGroupWithPackages
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode

/** Preference keys stored in the existing key-value preference tables. */
object FocusGuardPrefKeys {
    const val ENABLED = "focus_guard_enabled"
    const val BLOCK_APPS = "focus_guard_block_apps"
    const val SUPPRESS_NOTIFICATIONS = "focus_guard_suppress_notifications"
    const val DISMISS_EXISTING_NOTIFICATIONS = "focus_guard_dismiss_existing_notifications"
    const val ACTIVE_GROUP_IDS = "focus_guard_active_group_ids"
}

/** User configuration for Focus Guard (orthogonal to Tomato Topics and system DND). */
data class FocusGuardConfig(
    val enabled: Boolean = false,
    val blockApps: Boolean = true,
    val suppressNotifications: Boolean = true,
    val dismissExistingNotifications: Boolean = false,
    val activeGroupIds: Set<Long> = emptySet()
)

/** Computed enforcement decision for the current timer state and Focus Guard config. */
data class FocusGuardEffectiveState(
    val isFocusSessionEnforced: Boolean = false,
    val shouldBlockApps: Boolean = false,
    val shouldSuppressNotifications: Boolean = false,
    val shouldDismissExistingOnStart: Boolean = false,
    val targetPackages: Set<String> = emptySet()
) {
    companion object {
        val Inactive = FocusGuardEffectiveState()
    }
}

/**
 * Pure policy resolver used by Android runtime enforcement and unit tests.
 *
 * Restrictions are active only while a Focus interval is actively running (`timerRunning &&
 * timerMode == TimerMode.FOCUS`), matching Tomato's existing pause/break behavior for DND.
 */
object FocusGuardPolicyResolver {

    fun parseGroupIds(raw: String?): Set<Long> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',')
            .mapNotNull { it.trim().toLongOrNull() }
            .toSet()
    }

    fun formatGroupIds(groupIds: Set<Long>): String =
        groupIds.sorted().joinToString(",")

    fun resolvePackages(
        groups: List<FocusAppGroupWithPackages>,
        activeGroupIds: Set<Long>
    ): Set<String> {
        if (activeGroupIds.isEmpty()) return emptySet()
        val result = mutableSetOf<String>()
        for (groupWithPackages in groups) {
            if (groupWithPackages.group.id in activeGroupIds) {
                for (pkg in groupWithPackages.packages) {
                    result.add(pkg.packageName)
                }
            }
        }
        return result
    }

    fun resolveEffectiveState(
        config: FocusGuardConfig,
        groups: List<FocusAppGroupWithPackages>,
        timerRunning: Boolean,
        timerMode: TimerMode,
        safetyExcludedPackages: Set<String> = emptySet()
    ): FocusGuardEffectiveState {
        val isFocusRunning = timerRunning && timerMode == TimerMode.FOCUS
        if (!config.enabled || !isFocusRunning) return FocusGuardEffectiveState.Inactive

        val targetPackages = resolvePackages(groups, config.activeGroupIds) - safetyExcludedPackages
        if (targetPackages.isEmpty()) return FocusGuardEffectiveState.Inactive

        val shouldBlock = config.blockApps
        val shouldSuppress = config.suppressNotifications
        val enforced = shouldBlock || shouldSuppress
        if (!enforced) return FocusGuardEffectiveState.Inactive

        return FocusGuardEffectiveState(
            isFocusSessionEnforced = true,
            shouldBlockApps = shouldBlock,
            shouldSuppressNotifications = shouldSuppress,
            shouldDismissExistingOnStart = shouldSuppress && config.dismissExistingNotifications,
            targetPackages = targetPackages
        )
    }

    /**
     * Convenience overload for computing enforcement directly from pre-resolved packages.
     */
    fun resolveEffectiveState(
        config: FocusGuardConfig,
        selectedPackages: Set<String>,
        timerRunning: Boolean,
        timerMode: TimerMode,
        safetyExcludedPackages: Set<String> = emptySet()
    ): FocusGuardEffectiveState {
        val isFocusRunning = timerRunning && timerMode == TimerMode.FOCUS
        if (!config.enabled || !isFocusRunning) return FocusGuardEffectiveState.Inactive

        val filtered = selectedPackages - safetyExcludedPackages
        if (filtered.isEmpty()) return FocusGuardEffectiveState.Inactive

        val shouldBlock = config.blockApps
        val shouldSuppress = config.suppressNotifications
        if (!shouldBlock && !shouldSuppress) return FocusGuardEffectiveState.Inactive

        return FocusGuardEffectiveState(
            isFocusSessionEnforced = true,
            shouldBlockApps = shouldBlock,
            shouldSuppressNotifications = shouldSuppress,
            shouldDismissExistingOnStart = shouldSuppress && config.dismissExistingNotifications,
            targetPackages = filtered
        )
    }
}

/**
 * Platform controller for Focus Guard enforcement.
 * On Desktop this resolves to [None].
 */
interface FocusGuardController {
    val config: StateFlow<FocusGuardConfig>
    val effectiveState: StateFlow<FocusGuardEffectiveState>

    /** Reloads config and group packages, then recomputes enforcement for the given timer state. */
    suspend fun syncTimerState(
        timerRunning: Boolean,
        timerMode: TimerMode,
        triggerInitialNotificationSweep: Boolean = false
    )

    /** Immediately clears all active Focus Guard restrictions (e.g., on reset/destroy). */
    fun releaseAll()

    /** Updates persisted configuration and re-evaluates enforcement against current timer state. */
    suspend fun updateConfig(transform: (FocusGuardConfig) -> FocusGuardConfig)

    /** Removes a deleted group ID from active selections and re-evaluates enforcement. */
    suspend fun onGroupDeleted(groupId: Long)

    object None : FocusGuardController {
        override val config: StateFlow<FocusGuardConfig> = MutableStateFlow(FocusGuardConfig())
        override val effectiveState: StateFlow<FocusGuardEffectiveState> =
            MutableStateFlow(FocusGuardEffectiveState.Inactive)

        override suspend fun syncTimerState(
            timerRunning: Boolean,
            timerMode: TimerMode,
            triggerInitialNotificationSweep: Boolean
        ) = Unit

        override fun releaseAll() = Unit
        override suspend fun updateConfig(transform: (FocusGuardConfig) -> FocusGuardConfig) = Unit
        override suspend fun onGroupDeleted(groupId: Long) = Unit
    }
}
