package com.happypuppy.daycounter.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import com.happypuppy.daycounter.data.database.APP_DATABASE_NAME
import com.happypuppy.daycounter.data.database.AppDatabase
import com.happypuppy.daycounter.data.database.MIGRATION_4_5
import com.happypuppy.daycounter.data.database.MIGRATION_5_6
import com.happypuppy.daycounter.data.preferences.dataStore
import com.happypuppy.daycounter.platform.AndroidAppVersionProvider
import com.happypuppy.daycounter.platform.AndroidHapticsController
import com.happypuppy.daycounter.platform.AndroidStoreReviewOpener
import com.happypuppy.daycounter.platform.AppVersionProvider
import com.happypuppy.daycounter.platform.HapticsController
import com.happypuppy.daycounter.platform.PlatformCapabilities
import com.happypuppy.daycounter.platform.StoreReviewOpener
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

// Android Koin module providing platform-backed Room, DataStore, and platform services
// alongside shared KMP bindings.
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
    single<HapticsController> { AndroidHapticsController(androidContext()) }
    single<AppVersionProvider> { AndroidAppVersionProvider(androidContext()) }
    single<StoreReviewOpener> { AndroidStoreReviewOpener(androidContext()) }
    single { PlatformCapabilities(supportsDynamicColor = true) }
}
