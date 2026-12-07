package com.happypuppy.daycounter.ui.components

import androidx.compose.runtime.Composable
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.add_event_save
import com.happypuppy.daycounter.resources.add_event_title
import org.jetbrains.compose.resources.stringResource

/**
 * Thin wrapper delegating Add Event sheet content to [EventForm] with hoisted form state.
 */
@Composable
fun AddEventBottomSheet(
    state: EventFormState,
    categories: List<Category>,
    onStateChange: (EventFormState) -> Unit,
    onAddCustomCategory: suspend (String) -> Category?,
    onDismiss: () -> Unit,
    onSave: () -> Unit
) {
    EventForm(
        title = stringResource(Res.string.add_event_title),
        state = state,
        categories = categories,
        onStateChange = onStateChange,
        onAddCustomCategory = onAddCustomCategory,
        primaryActionLabel = stringResource(Res.string.add_event_save),
        onPrimaryAction = onSave,
        onCancel = onDismiss
    )
}
