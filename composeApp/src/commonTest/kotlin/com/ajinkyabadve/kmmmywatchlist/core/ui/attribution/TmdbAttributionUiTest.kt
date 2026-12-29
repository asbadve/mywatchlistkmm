package com.ajinkyabadve.kmmmywatchlist.core.ui.attribution

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class TmdbAttributionUiTest {
    /** TMDB's logo and its required notice, word for word as the API Terms give it. */
    @Test
    fun testShowsTheTmdbLogoAndTheRequiredNotice() =
        runComposeUiTest {
            setContent { TmdbAttribution() }

            onNodeWithContentDescription(LOGO_CONTENT_DESCRIPTION).assertIsDisplayed()
            onNodeWithText(NOTICE).assertIsDisplayed()
        }

    /**
     * The logo renders at its small fixed height with TMDB's own proportions - a broken or
     * distorted conversion of the official SVG would change its width.
     */
    @Test
    fun testLogoKeepsTmdbsProportionsAtItsSmallHeight() =
        runComposeUiTest {
            setContent { TmdbAttribution() }

            val logo = onNodeWithContentDescription(LOGO_CONTENT_DESCRIPTION)
            logo.assertHeightIsEqualTo(LOGO_HEIGHT_DP.dp).assertWidthIsAtLeast(1.dp)
            val bounds = logo.getBoundsInRoot()
            assertEquals(LOGO_ASPECT_RATIO, bounds.width / bounds.height, LOGO_ASPECT_TOLERANCE)
        }

    private companion object {
        // Values of Res.string.tmdb_logo_content_description and Res.string.tmdb_attribution_notice
        // (the notice is TMDB's API Terms of Use, Paragraph 3, with "application" filled in).
        const val LOGO_CONTENT_DESCRIPTION = "TMDB logo"
        const val NOTICE =
            "This application uses TMDB and the TMDB APIs but is not endorsed, certified, or otherwise approved by TMDB."
        const val LOGO_HEIGHT_DP = 16

        // The official blue_short.svg viewBox: 273.42 x 35.52.
        const val LOGO_ASPECT_RATIO = 273.42f / 35.52f
        const val LOGO_ASPECT_TOLERANCE = 0.1f
    }
}
