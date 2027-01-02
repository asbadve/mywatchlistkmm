package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.russhwolf.settings.Settings

/**
 * Moves a session saved by an older version from [from] (the shared settings file) into [to] (the
 * sign-in file Android leaves out of its OS backup), once: only when [to] holds no session yet.
 * Nobody is signed out by the move.
 *
 * The platform's migration helper, DataStore's `SharedPreferencesMigration`, moves preferences into
 * a DataStore; this app's settings are multiplatform-settings over SharedPreferences on both sides,
 * so it doesn't apply. Typed per key because `Settings` has no untyped get/put.
 */
internal fun moveAuthKeys(
    from: Settings,
    to: Settings,
) {
    if (to.hasKey(AuthConstant.KEY_SESSION_ID) || !from.hasKey(AuthConstant.KEY_SESSION_ID)) return
    from.getStringOrNull(AuthConstant.KEY_SESSION_ID)?.let { to.putString(AuthConstant.KEY_SESSION_ID, it) }
    from.getLongOrNull(AuthConstant.KEY_ACCOUNT_ID)?.let { to.putLong(AuthConstant.KEY_ACCOUNT_ID, it) }
    from.getStringOrNull(AuthConstant.KEY_USERNAME)?.let { to.putString(AuthConstant.KEY_USERNAME, it) }
    from.getStringOrNull(AuthConstant.KEY_NAME)?.let { to.putString(AuthConstant.KEY_NAME, it) }
    from.getStringOrNull(AuthConstant.KEY_AVATAR_URL)?.let { to.putString(AuthConstant.KEY_AVATAR_URL, it) }
    AuthConstant.SESSION_KEYS.forEach(from::remove)
}
