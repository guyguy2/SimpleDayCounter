package com.happypuppy.daycounter.ui.screens

import app.cash.turbine.test
import com.happypuppy.daycounter.data.database.CategoryRepository
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.HEALTH_CATEGORY_ID
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.data.database.ItemRepository
import com.happypuppy.daycounter.data.database.WORK_CATEGORY_ID
import com.happypuppy.daycounter.util.DayLabel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class EventViewModelTest {

    private lateinit var dao: FakeItemDao
    private lateinit var categoryDao: FakeCategoryDao
    private lateinit var repository: ItemRepository
    private lateinit var categoryRepository: CategoryRepository
    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        dao = FakeItemDao()
        categoryDao = FakeCategoryDao(dao)
        repository = ItemRepository(dao)
        categoryRepository = CategoryRepository(categoryDao, dao)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun item(
        id: Int,
        name: String = "event-$id",
        categoryId: String = DEFAULT_CATEGORY_ID,
        emoji: String = ""
    ): Item = Item(
        id = id,
        name = name,
        categoryId = categoryId,
        targetDate = LocalDate(2026, 11, 14),
        emoji = emoji
    )

    @Test
    fun `saveItem inserts new item into repository and updates uiState`() = runTest(dispatcher) {
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        val target = LocalDate(2027, 1, 15)
        viewModel.saveItem(name = "Vacation", categoryId = DEFAULT_CATEGORY_ID, targetDate = target, emoji = "\u2708\uFE0F")
        advanceUntilIdle()

        val events = viewModel.uiState.value.events
        assertEquals(1, events.size)
        assertEquals("Vacation", events.first().name)
        assertEquals(DEFAULT_CATEGORY_ID, events.first().categoryId)
        assertEquals("Personal", events.first().categoryName)
        assertEquals(target, events.first().targetDate)
        assertEquals("\u2708\uFE0F", events.first().emoji)
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `addCustomCategory inserts into Room and exposes in uiState categories`() = runTest(dispatcher) {
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        val created = viewModel.addCustomCategory("  travel plans ")
        advanceUntilIdle()

        assertNotNull(created)
        assertEquals("Travel Plans", created!!.name)
        assertTrue(viewModel.uiState.value.categories.any { it.id == created.id && it.name == "Travel Plans" })
    }

    @Test
    fun `updateItem replaces existing item in repository`() = runTest(dispatcher) {
        val original = item(id = 12, name = "Old Name", categoryId = WORK_CATEGORY_ID, emoji = "\uD83D\uDCBC")
        dao.insertItem(original)
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        val updated = original.copy(name = "New Name", categoryId = HEALTH_CATEGORY_ID, emoji = "\uD83C\uDFC3")
        viewModel.updateItem(updated)
        advanceUntilIdle()

        val events = viewModel.uiState.value.events
        assertEquals(1, events.size)
        assertEquals("New Name", events.first().name)
        assertEquals(HEALTH_CATEGORY_ID, events.first().categoryId)
        assertEquals("Health", events.first().categoryName)
        assertEquals("\uD83C\uDFC3", events.first().emoji)
    }

    @Test
    fun `deleteItem hides event immediately, emits Channel snackbar event, and deletes from repository`() =
        runTest(dispatcher) {
            dao.insertItem(item(1, "to-delete"))
            val viewModel = EventViewModel(repository, categoryRepository)
            advanceUntilIdle()

            viewModel.events.test {
                viewModel.deleteItem(item(1, "to-delete"))
                advanceUntilIdle()

                assertEquals(MainUiEvent.ShowUndoSnackbar("to-delete"), awaitItem())
                assertTrue(viewModel.uiState.value.events.isEmpty())
                assertFalse(viewModel.uiState.value.hasAnyEvents)
                assertTrue(viewModel.uiState.value.canUndo)
                assertTrue(dao.currentItems.isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `undoDelete restores item, increments restoreVersion, and clears canUndo`() = runTest(dispatcher) {
        dao.insertItem(item(7, "boom"))
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        viewModel.deleteItem(item(7, "boom"))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.events.isEmpty())
        assertTrue(viewModel.uiState.value.canUndo)

        viewModel.undoDelete()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.canUndo)
        assertEquals(1, state.events.size)
        assertEquals(7, state.events.first().id)
        assertEquals(1, state.events.first().restoreVersion)
    }

    @Test
    fun `consecutive deletes emit Channel events and undo restores in LIFO order`() = runTest(dispatcher) {
        dao.insertItem(item(10, "first"))
        dao.insertItem(item(20, "second"))
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        viewModel.events.test {
            viewModel.deleteItem(item(10, "first"))
            viewModel.deleteItem(item(20, "second"))
            advanceUntilIdle()

            assertEquals(MainUiEvent.ShowUndoSnackbar("first"), awaitItem())
            assertEquals(MainUiEvent.ShowUndoSnackbar("second"), awaitItem())
            assertTrue(viewModel.uiState.value.events.isEmpty())
            assertTrue(viewModel.uiState.value.canUndo)

            viewModel.undoDelete()
            advanceUntilIdle()
            assertEquals(MainUiEvent.ShowUndoSnackbar("first"), awaitItem())
            assertEquals(listOf(20), viewModel.uiState.value.events.map { it.id })
            assertTrue(viewModel.uiState.value.canUndo)

            viewModel.undoDelete()
            advanceUntilIdle()
            assertEquals(setOf(10, 20), viewModel.uiState.value.events.map { it.id }.toSet())
            assertFalse(viewModel.uiState.value.canUndo)
            expectNoEvents()
        }
    }

    @Test
    fun `dismissUndoSnackbar clears undo stack without touching the repository`() = runTest(dispatcher) {
        dao.insertItem(item(3, "fleeting"))
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        viewModel.deleteItem(item(3, "fleeting"))
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.canUndo)

        viewModel.dismissUndoSnackbar()
        viewModel.undoDelete()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.canUndo)
        assertTrue(viewModel.uiState.value.events.isEmpty())
        assertTrue(dao.currentItems.isEmpty())
    }

    @Test
    fun `undoing the same id twice produces strictly increasing restoreVersion`() = runTest(dispatcher) {
        dao.insertItem(item(5, "again"))
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        viewModel.deleteItem(item(5, "again"))
        advanceUntilIdle()
        viewModel.undoDelete()
        advanceUntilIdle()
        val firstVersion = viewModel.uiState.value.events.single().restoreVersion
        assertEquals(1, firstVersion)

        viewModel.deleteItem(item(5, "again"))
        advanceUntilIdle()
        viewModel.undoDelete()
        advanceUntilIdle()
        val secondVersion = viewModel.uiState.value.events.single().restoreVersion
        assertEquals(2, secondVersion)
        assertTrue(secondVersion > firstVersion)
    }

    @Test
    fun `database read error propagates to uiState error and clears loading`() = runTest(dispatcher) {
        val failingDao = FakeItemDao(flowError = IOException("Disk corrupted"))
        val viewModel = EventViewModel(ItemRepository(failingDao), categoryRepository)
        advanceUntilIdle()

        assertEquals(EventError.LoadFailed, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isLoading)

        viewModel.clearError()
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `database write errors on save, update, and delete propagate to uiState error`() = runTest(dispatcher) {
        val existing = item(1, "existing")
        dao.insertItem(existing)
        val viewModel = EventViewModel(repository, categoryRepository)
        advanceUntilIdle()

        dao.insertError = IOException("Insert failed")
        viewModel.saveItem("New", WORK_CATEGORY_ID, LocalDate(2026, 6, 15))
        advanceUntilIdle()
        assertEquals(EventError.SaveFailed, viewModel.uiState.value.error)

        viewModel.clearError()
        viewModel.updateItem(existing.copy(name = "Edited"))
        advanceUntilIdle()
        assertEquals(EventError.UpdateFailed, viewModel.uiState.value.error)

        dao.insertError = null
        dao.deleteError = IOException("Delete failed")
        viewModel.deleteItem(existing)
        advanceUntilIdle()
        assertEquals(EventError.DeleteFailed, viewModel.uiState.value.error)
        assertEquals(listOf(1), viewModel.uiState.value.events.map { it.id })
        assertFalse(viewModel.uiState.value.canUndo)
    }

    @Test
    fun `uiState emits initial items via Turbine`() = runTest(dispatcher) {
        dao.insertItem(item(42, "seeded"))
        val viewModel = EventViewModel(repository, categoryRepository)

        viewModel.uiState.test {
            advanceUntilIdle()
            val state = expectMostRecentItem()
            assertEquals(1, state.events.size)
            assertEquals(42, state.events.first().id)
            assertFalse(state.isLoading)
        }
    }

    @Test
    fun `midnightTicks updates daysLeft, dayLabel, and date-based filters across midnight`() = runTest(dispatcher) {
        val zone = TimeZone.UTC
        var currentInstant = LocalDateTime(2026, 6, 15, 23, 59, 0).toInstant(zone)
        val fakeClock = object : Clock {
            override fun now(): Instant = currentInstant
        }
        val midnightTicks = MutableSharedFlow<LocalDate>()

        val targetDate = LocalDate(2026, 6, 16)
        dao.insertItem(Item(id = 1, name = "Midnight Event", categoryId = WORK_CATEGORY_ID, targetDate = targetDate))

        val viewModel = EventViewModel(
            repository,
            categoryRepository,
            clock = fakeClock,
            timeZone = { zone },
            midnightTicks = midnightTicks
        )
        advanceUntilIdle()

        val beforeMidnight = viewModel.uiState.value.events.single()
        assertEquals(1, beforeMidnight.daysLeft)
        assertEquals(DayLabel.Left(1), beforeMidnight.dayLabel)

        viewModel.setFilterState(FilterState(FilterOption.FUTURE))
        assertEquals(1, viewModel.uiState.value.events.size)
        viewModel.setFilterState(FilterState(FilterOption.TODAY))
        assertTrue(viewModel.uiState.value.events.isEmpty())

        currentInstant = LocalDateTime(2026, 6, 16, 0, 0, 1).toInstant(zone)
        midnightTicks.emit(LocalDate(2026, 6, 16))
        runCurrent()

        assertEquals(1, viewModel.uiState.value.events.size)
        val onTargetDay = viewModel.uiState.value.events.single()
        assertEquals(0, onTargetDay.daysLeft)
        assertEquals(DayLabel.Today, onTargetDay.dayLabel)

        currentInstant = LocalDateTime(2026, 6, 17, 9, 0, 0).toInstant(zone)
        viewModel.refreshToday()
        runCurrent()

        assertTrue(viewModel.uiState.value.events.isEmpty())
        viewModel.setFilterState(FilterState(FilterOption.PAST))
        val pastEvent = viewModel.uiState.value.events.single()
        assertEquals(-1, pastEvent.daysLeft)
        assertEquals(DayLabel.Past(1), pastEvent.dayLabel)
    }

    @Test
    fun `yearly repeating event computes next occurrence, years, and rolls at midnight`() = runTest(dispatcher) {
        val zone = TimeZone.UTC
        var currentInstant = LocalDateTime(2026, 6, 15, 23, 55, 0).toInstant(zone)
        val fakeClock = object : Clock {
            override fun now(): Instant = currentInstant
        }
        val midnightTicks = MutableSharedFlow<LocalDate>()

        // Original date was 2021-06-15 -> 5th anniversary is today (2026-06-15).
        dao.insertItem(
            Item(
                id = 1,
                name = "Birthday",
                categoryId = DEFAULT_CATEGORY_ID,
                targetDate = LocalDate(2021, 6, 15),
                repeatsYearly = true
            )
        )
        // Future original date -> years is 0.
        dao.insertItem(
            Item(
                id = 2,
                name = "Future Launch",
                categoryId = WORK_CATEGORY_ID,
                targetDate = LocalDate(2027, 1, 10),
                repeatsYearly = true
            )
        )

        val viewModel = EventViewModel(
            repository,
            categoryRepository,
            clock = fakeClock,
            timeZone = { zone },
            midnightTicks = midnightTicks
        )
        advanceUntilIdle()

        val birthdayToday = viewModel.uiState.value.events.first { it.id == 1 }
        assertEquals(LocalDate(2026, 6, 15), birthdayToday.targetDate)
        assertEquals(0, birthdayToday.daysLeft)
        assertEquals(DayLabel.Today, birthdayToday.dayLabel)
        assertTrue(birthdayToday.repeatsYearly)
        assertEquals(5, birthdayToday.years)

        val futureEvent = viewModel.uiState.value.events.first { it.id == 2 }
        assertEquals(LocalDate(2027, 1, 10), futureEvent.targetDate)
        assertEquals(0, futureEvent.years)

        // Cross midnight into 2026-06-16 -> rolls to 2027-06-15 (364 days left, 6 years).
        currentInstant = LocalDateTime(2026, 6, 16, 0, 0, 1).toInstant(zone)
        midnightTicks.emit(LocalDate(2026, 6, 16))
        runCurrent()

        val rolled = viewModel.uiState.value.events.first { it.id == 1 }
        assertEquals(LocalDate(2027, 6, 15), rolled.targetDate)
        assertEquals(364, rolled.daysLeft)
        assertEquals(DayLabel.Left(364), rolled.dayLabel)
        assertEquals(6, rolled.years)
    }

    @Test
    fun `yearly repeating events never match PAST filter and sort by next occurrence`() = runTest(dispatcher) {
        val zone = TimeZone.UTC
        val fixedInstant = LocalDateTime(2026, 6, 15, 12, 0, 0).toInstant(zone)
        val fakeClock = object : Clock {
            override fun now(): Instant = fixedInstant
        }

        // Original 2020-06-10 -> next occurrence 2027-06-10 (360 days left).
        dao.insertItem(
            Item(
                id = 1,
                name = "Anniversary",
                categoryId = DEFAULT_CATEGORY_ID,
                targetDate = LocalDate(2020, 6, 10),
                repeatsYearly = true
            )
        )
        // Original 2020-07-01 -> next occurrence 2026-07-01 (16 days left).
        dao.insertItem(
            Item(
                id = 2,
                name = "Summer Party",
                categoryId = DEFAULT_CATEGORY_ID,
                targetDate = LocalDate(2020, 7, 1),
                repeatsYearly = true
            )
        )
        // Non-repeating past event.
        dao.insertItem(
            Item(
                id = 3,
                name = "Past One-off",
                categoryId = WORK_CATEGORY_ID,
                targetDate = LocalDate(2026, 6, 1),
                repeatsYearly = false
            )
        )

        val viewModel = EventViewModel(repository, categoryRepository, clock = fakeClock, timeZone = { zone })
        advanceUntilIdle()

        viewModel.setFilterState(FilterState(FilterOption.PAST))
        assertEquals(listOf("Past One-off"), viewModel.uiState.value.events.map { it.name })

        viewModel.setFilterState(FilterState(FilterOption.FUTURE))
        assertEquals(setOf("Anniversary", "Summer Party"), viewModel.uiState.value.events.map { it.name }.toSet())

        viewModel.setFilterState(FilterState(FilterOption.ALL))
        viewModel.setSortOption(SortOption.TARGET_DATE_ASC)
        assertEquals(
            listOf("Past One-off", "Summer Party", "Anniversary"),
            viewModel.uiState.value.events.map { it.name }
        )

        viewModel.setSortOption(SortOption.TARGET_DATE_DESC)
        assertEquals(
            listOf("Anniversary", "Summer Party", "Past One-off"),
            viewModel.uiState.value.events.map { it.name }
        )
    }

    @Test
    fun `saveItem, updateItem, and undoDelete preserve repeatsYearly flag`() = runTest(dispatcher) {
        val zone = TimeZone.UTC
        val fixedInstant = LocalDateTime(2026, 6, 15, 12, 0, 0).toInstant(zone)
        val fakeClock = object : Clock {
            override fun now(): Instant = fixedInstant
        }
        val viewModel = EventViewModel(repository, categoryRepository, clock = fakeClock, timeZone = { zone })
        advanceUntilIdle()

        viewModel.saveItem(
            name = "Birthday",
            categoryId = DEFAULT_CATEGORY_ID,
            targetDate = LocalDate(2000, 12, 1),
            emoji = "\uD83C\uDF82",
            repeatsYearly = true
        )
        advanceUntilIdle()

        val saved = dao.currentItems.single()
        assertTrue(saved.repeatsYearly)
        assertTrue(viewModel.uiState.value.events.single().repeatsYearly)

        viewModel.updateItem(saved.copy(name = "Mom Birthday"))
        advanceUntilIdle()
        val updated = dao.currentItems.single()
        assertEquals("Mom Birthday", updated.name)
        assertTrue(updated.repeatsYearly)

        viewModel.deleteItem(updated)
        advanceUntilIdle()
        assertTrue(dao.currentItems.isEmpty())

        viewModel.undoDelete()
        advanceUntilIdle()
        val restored = dao.currentItems.single()
        assertTrue(restored.repeatsYearly)
        assertTrue(viewModel.uiState.value.events.single().repeatsYearly)
    }
}
