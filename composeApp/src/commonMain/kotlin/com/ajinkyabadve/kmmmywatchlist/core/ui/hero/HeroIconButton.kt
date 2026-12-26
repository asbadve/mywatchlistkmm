package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal object HeroIconButtonDefaults {
    /**
     * Every icon button on a movie/TV hero (trailer, Favorite, Watchlist, Add to list) is this
     * size, so the row reads as one set. 48dp rather than one of Material's icon-button container
     * sizes (`IconButtonDefaults.smallContainerSize()` 40dp, `mediumContainerSize()` 56dp): it
     * matches the height of the labelled "Watch on ..." button beside them and is the minimum
     * touch target, where 40dp would be smaller than it and 56dp would tower over it.
     */
    val Size = DpSize(48.dp, 48.dp)

    val BorderWidth = 1.dp
}

/**
 * An outlined Material icon button in a hero's theme-aware colors ([HeroColors]): the trailer
 * button and Add to list. Favorite and Watchlist are its toggle twin in [MediaActionButtons], with
 * the same size, colors and border.
 *
 * [interactionSource]/[modifier] let a `ButtonGroup` attach its press-to-widen animation.
 */
@Composable
internal fun HeroIconButton(
    icon: ImageVector,
    contentDescription: String,
    colors: HeroColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactionSource: MutableInteractionSource? = null,
) {
    OutlinedIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier.size(HeroIconButtonDefaults.Size),
        colors =
            IconButtonDefaults.outlinedIconButtonColors(
                containerColor = colors.buttonSurface,
                contentColor = colors.onHero,
            ),
        border = BorderStroke(HeroIconButtonDefaults.BorderWidth, colors.buttonOutline),
        interactionSource = interactionSource,
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}
