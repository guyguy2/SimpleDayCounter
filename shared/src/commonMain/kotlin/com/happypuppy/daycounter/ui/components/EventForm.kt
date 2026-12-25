package com.happypuppy.daycounter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip as MaterialFilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.data.preferences.formatDate
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.category_exists
import com.happypuppy.daycounter.resources.category_inline_dialog_title
import com.happypuppy.daycounter.resources.category_name_placeholder
import com.happypuppy.daycounter.resources.category_new_label
import com.happypuppy.daycounter.resources.common_add
import com.happypuppy.daycounter.resources.common_cancel
import com.happypuppy.daycounter.resources.common_confirm
import com.happypuppy.daycounter.resources.common_delete
import com.happypuppy.daycounter.resources.form_clear_emoji
import com.happypuppy.daycounter.resources.form_emoji_birthday
import com.happypuppy.daycounter.resources.form_emoji_celebration
import com.happypuppy.daycounter.resources.form_emoji_fitness
import com.happypuppy.daycounter.resources.form_emoji_graduation
import com.happypuppy.daycounter.resources.form_emoji_home
import com.happypuppy.daycounter.resources.form_emoji_love
import com.happypuppy.daycounter.resources.form_emoji_placeholder
import com.happypuppy.daycounter.resources.form_emoji_travel
import com.happypuppy.daycounter.resources.form_emoji_work
import com.happypuppy.daycounter.resources.form_event_name
import com.happypuppy.daycounter.resources.form_event_name_too_long
import com.happypuppy.daycounter.resources.form_optional_emoji
import com.happypuppy.daycounter.resources.form_preset_one_month
import com.happypuppy.daycounter.resources.form_preset_one_week
import com.happypuppy.daycounter.resources.form_preset_today
import com.happypuppy.daycounter.resources.form_preset_tomorrow
import com.happypuppy.daycounter.resources.form_repeat_yearly
import com.happypuppy.daycounter.resources.form_repeat_yearly_supporting
import com.happypuppy.daycounter.resources.form_select_date
import com.happypuppy.daycounter.resources.form_select_date_action
import com.happypuppy.daycounter.resources.form_target_date
import com.happypuppy.daycounter.ui.layout.LARGE_FONT_LAYOUT_SCALE
import com.happypuppy.daycounter.ui.theme.LocalDateFormat
import com.happypuppy.daycounter.util.currentLocalDate
import com.happypuppy.daycounter.util.isSingleGrapheme
import com.happypuppy.daycounter.util.localDateToUtcPickerMillis
import com.happypuppy.daycounter.util.utcPickerMillisToLocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import kotlin.time.Instant

const val MAX_EVENT_NAME_LENGTH = 100

/**
 * Curated emoji quick-pick entry paired with its accessibility label resource.
 */
data class EmojiSuggestion(
    val emoji: String,
    val labelRes: StringResource
)

val defaultEmojiSuggestions = listOf(
    EmojiSuggestion("\uD83C\uDF82", Res.string.form_emoji_birthday),
    EmojiSuggestion("\u2708\uFE0F", Res.string.form_emoji_travel),
    EmojiSuggestion("\uD83C\uDF89", Res.string.form_emoji_celebration),
    EmojiSuggestion("\uD83D\uDCBC", Res.string.form_emoji_work),
    EmojiSuggestion("\uD83C\uDFC3", Res.string.form_emoji_fitness),
    EmojiSuggestion("\u2764\uFE0F", Res.string.form_emoji_love),
    EmojiSuggestion("\uD83C\uDF93", Res.string.form_emoji_graduation),
    EmojiSuggestion("\uD83C\uDFE0", Res.string.form_emoji_home)
)

/**
 * Quick relative target-date shortcut rendered below the date field.
 */
enum class QuickDatePreset(val labelRes: StringResource) {
    TODAY(Res.string.form_preset_today),
    TOMORROW(Res.string.form_preset_tomorrow),
    NEXT_WEEK(Res.string.form_preset_one_week),
    NEXT_MONTH(Res.string.form_preset_one_month);

    /** Resolves this preset relative to [today]. */
    fun resolveDate(today: LocalDate): LocalDate = when (this) {
        TODAY -> today
        TOMORROW -> today.plus(1, DateTimeUnit.DAY)
        NEXT_WEEK -> today.plus(1, DateTimeUnit.WEEK)
        NEXT_MONTH -> today.plus(1, DateTimeUnit.MONTH)
    }
}

/**
 * Shared draft state and validation logic for both Add and Edit event forms.
 */
