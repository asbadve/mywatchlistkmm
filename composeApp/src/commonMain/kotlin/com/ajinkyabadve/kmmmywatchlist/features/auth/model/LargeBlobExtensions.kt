package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/**
 * WebAuthn `extensions` (in a request) and `clientExtensionResults` (in a response), holding only
 * the `largeBlob` extension (https://www.w3.org/TR/webauthn-3/#sctn-large-blob-extension).
 */
@Serializable
internal data class LargeBlobExtensions<T>(
    val largeBlob: T? = null,
)
