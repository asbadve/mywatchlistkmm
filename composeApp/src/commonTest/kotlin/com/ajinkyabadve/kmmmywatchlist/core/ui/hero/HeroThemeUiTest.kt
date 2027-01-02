package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ajinkyabadve.kmmmywatchlist.theme.AppTheme
import com.ajinkyabadve.kmmmywatchlist.theme.LocalDynamicColor
import com.ajinkyabadve.kmmmywatchlist.theme.LocalIsDarkTheme
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_dark_background
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_light_background
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The movie and TV heroes are dark in every theme: light theme's 80% white veil fogged the
 * artwork. Only what is inside [HeroTheme] goes dark; the page around it keeps the app's theme.
 */
@OptIn(ExperimentalTestApi::class)
class HeroThemeUiTest {
    @Test
    fun testTheHeroIsDarkInsideALightThemeAndThePageStaysLight() =
        runComposeUiTest {
            var pageIsDark: Boolean? = null
            var pageBackground: Color? = null
            var heroIsDark: Boolean? = null
            var heroBackground: Color? = null
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) {
                    pageIsDark = LocalIsDarkTheme.current
                    pageBackground = MaterialTheme.colorScheme.background
                    HeroTheme {
                        heroIsDark = LocalIsDarkTheme.current
                        heroBackground = MaterialTheme.colorScheme.background
                    }
                }
            }

            runOnIdle {
                assertEquals(false, pageIsDark)
                assertEquals(md_theme_light_background, pageBackground)
                assertEquals(true, heroIsDark)
                assertEquals(md_theme_dark_background, heroBackground)
            }
        }

    /** The nested theme must not quietly drop the user's "Use wallpaper colours" choice. */
    @Test
    fun testTheHeroKeepsTheWallpaperColourSetting() =
        runComposeUiTest {
            var heroDynamicColor: Boolean? = null
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = true) {
                    HeroTheme { heroDynamicColor = LocalDynamicColor.current }
                }
            }

            runOnIdle { assertEquals(true, heroDynamicColor) }
        }

    /** The back button drawn over the hero from outside it takes the dark hero's colours in light theme. */
    @Test
    fun testDarkHeroColoursIgnoreALightTheme() =
        runComposeUiTest {
            var colors: HeroColors? = null
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) { colors = darkHeroColors() }
            }

            runOnIdle {
                assertEquals(Color.White, colors?.onHero)
                assertEquals(Color.Black, colors?.scrim)
                assertTrue(colors?.titleShadow != null, "the dark hero's title carries a shadow")
            }
        }
}
