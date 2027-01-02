package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.runtime.Composable

/**
 * While [active], asks the platform for light status bar icons, because the screen has put a dark
 * image behind them; restores what was there when it stops being active or leaves composition.
 *
 * Only Android leaves these icons to the app at this level. Compose has no common API for it, and
 * `enableEdgeToEdge`'s `SystemBarStyle` picks icons once for the whole activity from the theme,
 * not per screen region - so this wraps `WindowInsetsControllerCompat.isAppearanceLightStatusBars`.
 */
@Composable
expect fun StatusBarOverDarkBackdrop(active: Boolean)
