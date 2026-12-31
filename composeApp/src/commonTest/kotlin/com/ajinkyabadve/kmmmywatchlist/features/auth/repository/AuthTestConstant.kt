package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

/** TMDB auth endpoints and canned replies shared by the auth repository tests. */
object AuthTestConstant {
    const val REQUEST_TOKEN_PATH = "/3/authentication/token/new"
    const val SESSION_PATH = "/3/authentication/session/new"
    const val ACCOUNT_PATH = "/3/account"
    const val JSON_CONTENT_TYPE = "application/json"
    const val REQUEST_TOKEN = "token_abc"
    const val SESSION_ID = "session_xyz"
    const val SESSION_JSON = """{"success":true,"session_id":"$SESSION_ID"}"""
}
