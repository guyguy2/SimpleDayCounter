package com.happypuppy.daycounter.ui.components

import androidx.compose.runtime.Composable
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.FINANCE_CATEGORY_ID
import com.happypuppy.daycounter.data.database.HEALTH_CATEGORY_ID
import com.happypuppy.daycounter.data.database.WORK_CATEGORY_ID
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.category_finance
import com.happypuppy.daycounter.resources.category_health
import com.happypuppy.daycounter.resources.category_personal
import com.happypuppy.daycounter.resources.category_work
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Display-name lookup for the default categories keyed by stable [Category.id]
 * ("personal", "work", "health", "finance"). Custom categories have no resource
 * and show their stored [Category.name].
 */
fun defaultCategoryNameRes(categoryId: String): StringResource? = when (categoryId) {
    DEFAULT_CATEGORY_ID -> Res.string.category_personal
    WORK_CATEGORY_ID -> Res.string.category_work
    HEALTH_CATEGORY_ID -> Res.string.category_health
    FINANCE_CATEGORY_ID -> Res.string.category_finance
    else -> null
}

@Composable
fun categoryDisplayName(categoryId: String, categoryName: String = categoryId): String =
    defaultCategoryNameRes(categoryId)?.let { stringResource(it) } ?: categoryName

@Composable
fun categoryDisplayName(category: Category): String =
    categoryDisplayName(category.id, category.name)
