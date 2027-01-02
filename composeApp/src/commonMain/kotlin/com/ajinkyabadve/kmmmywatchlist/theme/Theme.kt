package com.ajinkyabadve.kmmmywatchlist.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ajinkyabadve.kmmmywatchlist.isReducedMotionEnabled

private val LightColorScheme =
    lightColorScheme(
        primary = md_theme_light_primary,
        onPrimary = md_theme_light_onPrimary,
        primaryContainer = md_theme_light_primaryContainer,
        onPrimaryContainer = md_theme_light_onPrimaryContainer,
        secondary = md_theme_light_secondary,
        onSecondary = md_theme_light_onSecondary,
        secondaryContainer = md_theme_light_secondaryContainer,
        onSecondaryContainer = md_theme_light_onSecondaryContainer,
        tertiary = md_theme_light_tertiary,
        onTertiary = md_theme_light_onTertiary,
        tertiaryContainer = md_theme_light_tertiaryContainer,
        onTertiaryContainer = md_theme_light_onTertiaryContainer,
        error = md_theme_light_error,
        errorContainer = md_theme_light_errorContainer,
        onError = md_theme_light_onError,
        onErrorContainer = md_theme_light_onErrorContainer,
        background = md_theme_light_background,
        onBackground = md_theme_light_onBackground,
        surface = md_theme_light_surface,
        onSurface = md_theme_light_onSurface,
        surfaceVariant = md_theme_light_surfaceVariant,
        onSurfaceVariant = md_theme_light_onSurfaceVariant,
        outline = md_theme_light_outline,
        inverseOnSurface = md_theme_light_inverseOnSurface,
        inverseSurface = md_theme_light_inverseSurface,
        inversePrimary = md_theme_light_inversePrimary,
        surfaceTint = md_theme_light_surfaceTint,
        outlineVariant = md_theme_light_outlineVariant,
        scrim = md_theme_light_scrim,
        surfaceContainerLowest = md_theme_light_surfaceContainerLowest,
        surfaceContainerLow = md_theme_light_surfaceContainerLow,
        surfaceContainer = md_theme_light_surfaceContainer,
        surfaceContainerHigh = md_theme_light_surfaceContainerHigh,
        surfaceContainerHighest = md_theme_light_surfaceContainerHighest,
        surfaceDim = md_theme_light_surfaceDim,
        surfaceBright = md_theme_light_surfaceBright,
    )

private val DarkColorScheme =
    darkColorScheme(
        primary = md_theme_dark_primary,
        onPrimary = md_theme_dark_onPrimary,
        primaryContainer = md_theme_dark_primaryContainer,
        onPrimaryContainer = md_theme_dark_onPrimaryContainer,
        secondary = md_theme_dark_secondary,
        onSecondary = md_theme_dark_onSecondary,
        secondaryContainer = md_theme_dark_secondaryContainer,
        onSecondaryContainer = md_theme_dark_onSecondaryContainer,
        tertiary = md_theme_dark_tertiary,
        onTertiary = md_theme_dark_onTertiary,
        tertiaryContainer = md_theme_dark_tertiaryContainer,
        onTertiaryContainer = md_theme_dark_onTertiaryContainer,
        error = md_theme_dark_error,
        errorContainer = md_theme_dark_errorContainer,
        onError = md_theme_dark_onError,
        onErrorContainer = md_theme_dark_onErrorContainer,
        background = md_theme_dark_background,
        onBackground = md_theme_dark_onBackground,
        surface = md_theme_dark_surface,
        onSurface = md_theme_dark_onSurface,
        surfaceVariant = md_theme_dark_surfaceVariant,
        onSurfaceVariant = md_theme_dark_onSurfaceVariant,
        outline = md_theme_dark_outline,
        inverseOnSurface = md_theme_dark_inverseOnSurface,
        inverseSurface = md_theme_dark_inverseSurface,
        inversePrimary = md_theme_dark_inversePrimary,
        surfaceTint = md_theme_dark_surfaceTint,
        outlineVariant = md_theme_dark_outlineVariant,
        scrim = md_theme_dark_scrim,
        surfaceContainerLowest = md_theme_dark_surfaceContainerLowest,
        surfaceContainerLow = md_theme_dark_surfaceContainerLow,
        surfaceContainer = md_theme_dark_surfaceContainer,
        surfaceContainerHigh = md_theme_dark_surfaceContainerHigh,
        surfaceContainerHighest = md_theme_dark_surfaceContainerHighest,
        surfaceDim = md_theme_dark_surfaceDim,
        surfaceBright = md_theme_dark_surfaceBright,
    )

/**
 * Material's own corner scale (4/8/12/16/28dp, plus the Expressive `largeIncreased`,
 * `extraLargeIncreased` and `extraExtraLarge` steps) rather than the tighter 2/4/8/16/32dp this app
 * used before M3 Expressive: Expressive components are designed against these defaults, and a
 * rounder scale is part of the look ("use a variety of shapes").
 */
private val AppShapes = Shapes()

private val AppTypography =
    Typography(
        bodyMedium =
            TextStyle(
                fontFamily = FontFamily.Default,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp,
            ),
    )

/**
 * Whether the app is currently rendering its dark scheme.
 *
 * Deliberately published rather than left to callers of `isSystemInDarkTheme()`: that reads the
 * *system* setting, which is not the same question once [AppTheme] is given an explicit
 * [AppTheme.useDarkTheme] - a future in-app theme toggle, or a test forcing one branch. Anything
 * that has to pick a colour the `ColorScheme` does not name (the hero's scrim and the foregrounds
 * drawn on artwork) reads this instead, so it cannot disagree with the scheme around it.
 *
 * Defaults to light, matching what a bare `MaterialTheme` renders for composables outside [AppTheme].
 */
internal val LocalIsDarkTheme = staticCompositionLocalOf { false }

/**
 * Whether [AppTheme] was asked for the platform's wallpaper colours. Published so a nested
 * [AppTheme] - the hero's always-dark one - keeps the user's choice instead of resetting it.
 */
internal val LocalDynamicColor = staticCompositionLocalOf { false }

/**
 * The app's Material 3 Expressive theme.
 *
 * - [MaterialExpressiveTheme], not `MaterialTheme`: it also switches Material components to their
 *   Expressive defaults (shapes, sizes, the expressive spring motion).
 * - Color: the platform's wallpaper-based scheme when [dynamicColor] is on and the platform has one
 *   (Android 12+, see [platformDynamicColorScheme]); otherwise the app's own green schemes.
 * - Motion: the expressive spring scheme, or the calmer standard one when the user has asked the
 *   OS for reduced motion ([isReducedMotionEnabled]).
 *
 * @param dynamicColor use the platform's dynamic color scheme where available. Off by default -
 *   the user turns it on with Settings' "Use wallpaper colours" switch (`DynamicColorRepository`),
 *   which `App` passes in here.
 */
@Composable
internal fun AppTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val staticScheme = if (useDarkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = (if (dynamicColor) platformDynamicColorScheme(useDarkTheme) else null) ?: staticScheme
    val motionScheme = if (isReducedMotionEnabled()) MotionScheme.standard() else MotionScheme.expressive()

    CompositionLocalProvider(LocalIsDarkTheme provides useDarkTheme, LocalDynamicColor provides dynamicColor) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = motionScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content,
        )
    }
}
