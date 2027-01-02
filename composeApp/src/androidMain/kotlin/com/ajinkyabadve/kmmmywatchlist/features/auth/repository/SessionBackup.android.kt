package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.AndroidApp
import com.ajinkyabadve.kmmmywatchlist.features.auth.restore.RestoreCredentialSessionBackup
import com.ajinkyabadve.kmmmywatchlist.features.auth.restore.RestoreCredentialStore

private val restoreCredentialSessionBackup: SessionBackup by lazy {
    RestoreCredentialSessionBackup(RestoreCredentialStore(AndroidApp.instance))
}

actual fun createSessionBackup(): SessionBackup = restoreCredentialSessionBackup
