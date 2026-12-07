package com.happypuppy.daycounter

import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import com.happypuppy.daycounter.data.database.AddCategoryResult
import com.happypuppy.daycounter.data.database.Category
import com.happypuppy.daycounter.data.database.CategoryDao
import com.happypuppy.daycounter.data.database.CategoryRepository
import com.happypuppy.daycounter.data.database.CategoryWithCount
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORIES
import com.happypuppy.daycounter.data.database.DEFAULT_CATEGORY_ID
import com.happypuppy.daycounter.data.database.FINANCE_CATEGORY_ID
import com.happypuppy.daycounter.data.database.HEALTH_CATEGORY_ID
import com.happypuppy.daycounter.data.database.Item
import com.happypuppy.daycounter.data.database.ItemCategoryRef
import com.happypuppy.daycounter.data.database.ItemDao
import com.happypuppy.daycounter.data.database.ItemRepository
import com.happypuppy.daycounter.data.database.MIGRATION_5_6
import com.happypuppy.daycounter.data.database.WORK_CATEGORY_ID
import com.happypuppy.daycounter.data.database.migration4To5
import com.happypuppy.daycounter.data.database.normalizeCategoryNameValue
import com.happypuppy.daycounter.data.repository.DateConverters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class SharedFakeItemDao : ItemDao {
    private val items = MutableStateFlow<List<Item>>(emptyList())
    private var nextId = 1

    override fun getAllItems(): Flow<List<Item>> = items

    override suspend fun insertItem(item: Item) {
        val stored = if (item.id == 0) item.copy(id = nextId++) else item
        items.value = items.value.filterNot { it.id == stored.id } + stored
    }

    override suspend fun deleteItem(item: Item) {
        items.value = items.value.filterNot { it.id == item.id }
    }

    override suspend fun reassignCategory(fromCategoryId: String, toCategoryId: String) {
        items.value = items.value.map {
            if (it.categoryId == fromCategoryId) it.copy(categoryId = toCategoryId) else it
        }
    }

    override suspend fun reassignItemsToCategory(itemIds: List<Int>, toCategoryId: String) {
        val ids = itemIds.toSet()
        items.value = items.value.map {
            if (it.id in ids) it.copy(categoryId = toCategoryId) else it
        }
    }

    override suspend fun reassignAllCustomCategoriesToDefault(defaultCategoryId: String) {
        val defaultIds = DEFAULT_CATEGORIES.map { it.id }.toSet()
        items.value = items.value.map {
            if (it.categoryId !in defaultIds) it.copy(categoryId = defaultCategoryId) else it
        }
    }

    fun snapshot(): List<Item> = items.value
}

private class SharedFakeCategoryDao(private val itemDao: SharedFakeItemDao) : CategoryDao {
    private val categories = MutableStateFlow<List<Category>>(emptyList())

    override fun getAllCategories(): Flow<List<Category>> = categories

    override fun getCategoriesWithUsageCount(): Flow<List<CategoryWithCount>> =
        combine(categories, itemDao.getAllItems()) { cats, items ->
            val counts = items.groupingBy { it.categoryId }.eachCount()
            cats.map { CategoryWithCount(it, counts[it.id] ?: 0) }
        }

    override suspend fun getCategoryById(id: String): Category? =
        categories.value.find { it.id == id }

    override suspend fun getAllCategoriesList(): List<Category> = categories.value

    override suspend fun findByNameIgnoreCase(name: String): Category? =
        categories.value.find { it.name.equals(name, ignoreCase = true) }

    override suspend fun getCustomCategories(): List<Category> =
        categories.value.filterNot { it.isDefault }

    override suspend fun insertCategory(category: Category) {
        categories.value = categories.value.filterNot { it.id == category.id } + category
    }

    override suspend fun insertCategories(categories: List<Category>) {
        val current = this.categories.value.toMutableList()
        for (cat in categories) {
            if (current.none { it.id == cat.id }) current.add(cat)
        }
        this.categories.value = current
    }

    override suspend fun deleteCustomCategoryById(id: String): Int {
        val existing = categories.value.find { it.id == id && !it.isDefault } ?: return 0
        categories.value = categories.value - existing
        return 1
    }

