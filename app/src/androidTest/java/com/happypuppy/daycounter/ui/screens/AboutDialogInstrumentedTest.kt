package com.happypuppy.daycounter.ui.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.daycounter.ui.theme.SimpleDayCounterTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AboutDialogInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun aboutDialogDisplaysHappyPuppyLogoAndBrandText() {
        var dismissed = false

        rule.setContent {
            SimpleDayCounterTheme(darkTheme = false) {
                AboutDialog(onDismiss = { dismissed = true })
            }
        }

        val logoNode = rule.onNodeWithTag(ABOUT_STUDIO_LOGO_TAG)
        logoNode.assertIsDisplayed()
        val logoSize = logoNode.fetchSemanticsNode().size
        assertTrue("logo must have positive rendered width", logoSize.width > 0)
        assertTrue("logo must have positive rendered height", logoSize.height > 0)

        rule.onNodeWithText("Happy Puppy Apps").assertIsDisplayed()
        rule.onNodeWithText("About Simple Day Counter").assertIsDisplayed()

        rule.onNodeWithText("OK").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun aboutDialogDisplaysLogoAndBrandTextInDarkModeAtMaxFontScale() {
        rule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 2f)) {
                SimpleDayCounterTheme(darkTheme = true) {
                    AboutDialog(onDismiss = {})
                }
            }
        }

        val logoNode = rule.onNodeWithTag(ABOUT_STUDIO_LOGO_TAG)
        logoNode.assertIsDisplayed()
        val logoSize = logoNode.fetchSemanticsNode().size
        assertTrue("logo must retain positive width at 2.0x font scale", logoSize.width > 0)
        assertTrue("logo must retain positive height at 2.0x font scale", logoSize.height > 0)

        val brandNode = rule.onNodeWithText("Happy Puppy Apps")
        brandNode.assertIsDisplayed()
        val layouts = mutableListOf<TextLayoutResult>()
        brandNode.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val brandLayout = layouts.single()
        assertFalse("brand text must not overflow height at 2.0x font scale", brandLayout.didOverflowHeight)
        assertTrue(
            "brand text must not ellipsize at 2.0x font scale",
            (0 until brandLayout.lineCount).none { brandLayout.isLineEllipsized(it) }
        )

        rule.onNodeWithText("About Simple Day Counter").assertIsDisplayed()
        rule.onNodeWithText("OK").assertIsDisplayed()
    }
}
