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

private object DesktopBuildConstant {
    // Set by the OpenJDK jpackage launcher - the one every packaged build (createDistributable,
    // packageDmg/Msi/Deb) starts through - to its own path. Absent under `./gradlew run`, an IDE
    // run and tests, which start the JVM directly. Undocumented, but OpenJDK has said it has no
    // plans to remove it (core-libs-dev, 2021-03).
    const val JPACKAGE_APP_PATH = "jpackage.app-path"
}

// Desktop's release build is the packaged app; anything started straight from Gradle or the IDE is
// a dev build. No platform flag says "release": Compose Desktop passes the same jvmArgs to `run` and
// the packaged app, and a property set only on Gradle's `run` task would miss IDE runs - so this
// reads the one marker only the packaged launcher sets.
actual fun isDebugBuild(): Boolean = System.getProperty(DesktopBuildConstant.JPACKAGE_APP_PATH) == null

// No JVM/desktop-wide "reduce motion" setting to read - see PlatformUtil.kt's kdoc.
actual fun isReducedMotionEnabled(): Boolean = false

// AWT/Swing expose no screen-reader-presence API - see PlatformUtil.kt's kdoc.
actual fun isScreenReaderActive(): Boolean = false

actual fun usesNativeAnimatedSplash(): Boolean = false

actual fun supportsLocalBackup(): Boolean = true

actual fun deviceRegionCode(): String = Locale.getDefault().country
