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

package org.nsh07.pomodoro.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FocusAppGroupDaoTest : DatabaseTest() {

    private val dao by lazy { database.focusAppGroupDao() }
    private val repository by lazy { AppFocusAppGroupRepository(dao, Dispatchers.Unconfined) }

    @Test
    fun createRenameAndDeleteGroup_worksCaseInsensitively() = runBlocking {
        val id = repository.createGroup("Social Media")
        assertTrue(id > 0L)

        // Duplicate name differing only in case is rejected
        assertEquals(-1L, repository.createGroup("social media"))

        // Blank name rejected
        assertEquals(-1L, repository.createGroup("   "))

        assertTrue(repository.renameGroup(id, "Distractions"))
        val all = repository.observeAllGroupsWithPackages().first()
        assertEquals(listOf("Distractions"), all.map { it.group.name })

        val otherId = repository.createGroup("Games")
        assertFalse(repository.renameGroup(otherId, "distractions"))

        repository.deleteGroup(id)
        val remaining = repository.getAllGroupsWithPackages()
        assertEquals(listOf("Games"), remaining.map { it.group.name })
    }

    @Test
    fun packageAssignments_supportMultipleGroupsAndCascadeDelete() = runBlocking {
        val socialId = repository.createGroup("Social")
        val videoId = repository.createGroup("Video")

        repository.replacePackagesForGroup(socialId, setOf("com.app.a", "com.app.shared"))
        repository.replacePackagesForGroup(videoId, setOf("com.app.b", "com.app.shared"))

        assertEquals(
            setOf("com.app.a", "com.app.b", "com.app.shared"),
            repository.getPackageNamesForGroups(setOf(socialId, videoId))
        )

        repository.removePackageFromGroup(socialId, "com.app.a")
        assertEquals(
            setOf("com.app.shared"),
            repository.getPackageNamesForGroups(setOf(socialId))
        )

        // Deleting a group cascades its package mappings without affecting other groups
        repository.deleteGroup(socialId)
        assertEquals(emptySet(), repository.getPackageNamesForGroups(setOf(socialId)))
        assertEquals(
            setOf("com.app.b", "com.app.shared"),
            repository.getPackageNamesForGroups(setOf(videoId))
        )
    }
}
