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

import androidx.room3.ColumnInfo
import androidx.room3.Embedded
import androidx.room3.Entity
import androidx.room3.ForeignKey
import androidx.room3.Index
import androidx.room3.PrimaryKey
import androidx.room3.Relation

/**
 * Custom user-defined app group for Focus Guard (orthogonal to [Topic]).
 * Group names are unique case-insensitively.
 */
@Entity(
    tableName = "focus_app_group",
    indices = [Index(value = ["name"], unique = true)]
)
data class FocusAppGroup(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE)
    val name: String
)

/**
 * Join table linking an installed Android package name to a [FocusAppGroup].
 * A package may belong to multiple groups.
 */
@Entity(
    tableName = "focus_app_group_package",
    primaryKeys = ["groupId", "packageName"],
    foreignKeys = [
        ForeignKey(
            entity = FocusAppGroup::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["groupId"])]
)
data class FocusAppGroupPackage(
    val groupId: Long,
    val packageName: String
)

data class FocusAppGroupWithPackages(
    @Embedded val group: FocusAppGroup,
    @Relation(
        parentColumns = ["id"],
        entityColumns = ["groupId"]
    )
    val packages: List<FocusAppGroupPackage>
) {
    val packageNames: Set<String>
        get() = packages.mapTo(mutableSetOf()) { it.packageName }
}
