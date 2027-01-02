package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

// The web has no device-transfer story to carry a session in.
actual fun createSessionBackup(): SessionBackup = NoSessionBackup
