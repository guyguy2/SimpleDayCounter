package com.happypuppy.daycounter.util

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.happypuppy.daycounter.resources.Res
import com.happypuppy.daycounter.resources.event_card_days_left
import com.happypuppy.daycounter.resources.event_card_today
import com.happypuppy.daycounter.ui.screens.EventError
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UiTextInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun resolvesDynamicStringResourceAndPlural() = runBlocking {
        assertEquals("as typed", UiText.DynamicString("as typed").resolve())
        assertEquals("Today!", UiText.StringResource(Res.string.event_card_today).resolve())
        assertEquals("day left", UiText.PluralResource(Res.plurals.event_card_days_left, 1).resolve())
        assertEquals("days left", UiText.PluralResource(Res.plurals.event_card_days_left, 2).resolve())
    }

    @Test
    fun resolvesInCompositionAndShowsTheTypedErrorText() {
        rule.setContent { Text(EventError.SaveFailed.message.asString()) }

        rule.onNodeWithText("Failed to save event").assertIsDisplayed()
    }
}
