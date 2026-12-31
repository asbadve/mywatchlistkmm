package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import io.github.aakira.napier.Napier
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** The bytes a [SessionBackup] stores: the [UserSession] as JSON (well under the 16 KiB a restore key holds). */
internal object UserSessionBackupCodec {
    private const val TAG = "UserSessionBackupCodec"
    private const val UNREADABLE = "Backed-up session isn't readable - treated as nothing stored"

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(session: UserSession): ByteArray = json.encodeToString(UserSession.serializer(), session).encodeToByteArray()

    /** Null for bytes that aren't a session this version can read - treated as "nothing stored". */
    fun decode(bytes: ByteArray): UserSession? =
        try {
            json.decodeFromString(UserSession.serializer(), bytes.decodeToString())
        } catch (e: SerializationException) {
            // The type only: kotlinx's message quotes the input, which may hold a session id.
            Napier.w(tag = TAG) { "$UNREADABLE (${e::class.simpleName})" }
            null
        } catch (e: IllegalArgumentException) {
            Napier.w(tag = TAG) { "$UNREADABLE (${e::class.simpleName})" }
            null
        }
}
