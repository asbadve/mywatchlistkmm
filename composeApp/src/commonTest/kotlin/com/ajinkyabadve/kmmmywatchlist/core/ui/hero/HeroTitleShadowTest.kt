package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The title's drop shadow geometry: straight down, and the same size on every screen density. */
class HeroTitleShadowTest {
    @Test
    fun testTheShadowFallsStraightDownWithASoftEdge() {
        val shadow = heroTitleShadow(Color.Black, Density(LOW_DENSITY))

        assertEquals(0f, shadow.offset.x, "the shadow should not lean sideways")
        assertTrue(shadow.offset.y > 0f, "a drop shadow falls below the letters")
        assertTrue(shadow.blurRadius > 0f, "a shadow with no blur is a hard outline")
        assertEquals(Color.Black, shadow.color)
    }

    /** [androidx.compose.ui.graphics.Shadow] takes pixels, so offset and blur must scale with density. */
    @Test
    fun testTheShadowScalesWithScreenDensity() {
        val low = heroTitleShadow(Color.Black, Density(LOW_DENSITY))
        val high = heroTitleShadow(Color.Black, Density(HIGH_DENSITY))
        val scale = HIGH_DENSITY / LOW_DENSITY

        assertEquals(low.blurRadius * scale, high.blurRadius, absoluteTolerance = PX_TOLERANCE)
        assertEquals(low.offset.y * scale, high.offset.y, absoluteTolerance = PX_TOLERANCE)
    }

    private companion object {
        const val LOW_DENSITY = 1f
        const val HIGH_DENSITY = 3f
        const val PX_TOLERANCE = 0.001f
    }
}
