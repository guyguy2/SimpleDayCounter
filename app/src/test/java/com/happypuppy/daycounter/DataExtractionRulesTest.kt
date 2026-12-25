package com.happypuppy.daycounter

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Room uses WAL mode by default, storing uncheckpointed commits in `app_database-wal` and
 * `app_database-shm`. Backup and device-transfer rules must include the full database directory
 * (or explicitly all three files) so restores never drop recent writes or corrupt the database.
 */
class DataExtractionRulesTest {

    private fun includesForSection(sectionTag: String): Set<Pair<String, String>> {
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/xml/data_extraction_rules.xml"))
        val sections = doc.getElementsByTagName(sectionTag)
        assertTrue("Expected <$sectionTag> in data_extraction_rules.xml", sections.length > 0)
        val section = sections.item(0) as? Element
        assertNotNull("Expected <$sectionTag> to be an XML element", section)

        val includeNodes = section!!.getElementsByTagName("include")
        val includes = mutableSetOf<Pair<String, String>>()
        for (i in 0 until includeNodes.length) {
            val node = includeNodes.item(i) as? Element ?: continue
            val domain = node.getAttribute("domain")
            val path = node.getAttribute("path")
            includes += domain to path
        }
        return includes
    }

    private fun assertSectionIncludesRoomWalAndDataStore(sectionTag: String) {
        val includes = includesForSection(sectionTag)
        val includesWholeDatabaseDir = ("database" to ".") in includes
        val includesExplicitWalFiles = setOf(
            "database" to "app_database",
            "database" to "app_database-wal",
            "database" to "app_database-shm"
        ).all { it in includes }

        assertTrue(
            "<$sectionTag> must include database path '.' or explicit app_database + WAL/SHM files, found: $includes",
            includesWholeDatabaseDir || includesExplicitWalFiles
        )
        assertTrue(
            "<$sectionTag> must retain DataStore settings file include, found: $includes",
            ("file" to "datastore/settings.preferences_pb") in includes
        )
    }

    @Test
    fun `cloud-backup includes Room WAL files and DataStore settings`() {
        assertSectionIncludesRoomWalAndDataStore("cloud-backup")
    }

    @Test
    fun `device-transfer includes Room WAL files and DataStore settings`() {
        assertSectionIncludesRoomWalAndDataStore("device-transfer")
    }
}
