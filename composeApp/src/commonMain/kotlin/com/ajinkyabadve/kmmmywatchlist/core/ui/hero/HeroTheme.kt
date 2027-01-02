package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.runtime.Composable
import com.ajinkyabadve.kmmmywatchlist.theme.AppTheme
import com.ajinkyabadve.kmmmywatchlist.theme.LocalDynamicColor

/**
 * Draws a movie or TV hero in the dark theme whatever the app's theme is - the way streaming apps
 * show artwork. Only the page below follows the theme; in light theme the hero meets it at a
 * straight edge (a short fade into the page was tried on device 2027-01-02 and read as a smudged
 * line, so it was dropped).
 *
 * Light theme used to wash the artwork in 80% white so near-black text could sit on it, which left
 * every image looking fogged. Dark text on someone else's picture needs that much veil; white text
 * on a darkened picture does not. The wallpaper-colour setting carries through.
 */
@Composable
internal fun HeroTheme(content: @Composable () -> Unit) {
    AppTheme(useDarkTheme = true, dynamicColor = LocalDynamicColor.current, content = content)
}
