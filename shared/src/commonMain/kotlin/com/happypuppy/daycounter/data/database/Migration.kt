package com.happypuppy.daycounter.data.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private data class LegacyV4ItemRow(
    val id: Int,
    val name: String,
    val rawCategory: String,
    val createdAt: Long,
    val targetDateMillis: Long,
    val emoji: String
)

/**
 * Creates the v4 -> v5 schema migration with an injectable [timeZone] for deterministic
 * calendar-date conversion of legacy `target_date` epoch-millisecond timestamps.
 */
@OptIn(ExperimentalUuidApi::class)
fun migration4To5(timeZone: TimeZone = TimeZone.currentSystemDefault()): Migration = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `categories` (
                `id` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `is_default` INTEGER NOT NULL,
                `created_at` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )

        val categoryIdsByLowerName = mutableMapOf<String, String>()
        for (defaultCategory in DEFAULT_CATEGORIES) {
            connection.prepare(
                "INSERT OR IGNORE INTO `categories` (`id`, `name`, `is_default`, `created_at`) VALUES (?, ?, 1, ?)"
            ).use { stmt ->
                stmt.bindText(1, defaultCategory.id)
                stmt.bindText(2, defaultCategory.name)
                stmt.bindLong(3, defaultCategory.createdAt)
                stmt.step()
            }
            categoryIdsByLowerName[defaultCategory.name.lowercase()] = defaultCategory.id
        }

        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `items_new` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `category_id` TEXT NOT NULL,
                `created_at` INTEGER NOT NULL,
                `target_date` TEXT NOT NULL,
                `emoji` TEXT NOT NULL,
                FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE RESTRICT
            )
            """.trimIndent()
        )

        val legacyRows = mutableListOf<LegacyV4ItemRow>()
        connection.prepare(
            "SELECT `id`, `name`, `category`, `created_at`, `target_date`, `emoji` FROM `items`"
        ).use { stmt ->
            while (stmt.step()) {
                legacyRows.add(
                    LegacyV4ItemRow(
                        id = stmt.getInt(0),
                        name = if (stmt.isNull(1)) "" else stmt.getText(1),
                        rawCategory = if (stmt.isNull(2)) "" else stmt.getText(2).trim(),
                        createdAt = stmt.getLong(3),
                        targetDateMillis = stmt.getLong(4),
                        emoji = if (stmt.isNull(5)) "" else stmt.getText(5)
                    )
                )
            }
        }

        val migrationTimestamp = Clock.System.now().toEpochMilliseconds()
        for (row in legacyRows) {
            val categoryId = if (row.rawCategory.isBlank()) {
                DEFAULT_CATEGORY_ID
            } else {
                val lower = row.rawCategory.lowercase()
                categoryIdsByLowerName.getOrPut(lower) {
                    val customId = Uuid.random().toString()
                    connection.prepare(
                        "INSERT INTO `categories` (`id`, `name`, `is_default`, `created_at`) VALUES (?, ?, 0, ?)"
                    ).use { stmt ->
                        stmt.bindText(1, customId)
                        stmt.bindText(2, row.rawCategory)
                        stmt.bindLong(3, migrationTimestamp)
                        stmt.step()
                    }
                    customId
                }
            }

            val localDateString = Instant.fromEpochMilliseconds(row.targetDateMillis)
                .toLocalDateTime(timeZone)
                .date
                .toString()

            connection.prepare(
                """
                INSERT INTO `items_new` (`id`, `name`, `category_id`, `created_at`, `target_date`, `emoji`)
                VALUES (?, ?, ?, ?, ?, ?)
                """.trimIndent()
            ).use { stmt ->
                stmt.bindInt(1, row.id)
                stmt.bindText(2, row.name)
                stmt.bindText(3, categoryId)
                stmt.bindLong(4, row.createdAt)
                stmt.bindText(5, localDateString)
                stmt.bindText(6, row.emoji)
                stmt.step()
            }
        }

        connection.execSQL("DROP TABLE `items`")
        connection.execSQL("ALTER TABLE `items_new` RENAME TO `items`")
        connection.execSQL("CREATE INDEX IF NOT EXISTS `index_items_category_id` ON `items` (`category_id`)")

        connection.prepare("PRAGMA foreign_key_check").use { fkStmt ->
            if (fkStmt.step()) {
                throw IllegalStateException("Foreign key check failed during v4 -> v5 migration")
            }
        }
    }
}

val MIGRATION_4_5: Migration = migration4To5()

val MIGRATION_5_6: Migration = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE `items` ADD COLUMN `repeats_yearly` INTEGER NOT NULL DEFAULT 0")
    }
}
