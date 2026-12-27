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

import org.nsh07.pomodoro.data.FocusAppGroup
import org.nsh07.pomodoro.data.FocusAppGroupPackage
import org.nsh07.pomodoro.data.FocusAppGroupWithPackages
import org.nsh07.pomodoro.ui.timerScreen.viewModel.TimerMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FocusGuardPolicyResolverTest {

    private val socialGroup = FocusAppGroupWithPackages(
        group = FocusAppGroup(id = 1L, name = "Social"),
        packages = listOf(
            FocusAppGroupPackage(1L, "com.example.social"),
            FocusAppGroupPackage(1L, "com.example.chat")
        )
    )

    private val entertainmentGroup = FocusAppGroupWithPackages(
        group = FocusAppGroup(id = 2L, name = "Entertainment"),
        packages = listOf(
            FocusAppGroupPackage(2L, "com.example.video"),
            FocusAppGroupPackage(2L, "com.example.social") // overlapping membership
        )
    )

    @Test
    fun parseAndFormatGroupIds_roundTripsSortedUniqueIds() {
        assertEquals(emptySet(), FocusGuardPolicyResolver.parseGroupIds(null))
        assertEquals(emptySet(), FocusGuardPolicyResolver.parseGroupIds(""))
        assertEquals(emptySet(), FocusGuardPolicyResolver.parseGroupIds("abc, ,"))
        assertEquals(setOf(1L, 3L, 9L), FocusGuardPolicyResolver.parseGroupIds("9, 1, 3, 1, bad"))
        assertEquals("1,3,9", FocusGuardPolicyResolver.formatGroupIds(setOf(9L, 1L, 3L)))
    }

    @Test
    fun resolvePackages_unionsMultipleSelectedGroups() {
        val packages = FocusGuardPolicyResolver.resolvePackages(
            groups = listOf(socialGroup, entertainmentGroup),
            activeGroupIds = setOf(1L, 2L)
        )
        assertEquals(
            setOf("com.example.social", "com.example.chat", "com.example.video"),
            packages
        )
    }

    @Test
    fun resolveEffectiveState_inactiveWhenDisabledOrPausedOrBreak() {
        val cfg = FocusGuardConfig(enabled = true, activeGroupIds = setOf(1L))
        val groups = listOf(socialGroup)

        assertFalse(
            FocusGuardPolicyResolver.resolveEffectiveState(
                config = cfg.copy(enabled = false),
                groups = groups,
                timerRunning = true,
                timerMode = TimerMode.FOCUS
            ).isFocusSessionEnforced
        )
        assertFalse(
            FocusGuardPolicyResolver.resolveEffectiveState(
                config = cfg,
                groups = groups,
                timerRunning = false,
                timerMode = TimerMode.FOCUS
            ).isFocusSessionEnforced
        )
        assertFalse(
            FocusGuardPolicyResolver.resolveEffectiveState(
                config = cfg,
                groups = groups,
                timerRunning = true,
                timerMode = TimerMode.SHORT_BREAK
            ).isFocusSessionEnforced
        )
        assertFalse(
            FocusGuardPolicyResolver.resolveEffectiveState(
                config = cfg,
                groups = groups,
                timerRunning = true,
                timerMode = TimerMode.LONG_BREAK
            ).isFocusSessionEnforced
        )
    }

    @Test
    fun resolveEffectiveState_respectsIndependentBlockAndSuppressToggles() {
        val groups = listOf(socialGroup)

        val blockOnly = FocusGuardPolicyResolver.resolveEffectiveState(
            config = FocusGuardConfig(
                enabled = true,
                blockApps = true,
                suppressNotifications = false,
                dismissExistingNotifications = true,
                activeGroupIds = setOf(1L)
            ),
            groups = groups,
            timerRunning = true,
            timerMode = TimerMode.FOCUS
        )
        assertTrue(blockOnly.isFocusSessionEnforced)
        assertTrue(blockOnly.shouldBlockApps)
        assertFalse(blockOnly.shouldSuppressNotifications)
        assertFalse(blockOnly.shouldDismissExistingOnStart)

        val suppressOnly = FocusGuardPolicyResolver.resolveEffectiveState(
            config = FocusGuardConfig(
                enabled = true,
                blockApps = false,
                suppressNotifications = true,
                dismissExistingNotifications = true,
                activeGroupIds = setOf(1L)
            ),
            groups = groups,
            timerRunning = true,
            timerMode = TimerMode.FOCUS
        )
        assertTrue(suppressOnly.isFocusSessionEnforced)
        assertFalse(suppressOnly.shouldBlockApps)
        assertTrue(suppressOnly.shouldSuppressNotifications)
        assertTrue(suppressOnly.shouldDismissExistingOnStart)

        val neither = FocusGuardPolicyResolver.resolveEffectiveState(
            config = FocusGuardConfig(
                enabled = true,
                blockApps = false,
                suppressNotifications = false,
                activeGroupIds = setOf(1L)
            ),
            groups = groups,
            timerRunning = true,
            timerMode = TimerMode.FOCUS
        )
        assertFalse(neither.isFocusSessionEnforced)
    }

    @Test
    fun resolveEffectiveState_excludesSafetyProtectedPackages() {
        val cfg = FocusGuardConfig(enabled = true, activeGroupIds = setOf(1L))
        val state = FocusGuardPolicyResolver.resolveEffectiveState(
            config = cfg,
            groups = listOf(socialGroup),
            timerRunning = true,
            timerMode = TimerMode.FOCUS,
            safetyExcludedPackages = setOf("com.example.chat")
        )
        assertEquals(setOf("com.example.social"), state.targetPackages)
    }
}
