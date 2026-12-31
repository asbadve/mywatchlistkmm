package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/** The part of a create or get response a Restore Credentials key is read for. */
@Serializable
internal data class RestoreKeyResponse(
    val clientExtensionResults: LargeBlobExtensions<LargeBlobOutput>? = null,
)
