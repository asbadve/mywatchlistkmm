package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

// iOS carries the session across in its own device backup (it lives in NSUserDefaults).
actual fun createSessionBackup(): SessionBackup = NoSessionBackup
