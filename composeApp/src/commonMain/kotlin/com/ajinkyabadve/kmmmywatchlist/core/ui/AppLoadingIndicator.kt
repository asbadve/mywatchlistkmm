package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/**
 * The app's indeterminate "loading a screen or a page" indicator: Material 3 Expressive's
 * [LoadingIndicator] (a morphing shape) in place of `CircularProgressIndicator`.
 *
 * One wrapper so the experimental opt-in lives in one place - [LoadingIndicator] is still
 * `@ExperimentalMaterial3ExpressiveApi` in Material3 1.5 / Compose Multiplatform 1.13 (it is in
 * commonMain, so every target has it). Material keeps the small circular indicator for spinners
 * inside buttons; those stay `CircularProgressIndicator`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    LoadingIndicator(modifier = modifier, color = color)
}
