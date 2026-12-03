package com.happypuppy.daycounter.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Verifies that `Theme.App.Starting` configures the Android 12+ splash screen branding image
 * and that both light and dark xxxhdpi WebP assets exist and are non-empty.
 */
class SplashThemeGuardTest {

    @Test
    fun `starting theme sets windowSplashScreenBrandingImage`() {
        val themesFile = File("src/main/res/values/themes.xml")
        assertTrue("Missing ${themesFile.path}", themesFile.isFile)

        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(themesFile)
        val styles = doc.getElementsByTagName("style")
        var startingStyle: Element? = null
        for (i in 0 until styles.length) {
            val style = styles.item(i) as Element
            if (style.getAttribute("name") == "Theme.App.Starting") {
                startingStyle = style
                break
            }
        }
        assertNotNull("Theme.App.Starting missing from themes.xml", startingStyle)

        val items = startingStyle!!.getElementsByTagName("item")
        var brandingValue: String? = null
        for (i in 0 until items.length) {
            val item = items.item(i) as Element
            if (item.getAttribute("name") == "android:windowSplashScreenBrandingImage") {
                brandingValue = item.textContent.trim()
                break
            }
        }
        assertEquals("@drawable/splash_branding_happy_puppy", brandingValue)
    }

    @Test
    fun `adaptive light and dark splash branding WebP assets exist in xxxhdpi`() {
        val lightBranding = File("src/main/res/drawable-xxxhdpi/splash_branding_happy_puppy.webp")
        val darkBranding = File("src/main/res/drawable-night-xxxhdpi/splash_branding_happy_puppy.webp")
        assertTrue("Missing or empty ${lightBranding.path}", lightBranding.isFile && lightBranding.length() > 0L)
        assertTrue("Missing or empty ${darkBranding.path}", darkBranding.isFile && darkBranding.length() > 0L)
    }
}
