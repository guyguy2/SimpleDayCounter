package com.happypuppy.daycounter.di

import com.happypuppy.daycounter.data.database.AppDatabase
import com.happypuppy.daycounter.data.database.CategoryRepository
import com.happypuppy.daycounter.data.database.ItemRepository
import com.happypuppy.daycounter.data.database.asTransactionRunner
import com.happypuppy.daycounter.data.preferences.CategoryMigrationPreferences
import com.happypuppy.daycounter.data.preferences.DataStoreManager
import com.happypuppy.daycounter.data.preferences.EventListPreferences
import com.happypuppy.daycounter.ui.screens.CategoryManagementViewModel
import com.happypuppy.daycounter.ui.screens.EventViewModel
import com.happypuppy.daycounter.util.midnightDateFlow
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import kotlin.time.Clock

/**
 * Shared Koin bindings common to Android and iOS.
 * Platform modules provide [AppDatabase], `DataStore<Preferences>`, and platform services.
 */
val sharedModule = module {
    // DAOs
    single { get<AppDatabase>().itemDao() }
    single { get<AppDatabase>().categoryDao() }

    // Clock
    single<Clock> { Clock.System }

    // Preferences
    single { DataStoreManager(get()) }
    single<EventListPreferences> { get<DataStoreManager>() }
    single<CategoryMigrationPreferences> { get<DataStoreManager>() }

    // Repositories
    single { ItemRepository(get()) }
    single {
        val database = get<AppDatabase>()
        val clock = get<Clock>()
        CategoryRepository(
            categoryDao = get(),
            itemDao = get(),
            migrationPreferences = get(),
            transactionRunner = database.asTransactionRunner(),
            nowMillis = { clock.now().toEpochMilliseconds() }
        )
    }

    // ViewModels
    viewModel {
        EventViewModel(
            repository = get(),
            categoryRepository = get(),
            listPreferences = get(),
            clock = get(),
            midnightTicks = midnightDateFlow(get())
        )
    }
    viewModel {
        CategoryManagementViewModel(
            repository = get(),
            listPreferences = get()
        )
    }
}
