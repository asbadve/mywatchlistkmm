package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UserSessionBackupCodecTest {
    @Test
    fun testASessionSurvivesTheRoundTrip() {
        assertEquals(SESSION, UserSessionBackupCodec.decode(UserSessionBackupCodec.encode(SESSION)))
    }

    /** A restore key holds 16 KiB; a session is a small fraction of that. */
    @Test
    fun testTheEncodedSessionFitsARestoreKey() {
        assertTrue(UserSessionBackupCodec.encode(SESSION).size < RESTORE_KEY_LIMIT_BYTES)
    }

    @Test
    fun testBytesThatAreNotASessionReadAsNothingStored() {
        assertNull(UserSessionBackupCodec.decode(NOT_A_SESSION.encodeToByteArray()))
    }

    private companion object {
        const val RESTORE_KEY_LIMIT_BYTES = 16 * 1024
        const val NOT_A_SESSION = "spike-session-12345"
        val SESSION =
            UserSession(
                sessionId = "session_123",
                accountId = 456L,
                username = "testuser",
                name = "Test User",
                avatarUrl = "https://image.tmdb.org/t/p/w185/avatar.jpg",
            )
    }
}
