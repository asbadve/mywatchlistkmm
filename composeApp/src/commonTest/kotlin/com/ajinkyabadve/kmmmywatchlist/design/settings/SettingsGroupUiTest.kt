package com.ajinkyabadve.kmmmywatchlist.design.settings

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SettingsGroupUiTest {
    /** The title is announced as a heading, and every row in the list is drawn and clickable. */
    @Test
    fun testGroupShowsItsTitleAsAHeadingAndEveryRow() =
        runComposeUiTest {
            var clicked = ""
            setContent {
                SettingsGroup(
                    title = TITLE,
                    rows =
                        listOf(
                            { shapes -> SettingsRow(label = FIRST, onClick = { clicked = FIRST }, shapes = shapes) },
                            { shapes -> SettingsSwitchRow(label = SECOND, checked = false, onCheckedChange = {}, shapes = shapes) },
                        ),
                )
            }

            onNode(hasText(TITLE) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertIsDisplayed()
            onNodeWithText(SECOND).assertIsDisplayed()
            onNodeWithText(FIRST).performClick()

            assertEquals(FIRST, clicked)
        }

    /** A group whose rows are all hidden (e.g. platform-only rows) leaves no orphaned title behind. */
    @Test
    fun testGroupWithNoRowsDrawsNothing() =
        runComposeUiTest {
            setContent { SettingsGroup(title = TITLE, rows = emptyList()) }

            onNodeWithText(TITLE).assertDoesNotExist()
        }

    private companion object {
        const val TITLE = "Notifications"
        const val FIRST = "Region"
        const val SECOND = "Restricted Mode"
    }
}
