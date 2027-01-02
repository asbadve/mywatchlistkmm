package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession

/** In-memory [SessionBackup]: [stored] is what a previous device left; set [canSave] false to model no support. */
class FakeSessionBackup(
    var stored: UserSession? = null,
) : SessionBackup {
    var canSave = true
    val saved = mutableListOf<UserSession>()
    var restoreCalls = 0
    var clearCalls = 0

    override suspend fun save(session: UserSession): Boolean {
        if (!canSave) return false
        saved += session
        stored = session
        return true
    }

    override suspend fun restore(): UserSession? {
        restoreCalls++
        return stored
    }

    override suspend fun clear() {
        clearCalls++
        stored = null
    }
}
