package com.ajinkyabadve.kmmmywatchlist.features.auth.model

import kotlinx.serialization.Serializable

/**
 * WebAuthn `PublicKeyCredentialCreationOptions` (https://www.w3.org/TR/webauthn-3/#dictdef-publickeycredentialcreationoptionsjson),
 * the subset a Restore Credentials key reads - built on the device, since this app has no WebAuthn
 * server. `androidx.credentials` takes this only as a JSON string (`CreateRestoreCredentialRequest`)
 * and has no typed builder; these models are that builder, so the keys are checked by the compiler.
 */
@Serializable
internal data class RestoreKeyCreationOptions(
    val challenge: String,
    val rp: RestoreKeyRelyingParty,
    val user: RestoreKeyUser,
    val pubKeyCredParams: List<RestoreKeyCredentialParameters>,
    val extensions: LargeBlobExtensions<LargeBlobInput>,
)
