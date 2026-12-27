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

import androidx.sqlite.SQLiteException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

interface FocusAppGroupRepository {
    /** Creates a new group, returning its row id or `-1L` if the name already exists. */
    suspend fun createGroup(name: String): Long

    /** Renames an existing group. Returns `false` if the target name conflicts or update fails. */
    suspend fun renameGroup(groupId: Long, newName: String): Boolean

    suspend fun deleteGroup(groupId: Long)

    fun observeAllGroupsWithPackages(): Flow<List<FocusAppGroupWithPackages>>

    suspend fun getAllGroupsWithPackages(): List<FocusAppGroupWithPackages>

    fun observeGroupWithPackages(groupId: Long): Flow<FocusAppGroupWithPackages?>

    suspend fun getPackageNamesForGroups(groupIds: Set<Long>): Set<String>

    suspend fun replacePackagesForGroup(groupId: Long, packageNames: Set<String>)

    suspend fun addPackageToGroup(groupId: Long, packageName: String)

    suspend fun removePackageFromGroup(groupId: Long, packageName: String)
}

class AppFocusAppGroupRepository(
    private val dao: FocusAppGroupDao,
    private val ioDispatcher: CoroutineDispatcher
) : FocusAppGroupRepository {

    override suspend fun createGroup(name: String): Long = withContext(ioDispatcher) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withContext -1L
        dao.insertGroup(FocusAppGroup(name = trimmed))
    }

    override suspend fun renameGroup(groupId: Long, newName: String): Boolean =
        withContext(ioDispatcher) {
            val trimmed = newName.trim()
            if (trimmed.isEmpty()) return@withContext false
            val existing = dao.getGroupById(groupId) ?: return@withContext false
            try {
                dao.updateGroup(existing.copy(name = trimmed))
                true
            } catch (_: SQLiteException) {
                false
            }
        }

    override suspend fun deleteGroup(groupId: Long) = withContext(ioDispatcher) {
        dao.deleteGroupById(groupId)
    }

    override fun observeAllGroupsWithPackages(): Flow<List<FocusAppGroupWithPackages>> =
        dao.observeAllGroupsWithPackages()

    override suspend fun getAllGroupsWithPackages(): List<FocusAppGroupWithPackages> =
        withContext(ioDispatcher) {
            dao.getAllGroupsWithPackages()
        }

    override fun observeGroupWithPackages(groupId: Long): Flow<FocusAppGroupWithPackages?> =
        dao.observeGroupWithPackages(groupId)

    override suspend fun getPackageNamesForGroups(groupIds: Set<Long>): Set<String> =
        withContext(ioDispatcher) {
            if (groupIds.isEmpty()) emptySet()
            else dao.getPackageNamesForGroups(groupIds).toSet()
        }

    override suspend fun replacePackagesForGroup(groupId: Long, packageNames: Set<String>) =
        withContext(ioDispatcher) {
            dao.replacePackagesForGroup(groupId, packageNames)
        }

    override suspend fun addPackageToGroup(groupId: Long, packageName: String) =
        withContext(ioDispatcher) {
            dao.insertPackages(listOf(FocusAppGroupPackage(groupId, packageName)))
        }

    override suspend fun removePackageFromGroup(groupId: Long, packageName: String) =
        withContext(ioDispatcher) {
            dao.deletePackageFromGroup(groupId, packageName)
        }
}
