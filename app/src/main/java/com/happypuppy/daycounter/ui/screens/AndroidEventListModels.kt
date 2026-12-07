package com.happypuppy.daycounter.ui.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.mapSaver
import com.happypuppy.daycounter.R

@get:StringRes
val SortOption.labelRes: Int
    get() = when (this) {
        SortOption.NAME_ASC -> R.string.main_sort_name_asc
        SortOption.NAME_DESC -> R.string.main_sort_name_desc
        SortOption.CATEGORY_ASC -> R.string.main_sort_category_asc
        SortOption.CATEGORY_DESC -> R.string.main_sort_category_desc
        SortOption.TARGET_DATE_ASC -> R.string.main_sort_target_date_asc
        SortOption.TARGET_DATE_DESC -> R.string.main_sort_target_date_desc
        SortOption.DATE_ADDED_ASC -> R.string.main_sort_date_added_asc
        SortOption.DATE_ADDED_DESC -> R.string.main_sort_date_added_desc
    }

@get:StringRes
val FilterOption.labelRes: Int
    get() = when (this) {
        FilterOption.ALL -> R.string.filter_all
        FilterOption.FUTURE -> R.string.filter_future
        FilterOption.TODAY -> R.string.filter_today
        FilterOption.PAST -> R.string.filter_past
        FilterOption.CATEGORY -> R.string.filter_by_category
    }

private const val FILTER_OPTION_KEY = "option"
private const val FILTER_CATEGORY_KEY = "category"

/** Lets [FilterState] live directly in `rememberSaveable` (enum stored by name). */
val FilterStateSaver: Saver<FilterState, Any> = mapSaver(
    save = { mapOf(FILTER_OPTION_KEY to it.option.name, FILTER_CATEGORY_KEY to it.category) },
    restore = { saved ->
        val option = FilterOption.fromName(saved[FILTER_OPTION_KEY] as? String)
        val category = if (option == FilterOption.CATEGORY) {
            saved[FILTER_CATEGORY_KEY] as? String
        } else {
            null
        }
        FilterState(option = option, category = category)
    }
)
