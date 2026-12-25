package com.happypuppy.daycounter.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.CategoryWithCount
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORIES
import com.happypuppy.daycounter.ui.components.AddCategoryInput
import com.happypuppy.daycounter.ui.components.EventForm
import com.happypuppy.daycounter.ui.components.EventFormState
import com.happypuppy.daycounter.ui.screens.CategoryError
import com.happypuppy.daycounter.ui.screens.CategoryManagementContent
import com.happypuppy.daycounter.ui.screens.CategoryManagementUiState
import com.happypuppy.daycounter.ui.screens.EventError
import com.happypuppy.daycounter.ui.screens.MainScreenContent
import com.happypuppy.daycounter.ui.screens.MainScreenUiState
import com.happypuppy.daycounter.ui.screens.ThemeOption
import com.happypuppy.daycounter.ui.theme.SimpleDayCounterTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        rule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        ).assertIsDisplayed()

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

        rule.onNode(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        ).assertIsDisplayed()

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

    @Test
    fun themeOptionsMeetMinTouchTargetAtNormalFontScale() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 1.0f)
            ) {
                SimpleDayCounterTheme {
                    Column {
                        ThemeOption(
                            title = "System Default",
                            icon = Icons.Outlined.Smartphone,
                            selected = true,
                            onClick = {}
                        )
                        ThemeOption(
                            title = "Light",
                            icon = Icons.Outlined.LightMode,
                            selected = false,
                            onClick = {}
                        )
                        ThemeOption(
                            title = "Dark",
                            icon = Icons.Outlined.DarkMode,
                            selected = false,
                            onClick = {}
                        )
                    }
                }
            }
        }

        for (label in listOf("System Default", "Light", "Dark")) {
            rule.onNodeWithText(label)
                .assertIsDisplayed()
                .assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun categoryManagementDeleteButtonsHaveDistinctContentDescriptionsAndCallbacks() {
        val deletedIds = mutableListOf<String>()
        val travel = Category(id = "custom_travel", name = "Travel", isDefault = false)
        val fitness = Category(id = "custom_fitness", name = "Fitness", isDefault = false)
        rule.setContent {
            SimpleDayCounterTheme {
                CategoryManagementContent(
                    uiState = CategoryManagementUiState(
                        defaultCategories = emptyList(),
                        customCategories = listOf(
                            CategoryWithCount(travel, eventCount = 1),
                            CategoryWithCount(fitness, eventCount = 0)
                        ),
                        isLoading = false,
                    ),
                    snackbarHostState = remember { SnackbarHostState() },
                    onBack = {},
                    onAddCategory = { null },
                    onDeleteCategory = { deletedIds.add(it) },
                    onDeleteAllCategories = {},
                    onDismissError = {},
                )
            }
        }

        rule.onNodeWithContentDescription("Delete Travel")
            .assertIsDisplayed()
            .performClick()
        rule.onNodeWithText("Delete").performClick()

        rule.onNodeWithContentDescription("Delete Fitness")
            .assertIsDisplayed()
            .performClick()
        rule.onNodeWithText("Delete").performClick()

        assertEquals(listOf("custom_travel", "custom_fitness"), deletedIds)
    }

    @Test
    fun categoryManagementLoadingStateHidesEmptyStateStrings() {
        rule.setContent {
            SimpleDayCounterTheme {
                CategoryManagementContent(
                    uiState = CategoryManagementUiState(isLoading = true),
                    snackbarHostState = remember { SnackbarHostState() },
                    onBack = {},
                    onAddCategory = { null },
                    onDeleteCategory = {},
                    onDeleteAllCategories = {},
                    onDismissError = {},
                )
            }
        }

        rule.onNodeWithText("No custom categories yet. Add one using the + button.")
            .assertDoesNotExist()
        rule.onNodeWithText("No custom categories yet.\nAdd one using the + button.")
            .assertDoesNotExist()
    }

    @Test
    fun addCategoryInputPreservesTextAndDoesNotNotifyWhenAddReturnsFalse() {
        var addedCalled = false
        rule.setContent {
            SimpleDayCounterTheme {
                AddCategoryInput(
                    existingCustomCategories = emptySet(),
                    onAddCategory = { false },
                    onCategoryAdded = { addedCalled = true }
                )
            }
        }

        rule.onNodeWithText("New Category").performTextInput("Travel")
        rule.onNodeWithContentDescription("Confirm").performClick()
        rule.waitForIdle()

        assertFalse(addedCalled)
        rule.onNodeWithText("Travel").assertIsDisplayed()
    }

    @Test
    fun addCategoryInputClearsTextAndNotifiesWhenAddReturnsTrue() {
        var addedName: String? = null
        rule.setContent {
            SimpleDayCounterTheme {
                AddCategoryInput(
                    existingCustomCategories = emptySet(),
                    onAddCategory = { true },
                    onCategoryAdded = { addedName = it }
                )
            }
        }

        rule.onNodeWithText("New Category").performTextInput("Travel")
        rule.onNodeWithContentDescription("Confirm").performClick()
        rule.waitForIdle()

        assertEquals("Travel", addedName)
        rule.onNodeWithText("Travel").assertDoesNotExist()
    }
}
