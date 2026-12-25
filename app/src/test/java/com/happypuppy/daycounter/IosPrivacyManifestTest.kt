package com.happypuppy.daycounter

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.Node

class IosPrivacyManifestTest {
    private val repoRoot: File by lazy {
        var dir: File = File(requireNotNull(System.getProperty("user.dir"))).canonicalFile
        while (dir.parentFile != null && !File(dir, "settings.gradle.kts").exists()) {
            dir = requireNotNull(dir.parentFile)
        }
        dir
    }

    @Test
    fun privacyManifestDeclaresNoTrackingAndRequiredReasonApis() {
        val manifestFile = File(repoRoot, "iosApp/iosApp/PrivacyInfo.xcprivacy")
        assertTrue("iosApp/iosApp/PrivacyInfo.xcprivacy must exist", manifestFile.exists())

        val factory = DocumentBuilderFactory.newInstance().apply {
            setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
            setFeature("http://xml.org/sax/features/external-general-entities", false)
            setFeature("http://xml.org/sax/features/external-parameter-entities", false)
            isValidating = false
        }
        val doc = factory.newDocumentBuilder().parse(manifestFile)
        val root = doc.documentElement
        assertEquals("plist", root.tagName)

        val dict = root.childElements().single { it.tagName == "dict" }
        val entries = parsePlistDict(dict)

        val tracking = entries["NSPrivacyTracking"]
        assertNotNull("NSPrivacyTracking must be present", tracking)
        assertEquals("false", tracking!!.tagName)

        val trackingDomains = entries["NSPrivacyTrackingDomains"]
        assertNotNull("NSPrivacyTrackingDomains must be present", trackingDomains)
        assertEquals("array", trackingDomains!!.tagName)
        assertTrue("NSPrivacyTrackingDomains must be empty", trackingDomains.childElements().isEmpty())

        val collectedData = entries["NSPrivacyCollectedDataTypes"]
        assertNotNull("NSPrivacyCollectedDataTypes must be present", collectedData)
        assertEquals("array", collectedData!!.tagName)
        assertTrue("NSPrivacyCollectedDataTypes must be empty", collectedData.childElements().isEmpty())

        val accessedApiTypes = entries["NSPrivacyAccessedAPITypes"]
        assertNotNull("NSPrivacyAccessedAPITypes must be present", accessedApiTypes)
        assertEquals("array", accessedApiTypes!!.tagName)

        val reasonsByCategory = accessedApiTypes.childElements().associate { item ->
            assertEquals("dict", item.tagName)
            val itemEntries = parsePlistDict(item)
            val category = itemEntries["NSPrivacyAccessedAPIType"]?.textContent?.trim()
            assertNotNull("NSPrivacyAccessedAPIType must be present", category)
            val reasonsNode = itemEntries["NSPrivacyAccessedAPITypeReasons"]
            assertNotNull("NSPrivacyAccessedAPITypeReasons must be present", reasonsNode)
            assertEquals("array", reasonsNode!!.tagName)
            val reasons = reasonsNode.childElements().map { elem ->
                assertEquals("string", elem.tagName)
                elem.textContent.trim()
            }.toSet()
            category!! to reasons
        }

        val expected = mapOf(
            "NSPrivacyAccessedAPICategoryFileTimestamp" to setOf("C617.1"),
            "NSPrivacyAccessedAPICategoryDiskSpace" to setOf("E174.1"),
            "NSPrivacyAccessedAPICategorySystemBootTime" to setOf("35F9.1"),
        )
        for ((category, expectedReasons) in expected) {
            val actualReasons = reasonsByCategory[category]
            assertNotNull("Missing required reason API category: $category", actualReasons)
            assertTrue(
                "Category $category must include reasons $expectedReasons (found $actualReasons)",
                actualReasons!!.containsAll(expectedReasons),
            )
        }
    }

    @Test
    fun xcodeProjectBundlesPrivacyManifestInResources() {
        val pbxprojFile = File(repoRoot, "iosApp/iosApp.xcodeproj/project.pbxproj")
        assertTrue("iosApp/iosApp.xcodeproj/project.pbxproj must exist", pbxprojFile.exists())
        val content = pbxprojFile.readText()
        assertTrue(
            "project.pbxproj must reference PrivacyInfo.xcprivacy",
            content.contains("PrivacyInfo.xcprivacy"),
        )
        assertTrue(
            "project.pbxproj must include PrivacyInfo.xcprivacy in Resources build phase",
            content.contains("PrivacyInfo.xcprivacy in Resources"),
        )
    }

    private fun parsePlistDict(dict: Element): Map<String, Element> {
        val children = dict.childElements()
        assertTrue("plist dict must have even number of key/value children", children.size % 2 == 0)
        val result = LinkedHashMap<String, Element>()
        var i = 0
        while (i < children.size) {
            val keyNode = children[i]
            val valueNode = children[i + 1]
            assertEquals("key", keyNode.tagName)
            result[keyNode.textContent.trim()] = valueNode
            i += 2
        }
        return result
    }

    private fun Element.childElements(): List<Element> {
        val list = ArrayList<Element>()
        for (i in 0 until childNodes.length) {
            val node = childNodes.item(i)
            if (node.nodeType == Node.ELEMENT_NODE) {
                list.add(node as Element)
            }
        }
        return list
    }
}
