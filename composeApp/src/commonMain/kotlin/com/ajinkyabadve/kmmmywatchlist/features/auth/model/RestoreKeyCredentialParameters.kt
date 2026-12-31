package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/** WebAuthn `PublicKeyCredentialParameters`: the key type and COSE algorithm the key may use. */
@Serializable
internal data class RestoreKeyCredentialParameters(
    val type: String,
    val alg: Int,
)
