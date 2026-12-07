package com.happypuppy.daycounter.ui.screens

enum class SortOption {
    NAME_ASC,
    NAME_DESC,
    CATEGORY_ASC,
    CATEGORY_DESC,
    TARGET_DATE_ASC,
    TARGET_DATE_DESC,
    DATE_ADDED_ASC,
    DATE_ADDED_DESC;

    companion object {
        fun fromName(value: String?): SortOption =
            entries.find { it.name == value } ?: DATE_ADDED_DESC
    }
}

enum class FilterOption {
    ALL,
    FUTURE,
    TODAY,
    PAST,
    CATEGORY;

    companion object {
        fun fromName(value: String?): FilterOption =
            entries.find { it.name == value } ?: ALL
    }
}

data class FilterState(
    val option: FilterOption = FilterOption.ALL,
    val category: String? = null
)
