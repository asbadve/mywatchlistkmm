package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/**
 * WCAG 2.x contrast ratio between two opaque colours, from 1.0 (identical) to 21.0 (black on white).
 *
 * Exists because the hero's light-theme bug was invisible to every other kind of test: a Compose UI
 * test asserts that a node exists, and white text on a white scrim exists perfectly well. The only
 * assertion that would have caught it is a numeric one about colour, which is this.
 */
internal fun contrastRatio(
    foreground: Color,
    background: Color,
): Float {
    val lighter = max(foreground.luminance(), background.luminance())
    val darker = min(foreground.luminance(), background.luminance())
    return (lighter + HeroContrastConstant.LUMINANCE_OFFSET) / (darker + HeroContrastConstant.LUMINANCE_OFFSET)
}

/** The colour a translucent [scrim] resolves to when laid over a backdrop of [backdrop]. */
internal fun scrimOver(
    scrim: Color,
    alpha: Float,
    backdrop: Color,
): Color = scrim.copy(alpha = alpha).compositeOver(backdrop)

/**
 * The colour a vertical gradient made of [colorStops] draws at [position] (0 top, 1 bottom):
 * linear between the two stops around it, per channel and alpha, unpremultiplied - how Skia, which
 * Compose draws with on every platform, interpolates a gradient by default.
 */
internal fun gradientColorAt(
    colorStops: Array<Pair<Float, Color>>,
    position: Float,
): Color {
    val below = colorStops.indexOfFirst { (stop, _) -> stop >= position }
    if (below <= 0) return colorStops[maxOf(below, 0)].second
    val (startAt, start) = colorStops[below - 1]
    val (endAt, end) = colorStops[below]
    val fraction = if (endAt > startAt) (position - startAt) / (endAt - startAt) else 1f
    return Color(
        red = start.red + (end.red - start.red) * fraction,
        green = start.green + (end.green - start.green) * fraction,
        blue = start.blue + (end.blue - start.blue) * fraction,
        alpha = start.alpha + (end.alpha - start.alpha) * fraction,
    )
}

internal object HeroContrastConstant {
    /** WCAG's constant, which keeps the ratio finite when one colour is pure black. */
    const val LUMINANCE_OFFSET = 0.05f

    /** WCAG AA for normal text. */
    const val AA_NORMAL_TEXT = 4.5f

    /** WCAG AA for large or bold text - what a scrim over unknown artwork can honestly promise. */
    const val AA_LARGE_TEXT = 3.0f
}
