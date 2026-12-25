package com.happypuppy.daycounter.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORIES
import com.happypuppy.daycounter.ui.components.EventForm
import com.happypuppy.daycounter.ui.components.EventFormState
import com.happypuppy.daycounter.ui.screens.CategoryError
import com.happypuppy.daycounter.ui.screens.CategoryManagementContent
import com.happypuppy.daycounter.ui.screens.CategoryManagementUiState
import com.happypuppy.daycounter.ui.screens.EventError
import com.happypuppy.daycounter.ui.screens.MainScreenContent
import com.happypuppy.daycounter.ui.screens.MainScreenUiState
import com.happypuppy.daycounter.ui.theme.SimpleDayCounterTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IconsAndA11yTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun mainScreenErrorDismissIconHasMinTouchTargetAndCallbacks() {
        var dismissed = false
        rule.setContent {
            SimpleDayCounterTheme {
                MainScreenContent(
                    uiState = MainScreenUiState(
                        isLoading = false,
                        error = EventError.LoadFailed,
                    ),
                    categories = DEFAULT_CATEGORIES,
                    isVibrationEnabled = false,
                    snackbarHostState = remember { SnackbarHostState() },
                    onOpenSettings = {},
                    onAddEvent = {},
                    onEditEvent = {},
                    onDeleteEvent = {},
                    onSelectSortOption = {},
                    onSelectFilterState = {},
                    onClearFilter = {},
                    onDismissError = { dismissed = true },
                )
            }
        }

        rule.onNodeWithContentDescription("Dismiss")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun categoryManagementErrorDismissIconHasMinTouchTargetAndCallbacks() {
        var dismissed = false
        rule.setContent {
            SimpleDayCounterTheme {
                CategoryManagementContent(
                    uiState = CategoryManagementUiState(
                        isLoading = false,
                        error = CategoryError.LoadFailed,
                    ),
                    snackbarHostState = remember { SnackbarHostState() },
                    onBack = {},
                    onAddCategory = { null },
                    onDeleteCategory = {},
                    onDeleteAllCategories = {},
                    onDismissError = { dismissed = true },
                )
            }
        }

        rule.onNodeWithContentDescription("Dismiss")
            .assertIsDisplayed()
            .assertWidthIsAtLeast(48.dp)
            .assertHeightIsAtLeast(48.dp)
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun eventFormButtonsAndRepeatRowHaveMinTouchTargets() {
        var saved = false
        var deleted = false
        rule.setContent {
            SimpleDayCounterTheme {
                EventForm(
                    title = "Edit Event",
                    state = EventFormState(name = "Birthday"),
                    categories = DEFAULT_CATEGORIES,
                    onStateChange = {},
                    onAddCustomCategory = { null },
                    primaryActionLabel = "Save",
                    onPrimaryAction = { saved = true },
                    onDelete = { deleted = true },
                )
            }
        }

        rule.onNodeWithText("Repeats every year")
            .performScrollTo()
            .assertHeightIsAtLeast(48.dp)

        rule.onNodeWithText("Delete")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(deleted)

        rule.onNodeWithText("Save")
            .assertIsDisplayed()
            .assertHeightIsAtLeast(48.dp)
            .performClick()
        assertTrue(saved)
    }
}
