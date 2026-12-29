package com.ajinkyabadve.kmmmywatchlist.core.ui.attribution

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mywatchlist.composeapp.generated.resources.Res
import mywatchlist.composeapp.generated.resources.tmdb_attribution_notice
import mywatchlist.composeapp.generated.resources.tmdb_logo_content_description
import mywatchlist.composeapp.generated.resources.tmdb_logo_short
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private object TmdbAttributionConstant {
    // Small on purpose: TMDB's API Terms (Paragraph 3) require its logo to be "less prominent than
    // the logos or marks that primarily describe or identify Your Application".
    val LOGO_HEIGHT = 16.dp
    val SPACING = 8.dp
}

/**
 * TMDB's required attribution: its official logo and the notice from the API Terms of Use
 * (Paragraph 3, https://www.themoviedb.org/api-terms-of-use; logos from
 * https://www.themoviedb.org/about/logos-attribution).
 *
 * The logo is `tmdb_logo_short.xml`, a path-for-path conversion of TMDB's own SVG: Compose
 * resources load SVG everywhere except Android, where it throws at runtime, while an XML vector
 * (gradient included) loads on every target. The logo keeps its own colours in both themes - TMDB
 * offers only this gradient variant, and it reads on light and dark surfaces alike.
 */
@Composable
internal fun TmdbAttribution(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(TmdbAttributionConstant.SPACING)) {
        Image(
            painter = painterResource(Res.drawable.tmdb_logo_short),
            contentDescription = stringResource(Res.string.tmdb_logo_content_description),
            modifier = Modifier.height(TmdbAttributionConstant.LOGO_HEIGHT),
        )
        Text(
            text = stringResource(Res.string.tmdb_attribution_notice),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
