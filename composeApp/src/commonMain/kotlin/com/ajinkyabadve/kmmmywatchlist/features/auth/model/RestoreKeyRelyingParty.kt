package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/** WebAuthn `rp`: who the key belongs to. */
@Serializable
internal data class RestoreKeyRelyingParty(
    val id: String,
    val name: String,
)
