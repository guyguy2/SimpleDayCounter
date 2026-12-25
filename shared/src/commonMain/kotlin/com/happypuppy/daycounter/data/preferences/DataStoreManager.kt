package com.happypuppy.daycounter.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.core.IOException
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.happypuppy.daycounter.ui.screens.FilterOption
import com.happypuppy.daycounter.ui.screens.FilterState
import com.happypuppy.daycounter.ui.screens.SortOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

// Date format options. Persisted `value` tokens are frozen on disk.
enum class DateFormat(val value: String, val formatPattern: String?) {
    // No stored choice: follow the device locale (null pattern, see platform formatDate).
    SYSTEM("system", null),
    DEFAULT("default", "MMM d, yyyy"),
    US("us", "MM/dd/yyyy"),
    EU("eu", "dd/MM/yyyy"),
    ISO("iso", "yyyy-MM-dd"),
    FULL("full", "MMMM d, yyyy");

    companion object {
        fun fromString(value: String): DateFormat {
            return entries.find { it.value == value } ?: DEFAULT
        }
    }
}

/** The settings that decide the first frame: resolved once, never a placeholder. */
data class AppSettings(
    val theme: AppTheme,
    val dateFormat: DateFormat,
    val dynamicColor: Boolean = false
) {
    companion object {
        val Defaults = AppSettings(AppTheme.SYSTEM_DEFAULT, DateFormat.SYSTEM)
    }
}

interface EventListPreferences {
    val sortOptionFlow: Flow<SortOption>
    val filterStateFlow: Flow<FilterState>
    suspend fun setSortOption(option: SortOption)
    suspend fun setFilterState(state: FilterState)
}

interface CategoryMigrationPreferences {
    val customCategoriesFlow: Flow<Set<String>>
    val categoriesMigratedToRoomFlow: Flow<Boolean>
    suspend fun markCategoriesMigratedToRoom()
    val filterStateFlow: Flow<FilterState>
    suspend fun setFilterState(state: FilterState)
}

class InMemoryEventListPreferences(
    initialSort: SortOption = SortOption.DATE_ADDED_DESC,
    initialFilter: FilterState = FilterState()
) : EventListPreferences {
    private val _sortOption = MutableStateFlow(initialSort)
    private val _filterState = MutableStateFlow(initialFilter)

    override val sortOptionFlow: Flow<SortOption> = _sortOption.asStateFlow()
    override val filterStateFlow: Flow<FilterState> = _filterState.asStateFlow()

    override suspend fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    override suspend fun setFilterState(state: FilterState) {
        _filterState.value = if (state.option == FilterOption.CATEGORY) {
            state
        } else {
            FilterState(option = state.option, category = null)
        }
    }
}

