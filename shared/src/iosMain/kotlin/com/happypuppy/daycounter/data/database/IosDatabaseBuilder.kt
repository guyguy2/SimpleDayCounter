package com.happypuppy.daycounter.data.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

/**
 * Creates the iOS [AppDatabase] builder backed by [BundledSQLiteDriver].
 * Callers in `iosApp/` pass the Documents/Library SQLite file path for [APP_DATABASE_NAME].
 */
fun getIosDatabaseBuilder(dbFilePath: String): RoomDatabase.Builder<AppDatabase> =
    Room.databaseBuilder<AppDatabase>(name = dbFilePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
        .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)
