package com.ajinkyabadve.kmmmywatchlist.features.auth.restore

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.LargeBlobExtensions
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.LargeBlobInput
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.LargeBlobOutput
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.LargeBlobSupport
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.RestoreKeyCreationOptions
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.RestoreKeyCredentialParameters
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.RestoreKeyRelyingParty
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.RestoreKeyRequestOptions
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.RestoreKeyResponse
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.RestoreKeyUser
import io.github.aakira.napier.Napier
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/**
 * The WebAuthn JSON a Restore Credentials key is created, written and read with, for an app without
 * a WebAuthn server: Google's serverless guide
 * (https://developer.android.com/identity/sign-in/restore-credentials-implementation) builds the
 * same JSON by hand with `org.json`, and `androidx.credentials` only takes and returns JSON strings.
 * Typed `@Serializable` models instead keep every key compiler-checked and the shape unit-testable
 * in common code (`RestoreKeyJsonTest`). Byte inputs come from the caller (`SecureRandom` on Android).
 */
internal object RestoreKeyJson {
    private const val TAG = "RestoreKeyJson"
    private const val UNREADABLE_RESPONSE = "Unreadable restore key response"
    private const val UNREADABLE_BLOB = "Restore key data isn't base64url"

    // With no domain of our own, Google's guide says rp.id is the package name in lower case
    // (underscores would become hyphens - it has none). Never changes: a key made with another
    // rp.id can't be read.
    const val RP_ID = "com.ajinkyabadve.kmmmywatchlist.androidapp"
    private const val RP_NAME = "MyWatchList"
    private const val USER_NAME = "MyWatchList account"
    private const val PUBLIC_KEY = "public-key"
    private const val ALG_ES256 = -7

    /** What one key's `largeBlob` holds. */
    const val MAX_BLOB_BYTES = 16 * 1024

    private val json =
        Json {
            explicitNulls = false
            ignoreUnknownKeys = true
        }
    private val base64Url = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT)
    private val base64UrlDecoder = Base64.UrlSafe.withPadding(Base64.PaddingOption.ABSENT_OPTIONAL)

    /** The create request: asks for `largeBlob` support only - a read or write there is rejected. */
    fun creationOptions(
        challenge: ByteArray,
        userId: ByteArray,
    ): String =
        json.encodeToString(
            RestoreKeyCreationOptions.serializer(),
            RestoreKeyCreationOptions(
                challenge = base64Url.encode(challenge),
                rp = RestoreKeyRelyingParty(id = RP_ID, name = RP_NAME),
                user = RestoreKeyUser(id = base64Url.encode(userId), name = USER_NAME, displayName = USER_NAME),
                pubKeyCredParams = listOf(RestoreKeyCredentialParameters(type = PUBLIC_KEY, alg = ALG_ES256)),
                extensions = LargeBlobExtensions(LargeBlobInput(support = LargeBlobSupport.PREFERRED)),
            ),
        )

    fun writeRequest(
        challenge: ByteArray,
        payload: ByteArray,
    ): String {
        require(payload.size <= MAX_BLOB_BYTES)
        return request(challenge, LargeBlobInput(write = base64Url.encode(payload)))
    }

    fun readRequest(challenge: ByteArray): String = request(challenge, LargeBlobInput(read = true))

    /** The `largeBlob` result in a create or get response, or null if it has none or can't be read. */
    fun largeBlobResult(responseJson: String): LargeBlobOutput? =
        try {
            json.decodeFromString(RestoreKeyResponse.serializer(), responseJson).clientExtensionResults?.largeBlob
        } catch (e: SerializationException) {
            Napier.w(tag = TAG, throwable = e) { UNREADABLE_RESPONSE }
            null
        } catch (e: IllegalArgumentException) {
            Napier.w(tag = TAG, throwable = e) { UNREADABLE_RESPONSE }
            null
        }

    /** A read's data, or null when there's none. */
    fun blobBytes(result: LargeBlobOutput): ByteArray? =
        result.blob?.takeIf { it.isNotEmpty() }?.let {
            try {
                base64UrlDecoder.decode(it)
            } catch (e: IllegalArgumentException) {
                Napier.w(tag = TAG, throwable = e) { UNREADABLE_BLOB }
                null
            }
        }

    private fun request(
        challenge: ByteArray,
        largeBlob: LargeBlobInput,
    ): String =
        json.encodeToString(
            RestoreKeyRequestOptions.serializer(),
            RestoreKeyRequestOptions(
                challenge = base64Url.encode(challenge),
                rpId = RP_ID,
                extensions = LargeBlobExtensions(largeBlob),
            ),
        )
}
