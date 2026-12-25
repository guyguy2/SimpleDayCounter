package com.happypuppy.daycounter.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.preferences.DataStoreManager
import com.happypuppy.daycounter.platform.LocalHapticsController
import com.happypuppy.daycounter.platform.ObserveSystemClockChanges
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.add_event
import com.happypuppy.daycounter.resources.app_name
import com.happypuppy.daycounter.resources.main_dismiss
import com.happypuppy.daycounter.resources.main_event_deleted
import com.happypuppy.daycounter.resources.main_filter
import com.happypuppy.daycounter.resources.main_settings
import com.happypuppy.daycounter.resources.main_sort
import com.happypuppy.daycounter.resources.main_undo
import com.happypuppy.daycounter.ui.components.AddEventBottomSheet
import com.happypuppy.daycounter.ui.components.EmptyEventsState
import com.happypuppy.daycounter.ui.components.EventCard
import com.happypuppy.daycounter.ui.components.EventFormState
import com.happypuppy.daycounter.ui.components.EventFormStateSaver
import com.happypuppy.daycounter.ui.components.FilterChip
import com.happypuppy.daycounter.ui.components.FilterMenu
import com.happypuppy.daycounter.ui.components.SortMenu
import com.happypuppy.daycounter.ui.components.SwipeToDeleteItem
import com.happypuppy.daycounter.ui.layout.ADAPTIVE_CONTENT_MAX_WIDTH
import com.happypuppy.daycounter.ui.layout.ADAPTIVE_GRID_MIN_CELL_WIDTH
import com.happypuppy.daycounter.ui.layout.AdaptiveEventFormContainer
import com.happypuppy.daycounter.ui.layout.AdaptiveLayoutSpec
import com.happypuppy.daycounter.ui.layout.listBottomFabClearanceDp
import com.happypuppy.daycounter.ui.layout.rememberAdaptiveLayoutSpec
import kotlinx.coroutines.flow.collectLatest
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

