package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/**
 * The `largeBlob` extension's output: [supported] after creating the key, [written] after a write,
 * [blob] (base64url) after a read - absent when nothing was written or Play services is too old.
 */
@Serializable
internal data class LargeBlobOutput(
    val supported: Boolean? = null,
    val written: Boolean? = null,
    val blob: String? = null,
)
