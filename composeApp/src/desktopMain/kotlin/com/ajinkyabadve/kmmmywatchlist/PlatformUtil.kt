package com.ajinkyabadve.kmmmywatchlist

import com.russhwolf.settings.PreferencesSettings
import java.util.Locale
import java.util.prefs.Preferences

actual fun getPlatformName(): String = "Desktop"

actual fun isMobilePlatform(): Boolean = false

actual fun is24HourClock(): Boolean = false

private val defaultSettings: com.russhwolf.settings.Settings by lazy {
    val delegate = Preferences.userRoot().node("com.ajinkyabadve.kmmmywatchlist")
    PreferencesSettings(delegate)
}

actual fun createSettings(): com.russhwolf.settings.Settings = defaultSettings

// Only Android keeps the session apart (for its backup rules) - here it shares the one store.
actual fun createAuthSettings(): com.russhwolf.settings.Settings = defaultSettings

// Desktop has no separate release distribution today (see the project's "Release build is
// benchmarking-only" guidance) - every desktop build is effectively a dev build.
actual fun isDebugBuild(): Boolean = true

// No JVM/desktop-wide "reduce motion" setting to read - see PlatformUtil.kt's kdoc.
actual fun isReducedMotionEnabled(): Boolean = false

// AWT/Swing expose no screen-reader-presence API - see PlatformUtil.kt's kdoc.
actual fun isScreenReaderActive(): Boolean = false

actual fun usesNativeAnimatedSplash(): Boolean = false

actual fun supportsLocalBackup(): Boolean = true

actual fun deviceRegionCode(): String = Locale.getDefault().country
