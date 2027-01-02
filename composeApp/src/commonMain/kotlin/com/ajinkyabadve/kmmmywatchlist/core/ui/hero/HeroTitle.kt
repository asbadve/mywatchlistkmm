package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ajinkyabadve.kmmmywatchlist.core.ui.longPressToCopy

private object HeroTitleConstant {
    /** How far below the letters the shadow falls - enough to read as depth, not a second title. */
    val SHADOW_OFFSET_Y = 2.dp

    /** A short blur keeps the shadow's edge crisp; a wider one spreads into the wash and vanishes. */
    val SHADOW_BLUR = 4.dp

    const val FONT_SIZE_SP = 34
    const val LINE_HEIGHT_SP = 36
    const val MAX_LINES = 2
}

/**
 * The movie and TV heroes' title: large, bold, in [HeroColors.onHero], with a drop shadow of
 * [HeroColors.titleShadow] when the theme has one (dark only). Long-press copies it.
 *
 * The shadow is Compose's own text shadow, `TextStyle(shadow = Shadow(...))`, which every target
 * draws - Android through its text paint, iOS, desktop and web through Skia's paragraph shadows.
 * `Modifier.dropShadow` was the other candidate and does not fit: it shadows a *shape*, so it would
 * put a soft box behind the title rather than an outline around each letter.
 */
@Composable
internal fun HeroTitle(
    title: String,
    colors: HeroColors,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = LocalTextStyle.current.copy(shadow = colors.titleShadow?.let { heroTitleShadow(it, LocalDensity.current) }),
        fontSize = HeroTitleConstant.FONT_SIZE_SP.sp,
        lineHeight = HeroTitleConstant.LINE_HEIGHT_SP.sp,
        fontWeight = FontWeight.ExtraBold,
        color = colors.onHero,
        maxLines = HeroTitleConstant.MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.longPressToCopy(title),
    )
}

/** The title's drop shadow: straight down, short blur. [Shadow] takes pixels, hence [density]. */
internal fun heroTitleShadow(
    color: Color,
    density: Density,
): Shadow =
    Shadow(
        color = color,
        offset = Offset(0f, with(density) { HeroTitleConstant.SHADOW_OFFSET_Y.toPx() }),
        blurRadius = with(density) { HeroTitleConstant.SHADOW_BLUR.toPx() },
    )
