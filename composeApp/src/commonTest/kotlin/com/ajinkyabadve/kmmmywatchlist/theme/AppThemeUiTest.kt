package com.ajinkyabadve.kmmmywatchlist.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShapeDefaults
import androidx.compose.material3.Shapes
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class AppThemeUiTest {
    @Test
    fun testStaticLightSchemeIsUsedWhenDynamicColorIsOff() =
        runComposeUiTest {
            var scheme: ColorScheme? = null
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) { scheme = MaterialTheme.colorScheme }
            }
            waitForIdle()
            assertEquals(md_theme_light_primary, scheme?.primary)
            assertEquals(md_theme_light_background, scheme?.background)
        }

    @Test
    fun testStaticDarkSchemeIsUsedWhenDynamicColorIsOff() =
        runComposeUiTest {
            var scheme: ColorScheme? = null
            setContent {
                AppTheme(useDarkTheme = true, dynamicColor = false) { scheme = MaterialTheme.colorScheme }
            }
            waitForIdle()
            assertEquals(md_theme_dark_primary, scheme?.primary)
            assertEquals(md_theme_dark_background, scheme?.background)
        }

    /**
     * The surface-container roles come from the app's green-neutral palette in both themes - left
     * unset, Material3 fills them with its baseline purple (switch tracks, cards, menus).
     */
    @Test
    fun testSurfaceContainersUseTheAppPaletteNotMaterialsBaseline() =
        runComposeUiTest {
            var light: ColorScheme? = null
            var dark: ColorScheme? = null
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) { light = MaterialTheme.colorScheme }
                AppTheme(useDarkTheme = true, dynamicColor = false) { dark = MaterialTheme.colorScheme }
            }
            waitForIdle()
            assertEquals(md_theme_light_surfaceContainer, light?.surfaceContainer)
            assertEquals(md_theme_light_surfaceContainerHighest, light?.surfaceContainerHighest)
            assertEquals(md_theme_dark_surfaceContainer, dark?.surfaceContainer)
            assertEquals(md_theme_dark_surfaceContainerHighest, dark?.surfaceContainerHighest)
        }

    @Test
    fun testDarkFlagIsPublishedForArtworkColors() =
        runComposeUiTest {
            var isDark: Boolean? = null
            setContent {
                AppTheme(useDarkTheme = true, dynamicColor = false) { isDark = LocalIsDarkTheme.current }
            }
            waitForIdle()
            assertEquals(true, isDark)
        }

    @Test
    fun testThemeUsesMaterialExpressiveCornerScale() =
        runComposeUiTest {
            var shapes: Shapes? = null
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) { shapes = MaterialTheme.shapes }
            }
            waitForIdle()
            assertEquals(ShapeDefaults.Medium, shapes?.medium)
            assertEquals(ShapeDefaults.LargeIncreased, shapes?.largeIncreased)
            assertEquals(ShapeDefaults.ExtraExtraLarge, shapes?.extraExtraLarge)
        }
}
