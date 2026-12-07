package com.happypuppy.daycounter.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.happypuppy.daycounter.data.database.APP_DATABASE_NAME
import com.happypuppy.daycounter.data.database.AppDatabase
import com.happypuppy.daycounter.data.database.MIGRATION_4_5
import com.happypuppy.daycounter.data.database.MIGRATION_5_6
import com.happypuppy.daycounter.data.preferences.dataStore
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

// Android Koin module providing platform-backed Room and DataStore plus shared KMP bindings.
val appModule = module {
    includes(sharedModule)

    // Room database with migration strategy
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            APP_DATABASE_NAME
        )
            .addMigrations(MIGRATION_4_5, MIGRATION_5_6)
            // Allow destructive upgrade only from legacy pre-v4 dev schemas;
            // v4 -> v5+ uses explicit Room Migrations.
            .fallbackToDestructiveMigrationFrom(dropAllTables = true, 1, 2, 3)
            .build()
    }

    single<DataStore<Preferences>> { androidContext().dataStore }
}
