package com.happypuppy.daycounter.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.happypuppy.daycounter.data.database.normalizeCategoryNameValue
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.category_exists
import com.happypuppy.daycounter.resources.category_name_placeholder
import com.happypuppy.daycounter.resources.category_new_label
import com.happypuppy.daycounter.resources.common_cancel
import com.happypuppy.daycounter.resources.common_confirm
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/**
 * Trims leading/trailing whitespace, collapses internal whitespace runs to a single space,
 * and title-cases each word.
 */
fun normalizeCategoryName(raw: String): String = normalizeCategoryNameValue(raw)

/**
 * Returns true if [candidate] (after normalization) matches any default category or
 * existing custom category case-insensitively.
 */
fun isDuplicateCategory(
    candidate: String,
    existingCustomCategories: Set<String> = emptySet(),
    defaults: List<String> = defaultCategories
): Boolean {
    val normalized = normalizeCategoryName(candidate)
    if (normalized.isEmpty()) return false
    return defaults.any { it.equals(normalized, ignoreCase = true) } ||
        existingCustomCategories.any { it.equals(normalized, ignoreCase = true) }
}

/**
 * A reusable stateless component for adding new custom categories.
 */
@Composable
fun AddCategoryInput(
    existingCustomCategories: Set<String>,
    onAddCategory: suspend (String) -> Boolean,
    onCategoryAdded: (String) -> Unit = {},
    onCancel: () -> Unit = {},
    placeholder: String = stringResource(Res.string.category_name_placeholder),
) {
    var categoryText by rememberSaveable { mutableStateOf("") }
    var isAdding by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val isDuplicate = remember(categoryText, existingCustomCategories) {
        isDuplicateCategory(categoryText, existingCustomCategories)
    }

    OutlinedTextField(
        value = categoryText,
        onValueChange = { categoryText = it },
        label = { Text(stringResource(Res.string.category_new_label)) },
        placeholder = { Text(placeholder) },
        isError = isDuplicate,
        supportingText = if (isDuplicate) {
            { Text(stringResource(Res.string.category_exists)) }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Words
        ),
        singleLine = true,
        trailingIcon = {
            Row {
                IconButton(onClick = {
                    categoryText = ""
                    onCancel()
                }) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(Res.string.common_cancel)
                    )
                }
                IconButton(
                    onClick = {
                        val formattedCategory = normalizeCategoryName(categoryText)
                        if (formattedCategory.isNotEmpty() && !isDuplicate) {
                            isAdding = true
                            scope.launch {
                                try {
                                    val added = onAddCategory(formattedCategory)
                                    if (added) {
                                        onCategoryAdded(formattedCategory)
                                        categoryText = ""
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (_: Exception) {
                                } finally {
                                    isAdding = false
                                }
                            }
                        }
                    },
                    enabled = categoryText.isNotBlank() && !isDuplicate && !isAdding
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = stringResource(Res.string.common_confirm)
                    )
                }
            }
        }
    )
}