const val MAIN_EVENT_LIST_TAG = "main_event_list"
const val MAIN_EVENT_GRID_TAG = "main_event_grid"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onOpenSettings: () -> Unit,
    viewModel: EventViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val layoutSpec = rememberAdaptiveLayoutSpec()
    val snackbarHostState = remember { SnackbarHostState() }
    val addSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val editSheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var showAddEventSheet by rememberSaveable { mutableStateOf(false) }
    var showEditEventSheet by rememberSaveable { mutableStateOf(false) }
    var addFormState by rememberSaveable(stateSaver = EventFormStateSaver) {
        mutableStateOf(EventFormState.defaultNew())
    }
    var editFormState by rememberSaveable(stateSaver = EventFormStateSaver) {
        mutableStateOf(EventFormState.defaultNew())
    }

    var selectedItemId by rememberSaveable { mutableStateOf<Int?>(null) }
    val selectedItem = remember(uiState.events, selectedItemId) {
        selectedItemId?.let(viewModel::itemById)
    }

    ObserveSystemClockChanges(onClockChanged = viewModel::refreshToday)

    val dataStoreManager = koinInject<DataStoreManager>()
    val isVibrationEnabled by dataStoreManager.vibrateEnabledFlow.collectAsState(initial = true)
    val categories = uiState.categories

    LaunchedEffect(viewModel, snackbarHostState) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is MainUiEvent.ShowUndoSnackbar -> {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    val result = snackbarHostState.showSnackbar(
                        message = getString(Res.string.main_event_deleted, event.itemName),
                        actionLabel = getString(Res.string.main_undo),
                        duration = SnackbarDuration.Long
                    )
                    when (result) {
                        SnackbarResult.ActionPerformed -> viewModel.undoDelete()
                        SnackbarResult.Dismissed -> viewModel.dismissUndoSnackbar()
                    }
                }
            }
        }
    }

    MainScreenContent(
        uiState = uiState,
        categories = categories,
        isVibrationEnabled = isVibrationEnabled,
        snackbarHostState = snackbarHostState,
        onOpenSettings = {
            viewModel.dismissUndoSnackbar()
            onOpenSettings()
        },
        onAddEvent = {
            addFormState = EventFormState.defaultNew()
            showAddEventSheet = true
        },
        onEditEvent = { id ->
            viewModel.itemById(id)?.let { item ->
                editFormState = EventFormState.fromItem(item)
                selectedItemId = id
                showEditEventSheet = true
            }
        },
        onDeleteEvent = viewModel::deleteEvent,
        onSelectSortOption = viewModel::setSortOption,
        onSelectFilterState = viewModel::setFilterState,
        onClearFilter = viewModel::clearFilter,
        onDismissError = viewModel::clearError,
        layoutSpec = layoutSpec
    )

    if (showAddEventSheet) {
        AdaptiveEventFormContainer(
            useDialog = layoutSpec.useDialogForEventForm,
            sheetState = addSheetState,
            onDismissRequest = {
                showAddEventSheet = false
                addFormState = EventFormState.defaultNew()
            }
        ) {
            AddEventBottomSheet(
                state = addFormState,
                categories = categories,
                onStateChange = { addFormState = it },
                onAddCustomCategory = viewModel::addCustomCategory,
                onDismiss = {
                    showAddEventSheet = false
                    addFormState = EventFormState.defaultNew()
                },
                onSave = {
                    if (addFormState.canSave) {
                        viewModel.saveItem(
                            name = addFormState.trimmedName,
                            categoryId = addFormState.selectedCategoryId,
                            targetDate = addFormState.targetDate,
                            emoji = addFormState.emoji,
                            repeatsYearly = addFormState.repeatsYearly
                        )
                        showAddEventSheet = false
                        addFormState = EventFormState.defaultNew()
                    }
                }
            )
        }
    }

    if (showEditEventSheet && selectedItem != null) {
        AdaptiveEventFormContainer(
            useDialog = layoutSpec.useDialogForEventForm,
            sheetState = editSheetState,
            onDismissRequest = {
                showEditEventSheet = false
                selectedItemId = null
            }
        ) {
            EditEventScreen(
                item = selectedItem,
                state = editFormState,
                categories = categories,
                onStateChange = { editFormState = it },
                onAddCustomCategory = viewModel::addCustomCategory,
                onSave = { item ->
                    viewModel.updateItem(item)
                    showEditEventSheet = false
                    selectedItemId = null
                },
                onDelete = { item ->
                    viewModel.deleteItem(item)
                    showEditEventSheet = false
                    selectedItemId = null
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreenContent(
    uiState: MainScreenUiState,
    categories: List<Category>,
    isVibrationEnabled: Boolean,
    snackbarHostState: SnackbarHostState,
    onOpenSettings: () -> Unit,
    onAddEvent: () -> Unit,
    onEditEvent: (Int) -> Unit,
    onDeleteEvent: (Int) -> Unit,
    onSelectSortOption: (SortOption) -> Unit,
    onSelectFilterState: (FilterState) -> Unit,
    onClearFilter: () -> Unit,
    onDismissError: () -> Unit,
    layoutSpec: AdaptiveLayoutSpec = rememberAdaptiveLayoutSpec()
) {
    var showSortMenu by rememberSaveable { mutableStateOf(false) }
    var showFilterMenu by rememberSaveable { mutableStateOf(false) }
    var showCategoryFilterOptions by rememberSaveable { mutableStateOf(false) }

    val filterState = uiState.filterState
    val selectedSortOption = uiState.sortOption
    val haptics = LocalHapticsController.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { MainTopBarTitle() },
                navigationIcon = {
                    Icon(
                        imageVector = Icons.Default.Event,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp)
                    )
                },
                actions = {
                    IconButton(onClick = { showFilterMenu = true }) {
                        Icon(
                            imageVector = if (filterState.option != FilterOption.ALL) {
                                Icons.Default.FilterAlt
                            } else {
                                Icons.Default.FilterList
                            },
                            contentDescription = stringResource(Res.string.main_filter)
                        )

                        FilterMenu(
                            expanded = showFilterMenu,
                            showCategoryOptions = showCategoryFilterOptions,
                            filterState = filterState,
                            categories = categories,
                            onSelectFilter = onSelectFilterState,
                            onDismiss = { showFilterMenu = false },
                            onOpenCategories = { showCategoryFilterOptions = true },
                            onDismissCategories = { showCategoryFilterOptions = false }
                        )
                    }
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = stringResource(Res.string.main_sort)
                        )

                        SortMenu(
                            expanded = showSortMenu,
                            selectedSortOption = selectedSortOption,
                            onSelectOption = onSelectSortOption,
                            onDismiss = { showSortMenu = false }
                        )
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(Res.string.main_settings)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            val addEventLabel = stringResource(Res.string.add_event)
            ExtendedFloatingActionButton(
                onClick = onAddEvent,
                modifier = Modifier.semantics { contentDescription = addEventLabel },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                icon = {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(addEventLabel)
                }
            )
        }
    ) { innerPadding ->
        val layoutDirection = LocalLayoutDirection.current
        val fabClearance = listBottomFabClearanceDp(LocalDensity.current.fontScale)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = innerPadding.calculateTopPadding(),
                    start = innerPadding.calculateStartPadding(layoutDirection),
                    end = innerPadding.calculateEndPadding(layoutDirection)
                )
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                uiState.error?.let { error ->
                    Surface(
                        modifier = Modifier
                            .widthIn(max = ADAPTIVE_CONTENT_MAX_WIDTH)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = error.message.asString(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissError,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = stringResource(Res.string.main_dismiss),
                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                if (filterState.option != FilterOption.ALL) {
                    FilterChip(
                        filterState = filterState,
                        categories = categories,
                        onClear = onClearFilter,
                        modifier = Modifier.widthIn(max = ADAPTIVE_CONTENT_MAX_WIDTH)
                    )
                }

                when {
                    uiState.isLoading && !uiState.hasAnyEvents -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = innerPadding.calculateBottomPadding()),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    uiState.events.isEmpty() -> {
                        EmptyEventsState(
                            isFiltered = filterState.option != FilterOption.ALL,
                            onAddEvent = onAddEvent,
                            onClearFilter = onClearFilter,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                end = 16.dp,
                                top = 16.dp,
                                bottom = innerPadding.calculateBottomPadding() + 16.dp
                            )
                        )
                    }

                    layoutSpec.useGrid -> {
                        LazyVerticalGrid(
                            columns = if (layoutSpec.useSingleColumnGrid) {
                                GridCells.Fixed(1)
                            } else {
                                GridCells.Adaptive(minSize = ADAPTIVE_GRID_MIN_CELL_WIDTH)
                            },
                            modifier = Modifier
                                .widthIn(max = ADAPTIVE_CONTENT_MAX_WIDTH)
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag(MAIN_EVENT_GRID_TAG),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = innerPadding.calculateBottomPadding() + fabClearance
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.events,
                                key = { event -> "${event.id}_${event.restoreVersion}" }
                            ) { event ->
                                var deleteDispatched by remember(event.id, event.restoreVersion) {
                                    mutableStateOf(false)
                                }
                                val deleteOnce = {
                                    if (!deleteDispatched) {
                                        deleteDispatched = true
                                        if (isVibrationEnabled) {
                                            haptics.vibrate()
                                        }
                                        onDeleteEvent(event.id)
                                    }
                                }
                                EventCard(
                                    event = event,
                                    onClick = { onEditEvent(event.id) },
                                    onDelete = deleteOnce
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag(MAIN_EVENT_LIST_TAG),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 8.dp,
                                bottom = innerPadding.calculateBottomPadding() + fabClearance
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = uiState.events,
                                key = { event -> "${event.id}_${event.restoreVersion}" }
                            ) { event ->
                                SwipeToDeleteItem(
                                    event = event,
                                    isVibrationEnabled = isVibrationEnabled,
                                    onDelete = { onDeleteEvent(event.id) },
                                    onClick = { onEditEvent(event.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

data class TopBarTitleSizeBounds(
    val minFontSizeSp: Float,
    val maxFontSizeSp: Float,
    val stepSizeSp: Float
)

fun topBarTitleSizeBounds(
    baseFontSizeSp: Float,
    fontScale: Float
): TopBarTitleSizeBounds {
    val safeScale = fontScale.coerceAtLeast(0.5f)
    val minVisualDp = 14f
    val maxVisualDp = 28f
    val targetMaxVisualDp = (baseFontSizeSp * safeScale).coerceAtMost(maxVisualDp)
    val minSp = (minVisualDp / safeScale).coerceAtMost(targetMaxVisualDp / safeScale)
    val maxSp = (targetMaxVisualDp / safeScale).coerceAtLeast(minSp)
    val stepSp = (0.5f / safeScale).coerceAtLeast(0.1f)
    return TopBarTitleSizeBounds(
        minFontSizeSp = minSp,
        maxFontSizeSp = maxSp,
        stepSizeSp = stepSp
    )
}

@Composable
fun MainTopBarTitle() {
    val baseStyle = LocalTextStyle.current
    val contentColor = LocalContentColor.current
    val fontScale = LocalDensity.current.fontScale
    val baseFontSize = if (baseStyle.fontSize.isSp) {
        baseStyle.fontSize
    } else {
        MaterialTheme.typography.titleLarge.fontSize
    }
    val bounds = topBarTitleSizeBounds(
        baseFontSizeSp = baseFontSize.value,
        fontScale = fontScale
    )
    BasicText(
        text = stringResource(Res.string.app_name),
        style = baseStyle.copy(
            color = contentColor,
            lineHeight = TextUnit.Unspecified
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(
            minFontSize = bounds.minFontSizeSp.sp,
            maxFontSize = bounds.maxFontSizeSp.sp,
            stepSize = bounds.stepSizeSp.sp
        )
    )
}
