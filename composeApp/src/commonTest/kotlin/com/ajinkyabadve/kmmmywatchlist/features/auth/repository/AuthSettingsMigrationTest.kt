package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Android's one-time move of a saved session into its own (not backed up) settings file. */
class AuthSettingsMigrationTest {
    private val shared = FakeSettings()
    private val auth = FakeSettings()

    private fun signInOn(
        settings: FakeSettings,
        sessionId: String,
    ) {
        settings.putString(AuthConstant.KEY_SESSION_ID, sessionId)
        settings.putLong(AuthConstant.KEY_ACCOUNT_ID, ACCOUNT_ID)
        settings.putString(AuthConstant.KEY_USERNAME, USERNAME)
        settings.putString(AuthConstant.KEY_NAME, NAME)
        settings.putString(AuthConstant.KEY_AVATAR_URL, AVATAR_URL)
    }

    /** An existing user stays signed in: the session moves, and leaves the shared file. */
    @Test
    fun testAnOldSessionMovesAndLeavesTheSharedFile() {
        signInOn(shared, OLD_SESSION)
        shared.putString(OTHER_SETTING, OTHER_VALUE)

        moveAuthKeys(from = shared, to = auth)

        assertEquals(OLD_SESSION, auth.getString(AuthConstant.KEY_SESSION_ID, ""))
        assertEquals(ACCOUNT_ID, auth.getLong(AuthConstant.KEY_ACCOUNT_ID, 0L))
        assertEquals(AVATAR_URL, auth.getString(AuthConstant.KEY_AVATAR_URL, ""))
        AuthConstant.SESSION_KEYS.forEach { assertFalse(shared.hasKey(it), it) }
        assertEquals(OTHER_VALUE, shared.getString(OTHER_SETTING, ""))
    }

    /** Already moved: a leftover in the shared file never overwrites the current session. */
    @Test
    fun testAnExistingSessionIsNeverOverwritten() {
        signInOn(auth, CURRENT_SESSION)
        signInOn(shared, OLD_SESSION)

        moveAuthKeys(from = shared, to = auth)

        assertEquals(CURRENT_SESSION, auth.getString(AuthConstant.KEY_SESSION_ID, ""))
    }

    @Test
    fun testSignedOutThereIsNothingToMove() {
        moveAuthKeys(from = shared, to = auth)

        assertTrue(auth.keys.isEmpty())
    }

    private companion object {
        const val OLD_SESSION = "session_old"
        const val CURRENT_SESSION = "session_current"
        const val ACCOUNT_ID = 42L
        const val USERNAME = "jane"
        const val NAME = "Jane"
        const val AVATAR_URL = "https://www.gravatar.com/avatar/abc"
        const val OTHER_SETTING = "region"
        const val OTHER_VALUE = "IN"
    }
}
