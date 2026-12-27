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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DndStateCoordinatorTest {

    private class FakeStore : DndFilterStore {
        override var hasSavedFilter: Boolean = false
        override var savedFilter: Int = FILTER_ALL
        override fun clear() {
            hasSavedFilter = false
            savedFilter = FILTER_ALL
        }
    }

    @Test
    fun enablesDndAndRestoresAllFilterOnRelease() {
        val store = FakeStore()
        var current = FILTER_ALL
        val changes = mutableListOf<Int>()
        val coordinator = DndStateCoordinator(
            store = store,
            hasPolicyAccess = { true },
            getCurrentFilter = { current },
            setInterruptionFilter = {
                current = it
                changes += it
            },
            priorityFilter = FILTER_PRIORITY
        )

        coordinator.applyDnd(enable = true, topicDndEnabled = true)
        assertEquals(FILTER_PRIORITY, current)
        assertTrue(store.hasSavedFilter)
        assertEquals(FILTER_ALL, store.savedFilter)

        coordinator.applyDnd(enable = false, topicDndEnabled = true)
        assertEquals(FILTER_ALL, current)
        assertFalse(store.hasSavedFilter)
        assertEquals(listOf(FILTER_PRIORITY, FILTER_ALL), changes)
    }

    @Test
    fun preservesPreExistingUserDndFilterAcrossRepeatedActivations() {
        val store = FakeStore()
        var current = FILTER_ALARMS
        val coordinator = DndStateCoordinator(
            store = store,
            hasPolicyAccess = { true },
            getCurrentFilter = { current },
            setInterruptionFilter = { current = it },
            priorityFilter = FILTER_PRIORITY
        )

        coordinator.applyDnd(enable = true, topicDndEnabled = true)
        assertEquals(FILTER_PRIORITY, current)
        assertEquals(FILTER_ALARMS, store.savedFilter)

        // Repeated activation (e.g., resume/skip) must not overwrite original saved filter
        coordinator.applyDnd(enable = true, topicDndEnabled = true)
        assertEquals(FILTER_ALARMS, store.savedFilter)

        coordinator.applyDnd(enable = false, topicDndEnabled = true)
        assertEquals(FILTER_ALARMS, current)
        assertFalse(store.hasSavedFilter)
    }

    @Test
    fun doesNotModifyFilterWhenTopicDndDisabled() {
        val store = FakeStore()
        var current = FILTER_ALARMS
        val coordinator = DndStateCoordinator(
            store = store,
            hasPolicyAccess = { true },
            getCurrentFilter = { current },
            setInterruptionFilter = { current = it },
            priorityFilter = FILTER_PRIORITY
        )

        coordinator.applyDnd(enable = true, topicDndEnabled = false)
        assertEquals(FILTER_ALARMS, current)
        assertFalse(store.hasSavedFilter)
    }

    @Test
    fun clearsSavedStateGracefullyWhenPolicyAccessRevokedBeforeRelease() {
        val store = FakeStore()
        var hasAccess = true
        var current = FILTER_ALL
        val changes = mutableListOf<Int>()
        val coordinator = DndStateCoordinator(
            store = store,
            hasPolicyAccess = { hasAccess },
            getCurrentFilter = { current },
            setInterruptionFilter = {
                current = it
                changes += it
            },
            priorityFilter = FILTER_PRIORITY
        )

        coordinator.applyDnd(enable = true, topicDndEnabled = true)
        assertTrue(store.hasSavedFilter)

        hasAccess = false
        coordinator.applyDnd(enable = false, topicDndEnabled = true)
        assertFalse(store.hasSavedFilter)
        assertEquals(listOf(FILTER_PRIORITY), changes)
    }

    @Test
    fun doesNothingWhenPolicyAccessDeniedFromStart() {
        val store = FakeStore()
        var current = FILTER_ALL
        val coordinator = DndStateCoordinator(
            store = store,
            hasPolicyAccess = { false },
            getCurrentFilter = { current },
            setInterruptionFilter = { current = it },
            priorityFilter = FILTER_PRIORITY
        )

        coordinator.applyDnd(enable = true, topicDndEnabled = true)
        assertEquals(FILTER_ALL, current)
        assertFalse(store.hasSavedFilter)
    }

    private companion object {
        const val FILTER_ALL = 1
        const val FILTER_PRIORITY = 2
        const val FILTER_ALARMS = 4
    }
}
