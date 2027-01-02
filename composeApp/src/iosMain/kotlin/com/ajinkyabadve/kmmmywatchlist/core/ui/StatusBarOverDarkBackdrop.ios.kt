package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.runtime.Composable

/**
 * Nothing to do: since iOS 17 the status bar picks light or dark text from the content behind it,
 * so it is already light over a dark hero and dark over a light page - checked on the iOS 17.2
 * simulator in light theme, 2027-01-02.
 */
@Composable
actual fun StatusBarOverDarkBackdrop(active: Boolean) = Unit
