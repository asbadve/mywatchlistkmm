package com.ajinkyabadve.kmmmywatchlist.features.auth.screen

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession

/** The signed-in account the Account screen tests render, and the text the screen shows. */
object AccountScreenTestConstant {
    const val NAME = "Jane Doe"
    const val USERNAME = "jane_doe"
    const val WELCOME = "Welcome, $NAME!"
    const val USERNAME_HANDLE = "@$USERNAME"
    const val SIGN_IN_TITLE = "Sign in to TMDB"
    val SESSION = UserSession(sessionId = "session_999", accountId = 99L, username = USERNAME, name = NAME)
}
