package com.ajinkyabadve.kmmmywatchlist.features.auth.restore

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.SessionBackup
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.UserSessionBackupCodec

/** Android's [SessionBackup]: the session, as [UserSessionBackupCodec] bytes, in a restore key. */
internal class RestoreCredentialSessionBackup(
    private val store: RestoreCredentialStore,
) : SessionBackup {
    override suspend fun save(session: UserSession): Boolean = store.save(UserSessionBackupCodec.encode(session))

    override suspend fun restore(): UserSession? = store.read()?.let(UserSessionBackupCodec::decode)

    override suspend fun clear() = store.clear()
}
