package com.ajinkyabadve.kmmmywatchlist.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

// No system-wide wallpaper palette on this platform - AppTheme uses the app's static schemes.
@Composable
internal actual fun platformDynamicColorScheme(darkTheme: Boolean): ColorScheme? = null

internal actual fun isDynamicColorSupported(): Boolean = false
