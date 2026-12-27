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

import android.content.ComponentName
import android.content.Context
import android.content.SharedPreferences
import android.service.notification.NotificationListenerService
import androidx.core.content.edit
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.nsh07.pomodoro.data.FocusAppGroupRepository
import org.nsh07.pomodoro.data.PreferenceRepository
import org.nsh07.pomodoro.data.StateRepository
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode

/**
 * Runtime enforcement snapshot mirrored into [SharedPreferences] so OS-restarted
 * [FocusGuardAccessibilityService] and [FocusGuardNotificationListenerService] instances always
 * see the latest policy even after process death.
 */
object FocusGuardSnapshotStore {
    private const val PREFS_NAME = "focus_guard_runtime"
    private const val KEY_ENFORCED = "enforced"
    private const val KEY_BLOCK_APPS = "block_apps"
    private const val KEY_SUPPRESS_NOTIFICATIONS = "suppress_notifications"
    private const val KEY_TARGET_PACKAGES = "target_packages"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(context: Context, state: FocusGuardEffectiveState) {
        prefs(context).edit(commit = true) {
            putBoolean(KEY_ENFORCED, state.isFocusSessionEnforced)
            putBoolean(KEY_BLOCK_APPS, state.shouldBlockApps)
            putBoolean(KEY_SUPPRESS_NOTIFICATIONS, state.shouldSuppressNotifications)
            putStringSet(KEY_TARGET_PACKAGES, state.targetPackages)
        }
    }

    fun load(context: Context): FocusGuardEffectiveState {
        val p = prefs(context)
        val enforced = p.getBoolean(KEY_ENFORCED, false)
        if (!enforced) return FocusGuardEffectiveState.Inactive
        val targets = p.getStringSet(KEY_TARGET_PACKAGES, emptySet())?.toSet() ?: emptySet()
        if (targets.isEmpty()) return FocusGuardEffectiveState.Inactive
        return FocusGuardEffectiveState(
            isFocusSessionEnforced = true,
            shouldBlockApps = p.getBoolean(KEY_BLOCK_APPS, false),
            shouldSuppressNotifications = p.getBoolean(KEY_SUPPRESS_NOTIFICATIONS, false),
            targetPackages = targets
        )
    }

    fun clear(context: Context) {
        prefs(context).edit(commit = true) {
            putBoolean(KEY_ENFORCED, false)
            putBoolean(KEY_BLOCK_APPS, false)
            putBoolean(KEY_SUPPRESS_NOTIFICATIONS, false)
            remove(KEY_TARGET_PACKAGES)
        }
    }
}

