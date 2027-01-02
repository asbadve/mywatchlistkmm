package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.ajinkyabadve.kmmmywatchlist.core.ImageConfigResolver
import com.ajinkyabadve.kmmmywatchlist.core.format.toRegionFlagEmoji
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.WatchProvider

private object HeroComponentConstant {
    const val TOP_SCRIM_END = 0.28f

    /**
     * How many stops each half of the content wash is drawn with.
     *
     * A `Brush.verticalGradient` interpolates linearly between stops, so a two-stop ramp changes
     * slope abruptly at each end and that shows up as a line across the artwork. Sampling an eased
     * curve at several points is what makes it read as a wash rather than a band.
     */
    const val WASH_STEPS = 6
    const val PROVIDER_LOGO_TARGET_WIDTH_DP = 48
    const val CHIP_TEXT_ALPHA = 0.9f
    const val REGION_LABEL_FONT_SIZE_SP = 11
    const val REGION_LABEL_TEXT_ALPHA = 0.5f
}

/**
 * Which region's watch-provider list is actually being shown, e.g. "🇬🇧 GB" - checklist item
 * 13.1: without this, a user whose selected region has no TMDB watch-provider data had no way to
 * tell the "Where to watch" list they're seeing is the fallback region's, not their own, short of
 * opening Account settings and comparing manually.
 *
 * Deliberately code-only, not the full region name ("United Kingdom") - that would need
 * [com.ajinkyabadve.kmmmywatchlist.features.settings.repository.RegionRepository.getAvailableRegions],
 * a suspend/cached network call neither `MovieDetailScreenModel` nor `TvDetailScreenModel`
 * otherwise depends on; wiring that through was judged out of scope for this as a quick win.
 */
@Composable
fun ResolvedRegionLabel(
    regionCode: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "${regionCode.toRegionFlagEmoji()} $regionCode".trim(),
        fontSize = HeroComponentConstant.REGION_LABEL_FONT_SIZE_SP.sp,
        fontWeight = FontWeight.Medium,
        color = color.copy(alpha = HeroComponentConstant.REGION_LABEL_TEXT_ALPHA),
        modifier = modifier,
    )
}

/**
 * The gradient laid over a hero backdrop, doing three separate jobs in one pass: push the top away
 * from the backdrop so the back button survives a bright frame, do the same across the lower middle
 * so the title and facts have a base, and fade to the page background so the artwork dissolves into
 * the content rather than ending on a hard edge.
 *
 * Which direction "away from the backdrop" means is the whole point: dark theme darkens toward
 * black, light theme lightens toward the page surface, and the foregrounds drawn on top flip with
 * it. Half of this used to be hardcoded black under unconditionally white content, which made every
 * hero's lower half invisible in light theme.
 */
@Composable
internal fun heroScrimBrush(stops: HeroScrimStops = HeroScrimStops.unmeasured()): Brush =
    Brush.verticalGradient(
        colorStops =
            heroScrimColorStops(
                stops = stops,
                colors = heroColors(),
                background = MaterialTheme.colorScheme.background,
            ),
    )

/**
 * The colour stops [heroScrimBrush] draws, top (0) to bottom (1). Pure, so the contrast tests can
 * check exactly what is drawn - including the lower half's fade to [background], which is not the
 * scrim colour - rather than a model of it.
 */
internal fun heroScrimColorStops(
    stops: HeroScrimStops,
    colors: HeroColors,
    background: Color,
): Array<Pair<Float, Color>> {
    val steps = HeroComponentConstant.WASH_STEPS
    return buildList {
        add(0f to colors.scrim.copy(alpha = colors.topScrimAlpha))
        // Content that reaches into the top wash's band (a hero grown to fit it) pulls the
        // content wash up too; end the top wash there so the stops stay in order.
        add(minOf(HeroComponentConstant.TOP_SCRIM_END, stops.washStart) to Color.Transparent)

        // Rising to the content wash. Eased rather than linear so there is no edge where the
        // artwork stops being untouched.
        for (step in 1..steps) {
            val position = lerp(stops.washStart, stops.fullStrengthAt, step / steps.toFloat())
            add(position to colors.scrim.copy(alpha = stops.washAlphaAt(position, colors.contentWashAlpha)))
        }

        // And on to the page background. This half used to hold flat at the content wash and
        // only fade at the very bottom, which put a change of slope right above the title -
        // read as a hard line across the hero. Carrying on upward removes it.
        for (step in 1..steps) {
            val position = lerp(stops.fullStrengthAt, 1f, step / steps.toFloat())
            add(position to background.copy(alpha = stops.washAlphaAt(position, colors.contentWashAlpha)))
        }
    }.toTypedArray()
}

/**
 * Tracks where a hero's bottom-aligned content column starts, as a fraction of hero height, so
 * [heroScrimBrush] can put the wash exactly there.
 *
 * Both heroes measure the same way, so the mechanism lives here rather than being written out twice
 * and drifting. Feed [onHeroSized] the hero box and [onContentSized] the content column.
 */
@Stable
internal class HeroContentMeasurement {
    private var heroHeightPx by mutableStateOf(0)
    private var contentHeightPx by mutableStateOf(0)

    val stops: HeroScrimStops
        get() =
            if (heroHeightPx <= 0 || contentHeightPx <= 0) {
                HeroScrimStops.unmeasured()
            } else {
                HeroScrimStops.forContentTop(1f - contentHeightPx.toFloat() / heroHeightPx)
            }

    fun onHeroSized(heightPx: Int) {
        heroHeightPx = heightPx
    }

    fun onContentSized(heightPx: Int) {
        contentHeightPx = heightPx
    }
}

@Composable
internal fun rememberHeroContentMeasurement(): HeroContentMeasurement = remember { HeroContentMeasurement() }

/** Names a streaming service the title is available on, beside the hero's primary button. */
@Composable
fun HeroProviderChip(
    provider: WatchProvider,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val colors = heroColors()
    val logoUrl =
        ImageConfigResolver.resolve(
            path = provider.logoPath,
            type = ImageConfigResolver.ImageType.LOGO,
            targetWidthDp = HeroComponentConstant.PROVIDER_LOGO_TARGET_WIDTH_DP,
            density = density,
        )
    Row(
        modifier =
            modifier
                .clip(RoundedCornerShape(50))
                .background(colors.chipSurface)
                .border(1.dp, colors.chipOutline, RoundedCornerShape(50))
                .padding(start = 4.dp, top = 4.dp, end = 10.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = logoUrl, filterQuality = FilterQuality.Medium),
            contentDescription = null,
            modifier = Modifier.size(18.dp).clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
        Text(
            text = provider.providerName,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onHero.copy(alpha = HeroComponentConstant.CHIP_TEXT_ALPHA),
            maxLines = 1,
        )
    }
}
