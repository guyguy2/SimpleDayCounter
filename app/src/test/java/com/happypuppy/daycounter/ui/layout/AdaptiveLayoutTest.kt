package com.happypuppy.daycounter.ui.layout

import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.happypuppy.daycounter.ui.screens.topBarTitleSizeBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for Wave 6 adaptive layout breakpoint mapping (UX-4) and large-font / AX3 rules.
 */
class AdaptiveLayoutTest {

    @Test
    fun `compact portrait uses single column list with swipe and bottom sheet`() {
        for (width in listOf(320, 360, 412, 599)) {
            val spec = adaptiveLayoutSpecFor(WindowSizeClass(width, 800))
            assertFalse("width=$width should use LazyColumn", spec.useGrid)
            assertTrue("width=$width should keep swipe enabled", spec.enableSwipeToDelete)
            assertFalse("width=$width portrait should use ModalBottomSheet", spec.useDialogForEventForm)
            assertFalse("width=$width compact does not use single-column grid", spec.useSingleColumnGrid)
        }
    }

    @Test
    fun `compact width with short height uses list with swipe and dialog for event form`() {
        val spec = adaptiveLayoutSpecFor(WindowSizeClass(540, 360))
        assertFalse(spec.useGrid)
        assertTrue(spec.enableSwipeToDelete)
        assertTrue(spec.useDialogForEventForm)
        assertFalse(spec.useSingleColumnGrid)
    }

    @Test
    fun `medium width uses centered grid, disables swipe, and uses event form dialog`() {
        for ((width, height) in listOf(600 to 800, 640 to 360, 720 to 900, 839 to 600)) {
            val spec = adaptiveLayoutSpecFor(WindowSizeClass(width, height))
            assertEquals(
                AdaptiveLayoutSpec(
                    useGrid = true,
                    enableSwipeToDelete = false,
                    useDialogForEventForm = true,
                    useSingleColumnGrid = false
                ),
                spec
            )
        }
    }

    @Test
    fun `expanded width uses centered grid, disables swipe, and uses event form dialog`() {
        for ((width, height) in listOf(840 to 900, 1024 to 768, 1200 to 800)) {
            val spec = adaptiveLayoutSpecFor(WindowSizeClass(width, height))
            assertTrue("width=$width should use grid", spec.useGrid)
            assertFalse("width=$width should disable swipe", spec.enableSwipeToDelete)
            assertTrue("width=$width should use dialog", spec.useDialogForEventForm)
            assertFalse("width=$width at 1.0x should allow multi-column grid", spec.useSingleColumnGrid)
        }
    }

    @Test
    fun `large font scale switches wide windows to single column grid while keeping swipe off`() {
        val belowThreshold = adaptiveLayoutSpecFor(WindowSizeClass(1024, 1366), fontScale = 1.49f)
        assertFalse("1.49x should remain multi-column", belowThreshold.useSingleColumnGrid)

        for (scale in listOf(LARGE_FONT_LAYOUT_SCALE, 2.0f, 3.1f)) {
            val spec = adaptiveLayoutSpecFor(WindowSizeClass(1024, 1366), fontScale = scale)
            assertTrue("scale=$scale should keep grid container", spec.useGrid)
            assertTrue("scale=$scale should collapse grid to 1 column", spec.useSingleColumnGrid)
            assertFalse("scale=$scale should keep swipe disabled on wide windows", spec.enableSwipeToDelete)
            assertTrue("scale=$scale should keep dialog form on wide windows", spec.useDialogForEventForm)
        }
    }

    @Test
    fun `list bottom fab clearance scales at large font sizes and caps safely`() {
        assertEquals(88.dp, listBottomFabClearanceDp(1.0f))
        assertEquals(88.dp, listBottomFabClearanceDp(1.49f))
        assertEquals(132.dp, listBottomFabClearanceDp(1.5f))
        assertEquals(176.dp, listBottomFabClearanceDp(2.0f))
        assertEquals(200.dp, listBottomFabClearanceDp(3.1f))
    }

    @Test
    fun `top bar title bounds keep visual dp size legible and capped at AX3`() {
        val normal = topBarTitleSizeBounds(baseFontSizeSp = 22f, fontScale = 1.0f)
        assertEquals(14f, normal.minFontSizeSp * 1.0f, 0.01f)
        assertEquals(22f, normal.maxFontSizeSp * 1.0f, 0.01f)

        for (scale in listOf(2.0f, 3.1f)) {
            val bounds = topBarTitleSizeBounds(baseFontSizeSp = 22f, fontScale = scale)
            assertEquals("scale=$scale min visual size", 14f, bounds.minFontSizeSp * scale, 0.05f)
            assertEquals("scale=$scale max visual size", 28f, bounds.maxFontSizeSp * scale, 0.05f)
            assertTrue("scale=$scale min <= max", bounds.minFontSizeSp <= bounds.maxFontSizeSp)
            assertTrue("scale=$scale step > 0", bounds.stepSizeSp > 0f)
        }
    }
}
