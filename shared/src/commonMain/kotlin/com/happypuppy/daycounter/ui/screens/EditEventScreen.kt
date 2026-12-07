package com.happypuppy.daycounter.ui.screens

import androidx.compose.runtime.Composable
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.edit_event_save
import com.happypuppy.daycounter.resources.edit_event_title
import com.happypuppy.daycounter.ui.components.EventForm
import com.happypuppy.daycounter.ui.components.EventFormState
import org.jetbrains.compose.resources.stringResource

/**
 * Thin wrapper delegating Edit Event sheet content to [EventForm] with hoisted form state.
 */
@Composable
fun EditEventScreen(
    item: Item,
    state: EventFormState,
    categories: List<Category>,
    onStateChange: (EventFormState) -> Unit,
    onAddCustomCategory: suspend (String) -> Category?,
    onSave: (Item) -> Unit,
    onDelete: (Item) -> Unit
) {
    EventForm(
        title = stringResource(Res.string.edit_event_title),
        state = state,
        categories = categories,
        onStateChange = onStateChange,
        onAddCustomCategory = onAddCustomCategory,
        primaryActionLabel = stringResource(Res.string.edit_event_save),
        onPrimaryAction = {
            if (state.canSave) {
                onSave(
                    item.copy(
                        name = state.trimmedName,
                        categoryId = state.selectedCategoryId,
                        targetDate = state.targetDate,
                        emoji = state.emoji,
                        repeatsYearly = state.repeatsYearly
                    )
                )
            }
        },
        onDelete = { onDelete(item) }
    )
}
