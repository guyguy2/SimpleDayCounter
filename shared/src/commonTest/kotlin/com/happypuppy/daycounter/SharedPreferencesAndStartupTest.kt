package com.happypuppy.daycounter

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.happypuppy.daycounter.data.preferences.AppSettings
import com.happypuppy.daycounter.data.preferences.AppTheme
import com.happypuppy.daycounter.data.preferences.DataStoreManager
import com.happypuppy.daycounter.data.preferences.DateFormat
import com.happypuppy.daycounter.data.preferences.InMemoryEventListPreferences
import com.happypuppy.daycounter.ui.screens.FilterOption
import com.happypuppy.daycounter.ui.screens.FilterState
import com.happypuppy.daycounter.ui.screens.SortOption
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakePreferencesDataStore(
    initial: Preferences = emptyPreferences()
) : DataStore<Preferences> {
    private val state = MutableStateFlow(initial)
    override val data: Flow<Preferences> = state
    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
        val updated = transform(state.value)
        state.value = updated
        return updated
    }
}

class SharedPreferencesAndStartupTest {

    @Test
    fun dateFormatValuesAreFrozenAndRoundTrip() {
        assertEquals(
            listOf("system", "default", "us", "eu", "iso", "full"),
            DateFormat.entries.map { it.value },
        )
        DateFormat.entries.forEach { format ->
            assertEquals(format, DateFormat.fromString(format.value))
        }
        assertEquals(DateFormat.DEFAULT, DateFormat.fromString("unknown"))
    }

    @Test
    fun sortAndFilterOptionsRoundTripWithSafeFallbacks() {
        SortOption.entries.forEach { option ->
            assertEquals(option, SortOption.fromName(option.name))
        }
        assertEquals(SortOption.DATE_ADDED_DESC, SortOption.fromName(null))
        assertEquals(SortOption.DATE_ADDED_DESC, SortOption.fromName("REMOVED"))

        FilterOption.entries.forEach { option ->
            assertEquals(option, FilterOption.fromName(option.name))
        }
        assertEquals(FilterOption.ALL, FilterOption.fromName(null))
        assertEquals(FilterOption.ALL, FilterOption.fromName("REMOVED"))
    }

    @Test
    fun dataStoreManagerRoundTripsSettingsAndSortFilter() = runTest {
        val manager = DataStoreManager(FakePreferencesDataStore())

        assertEquals(AppSettings.Defaults, manager.settingsFlow.first())
        assertTrue(manager.vibrateEnabledFlow.first())
        assertFalse(manager.categoriesMigratedToRoomFlow.first())
        assertEquals(SortOption.DATE_ADDED_DESC, manager.sortOptionFlow.first())
        assertEquals(FilterState(FilterOption.ALL, null), manager.filterStateFlow.first())

        manager.setTheme(AppTheme.DARK)
        manager.setDateFormat(DateFormat.ISO)
        manager.setDynamicColor(true)
        manager.setVibrateEnabled(false)
        manager.markCategoriesMigratedToRoom()
        manager.setSortOption(SortOption.NAME_ASC)
        manager.setFilterState(FilterState(FilterOption.CATEGORY, "Work"))

        assertEquals(
            AppSettings(AppTheme.DARK, DateFormat.ISO, dynamicColor = true),
            manager.settingsFlow.first(),
        )
        assertFalse(manager.vibrateEnabledFlow.first())
        assertTrue(manager.categoriesMigratedToRoomFlow.first())
        assertEquals(SortOption.NAME_ASC, manager.sortOptionFlow.first())
        assertEquals(FilterState(FilterOption.CATEGORY, "Work"), manager.filterStateFlow.first())

        manager.setFilterState(FilterState(FilterOption.FUTURE, "Work"))
        assertEquals(FilterState(FilterOption.FUTURE, null), manager.filterStateFlow.first())
    }

    @Test
    fun dataStoreManagerRecoversToDefaultsOnIoException() = runTest {
        val failing = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk unreadable") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                throw IOException("disk unreadable")
            }
        }
        val manager = DataStoreManager(failing)
        assertEquals(AppSettings.Defaults, manager.settingsFlow.first())
    }

    @Test
    fun settingsSettersIgnoreIoExceptionAndPropagateOtherFailures() = runTest {
        val ioFailing = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("disk full") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                throw IOException("disk full")
            }
        }
        val ioManager = DataStoreManager(ioFailing)
        ioManager.setTheme(AppTheme.DARK)
        ioManager.setDateFormat(DateFormat.ISO)
        ioManager.setDynamicColor(true)
        ioManager.setVibrateEnabled(false)

        val bugFailing = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IllegalStateException("bug") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences {
                throw IllegalStateException("bug")
            }
        }
        val bugManager = DataStoreManager(bugFailing)
        assertFailsWith<IllegalStateException> { bugManager.setTheme(AppTheme.DARK) }
        assertFailsWith<IllegalStateException> { bugManager.setDateFormat(DateFormat.ISO) }
        assertFailsWith<IllegalStateException> { bugManager.setDynamicColor(true) }
        assertFailsWith<IllegalStateException> { bugManager.setVibrateEnabled(false) }
    }

    @Test
    fun inMemoryEventListPreferencesClearsCategoryOnNonCategoryFilter() = runTest {
        val prefs = InMemoryEventListPreferences()
        prefs.setFilterState(FilterState(FilterOption.CATEGORY, "Travel"))
        assertEquals(FilterState(FilterOption.CATEGORY, "Travel"), prefs.filterStateFlow.first())

        prefs.setFilterState(FilterState(FilterOption.PAST, "Travel"))
        assertEquals(FilterState(FilterOption.PAST, null), prefs.filterStateFlow.first())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun startupSettingsResolvesDefaultsOnStalledSource() = runTest {
        val startup = StartupSettings()
        val job = launch { startup.collectFrom(flow { awaitCancellation() }) }

        assertFalse(startup.isResolved)
        assertNull(startup.settings.value)

        advanceTimeBy(StartupSettings.FIRST_READ_TIMEOUT_MS + 1)
        runCurrent()

        assertTrue(startup.isResolved)
        assertEquals(AppSettings.Defaults, startup.settings.value)
        job.cancel()
    }
}
