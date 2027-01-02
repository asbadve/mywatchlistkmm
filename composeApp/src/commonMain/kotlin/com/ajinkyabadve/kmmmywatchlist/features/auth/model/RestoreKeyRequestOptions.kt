package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/** WebAuthn `PublicKeyCredentialRequestOptions`, the subset a Restore Credentials read or write uses. */
@Serializable
internal data class RestoreKeyRequestOptions(
    val challenge: String,
    val rpId: String,
    val extensions: LargeBlobExtensions<LargeBlobInput>,
)
