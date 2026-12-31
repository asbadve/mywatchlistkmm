package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/** WebAuthn `user`; [id] is base64url random bytes, so nothing about the account is in the key. */
@Serializable
internal data class RestoreKeyUser(
    val id: String,
    val name: String,
    val displayName: String,
)