class DataStoreManager(private val dataStore: DataStore<Preferences>) :
    EventListPreferences,
    CategoryMigrationPreferences {
    private fun themeOf(preferences: Preferences): AppTheme =
        AppTheme.fromString(preferences[THEME_KEY] ?: AppTheme.SYSTEM_DEFAULT.value)

    // Nothing stored means the user never chose: follow the device locale. Reading must
    // never write a choice, and an explicitly stored value (including "default") is kept.
    private fun dateFormatOf(preferences: Preferences): DateFormat =
        preferences[DATE_FORMAT_KEY]?.let { DateFormat.fromString(it) } ?: DateFormat.SYSTEM

    // Brand palette unless the user turned dynamic color on: nothing stored means off.
    private fun dynamicColorOf(preferences: Preferences): Boolean = preferences[DYNAMIC_COLOR_KEY] == true

    // A failed read (including a corrupt file) resolves to the defaults instead of failing the
    // collector, so the splash keep condition and the first frame can never wait on a dead flow.
    // Anything that is not an IOException is a bug and still propagates.
    private val data: Flow<Preferences> = dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val settingsFlow: Flow<AppSettings> = data
        .map { AppSettings(themeOf(it), dateFormatOf(it), dynamicColorOf(it)) }
        .distinctUntilChanged()

    private suspend fun editIgnoringIoException(transform: (MutablePreferences) -> Unit) {
        try {
            dataStore.edit(transform)
        } catch (_: IOException) {
            // Swallow I/O write failures for settings toggles while letting
            // CancellationException and non-I/O bugs propagate.
        }
    }

    // Theme preference
    val themeFlow: Flow<AppTheme> = data.map(::themeOf)

    suspend fun setTheme(theme: AppTheme) {
        editIgnoringIoException { settings ->
            settings[THEME_KEY] = theme.value
        }
    }

    val dynamicColorFlow: Flow<Boolean> = data.map(::dynamicColorOf)

    suspend fun setDynamicColor(enabled: Boolean) {
        editIgnoringIoException { settings ->
            settings[DYNAMIC_COLOR_KEY] = enabled
        }
    }

    // Vibrate preference (default: true)
    val vibrateEnabledFlow: Flow<Boolean> = data
        .map { preferences ->
            preferences[VIBRATE_KEY] != false
        }

    suspend fun setVibrateEnabled(enabled: Boolean) {
        editIgnoringIoException { settings ->
            settings[VIBRATE_KEY] = enabled
        }
    }

    val dateFormatFlow: Flow<DateFormat> = data.map(::dateFormatOf)

    suspend fun setDateFormat(format: DateFormat) {
        editIgnoringIoException { settings ->
            settings[DATE_FORMAT_KEY] = format.value
        }
    }

    // Custom Categories
    override val customCategoriesFlow: Flow<Set<String>> = data
        .map { preferences ->
            preferences[CUSTOM_CATEGORIES_KEY] ?: emptySet()
        }

    override val categoriesMigratedToRoomFlow: Flow<Boolean> = data
        .map { preferences ->
            preferences[CATEGORIES_MIGRATED_TO_ROOM_KEY] == true
        }
        .distinctUntilChanged()

    override suspend fun markCategoriesMigratedToRoom() {
        dataStore.edit { settings ->
            settings[CATEGORIES_MIGRATED_TO_ROOM_KEY] = true
        }
    }

    suspend fun addCustomCategory(category: String) {
        dataStore.edit { settings ->
            val currentCategories = settings[CUSTOM_CATEGORIES_KEY] ?: emptySet()
            settings[CUSTOM_CATEGORIES_KEY] = currentCategories + category
        }
    }

    suspend fun removeCustomCategory(category: String) {
        dataStore.edit { settings ->
            val currentCategories = settings[CUSTOM_CATEGORIES_KEY] ?: emptySet()
            settings[CUSTOM_CATEGORIES_KEY] = currentCategories - category
        }
    }

    suspend fun clearCustomCategories() {
        dataStore.edit { settings ->
            settings[CUSTOM_CATEGORIES_KEY] = emptySet()
        }
    }

    override val sortOptionFlow: Flow<SortOption> = data
        .map { preferences -> SortOption.fromName(preferences[SORT_OPTION_KEY]) }
        .distinctUntilChanged()

    override suspend fun setSortOption(option: SortOption) {
        dataStore.edit { settings ->
            settings[SORT_OPTION_KEY] = option.name
        }
    }

    override val filterStateFlow: Flow<FilterState> = data
        .map { preferences ->
            val option = FilterOption.fromName(preferences[FILTER_OPTION_KEY])
            val category = if (option == FilterOption.CATEGORY) {
                preferences[FILTER_CATEGORY_KEY]
            } else {
                null
            }
            FilterState(option = option, category = category)
        }
        .distinctUntilChanged()

    override suspend fun setFilterState(state: FilterState) {
        dataStore.edit { settings ->
            settings[FILTER_OPTION_KEY] = state.option.name
            if (state.option == FilterOption.CATEGORY && state.category != null) {
                settings[FILTER_CATEGORY_KEY] = state.category
            } else {
                settings.remove(FILTER_CATEGORY_KEY)
            }
        }
    }
}
