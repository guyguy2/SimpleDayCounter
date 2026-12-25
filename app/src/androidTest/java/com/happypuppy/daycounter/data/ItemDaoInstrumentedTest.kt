package com.happypuppy.daycounter.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.daycounter.data.database.AddCategoryResult
import com.happypuppy.daycounter.data.database.AppDatabase
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.CategoryDao
import com.happypuppy.daycounter.data.database.CategoryRepository
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORIES
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.data.database.ItemDao
import com.happypuppy.daycounter.data.database.ItemRepository
import com.happypuppy.daycounter.data.database.WORK_CATEGORY_ID
import com.happypuppy.daycounter.data.database.asTransactionRunner
import com.happypuppy.daycounter.ui.screens.EventViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Real Room (in-memory) coverage for the v6 ItemDao & foreign-key contract. */
@RunWith(AndroidJUnit4::class)
class ItemDaoInstrumentedTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: ItemDao
    private lateinit var categoryDao: CategoryDao

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        dao = db.itemDao()
        categoryDao = db.categoryDao()
        categoryDao.insertCategories(DEFAULT_CATEGORIES)
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun item(
        name: String,
        createdAt: Long,
        id: Int = 0,
        categoryId: String = WORK_CATEGORY_ID,
        targetDate: LocalDate = LocalDate(2027, 1, 15)
    ) = Item(
        id = id,
        name = name,
        categoryId = categoryId,
        createdAt = createdAt,
        targetDate = targetDate,
        emoji = "\u2764\uFE0F"
    )

    @Test
    fun emptyDatabaseEmitsEmptyList() = runBlocking {
        assertTrue(dao.getAllItems().first().isEmpty())
    }

    @Test
    fun itemsAreOrderedByCreatedAtDescending() = runBlocking {
        dao.insertItem(item("old", createdAt = 1_000))
        dao.insertItem(item("newest", createdAt = 3_000))
        dao.insertItem(item("middle", createdAt = 2_000))

        assertEquals(listOf("newest", "middle", "old"), dao.getAllItems().first().map { it.name })
    }

    @Test
    fun insertWithExistingIdReplacesTheRow() = runBlocking {
        dao.insertItem(item("first", createdAt = 1))
        val stored = dao.getAllItems().first().single()

        dao.insertItem(stored.copy(name = "renamed"))

        val after = dao.getAllItems().first()
        assertEquals(1, after.size)
        assertEquals("renamed", after.single().name)
        assertEquals(stored.id, after.single().id)
    }

    @Test
    fun fieldsRoundTripIncludingEmojiLocalDateAndRepeatsYearly() = runBlocking {
        val oneOff = item("trip", createdAt = 42, targetDate = LocalDate(2028, 2, 29))
        val repeating = Item(
            name = "birthday",
            categoryId = DEFAULT_CATEGORY_ID,
            createdAt = 84L,
            targetDate = LocalDate(1995, 5, 10),
            emoji = "\uD83C\uDF82",
            repeatsYearly = true
        )
        dao.insertItem(oneOff)
        dao.insertItem(repeating)

        val loaded = dao.getAllItems().first()
        val loadedOneOff = loaded.first { it.name == "trip" }
        val loadedRepeating = loaded.first { it.name == "birthday" }
        assertEquals(oneOff.copy(id = loadedOneOff.id), loadedOneOff)
        assertEquals(repeating.copy(id = loadedRepeating.id), loadedRepeating)
        assertTrue(loadedRepeating.repeatsYearly)
    }

    @Test
    fun deleteRemovesOnlyThatRowAndAllowsReinsertWithSameId() = runBlocking {
        dao.insertItem(item("a", createdAt = 1))
        dao.insertItem(item("b", createdAt = 2))
        val (b, a) = dao.getAllItems().first()

        dao.deleteItem(b)
        assertEquals(listOf("a"), dao.getAllItems().first().map { it.name })

        // Undo path in EventViewModel re-inserts the original object, id included.
        dao.insertItem(b)
        assertEquals(setOf(a.id, b.id), dao.getAllItems().first().map { it.id }.toSet())
    }

    @Test
    fun insertingItemWithUnknownCategoryIdViolatesForeignKey() = runBlocking {
        try {
            dao.insertItem(item("orphan", createdAt = 1, categoryId = "does-not-exist"))
            fail("Expected SQLiteConstraintException for missing category_id FK")
        } catch (_: SQLiteConstraintException) {
            // expected
        }
    }

    @Test
    fun reassignCategoryAndReassignItemsMoveExpectedRows() = runBlocking {
        val travel = Category(id = "travel-id", name = "Travel", isDefault = false, createdAt = 10L)
        categoryDao.insertCategory(travel)
        dao.insertItem(item("Flight", createdAt = 1, categoryId = travel.id))
        dao.insertItem(item("Hotel", createdAt = 2, categoryId = travel.id))
        dao.insertItem(item("Desk", createdAt = 3, categoryId = WORK_CATEGORY_ID))

        val affectedIds = categoryDao.getItemIdsForCategory(travel.id)
        assertEquals(2, affectedIds.size)

        dao.reassignCategory(travel.id, DEFAULT_CATEGORY_ID)
        val afterDeleteMove = dao.getAllItems().first()
        assertEquals(DEFAULT_CATEGORY_ID, afterDeleteMove.first { it.name == "Flight" }.categoryId)
        assertEquals(DEFAULT_CATEGORY_ID, afterDeleteMove.first { it.name == "Hotel" }.categoryId)
        assertEquals(WORK_CATEGORY_ID, afterDeleteMove.first { it.name == "Desk" }.categoryId)

        dao.reassignItemsToCategory(affectedIds, travel.id)
        val afterUndoMove = dao.getAllItems().first()
        assertEquals(travel.id, afterUndoMove.first { it.name == "Flight" }.categoryId)
        assertEquals(travel.id, afterUndoMove.first { it.name == "Hotel" }.categoryId)
        assertEquals(WORK_CATEGORY_ID, afterUndoMove.first { it.name == "Desk" }.categoryId)
    }

    @Test
    fun undoDeleteAfterCustomCategoryDeletionRestoresUnderPersonalWithoutFkViolation() = runBlocking {
        val itemRepository = ItemRepository(dao)
        val categoryRepository = CategoryRepository(
            categoryDao = categoryDao,
            itemDao = dao,
            transactionRunner = db.asTransactionRunner()
        )
        val added = categoryRepository.addCustomCategory("Travel") as AddCategoryResult.Added
        dao.insertItem(item("Flight", createdAt = 100L, categoryId = added.category.id))
        val saved = dao.getAllItems().first().single()

        val store = ViewModelStore()
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                EventViewModel(itemRepository, categoryRepository) as T
        }
        val viewModel = withContext(Dispatchers.Main) {
            ViewModelProvider(store, factory)[EventViewModel::class.java]
        }
        try {
            withTimeout(5_000) {
                viewModel.uiState.first { state ->
                    !state.isLoading && state.events.any { it.id == saved.id }
                }
            }

            withContext(Dispatchers.Main) {
                viewModel.deleteItem(saved)
            }
            withTimeout(5_000) {
                dao.getAllItems().first { it.isEmpty() }
            }

            categoryRepository.deleteCustomCategory(added.category.id)
            assertNull(categoryDao.getCategoryById(added.category.id))

            withContext(Dispatchers.Main) {
                viewModel.undoDelete()
            }
            withTimeout(5_000) {
                viewModel.uiState.first { state ->
                    !state.canUndo && state.events.size == 1
                }
            }

            assertNull(viewModel.uiState.value.error)
            assertFalse(viewModel.uiState.value.canUndo)
            val restored = dao.getAllItems().first().single()
            assertEquals(saved.id, restored.id)
            assertEquals(DEFAULT_CATEGORY_ID, restored.categoryId)
        } finally {
            withContext(Dispatchers.Main) {
                store.clear()
            }
        }
    }
}
