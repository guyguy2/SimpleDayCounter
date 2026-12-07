package com.happypuppy.daycounter.ui.screens

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.mapSaver
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORIES
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.filter_all
import com.happypuppy.daycounter.resources.filter_by_category
import com.happypuppy.daycounter.resources.filter_future
import com.happypuppy.daycounter.resources.filter_past
import com.happypuppy.daycounter.resources.filter_today
import com.happypuppy.daycounter.resources.main_sort_category_asc
import com.happypuppy.daycounter.resources.main_sort_category_desc
import com.happypuppy.daycounter.resources.main_sort_date_added_asc
import com.happypuppy.daycounter.resources.main_sort_date_added_desc
import com.happypuppy.daycounter.resources.main_sort_name_asc
import com.happypuppy.daycounter.resources.main_sort_name_desc
import com.happypuppy.daycounter.resources.main_sort_target_date_asc
import com.happypuppy.daycounter.resources.main_sort_target_date_desc
import com.happypuppy.daycounter.util.DayLabel
import com.happypuppy.daycounter.util.calculateDaysLeft
import com.happypuppy.daycounter.util.currentLocalDate
import com.happypuppy.daycounter.util.dayLabelFor
import com.happypuppy.daycounter.util.nextYearlyOccurrence
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

data class EventUi(
    val id: Int,
    val name: String,
    val categoryId: String,
    val categoryName: String,
    val targetDate: LocalDate,
    val daysLeft: Int,
    val dayLabel: DayLabel,
    val emoji: String,
    val createdAtMillis: Long,
    val restoreVersion: Int = 0,
    val repeatsYearly: Boolean = false,
    val years: Int = 0
)

fun Item.toEventUi(
    today: LocalDate,
    categoriesById: Map<String, Category> = DEFAULT_CATEGORIES.associateBy { it.id },
    restoreVersion: Int = 0
): EventUi {
    val resolvedCategory = categoriesById[categoryId] ?: DEFAULT_CATEGORIES.first()
    val effectiveDate = if (repeatsYearly) nextYearlyOccurrence(targetDate, today) else targetDate
    val years = if (repeatsYearly && targetDate < today) {
        effectiveDate.year - targetDate.year
    } else {
        0
    }
    val daysLeft = calculateDaysLeft(effectiveDate, today)
    return EventUi(
        id = id,
        name = name,
        categoryId = resolvedCategory.id,
        categoryName = resolvedCategory.name,
        targetDate = effectiveDate,
        daysLeft = daysLeft,
        dayLabel = dayLabelFor(daysLeft),
        emoji = emoji,
        createdAtMillis = createdAt,
        restoreVersion = restoreVersion,
        repeatsYearly = repeatsYearly,
        years = years
    )
}

val SortOption.labelRes: StringResource
    get() = when (this) {
        SortOption.NAME_ASC -> Res.string.main_sort_name_asc
        SortOption.NAME_DESC -> Res.string.main_sort_name_desc
        SortOption.CATEGORY_ASC -> Res.string.main_sort_category_asc
        SortOption.CATEGORY_DESC -> Res.string.main_sort_category_desc
        SortOption.TARGET_DATE_ASC -> Res.string.main_sort_target_date_asc
        SortOption.TARGET_DATE_DESC -> Res.string.main_sort_target_date_desc
        SortOption.DATE_ADDED_ASC -> Res.string.main_sort_date_added_asc
        SortOption.DATE_ADDED_DESC -> Res.string.main_sort_date_added_desc
    }

val FilterOption.labelRes: StringResource
    get() = when (this) {
        FilterOption.ALL -> Res.string.filter_all
        FilterOption.FUTURE -> Res.string.filter_future
        FilterOption.TODAY -> Res.string.filter_today
        FilterOption.PAST -> Res.string.filter_past
        FilterOption.CATEGORY -> Res.string.filter_by_category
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

fun filterItems(
    items: List<Item>,
    filterState: FilterState,
    today: LocalDate = currentLocalDate()
): List<Item> {
    return when (filterState.option) {
        FilterOption.ALL -> items
        FilterOption.FUTURE -> items.filter { calculateDaysLeft(it.targetDate, today) > 0 }
        FilterOption.TODAY -> items.filter { calculateDaysLeft(it.targetDate, today) == 0 }
        FilterOption.PAST -> items.filter { calculateDaysLeft(it.targetDate, today) < 0 }
        FilterOption.CATEGORY -> filterState.category?.let { categoryId ->
            items.filter { it.categoryId == categoryId }
        } ?: items // If category is null, show all items
    }
}

fun sortItems(items: List<Item>, option: SortOption): List<Item> {
    return when (option) {
        SortOption.NAME_ASC -> items.sortedBy { it.name.lowercase() }
        SortOption.NAME_DESC -> items.sortedByDescending { it.name.lowercase() }
        SortOption.TARGET_DATE_ASC -> items.sortedBy { it.targetDate }
        SortOption.TARGET_DATE_DESC -> items.sortedByDescending { it.targetDate }
        SortOption.DATE_ADDED_ASC -> items.sortedBy { it.createdAt }
        SortOption.DATE_ADDED_DESC -> items.sortedByDescending { it.createdAt }
        SortOption.CATEGORY_ASC -> items.sortedBy { it.categoryId.lowercase() }
        SortOption.CATEGORY_DESC -> items.sortedByDescending { it.categoryId.lowercase() }
    }
}

fun filterEvents(events: List<EventUi>, filterState: FilterState): List<EventUi> {
    return when (filterState.option) {
        FilterOption.ALL -> events
        FilterOption.FUTURE -> events.filter { it.daysLeft > 0 }
        FilterOption.TODAY -> events.filter { it.daysLeft == 0 }
        FilterOption.PAST -> events.filter { it.daysLeft < 0 }
        FilterOption.CATEGORY -> filterState.category?.let { categoryId ->
            events.filter { it.categoryId == categoryId }
        } ?: events
    }
}

fun sortEvents(events: List<EventUi>, option: SortOption): List<EventUi> {
    return when (option) {
        SortOption.NAME_ASC -> events.sortedBy { it.name.lowercase() }
        SortOption.NAME_DESC -> events.sortedByDescending { it.name.lowercase() }
        SortOption.TARGET_DATE_ASC -> events.sortedBy { it.targetDate }
        SortOption.TARGET_DATE_DESC -> events.sortedByDescending { it.targetDate }
        SortOption.DATE_ADDED_ASC -> events.sortedBy { it.createdAtMillis }
        SortOption.DATE_ADDED_DESC -> events.sortedByDescending { it.createdAtMillis }
        SortOption.CATEGORY_ASC -> events.sortedBy { it.categoryName.lowercase() }
        SortOption.CATEGORY_DESC -> events.sortedByDescending { it.categoryName.lowercase() }
    }
}