    override suspend fun deleteAllCustomCategories(): Int {
        val before = categories.value.size
        categories.value = categories.value.filter { it.isDefault }
        return before - categories.value.size
    }

    override suspend fun getItemIdsForCategory(categoryId: String): List<Int> =
        itemDao.snapshot().filter { it.categoryId == categoryId }.map { it.id }

    override suspend fun getItemIdsForCustomCategories(): List<ItemCategoryRef> {
        val customIds = categories.value.filterNot { it.isDefault }.map { it.id }.toSet()
        return itemDao.snapshot()
            .filter { it.categoryId in customIds }
            .map { ItemCategoryRef(it.id, it.categoryId) }
    }
}

private class RecordingSQLiteConnection(
    private val legacyRows: List<List<Any?>> = emptyList(),
) : SQLiteConnection {
    val executedSql = mutableListOf<String>()
    val boundInserts = mutableListOf<Pair<String, Map<Int, Any?>>>()

    override fun prepare(sql: String): SQLiteStatement {
        executedSql.add(sql.trim())
        return object : SQLiteStatement {
            private val bindings = mutableMapOf<Int, Any?>()
            private var rowIndex = -1

            override fun bindBlob(index: Int, value: ByteArray) { bindings[index] = value }
            override fun bindDouble(index: Int, value: Double) { bindings[index] = value }
            override fun bindLong(index: Int, value: Long) { bindings[index] = value }
            override fun bindText(index: Int, value: String) { bindings[index] = value }
            override fun bindNull(index: Int) { bindings[index] = null }

            override fun getBlob(index: Int): ByteArray = currentRow()[index] as ByteArray
            override fun getDouble(index: Int): Double = (currentRow()[index] as Number).toDouble()
            override fun getLong(index: Int): Long = (currentRow()[index] as Number).toLong()
            override fun getText(index: Int): String = currentRow()[index] as String
            override fun isNull(index: Int): Boolean = currentRow()[index] == null
            override fun getColumnCount(): Int = currentRow().size
            override fun getColumnName(index: Int): String = "col_$index"
            override fun getColumnType(index: Int): Int = 0

            override fun step(): Boolean {
                if (sql.trimStart().startsWith("SELECT")) {
                    rowIndex++
                    return rowIndex < legacyRows.size
                }
                if (sql.trimStart().startsWith("INSERT")) {
                    boundInserts.add(sql.trim() to bindings.toMap())
                }
                return false
            }

            override fun reset() { rowIndex = -1 }
            override fun clearBindings() { bindings.clear() }
            override fun close() {}

            private fun currentRow(): List<Any?> = legacyRows[rowIndex]
        }
    }

    override fun close() {}
}

class SharedDatabaseContractTest {

    @Test
    fun dateConvertersRoundTripsIsoDatesAndHandlesNulls() {
        val converters = DateConverters()
        assertNull(converters.fromLocalDateString(null))
        assertNull(converters.localDateToString(null))

        val samples = listOf(
            LocalDate(1970, 1, 1) to "1970-01-01",
            LocalDate(2024, 2, 29) to "2024-02-29",
            LocalDate(2026, 12, 31) to "2026-12-31",
        )
        for ((date, iso) in samples) {
            assertEquals(iso, converters.localDateToString(date))
            assertEquals(date, converters.fromLocalDateString(iso))
        }
    }

    @Test
    fun defaultCategoriesAndNormalizationPreserveContract() {
        assertEquals(
            listOf(DEFAULT_CATEGORY_ID, WORK_CATEGORY_ID, HEALTH_CATEGORY_ID, FINANCE_CATEGORY_ID),
            DEFAULT_CATEGORIES.map { it.id },
        )
        assertEquals("Side Project", normalizeCategoryNameValue("  side   project  "))
        assertEquals("Book Club", normalizeCategoryNameValue("\tbook\t  club\n"))
        assertEquals("", normalizeCategoryNameValue("   \t  "))
    }

