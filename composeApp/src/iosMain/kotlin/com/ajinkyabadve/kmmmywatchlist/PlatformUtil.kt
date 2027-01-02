package com.ajinkyabadve.kmmmywatchlist

import com.russhwolf.settings.NSUserDefaultsSettings
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled
import platform.UIKit.UIAccessibilityIsVoiceOverRunning
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.Platform

actual fun getPlatformName(): String = "iOS"

actual fun isMobilePlatform(): Boolean = true

// The locale's preferred hour pattern ("j" skeleton) has no "a" (AM/PM marker) in 24-hour mode -
// this also honours the user's "24-Hour Time" toggle, which iOS applies to the current locale.
actual fun is24HourClock(): Boolean =
    NSDateFormatter
        .dateFormatFromTemplate("j", 0u, NSLocale.currentLocale)
        ?.contains("a") == false

private val defaultSettings: com.russhwolf.settings.Settings by lazy {
    NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults)
}

actual fun createSettings(): com.russhwolf.settings.Settings = defaultSettings

// Only Android keeps the session apart (for its backup rules) - here it shares the one store.
actual fun createAuthSettings(): com.russhwolf.settings.Settings = defaultSettings

// Kotlin/Native's own flag for the binary's build type: Xcode's Debug configuration links the
// debug framework (true), Release links the release one (false) - embedAndSignAppleFrameworkForXcode
// picks it from Xcode's CONFIGURATION. The equivalent of Android's debuggable flag.
@OptIn(ExperimentalNativeApi::class)
actual fun isDebugBuild(): Boolean = Platform.isDebugBinary

actual fun isReducedMotionEnabled(): Boolean = UIAccessibilityIsReduceMotionEnabled()

actual fun isScreenReaderActive(): Boolean = UIAccessibilityIsVoiceOverRunning()

actual fun usesNativeAnimatedSplash(): Boolean = false

actual fun supportsLocalBackup(): Boolean = true

actual fun deviceRegionCode(): String = NSLocale.currentLocale.countryCode.orEmpty()
