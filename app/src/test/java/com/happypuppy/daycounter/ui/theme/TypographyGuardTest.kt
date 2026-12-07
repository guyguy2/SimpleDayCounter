package com.happypuppy.daycounter.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TypographyGuardTest {

    private val testInterFamily: FontFamily = FontFamily.SansSerif
    private val appTypography = createAppTypography(testInterFamily)

    private val displaySlots: List<Pair<String, TextStyle>> = listOf(
        "displayLarge" to appTypography.displayLarge,
        "displayMedium" to appTypography.displayMedium,
        "displaySmall" to appTypography.displaySmall,
        "headlineLarge" to appTypography.headlineLarge,
        "headlineMedium" to appTypography.headlineMedium,
        "headlineSmall" to appTypography.headlineSmall,
        "titleLarge" to appTypography.titleLarge,
    )

    private val bodyAndLabelSlots: List<Pair<String, TextStyle>> = listOf(
        "titleMedium" to appTypography.titleMedium,
        "titleSmall" to appTypography.titleSmall,
        "bodyLarge" to appTypography.bodyLarge,
        "bodyMedium" to appTypography.bodyMedium,
        "bodySmall" to appTypography.bodySmall,
        "labelLarge" to appTypography.labelLarge,
        "labelMedium" to appTypography.labelMedium,
        "labelSmall" to appTypography.labelSmall,
    )

    @Test
    fun interVariableFontAssetExistsInComposeResources() {
        val fontFile = File("../shared/src/commonMain/composeResources/font/inter_variable.ttf")
        assertTrue("Missing or empty ${fontFile.absolutePath}", fontFile.isFile && fontFile.length() > 0L)
    }

    @Test
    fun all15Slots_useInterFontFamily() {
        (displaySlots + bodyAndLabelSlots).forEach { (name, style) ->
            assertEquals("$name should use provided Inter font family", testInterFamily, style.fontFamily)
            assertNotEquals("$name must not fall back to FontFamily.Default", FontFamily.Default, style.fontFamily)
        }
    }

    @Test
    fun all15Slots_doNotHardcodeColor() {
        (displaySlots + bodyAndLabelSlots).forEach { (name, style) ->
            assertEquals(
                "$name must leave color as Color.Unspecified so LocalContentColor works",
                Color.Unspecified,
                style.color,
            )
        }
    }

    @Test
    fun all15Slots_defineSafeLineHeightAndDarkModeReadableWeights() {
        displaySlots.forEach { (name, style) ->
            assertTrue("$name must define explicit sp lineHeight", style.lineHeight.isSp)
            assertTrue(
                "$name lineHeight (${style.lineHeight}) should be >= 1.12x fontSize (${style.fontSize})",
                style.lineHeight.value >= style.fontSize.value * 1.12f,
            )
        }
        bodyAndLabelSlots.forEach { (name, style) ->
            assertTrue("$name must define explicit sp lineHeight", style.lineHeight.isSp)
            assertTrue(
                "$name lineHeight (${style.lineHeight}) should be >= 1.20x fontSize (${style.fontSize})",
                style.lineHeight.value >= style.fontSize.value * 1.20f,
            )
            val weight = style.fontWeight?.weight ?: FontWeight.Normal.weight
            assertTrue("$name weight ($weight) must be >= 400 for dark-mode legibility", weight >= 400)
        }
    }

    @Test
    fun numericHelpers_applyExpectedOpenTypeFeatures() {
        assertEquals("tnum", appTypography.headlineMedium.tabular().fontFeatureSettings)
        assertEquals("tnum, cv05, zero", appTypography.titleMedium.disambiguated().fontFeatureSettings)
    }
}
