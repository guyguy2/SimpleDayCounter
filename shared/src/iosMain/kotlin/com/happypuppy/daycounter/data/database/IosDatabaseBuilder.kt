package com.happypuppy.daycounter.data.database

import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * Creates the iOS [AppDatabase] builder backed by [BundledSQLiteDriver].
 * Defaults to the app's Documents directory for [APP_DATABASE_NAME].
 */
fun getIosDatabaseBuilder(
    dbFilePath: String = defaultIosDatabasePath()
): RoomDatabase.Builder<AppDatabase> =
    Room.databaseBuilder<AppDatabase>(name = dbFilePath)
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
        .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)

@OptIn(ExperimentalForeignApi::class)
fun defaultIosDatabasePath(): String {
    val documentsDir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    val basePath = requireNotNull(documentsDir?.path) {
        "Unable to resolve iOS Documents directory for Room database"
    }
    return "$basePath/$APP_DATABASE_NAME"
}
