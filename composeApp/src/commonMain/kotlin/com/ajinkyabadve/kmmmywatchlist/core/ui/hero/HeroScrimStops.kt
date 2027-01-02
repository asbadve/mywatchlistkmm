package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.runtime.Immutable

private object HeroScrimStopConstant {
    /**
     * The wash never begins above this, so it cannot collide with the top wash - unless the content
     * itself reaches that high (a hero grown to fit its content, issue #36), where covering the
     * content wins.
     */
    const val EARLIEST_WASH_START = 0.28f

    /**
     * How far above the content the wash starts rising, as a fraction of hero height.
     *
     * The wash is at full strength by the top of the content, so it needs room above to rise in.
     * A fixed distance also gives every hero the same slope: the old "at least half the hero"
     * floor existed for this, because a wash spread over a fraction of a short hero reads as a
     * steep sweep rather than a wash. 0.20 is about the old short-movie ramp (0.50 -> 0.75).
     */
    const val WASH_LEAD = 0.20f

    /**
     * Where the content is assumed to start until it has been measured.
     *
     * Matches the tallest heroes rather than the average: guessing low costs a frame of slightly
     * over-washed artwork, guessing high costs a frame of unreadable title.
     */
    const val UNMEASURED_CONTENT_TOP = 0.50f

    /** Stops have to be strictly increasing, so a degenerate measurement still separates them. */
    const val MIN_SEPARATION = 0.02f
}

/**
 * Where the hero's content wash begins and where it reaches full strength, as fractions of hero
 * height.
 */
@Immutable
internal data class HeroScrimStops(
    /** Where the artwork stops being untouched - [WASH_LEAD][HeroScrimStopConstant.WASH_LEAD] above the content. */
    val washStart: Float,
    /** Where the wash reaches its nominal strength - the top of the content - and from where it carries on to opaque. */
    val fullStrengthAt: Float,
) {
    /**
     * How opaque the content wash is at [fraction] of hero height (0 top, 1 bottom), for a nominal
     * strength of [contentWashAlpha]: nothing above [washStart], easing up to [contentWashAlpha] at
     * [fullStrengthAt], then on to fully opaque at the bottom. Leaves out the separate top wash.
     *
     * The one definition of the curve: [heroScrimBrush] samples it, and the contrast tests read it
     * at the content's own position - which is how the title's top edge got a guarantee.
     */
    fun washAlphaAt(
        fraction: Float,
        contentWashAlpha: Float,
    ): Float =
        when {
            fraction <= washStart -> 0f
            fraction <= fullStrengthAt ->
                smoothStep((fraction - washStart) / (fullStrengthAt - washStart)) * contentWashAlpha
            else -> lerp(contentWashAlpha, 1f, smoothStep((fraction - fullStrengthAt) / (1f - fullStrengthAt)))
        }

    companion object {
        /**
         * Places the wash against the content that actually has to sit on it.
         *
         * A fixed fraction cannot serve both hero shapes. A movie hero is a title, a facts row and
         * one button, and its content starts around 70% down; a TV hero with a status badge,
         * provider chips and a watch button starts nearer 50%. Tuned for the short one, the badge
         * on a tall hero ends up on bare artwork (`Reacher` on device, 2026-08-15); tuned for the
         * tall one, every short hero throws away a third of its image for nothing.
         *
         * So the caller measures its content and the wash follows it, reaching full strength at the
         * top of the content and rising over [WASH_LEAD][HeroScrimStopConstant.WASH_LEAD] above.
         * Until 2027-01 the wash only *started* at the content's top, which left the top of the
         * title - and a TV hero's status badge - on almost untouched artwork: about 1:1 contrast
         * over a bright frame (checked 2027-01-02).
         *
         * [contentTopFraction] is 0 at the top of the hero and 1 at its bottom. Pure so the
         * geometry can be asserted without a device.
         */
        fun forContentTop(contentTopFraction: Float): HeroScrimStops {
            val fullStrengthAt =
                contentTopFraction.coerceIn(
                    HeroScrimStopConstant.MIN_SEPARATION,
                    1f - HeroScrimStopConstant.MIN_SEPARATION,
                )
            val washStart =
                (fullStrengthAt - HeroScrimStopConstant.WASH_LEAD)
                    .coerceAtLeast(HeroScrimStopConstant.EARLIEST_WASH_START)
                    .coerceAtMost(fullStrengthAt - HeroScrimStopConstant.MIN_SEPARATION)
            return HeroScrimStops(washStart = washStart, fullStrengthAt = fullStrengthAt)
        }

        /** The stops to use before the hero has laid its content out. */
        fun unmeasured(): HeroScrimStops = forContentTop(HeroScrimStopConstant.UNMEASURED_CONTENT_TOP)
    }
}

/**
 * Smoothstep: eases in and out so the wash has no visible edge where it starts or where its slope
 * changes.
 *
 * A linear ramp is not smooth to the eye even though it is smooth on paper - the sudden change of
 * slope at each end reads as a line across the artwork, which is exactly what a hero scrim must not
 * have. This flattens the curve at both ends so each stop blends into the next.
 */
internal fun smoothStep(t: Float): Float {
    val clamped = t.coerceIn(0f, 1f)
    return clamped * clamped * (3f - 2f * clamped)
}

internal fun lerp(
    start: Float,
    end: Float,
    fraction: Float,
): Float = start + (end - start) * fraction
