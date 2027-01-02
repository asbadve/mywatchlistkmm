package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import com.ajinkyabadve.kmmmywatchlist.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The hero title has a drop shadow in dark theme and none in light. A shadow is invisible to text and node
 * assertions, so these read the style the title was actually laid out with.
 */
@OptIn(ExperimentalTestApi::class)
class HeroTitleUiTest {
    @Test
    fun testTheDarkTitleIsDrawnWithADropShadowAndTheLightOneWithout() {
        listOf(true, false).forEach { isDark ->
            runComposeUiTest {
                var expected: HeroColors? = null
                setContent {
                    AppTheme(useDarkTheme = isDark, dynamicColor = false) {
                        val colors = heroColors()
                        expected = colors
                        HeroTitle(title = TITLE, colors = colors)
                    }
                }

                val style = onNodeWithText(TITLE).textLayout().layoutInput.style
                assertEquals(expected?.onHero, style.color, "isDark=$isDark")
                if (isDark) {
                    val shadow = assertNotNull(style.shadow, "the dark title has no shadow")
                    assertEquals(expected?.titleShadow, shadow.color)
                    assertTrue(shadow.offset.y > 0f, "the shadow should fall below the letters")
                } else {
                    assertNull(style.shadow, "the light title should have no shadow")
                }
            }
        }
    }

    private companion object {
        const val TITLE = "A Film"
    }
}

/** The layout the node's text was drawn with - style included, which no text assertion exposes. */
internal fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val results = mutableListOf<TextLayoutResult>()
    performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
    return results.single()
}
