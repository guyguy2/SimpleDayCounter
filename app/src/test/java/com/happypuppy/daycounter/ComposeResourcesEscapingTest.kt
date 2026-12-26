package com.happypuppy.daycounter

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * Compose Multiplatform `composeResources` strings.xml does not strip Android AAPT backslash
 * escapes like `\'` or `\"` (they render literally in both Android and iOS builds).
 * Newline escapes (`\n`) are interpreted by the Compose resource compiler and remain allowed.
 */
class ComposeResourcesEscapingTest {
    private val repoRoot: File by lazy {
        var dir: File = File(requireNotNull(System.getProperty("user.dir"))).canonicalFile
        while (dir.parentFile != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = requireNotNull(dir.parentFile)
        }
        dir
    }

    @Test
    fun `no literal backslash quote escapes in composeResources strings xml`() {
        val sharedSrc = File(repoRoot, "shared/src")
        assertTrue("Expected shared/src directory at ${sharedSrc.absolutePath}", sharedSrc.isDirectory)

        val stringFiles = sharedSrc.walkTopDown()
            .filter { file ->
                file.isFile &&
                    file.name == "strings.xml" &&
                    file.parentFile?.name?.startsWith("values") == true &&
                    file.parentFile?.parentFile?.name == "composeResources"
            }
            .sortedBy { it.path }
            .toList()

        assertTrue("Expected at least one composeResources/values*/strings.xml file", stringFiles.isNotEmpty())

        val violations = stringFiles.flatMap { file ->
            val relativePath = file.relativeTo(repoRoot).path
            findBackslashQuoteEscapes(file).map { "$relativePath: $it" }
        }

        assertEquals(
            "Remove AAPT backslash escapes (\\' or \\\") from composeResources strings.xml:\n" +
                violations.joinToString("\n"),
            emptyList<String>(),
            violations
        )
    }

    @Test
    fun `detector flags backslash quote escapes and allows newline escapes`() {
        val sample = """
            <resources>
                <string name="ok_plain">Today's "Events"</string>
                <string name="ok_newline">Line 1\nLine 2</string>
                <string name="bad_apos">Today\'s Events</string>
                <string name="bad_quote">\"%1${'$'}s\" deleted</string>
                <plurals name="bad_plural">
                    <item quantity="one">\"%1${'$'}s\" item</item>
                    <item quantity="other">Plain %1${'$'}s items</item>
                </plurals>
            </resources>
        """.trimIndent()

        val found = findBackslashQuoteEscapes(sample)

        assertEquals(
            listOf(
                """string[bad_apos]: Today\'s Events""",
                """string[bad_quote]: \"%1${'$'}s\" deleted""",
                """plurals[bad_plural]/item[one]: \"%1${'$'}s\" item"""
            ),
            found
        )
    }

    private fun findBackslashQuoteEscapes(file: File): List<String> =
        findBackslashQuoteEscapes(file.readText())

    private fun findBackslashQuoteEscapes(xml: String): List<String> {
        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            isValidating = false
        }
        val doc = factory.newDocumentBuilder().parse(xml.byteInputStream())
        val escapePattern = Regex("""\\['"]""")
        val findings = mutableListOf<String>()

        val strings = doc.getElementsByTagName("string")
        for (i in 0 until strings.length) {
            val elem = strings.item(i) as? Element ?: continue
            val text = elem.textContent
            if (escapePattern.containsMatchIn(text)) {
                findings += "string[${elem.getAttribute("name")}]: $text"
            }
        }

        val plurals = doc.getElementsByTagName("plurals")
        for (i in 0 until plurals.length) {
            val pluralElem = plurals.item(i) as? Element ?: continue
            val pluralName = pluralElem.getAttribute("name")
            val items = pluralElem.getElementsByTagName("item")
            for (j in 0 until items.length) {
                val item = items.item(j) as? Element ?: continue
                val text = item.textContent
                if (escapePattern.containsMatchIn(text)) {
                    findings += "plurals[$pluralName]/item[${item.getAttribute("quantity")}]: $text"
                }
            }
        }

        return findings
    }
}
