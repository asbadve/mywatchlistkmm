package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The hero's content wash follows the content instead of sitting at a fixed fraction.
 *
 * A fixed fraction cannot serve both hero shapes at once, and the failure is asymmetric: tuned for
 * short movie heroes, a TV hero's status badge ends up above the wash on bare artwork; tuned for
 * tall ones, every movie hero throws away a third of its image. These assert the geometry that
 * removes the choice: full strength at the top of the content, rising over a fixed lead above it.
 */
class HeroScrimStopsTest {
    /**
     * The point of the 2027-01 change. The wash used to *start* at the content's top edge, so the
     * top of the title and a TV hero's status badge sat on almost untouched artwork.
     */
    @Test
    fun testTheWashIsAtFullStrengthByTheTopOfTheContent() {
        CONTENT_TOPS.forEach { contentTop ->
            val stops = HeroScrimStops.forContentTop(contentTop)

            assertTrue(
                stops.fullStrengthAt <= contentTop,
                "content starting at $contentTop sits above full strength (${stops.fullStrengthAt})",
            )
            assertEquals(
                NOMINAL_WASH_ALPHA,
                stops.washAlphaAt(contentTop, NOMINAL_WASH_ALPHA),
                absoluteTolerance = ALPHA_TOLERANCE,
                message = "the wash at the content's top edge (contentTop=$contentTop)",
            )
        }
    }

    /**
     * A short hero would otherwise compress its whole rise into a sliver, which reads as a steep
     * sweep rather than a wash - the movie hero next to the TV one on device, 2026-08-15. A fixed
     * lead gives every hero with room for it the same slope.
     */
    @Test
    fun testEveryHeroWithRoomRisesAtTheSameRate() {
        val short = HeroScrimStops.forContentTop(SHORT_HERO_CONTENT_TOP)
        val medium = HeroScrimStops.forContentTop(MEDIUM_HERO_CONTENT_TOP)

        assertEquals(
            short.fullStrengthAt - short.washStart,
            medium.fullStrengthAt - medium.washStart,
            absoluteTolerance = SPAN_TOLERANCE,
            message = "both hero shapes should rise over the same distance",
        )
    }

    /** Taller content pulls the wash further up the hero, so its topmost element is still covered. */
    @Test
    fun testTallerContentPullsTheWashFurtherUpTheHero() {
        val short = HeroScrimStops.forContentTop(SHORT_HERO_CONTENT_TOP)
        val tall = HeroScrimStops.forContentTop(TALL_HERO_CONTENT_TOP)

        assertTrue(
            tall.washStart < short.washStart,
            "taller content should wash more of the hero (${tall.washStart} vs ${short.washStart})",
        )
    }

    /**
     * The content wash stays out of the separate wash protecting the status bar - as long as the
     * content itself does. Below that point, covering the content wins.
     */
    @Test
    fun testTheWashStaysOutOfTheTopScrimUnlessTheContentIsInIt() {
        CONTENT_TOPS.filter { it >= TOP_SCRIM_END + MIN_SEPARATION }.forEach { contentTop ->
            val stops = HeroScrimStops.forContentTop(contentTop)

            assertTrue(stops.washStart >= TOP_SCRIM_END, "wash start ${stops.washStart} collided with the top wash")
        }
        val grown = HeroScrimStops.forContentTop(ABSURDLY_TALL_CONTENT_TOP)
        assertTrue(grown.fullStrengthAt <= ABSURDLY_TALL_CONTENT_TOP, "content reaching the top must still be washed")
    }

    /**
     * Gradient stops have to be strictly increasing, so a hero reporting content taller than itself
     * - a transient during layout - must not produce a brush that throws.
     */
    @Test
    fun testDegenerateMeasurementsStillProduceIncreasingStops() {
        listOf(-1f, 0f, 0.5f, 1f, 2f).forEach { contentTop ->
            val stops = HeroScrimStops.forContentTop(contentTop)

            assertTrue(stops.washStart >= 0f, "wash start fell above the hero for contentTop=$contentTop")
            assertTrue(
                stops.washStart < stops.fullStrengthAt,
                "stops collapsed for contentTop=$contentTop (${stops.washStart}, ${stops.fullStrengthAt})",
            )
            assertTrue(stops.fullStrengthAt < 1f, "the final stop must stay above fullStrengthAt for contentTop=$contentTop")
        }
    }

    /** The curve the brush samples: nothing above the wash, nominal at full strength, opaque at the bottom. */
    @Test
    fun testTheWashCurveRunsFromClearToOpaque() {
        val stops = HeroScrimStops.forContentTop(MEDIUM_HERO_CONTENT_TOP)

        assertEquals(0f, stops.washAlphaAt(stops.washStart, NOMINAL_WASH_ALPHA))
        assertEquals(0f, stops.washAlphaAt(0f, NOMINAL_WASH_ALPHA))
        assertEquals(1f, stops.washAlphaAt(1f, NOMINAL_WASH_ALPHA), absoluteTolerance = ALPHA_TOLERANCE)
        val samples = (0..SAMPLES).map { stops.washAlphaAt(it / SAMPLES.toFloat(), NOMINAL_WASH_ALPHA) }
        assertTrue(samples.zipWithNext().all { (above, below) -> below >= above }, "the wash must only get stronger downwards")
    }

    /** Before measurement the wash covers the tall case, so no hero opens with an unreadable title. */
    @Test
    fun testTheUnmeasuredDefaultCoversTallContent() {
        assertTrue(
            HeroScrimStops.unmeasured().fullStrengthAt <= TALL_HERO_CONTENT_TOP,
            "the pre-measurement wash must already be at full strength where the tallest hero's content starts",
        )
    }

    private companion object {
        /** Roughly where a movie hero's content begins - title, facts, one button. */
        const val SHORT_HERO_CONTENT_TOP = 0.70f

        /** Taller than the short hero but still with room for the full lead above its content. */
        const val MEDIUM_HERO_CONTENT_TOP = 0.55f

        /** Roughly where `Reacher`'s content begins, measured on device 2026-08-15. */
        const val TALL_HERO_CONTENT_TOP = 0.50f

        /** A hero grown to fit its content (issue #36): the content starts near the very top. */
        const val ABSURDLY_TALL_CONTENT_TOP = 0.05f

        /** Every content position from a hero grown to fit (near 0) to a one-line title (near 1). */
        val CONTENT_TOPS = (1..19).map { it * 0.05f }

        /** Any strength works for the geometry; a dark-theme-like one keeps the numbers familiar. */
        const val NOMINAL_WASH_ALPHA = 0.45f

        /** Rounding slack when comparing two spans or two alphas. */
        const val SPAN_TOLERANCE = 0.001f
        const val ALPHA_TOLERANCE = 0.001f

        const val SAMPLES = 100

        /**
         * Where the status bar wash has finished, and the stops' minimum gap. Restated rather than
         * imported: these are the boundaries under test, so importing them would move with them.
         */
        const val TOP_SCRIM_END = 0.28f
        const val MIN_SEPARATION = 0.02f
    }
}
