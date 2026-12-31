package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession

/** [SessionBackup] for platforms with nothing to carry it in - every call is a no-op. */
object NoSessionBackup : SessionBackup {
    override suspend fun save(session: UserSession): Boolean = false

    override suspend fun restore(): UserSession? = null

    override suspend fun clear() = Unit
}
