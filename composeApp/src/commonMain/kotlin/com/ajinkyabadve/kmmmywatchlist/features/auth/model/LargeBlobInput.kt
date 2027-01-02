package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/**
 * The `largeBlob` extension's input. Set exactly one: [support] when creating the key, [read] or
 * [write] (base64url, at most 16 KiB) when getting it - Play services rejects the others there.
 */
@Serializable
internal data class LargeBlobInput(
    val support: LargeBlobSupport? = null,
    val read: Boolean? = null,
    val write: String? = null,
)
