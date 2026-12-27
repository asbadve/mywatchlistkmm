package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import kotlin.math.roundToInt

/**
 * Makes the element at least as tall as [ratio] (width / height) implies for its width, but lets it
 * grow taller when its content needs the room.
 *
 * Platform equivalent: `Modifier.aspectRatio`, which fixes the height exactly. That is what the
 * detail heroes used, and it was GitHub issue #36: content taller than the box (a two-line title,
 * a streaming row, and the "change it in Settings" caption a release reminder adds) left the last
 * item, the like/watchlist/list buttons, with no height at all. Compose has no minimum-ratio
 * variant, and `heightIn(min = ...)` needs the width before layout, which only a
 * `BoxWithConstraints` (a subcomposition) would give.
 *
 * Needs a bounded width, such as `fillMaxWidth()` inside a list; with an unbounded width it adds
 * no minimum.
 */
internal fun Modifier.minAspectRatio(ratio: Float): Modifier =
    layout { measurable, constraints ->
        val minHeightForRatio =
            if (constraints.hasBoundedWidth) {
                (constraints.maxWidth / ratio).roundToInt().coerceAtMost(constraints.maxHeight)
            } else {
                0
            }
        val placeable =
            measurable.measure(
                constraints.copy(minHeight = maxOf(constraints.minHeight, minHeightForRatio).coerceAtMost(constraints.maxHeight)),
            )
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
