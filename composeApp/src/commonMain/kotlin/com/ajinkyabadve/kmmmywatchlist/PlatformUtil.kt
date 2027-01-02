package com.ajinkyabadve.kmmmywatchlist

expect fun getPlatformName(): String

expect fun createSettings(): com.russhwolf.settings.Settings

/**
 * Where the signed-in session is kept. Android: its own file, which the OS backup rules leave out -
 * the session goes to a new phone through Restore Credentials instead (see `SessionBackup`), as
 * Android's backup guide asks for sign-in tokens. Every other platform: the same store as
 * [createSettings].
 */
expect fun createAuthSettings(): com.russhwolf.settings.Settings

/** True only for a developer build (Android's debuggable flag; iOS's debug Kotlin/Native binary -
 *  Xcode's Debug configuration; on desktop, anything not started by the packaged app's launcher;
 *  unconditionally true on JS, which this project has no separate release distribution pipeline
 *  for yet) - gates dev-only UI like AccountScreen's "Poll now" row, logging and the debug-only
 *  database reset, so none of them reaches a real release build. */
expect fun isDebugBuild(): Boolean

/** True if the user has asked for reduced/no animations - Android's "Remove animations" toggle
 *  (`ANIMATOR_DURATION_SCALE`), iOS's `UIAccessibilityIsReduceMotionEnabled`, or the browser's
 *  `prefers-reduced-motion` media query. Unconditionally `false` on desktop, which has no
 *  JVM/OS-wide equivalent to read. */
expect fun isReducedMotionEnabled(): Boolean

/** True while a screen reader is actively narrating the UI - Android's
 *  `AccessibilityManager.isTouchExplorationEnabled` (TalkBack) or iOS's
 *  `UIAccessibility.isVoiceOverRunning`. Unconditionally `false` on desktop and JS: AWT/Swing expose
 *  no such signal, and browsers deliberately don't let page script detect assistive technology. */
expect fun isScreenReaderActive(): Boolean

/** True on Android/iOS, where the OS can deliver a scheduled local notification with the app
 *  closed - false on desktop/web, which have no such scheduler. Gates all release-reminder UI
 *  (checklist item 16) so it never appears where a reminder couldn't actually fire. */
expect fun isMobilePlatform(): Boolean

/** False on the web target only: its database is in-memory per page load, so a backup there would
 *  hold almost nothing (future_features_checklist.md item 15). Gates the "Backup & restore" row. */
expect fun supportsLocalBackup(): Boolean

/** True when the device shows times in 24-hour format (Android's system setting, iOS's locale /
 *  "24-Hour Time" toggle). Used to format the release-reminder time and configure its picker.
 *  Always `false` on desktop/JS, where reminder UI isn't shown. */
expect fun is24HourClock(): Boolean

/** True only on Android, where the native splash (`Theme.MyWatchList.Splash`,
 *  `splash_icon_animated.xml`) already plays the full "3b" icon reveal itself - `App()` skips
 *  `core.ui.splash.SplashScreen` entirely there instead of showing it as a second animation after
 *  the native one. iOS/Desktop/JS have no native animated-icon API to hand that reveal off to, so
 *  they keep showing the Compose splash. */
expect fun usesNativeAnimatedSplash(): Boolean

/** The device's region as an ISO 3166 country code ("US", "IN"), or "" if the platform has none
 *  set. Read straight from the platform locale (`java.util.Locale`, `NSLocale`, the browser's
 *  `navigator.language`) - Compose's `Locale.current` is deprecated as of Compose 1.13 outside
 *  composables ("pass the current locale explicitly"), and its replacement `LocalLocale` only works
 *  inside one; this is read from repositories. */
expect fun deviceRegionCode(): String
