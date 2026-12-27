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

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.Database
import androidx.room3.RoomDatabase

@Database(
    entities = [
        IntPreference::class,
        BooleanPreference::class,
        StringPreference::class,
        Stat::class,
        Topic::class,
        FocusAppGroup::class,
        FocusAppGroupPackage::class
    ],
    version = 4,
    autoMigrations = [
        AutoMigration(from = 1, to = 2)
    ]
)
@ColumnTypeConverters(LocalDateConverter::class, ComposeColorConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun preferenceDao(): PreferenceDao
    abstract fun statDao(): StatDao
    abstract fun topicDao(): TopicDao
    abstract fun focusAppGroupDao(): FocusAppGroupDao
    abstract fun systemDao(): SystemDao
}