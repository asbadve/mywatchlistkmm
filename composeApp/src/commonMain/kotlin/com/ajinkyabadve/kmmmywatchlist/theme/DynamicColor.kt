package com.ajinkyabadve.kmmmywatchlist.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/**
 * The platform's wallpaper-derived ("dynamic") color scheme, or null where there is none.
 *
 * Android 12+ only: Material3's `dynamicLightColorScheme`/`dynamicDarkColorScheme` live in its
 * androidMain and read the system's Monet palette from a `Context`. iOS, desktop and the browser
 * have no equivalent system palette, so they return null and [AppTheme] keeps the app's own
 * static schemes there - as does Android below API 31.
 */
@Composable
internal expect fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme?

/**
 * Whether [platformDynamicColorScheme] can ever return a scheme here - Android 12+ only. The
 * Settings switch for it is hidden everywhere else, since it would do nothing.
 */
internal expect fun isDynamicColorSupported(): Boolean