data class EventFormState(
    val name: String = "",
    val emoji: String = "",
    val targetDate: LocalDate = currentLocalDate(),
    val selectedCategoryId: String = DEFAULT_CATEGORY_ID,
    val repeatsYearly: Boolean = false
) {
    val trimmedName: String get() = name.trim()
    val isNameTooLong: Boolean get() = name.length > MAX_EVENT_NAME_LENGTH
    val isEmojiValid: Boolean get() = isSingleGrapheme(emoji)
    val canSave: Boolean get() = trimmedName.isNotEmpty() && !isNameTooLong && isEmojiValid

    fun withName(raw: String): EventFormState = copy(name = raw)

    fun withEmoji(raw: String): EventFormState =
        if (isSingleGrapheme(raw)) copy(emoji = raw) else this

    fun toggleEmojiSuggestion(emoji: String): EventFormState =
        if (this.emoji == emoji) copy(emoji = "") else withEmoji(emoji)

    fun withTargetDate(date: LocalDate): EventFormState = copy(targetDate = date)

    fun withCategoryId(categoryId: String): EventFormState = copy(selectedCategoryId = categoryId)

    fun withRepeatsYearly(repeatsYearly: Boolean): EventFormState =
        copy(repeatsYearly = repeatsYearly)

    companion object {
        fun fromItem(item: Item): EventFormState = EventFormState(
            name = item.name,
            emoji = item.emoji,
            targetDate = item.targetDate,
            selectedCategoryId = item.categoryId,
            repeatsYearly = item.repeatsYearly
        )

        fun defaultNew(
            clock: Clock = Clock.System,
            timeZone: TimeZone = TimeZone.currentSystemDefault()
        ): EventFormState = EventFormState(
            targetDate = currentLocalDate(clock, timeZone)
        )
    }
}

/**
 * Bundle-friendly [Saver] for [EventFormState] with tolerant restore on incomplete or malformed
 * saved lists so process-death restoration falls back cleanly to defaults.
 */
val EventFormStateSaver: Saver<EventFormState, Any> = listSaver<EventFormState, Any>(
    save = { state ->
        listOf(
            state.name,
            state.emoji,
            state.targetDate.toString(),
            state.selectedCategoryId,
            state.repeatsYearly
        )
    },
    restore = { saved ->
        val defaults = EventFormState.defaultNew()
        val name = saved.getOrNull(0) as? String ?: defaults.name
        val emoji = (saved.getOrNull(1) as? String)
            ?.takeIf { isSingleGrapheme(it) }
            ?: defaults.emoji
        val targetDate = when (val rawDate = saved.getOrNull(2)) {
            is String -> runCatching { LocalDate.parse(rawDate) }.getOrNull()
            is Number -> Instant.fromEpochMilliseconds(rawDate.toLong())
                .toLocalDateTime(TimeZone.currentSystemDefault())
                .date
            else -> null
        } ?: defaults.targetDate
        val selectedCategoryId = (saved.getOrNull(3) as? String)
            ?.takeIf { it.isNotBlank() }
            ?: defaults.selectedCategoryId
        val repeatsYearly = saved.getOrNull(4) as? Boolean ?: defaults.repeatsYearly
        EventFormState(
            name = name,
            emoji = emoji,
            targetDate = targetDate,
            selectedCategoryId = selectedCategoryId,
            repeatsYearly = repeatsYearly
        )
    }
)

