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

import androidx.room3.Dao
import androidx.room3.Delete
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FocusAppGroupDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertGroup(group: FocusAppGroup): Long

    @Update
    suspend fun updateGroup(group: FocusAppGroup)

    @Delete
    suspend fun deleteGroup(group: FocusAppGroup)

    @Query("DELETE FROM focus_app_group WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Transaction
    @Query("SELECT * FROM focus_app_group ORDER BY name COLLATE NOCASE ASC")
    fun observeAllGroupsWithPackages(): Flow<List<FocusAppGroupWithPackages>>

    @Transaction
    @Query("SELECT * FROM focus_app_group ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllGroupsWithPackages(): List<FocusAppGroupWithPackages>

    @Transaction
    @Query("SELECT * FROM focus_app_group WHERE id = :groupId")
    fun observeGroupWithPackages(groupId: Long): Flow<FocusAppGroupWithPackages?>

    @Query("SELECT * FROM focus_app_group WHERE id = :groupId")
    suspend fun getGroupById(groupId: Long): FocusAppGroup?

    @Query("SELECT packageName FROM focus_app_group_package WHERE groupId IN (:groupIds)")
    suspend fun getPackageNamesForGroups(groupIds: Set<Long>): List<String>

    @Query("SELECT packageName FROM focus_app_group_package WHERE groupId = :groupId")
    suspend fun getPackageNamesForGroup(groupId: Long): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPackages(packages: List<FocusAppGroupPackage>)

    @Query("DELETE FROM focus_app_group_package WHERE groupId = :groupId")
    suspend fun deleteAllPackagesForGroup(groupId: Long)

    @Query("DELETE FROM focus_app_group_package WHERE groupId = :groupId AND packageName = :packageName")
    suspend fun deletePackageFromGroup(groupId: Long, packageName: String)

    @Transaction
    suspend fun replacePackagesForGroup(groupId: Long, packageNames: Set<String>) {
        deleteAllPackagesForGroup(groupId)
        if (packageNames.isNotEmpty()) {
            insertPackages(packageNames.map { FocusAppGroupPackage(groupId, it) })
        }
    }
}
