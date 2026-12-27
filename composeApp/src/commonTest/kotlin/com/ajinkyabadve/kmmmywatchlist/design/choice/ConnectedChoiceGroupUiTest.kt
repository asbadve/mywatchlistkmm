package com.ajinkyabadve.kmmmywatchlist.design.choice

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class ConnectedChoiceGroupUiTest {
    @Test
    fun testRendersEveryOption() =
        runComposeUiTest {
            setContent { ConnectedChoiceGroup(selectedIndex = 0, options = OPTIONS, onSelect = {}) }

            OPTIONS.forEach { label -> onNodeWithText(label).assertExists() }
        }

    /** The selection is real checked state (what TalkBack/VoiceOver announce), not just a color. */
    @Test
    fun testOnlyTheSelectedOptionIsChecked() =
        runComposeUiTest {
            setContent { ConnectedChoiceGroup(selectedIndex = 1, options = OPTIONS, onSelect = {}) }

            onNodeWithText(OPTIONS[1]).assertIsOn()
            onNodeWithText(OPTIONS[0]).assertIsOff()
            onNodeWithText(OPTIONS[2]).assertIsOff()
        }

    @Test
    fun testTappingAnOptionReportsItsIndex() =
        runComposeUiTest {
            var selected: Int? = null
            setContent { ConnectedChoiceGroup(selectedIndex = 0, options = OPTIONS, onSelect = { selected = it }) }

            onNodeWithText(OPTIONS[2]).performClick()

            assertEquals(2, selected)
        }

    @Test
    fun testLoadingStateIgnoresTapsAndShowsNoSelection() =
        runComposeUiTest {
            var selected: Int? = null
            setContent {
                ConnectedChoiceGroup(selectedIndex = 0, options = OPTIONS, onSelect = { selected = it }, isLoadingState = true)
            }

            onNodeWithText(OPTIONS[0]).assertIsOff()
            onNodeWithText(OPTIONS[2]).performClick()

            assertNull(selected)
        }

    private companion object {
        val OPTIONS = listOf("All", "Movies", "TV shows", "People")
    }
}
