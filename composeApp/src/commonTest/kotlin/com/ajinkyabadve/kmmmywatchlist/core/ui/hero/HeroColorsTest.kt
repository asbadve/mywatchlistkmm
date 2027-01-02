package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_dark_background
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_dark_onSurface
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_dark_primary
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_dark_surface
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_light_background
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_light_onSurface
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_light_primary
import com.ajinkyabadve.kmmmywatchlist.theme.md_theme_light_surface
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The numeric guard on the light-theme hero.
 *
 * Every foreground in the hero used to be a hardcoded white drawn over a gradient whose lower half
 * resolves to the page background. In dark theme that background is near-black and the text reads;
 * in light theme it is near-white, so the facts row, trailer button, network line and provider chips
 * were white-on-white. Asserting contrast is the only way to see that - node-existence assertions
 * pass happily on invisible text.
 */
class HeroColorsTest {
    /**
     * The bug itself, stated as a number. The bottom of the scrim *is* the page background, so a
     * foreground that does not contrast with the background is a foreground that vanishes there.
     */
    @Test
    fun testForegroundContrastsWithTheBackgroundTheScrimFadesInto() {
        val light = HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true)
        val dark = HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true)

        assertTrue(
            contrastRatio(light.onHero, md_theme_light_background) >= HeroContrastConstant.AA_NORMAL_TEXT,
            "Light hero foreground must survive the scrim's fade to the page background",
        )
        assertTrue(
            contrastRatio(dark.onHero, md_theme_dark_background) >= HeroContrastConstant.AA_NORMAL_TEXT,
            "Dark hero foreground must survive the scrim's fade to the page background",
        )
    }

    /**
     * The content band sits over artwork this app does not control, so the guarantee has to hold for
     * the extremes of it. Large-text AA rather than normal-text AA is the honest bar here: a
     * translucent scrim over an arbitrary image cannot promise 4.5:1 without hiding the image
     * entirely, and dark theme has always sat around 3.4:1 against a white frame.
     */
    @Test
    fun testForegroundContrastsWithTheContentBandOverAnyBackdrop() {
        listOf(
            HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true),
            HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true),
        ).forEach { colors ->
            listOf(Color.Black, Color.White).forEach { backdrop ->
                val band = scrimOver(colors.scrim, colors.contentWashAlpha, backdrop)
                assertTrue(
                    contrastRatio(colors.onHero, band) >= HeroContrastConstant.AA_LARGE_TEXT,
                    "Hero foreground unreadable on the content band over a $backdrop backdrop",
                )
            }
        }
    }

    /**
     * The test above checks the band at [HeroColors.contentWashAlpha], but says nothing about where
     * the hero's content actually sits on the gradient. Until 2027-01 the wash only *started* at the
     * content's top edge, so the top of the title - and a TV hero's status badge - sat on almost
     * untouched artwork: about 1:1 over a bright frame, which this test would have caught.
     *
     * For every content position, every point from the content's top edge to the bottom of the hero
     * must hold large-text AA over a black and a white backdrop, in both themes - checked on the
     * colours [heroScrimColorStops] actually draws, including the lower half's fade to the page
     * background.
     */
    @Test
    fun testTheContentIsReadableFromItsTopEdgeDownOverAnyBackdrop() {
        listOf(
            HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true) to md_theme_light_background,
            HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true) to md_theme_dark_background,
        ).forEach { (colors, pageBackground) ->
            CONTENT_TOPS.forEach { contentTop ->
                val colorStops = heroScrimColorStops(HeroScrimStops.forContentTop(contentTop), colors, pageBackground)
                (0..SAMPLES)
                    .map { contentTop + (1f - contentTop) * it / SAMPLES }
                    .forEach { position ->
                        val wash = gradientColorAt(colorStops, position)
                        listOf(Color.Black, Color.White).forEach { backdrop ->
                            val ratio = contrastRatio(colors.onHero, wash.compositeOver(backdrop))
                            assertTrue(
                                ratio >= HeroContrastConstant.AA_LARGE_TEXT,
                                "contrast $ratio at $position (content from $contentTop, wash $wash) over a $backdrop backdrop",
                            )
                        }
                    }
            }
        }
    }

    /**
     * Dark theme drops a black shadow under its white title - dark enough at full opacity for the
     * letters to read off it alone. Light theme has none: a shadow under near-black text reads as
     * a smudge, and the wash carries the contrast there.
     */
    @Test
    fun testOnlyTheDarkTitleHasAShadowAndItContrastsWithTheTitle() {
        val dark = HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true)
        val light = HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true)

        val shadow = assertNotNull(dark.titleShadow, "dark theme's title has no shadow")
        assertTrue(shadow.alpha > 0f, "a transparent shadow does nothing")
        val ratio = contrastRatio(dark.onHero, shadow.copy(alpha = 1f))
        assertTrue(ratio >= HeroContrastConstant.AA_NORMAL_TEXT, "title on its own shadow: $ratio")
        assertNull(light.titleShadow, "light theme's title should have no shadow")
    }

    /**
     * The "still running" badge is the one hero colour that is neither foreground nor scrim. Its
     * dark-theme mint is far too pale for a white veil, so light theme takes the palette's own
     * green instead - and that substitution is only worth anything if it actually reads.
     */
    @Test
    fun testOngoingBadgeReadsOnTheContentBandInBothThemes() {
        listOf(
            HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true),
            HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true),
        ).forEach { colors ->
            val band = scrimOver(colors.scrim, colors.contentWashAlpha, Color.Black)
            assertTrue(
                contrastRatio(colors.ongoing, band) >= HeroContrastConstant.AA_LARGE_TEXT,
                "Ongoing badge unreadable on the content band",
            )
        }
    }

    /**
     * Chips and buttons are outlined rather than filled, so the outline is the whole affordance -
     * and it is the part that does not survive being mirrored. A white edge at 16% reads as a lit
     * rim on a black scrim; near-black at 16% on a white veil is nothing at all, which is how the
     * provider chips and the trailer button came to look like empty space in light theme.
     */
    @Test
    fun testLightThemeOutlinesAreStrongerThanTheirDarkCounterparts() {
        val light = HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true)
        val dark = HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true)

        assertTrue(light.chipOutline.alpha > dark.chipOutline.alpha, "Light chip outline must not mirror the dark one")
        assertTrue(light.buttonOutline.alpha > dark.buttonOutline.alpha, "Light button outline must not mirror the dark one")
    }

    /**
     * Dark theme was never broken, so this change must not have moved it. Pins the exact values the
     * hero shipped with rather than a property, because "unchanged" is the whole claim.
     */
    @Test
    fun testDarkThemeKeepsItsOriginalScrimAndForeground() {
        val dark = HeroColors.forTheme(isDark = true, colorScheme = DARK_SCHEME, hasSystemStatusBar = true)

        assertEquals(Color.Black, dark.scrim)
        assertEquals(Color.White, dark.onHero)
        assertEquals(Color(ORIGINAL_ONGOING_GREEN), dark.ongoing)
        assertEquals(ORIGINAL_TOP_SCRIM_ALPHA, dark.topScrimAlpha)
        assertEquals(ORIGINAL_MID_SCRIM_ALPHA, dark.contentWashAlpha)
    }

    /** Light theme must not silently fall back to the dark tokens. */
    @Test
    fun testLightThemeTakesItsColoursFromTheScheme() {
        val light = HeroColors.forTheme(isDark = false, colorScheme = LIGHT_SCHEME, hasSystemStatusBar = true)

        assertEquals(md_theme_light_surface, light.scrim)
        assertEquals(md_theme_light_onSurface, light.onHero)
        assertEquals(md_theme_light_primary, light.ongoing)
        assertEquals(md_theme_light_onSurface.value, light.chipOutline.copy(alpha = 1f).value)
        assertTrue(light.contentWashAlpha > ORIGINAL_MID_SCRIM_ALPHA, "A light veil needs more opacity than a dark scrim")
    }

    /**
     * The top wash exists only to keep the *system* status bar icons legible, which is Android's
     * problem alone - iOS adapts its own icons to what is behind them, and desktop and web have no
     * status bar over the window. Everywhere else it would just be dimming the top of the artwork
     * for nothing, so it goes to zero without disturbing the rest of the gradient.
     */
    @Test
    fun testTheTopWashIsDroppedWhereThereIsNoSystemStatusBar() {
        listOf(true, false).forEach { isDark ->
            val scheme = if (isDark) DARK_SCHEME else LIGHT_SCHEME
            val withBar = HeroColors.forTheme(isDark = isDark, colorScheme = scheme, hasSystemStatusBar = true)
            val withoutBar = HeroColors.forTheme(isDark = isDark, colorScheme = scheme, hasSystemStatusBar = false)

            assertTrue(withBar.topScrimAlpha > 0f, "the top wash should exist where the app owns the status bar")
            assertEquals(0f, withoutBar.topScrimAlpha, "the top wash should be dropped where it protects nothing")

            // Only the top stop is platform-dependent; the bands that carry app content are not.
            assertEquals(withBar.contentWashAlpha, withoutBar.contentWashAlpha)
            assertEquals(withBar.onHero, withoutBar.onHero)
        }
    }

    private companion object {
        val LIGHT_SCHEME =
            lightColorScheme(
                background = md_theme_light_background,
                surface = md_theme_light_surface,
                onSurface = md_theme_light_onSurface,
                primary = md_theme_light_primary,
            )
        val DARK_SCHEME =
            darkColorScheme(
                background = md_theme_dark_background,
                surface = md_theme_dark_surface,
                onSurface = md_theme_dark_onSurface,
                primary = md_theme_dark_primary,
            )

        // Deliberately restated rather than imported: these are the pre-change values this test
        // exists to prove were not disturbed, and importing the constant under test would pass on
        // any edit to it.
        const val ORIGINAL_ONGOING_GREEN = 0xFF6FE0A0
        const val ORIGINAL_TOP_SCRIM_ALPHA = 0.55f
        const val ORIGINAL_MID_SCRIM_ALPHA = 0.45f

        /** Every content position from a hero grown to fit (near 0) to a one-line title (near 1). */
        val CONTENT_TOPS = (1..19).map { it * 0.05f }

        /** Points checked between the content's top edge and the bottom of the hero. */
        const val SAMPLES = 50
    }
}
