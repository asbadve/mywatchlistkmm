package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession

/**
 * Carries the signed-in TMDB session to a new device, so it opens signed in. Android: Google's
 * Restore Credentials (`RestoreCredentialSessionBackup`, Play's sign-in restore requirement from
 * April 2027). Elsewhere [NoSessionBackup]: iOS brings its settings - session included - across in
 * its own device backup, and desktop/web have no device-transfer story.
 */
interface SessionBackup {
    /** Stores [session] for a future device. False when this device can't (no support, no space). */
    suspend fun save(session: UserSession): Boolean

    /** The session a previous device stored, or null. */
    suspend fun restore(): UserSession?

    /** Forgets the stored session (sign-out, expired session). */
    suspend fun clear()
}

expect fun createSessionBackup(): SessionBackup