    @Test
    fun sharedCategoryAndItemRepositoriesSupportAddDeleteAndRestore() = runTest {
        val itemDao = SharedFakeItemDao()
        val categoryDao = SharedFakeCategoryDao(itemDao)
        var nextId = 1
        val categoryRepo = CategoryRepository(
            categoryDao = categoryDao,
            itemDao = itemDao,
            nowMillis = { 123_456L },
            idGenerator = { "cat-${nextId++}" },
        )
        val itemRepo = ItemRepository(itemDao)

        categoryRepo.ensureInitialized()
        assertEquals(4, categoryRepo.observeCategories().first().size)

        val added = categoryRepo.addCustomCategory("  side  projects ")
        assertTrue(added is AddCategoryResult.Added)
        val custom = added.category
        assertEquals("Side Projects", custom.name)
        assertEquals("cat-1", custom.id)
        assertTrue(categoryRepo.addCustomCategory("SIDE PROJECTS") is AddCategoryResult.Duplicate)
        assertEquals(AddCategoryResult.Invalid, categoryRepo.addCustomCategory("   "))

        itemRepo.insertItem(
            Item(
                name = "Launch",
                categoryId = custom.id,
                createdAt = 10_000L,
                targetDate = LocalDate(2027, 2, 28),
                repeatsYearly = true,
            ),
        )
        val stored = itemRepo.getAllItems().first().single()
        assertEquals(LocalDate(2027, 2, 28), stored.targetDate)
        assertTrue(stored.repeatsYearly)

        val snapshot = categoryRepo.deleteCustomCategory(custom.id)
        assertNotNull(snapshot)
        assertNull(categoryRepo.getCategoryById(custom.id))
        assertEquals(DEFAULT_CATEGORY_ID, itemRepo.getAllItems().first().single().categoryId)

        categoryRepo.restoreDeletedCategories(snapshot)
        assertNotNull(categoryRepo.getCategoryById(custom.id))
        assertEquals(custom.id, itemRepo.getAllItems().first().single().categoryId)
    }

    @Test
    fun migration4To5And5To6ConvertDstTimestampsAndAddRepeatsYearly() {
        val chicago = TimeZone.of("America/Chicago")
        // 2026-03-08 23:30 CDT (spring-forward day) is already 2026-03-09 04:30 UTC.
        val springMillis = LocalDateTime(2026, 3, 8, 23, 30)
            .toInstant(chicago)
            .toEpochMilliseconds()
        // 2026-11-01 01:30 CST (fall-back day) is 2026-11-01 07:30 UTC.
        val fallMillis = LocalDateTime(2026, 11, 1, 1, 30)
            .toInstant(chicago)
            .toEpochMilliseconds()

        val conn = RecordingSQLiteConnection(
            legacyRows = listOf(
                listOf(1, "Spring", "work", 1_000L, springMillis, ""),
                listOf(2, "Flight", "  Travel  ", 2_000L, fallMillis, "\u2708\uFE0F"),
                listOf(3, "Blank", "   ", 3_000L, fallMillis, ""),
            ),
        )

        migration4To5(chicago).migrate(conn)
        MIGRATION_5_6.migrate(conn)

        val itemInserts = conn.boundInserts.filter { it.first.contains("INSERT INTO `items_new`") }
        assertEquals(3, itemInserts.size)
        // Row 1: work category + 2026-03-08 (Chicago local date, not UTC 2026-03-09)
        assertEquals(WORK_CATEGORY_ID, itemInserts[0].second[3])
        assertEquals("2026-03-08", itemInserts[0].second[5])
        // Row 2: custom Travel category + 2026-11-01
        val customCategoryInsert = conn.boundInserts.single {
            it.first.startsWith("INSERT INTO `categories`")
        }
        assertEquals("Travel", customCategoryInsert.second[2])
        assertEquals(customCategoryInsert.second[1], itemInserts[1].second[3])
        assertEquals("2026-11-01", itemInserts[1].second[5])
        // Row 3: blank maps to personal default
        assertEquals(DEFAULT_CATEGORY_ID, itemInserts[2].second[3])
        assertEquals("2026-11-01", itemInserts[2].second[5])

        assertTrue(
            conn.executedSql.any {
                it == "ALTER TABLE `items` ADD COLUMN `repeats_yearly` INTEGER NOT NULL DEFAULT 0"
            },
        )
    }
}