/**
 * Shared stateless form used by both Add and Edit event sheets.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventForm(
    title: String,
    state: EventFormState,
    categories: List<Category>,
    onStateChange: (EventFormState) -> Unit,
    onAddCustomCategory: suspend (String) -> Category?,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    modifier: Modifier = Modifier,
    onCancel: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    today: LocalDate = currentLocalDate()
) {
    val dateFormat = LocalDateFormat.current
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showAddCategoryDialog by rememberSaveable { mutableStateOf(false) }

    val dateInteractionSource = remember { MutableInteractionSource() }
    LaunchedEffect(dateInteractionSource) {
        dateInteractionSource.interactions.collect { interaction ->
            if (interaction is PressInteraction.Release) showDatePicker = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(24.dp))

            OutlinedTextField(
                value = state.name,
                onValueChange = { onStateChange(state.withName(it)) },
                label = { Text(stringResource(Res.string.form_event_name)) },
                isError = state.isNameTooLong,
                supportingText = if (state.isNameTooLong) {
                    { Text(stringResource(Res.string.form_event_name_too_long)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = state.emoji,
                onValueChange = { onStateChange(state.withEmoji(it)) },
                label = { Text(stringResource(Res.string.form_optional_emoji)) },
                placeholder = { Text(stringResource(Res.string.form_emoji_placeholder)) },
                trailingIcon = if (state.emoji.isNotEmpty()) {
                    {
                        IconButton(onClick = { onStateChange(state.withEmoji("")) }) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(Res.string.form_clear_emoji)
                            )
                        }
                    }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                )
            )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            defaultEmojiSuggestions.forEach { suggestion ->
                val suggestionLabel = stringResource(suggestion.labelRes)
                MaterialFilterChip(
                    selected = state.emoji == suggestion.emoji,
                    onClick = { onStateChange(state.toggleEmojiSuggestion(suggestion.emoji)) },
                    label = { Text(suggestion.emoji) },
                    modifier = Modifier.semantics {
                        contentDescription = suggestionLabel
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        val selectDateAction = stringResource(Res.string.form_select_date_action)
        val formattedTargetDate = remember(state.targetDate, dateFormat) {
            formatDate(state.targetDate, dateFormat)
        }
        OutlinedTextField(
            value = formattedTargetDate,
            onValueChange = { /* readonly */ },
            label = { Text(stringResource(Res.string.form_target_date)) },
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    role = Role.Button
                    onClick(label = selectDateAction) {
                        showDatePicker = true
                        true
                    }
                },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Outlined.CalendarMonth,
                    contentDescription = stringResource(Res.string.form_select_date)
                )
            },
            readOnly = true,
            interactionSource = dateInteractionSource
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickDatePreset.entries.forEach { preset ->
                val presetLabel = stringResource(preset.labelRes)
                SuggestionChip(
                    onClick = { onStateChange(state.withTargetDate(preset.resolveDate(today))) },
                    label = { Text(presetLabel) }
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .toggleable(
                    value = state.repeatsYearly,
                    onValueChange = { onStateChange(state.withRepeatsYearly(it)) },
                    role = Role.Switch
                )
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = null,
                tint = if (state.repeatsYearly) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .padding(end = 16.dp)
                    .size(24.dp)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 16.dp)
            ) {
                Text(
                    text = stringResource(Res.string.form_repeat_yearly),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = stringResource(Res.string.form_repeat_yearly_supporting),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = state.repeatsYearly,
                onCheckedChange = null
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        CategorySelector(
            selectedCategoryId = state.selectedCategoryId,
            categories = categories,
            onCategorySelected = { categoryId -> onStateChange(state.withCategoryId(categoryId)) },
            onAddCustomClick = { showAddCategoryDialog = true },
            modifier = Modifier.fillMaxWidth()
        )
        }

        HorizontalDivider()

        val useStackedActions = LocalDensity.current.fontScale >= LARGE_FONT_LAYOUT_SCALE

        if (onDelete != null) {
            if (useStackedActions) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onPrimaryAction,
                        enabled = state.canSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(primaryActionLabel)
                    }

                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.common_delete))
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(Res.string.common_delete))
                    }

                    Button(
                        onClick = onPrimaryAction,
                        enabled = state.canSave,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(primaryActionLabel)
                    }
                }
            }
        } else if (useStackedActions && onCancel != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onPrimaryAction,
                    enabled = state.canSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(primaryActionLabel)
                }

                TextButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.End
            ) {
                if (onCancel != null) {
                    TextButton(onClick = onCancel) {
                        Text(stringResource(Res.string.common_cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                }

                Button(
                    onClick = onPrimaryAction,
                    enabled = state.canSave,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(primaryActionLabel)
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = localDateToUtcPickerMillis(state.targetDate)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedMillis ->
                        onStateChange(state.withTargetDate(utcPickerMillisToLocalDate(selectedMillis)))
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(Res.string.common_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(Res.string.common_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showAddCategoryDialog) {
        val customCategoryNames = remember(categories) {
            categories.filterNot { it.isDefault }.map { it.name }.toSet()
        }
        InlineAddCategoryDialog(
            customCategories = customCategoryNames,
            onDismiss = { showAddCategoryDialog = false },
            onConfirm = { normalized ->
                scope.launch {
                    try {
                        val created = onAddCustomCategory(normalized)
                        if (created != null) {
                            onStateChange(state.withCategoryId(created.id))
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                    }
                    showAddCategoryDialog = false
                }
            }
        )
    }
}

@Composable
private fun InlineAddCategoryDialog(
    customCategories: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var rawName by rememberSaveable { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    val normalizedName = normalizeCategoryName(rawName)
    val isDuplicate = isDuplicateCategory(rawName, customCategories)

    AlertDialog(
        onDismissRequest = {
            if (!isSubmitting) {
                rawName = ""
                onDismiss()
            }
        },
        title = { Text(stringResource(Res.string.category_inline_dialog_title)) },
        text = {
            OutlinedTextField(
                value = rawName,
                onValueChange = { rawName = it },
                label = { Text(stringResource(Res.string.category_new_label)) },
                placeholder = { Text(stringResource(Res.string.category_name_placeholder)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                singleLine = true,
                isError = isDuplicate,
                supportingText = if (isDuplicate) {
                    { Text(stringResource(Res.string.category_exists)) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalized = normalizeCategoryName(rawName)
                    if (normalized.isNotEmpty() && !isDuplicate && !isSubmitting) {
                        isSubmitting = true
                        rawName = ""
                        onConfirm(normalized)
                    }
                },
                enabled = normalizedName.isNotEmpty() && !isDuplicate && !isSubmitting
            ) {
                Text(stringResource(Res.string.common_add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    rawName = ""
                    onDismiss()
                },
                enabled = !isSubmitting
            ) {
                Text(stringResource(Res.string.common_cancel))
            }
        }
    )
}
