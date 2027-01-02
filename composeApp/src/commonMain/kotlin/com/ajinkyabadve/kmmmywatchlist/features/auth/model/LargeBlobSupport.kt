package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The `largeBlob.support` values WebAuthn defines. */
@Serializable
internal enum class LargeBlobSupport {
    @SerialName("preferred")
    PREFERRED,

    @SerialName("required")
    REQUIRED,
}