class AndroidFocusGuardController(
    private val context: Context,
    private val preferenceRepository: PreferenceRepository,
    private val groupRepository: FocusAppGroupRepository,
    private val stateRepository: StateRepository,
    private val safetyAllowlist: FocusGuardSafetyAllowlist
) : FocusGuardController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()

    private val _config = MutableStateFlow(FocusGuardConfig())
    override val config: StateFlow<FocusGuardConfig> = _config.asStateFlow()

    private val _effectiveState = MutableStateFlow(FocusGuardEffectiveState.Inactive)
    override val effectiveState: StateFlow<FocusGuardEffectiveState> = _effectiveState.asStateFlow()

    @Volatile
    private var configLoaded = false

    private val stateGeneration = AtomicLong(0L)

    @Volatile
    var onSweepExistingNotifications: (() -> Unit)? = null

    init {
        scope.launch {
            loadConfigFromDb()
            val timerState = stateRepository.timerState.value
            syncTimerState(timerState.timerRunning, timerState.timerMode)
        }
    }

    private suspend fun loadConfigFromDb(): FocusGuardConfig {
        val loaded = FocusGuardConfig(
            enabled = preferenceRepository.getBooleanPreference(FocusGuardPrefKeys.ENABLED) ?: false,
            blockApps = preferenceRepository.getBooleanPreference(FocusGuardPrefKeys.BLOCK_APPS) ?: true,
            suppressNotifications = preferenceRepository.getBooleanPreference(
                FocusGuardPrefKeys.SUPPRESS_NOTIFICATIONS
            ) ?: true,
            dismissExistingNotifications = preferenceRepository.getBooleanPreference(
                FocusGuardPrefKeys.DISMISS_EXISTING_NOTIFICATIONS
            ) ?: false,
            activeGroupIds = FocusGuardPolicyResolver.parseGroupIds(
                preferenceRepository.getStringPreference(FocusGuardPrefKeys.ACTIVE_GROUP_IDS)
            )
        )
        _config.value = loaded
        configLoaded = true
        return loaded
    }

    private suspend fun saveConfigToDb(cfg: FocusGuardConfig) {
        preferenceRepository.saveBooleanPreference(FocusGuardPrefKeys.ENABLED, cfg.enabled)
        preferenceRepository.saveBooleanPreference(FocusGuardPrefKeys.BLOCK_APPS, cfg.blockApps)
        preferenceRepository.saveBooleanPreference(
            FocusGuardPrefKeys.SUPPRESS_NOTIFICATIONS,
            cfg.suppressNotifications
        )
        preferenceRepository.saveBooleanPreference(
            FocusGuardPrefKeys.DISMISS_EXISTING_NOTIFICATIONS,
            cfg.dismissExistingNotifications
        )
        preferenceRepository.saveStringPreference(
            FocusGuardPrefKeys.ACTIVE_GROUP_IDS,
            FocusGuardPolicyResolver.formatGroupIds(cfg.activeGroupIds)
        )
    }

    override suspend fun syncTimerState(
        timerRunning: Boolean,
        timerMode: TimerMode,
        triggerInitialNotificationSweep: Boolean
    ) {
        val generation = stateGeneration.incrementAndGet()
        mutex.withLock {
            // Abort if a newer sync or releaseAll() superseded this call while waiting
            if (stateGeneration.get() != generation) return@withLock

            val currentConfig = if (configLoaded) _config.value else loadConfigFromDb()
            val wasEnforced = _effectiveState.value.isFocusSessionEnforced

            val resolved = if (currentConfig.enabled && timerRunning && timerMode == TimerMode.FOCUS) {
                val packages = groupRepository.getPackageNamesForGroups(currentConfig.activeGroupIds)
                val protected = safetyAllowlist.getProtectedPackages()
                FocusGuardPolicyResolver.resolveEffectiveState(
                    config = currentConfig,
                    selectedPackages = packages,
                    timerRunning = timerRunning,
                    timerMode = timerMode,
                    safetyExcludedPackages = protected
                )
            } else {
                FocusGuardEffectiveState.Inactive
            }

            if (stateGeneration.get() != generation) return@withLock

            _effectiveState.value = resolved
            FocusGuardSnapshotStore.save(context, resolved)

            if (resolved.isFocusSessionEnforced && resolved.shouldSuppressNotifications) {
                requestNotificationListenerRebindIfNeeded()
                if (resolved.shouldDismissExistingOnStart && (triggerInitialNotificationSweep || !wasEnforced)) {
                    onSweepExistingNotifications?.invoke()
                }
            }
        }
    }

    override fun releaseAll() {
        stateGeneration.incrementAndGet()
        _effectiveState.value = FocusGuardEffectiveState.Inactive
        FocusGuardSnapshotStore.clear(context)
    }

    override suspend fun updateConfig(transform: (FocusGuardConfig) -> FocusGuardConfig) {
        val updated = mutex.withLock {
            val current = if (configLoaded) _config.value else loadConfigFromDb()
            val next = transform(current)
            _config.value = next
            saveConfigToDb(next)
            next
        }
        val timerState = stateRepository.timerState.value
        syncTimerState(
            timerRunning = timerState.timerRunning,
            timerMode = timerState.timerMode,
            triggerInitialNotificationSweep = updated.dismissExistingNotifications
        )
    }

    override suspend fun onGroupDeleted(groupId: Long) {
        updateConfig { current ->
            if (groupId in current.activeGroupIds) {
                current.copy(activeGroupIds = current.activeGroupIds - groupId)
            } else {
                current
            }
        }
    }

    private fun requestNotificationListenerRebindIfNeeded() {
        if (!FocusGuardPermissions.isNotificationListenerEnabled(context)) return
        if (FocusGuardNotificationListenerService.isConnected) return
        runCatching {
            NotificationListenerService.requestRebind(
                ComponentName(context, FocusGuardNotificationListenerService::class.java)
            )
        }
    }
}
