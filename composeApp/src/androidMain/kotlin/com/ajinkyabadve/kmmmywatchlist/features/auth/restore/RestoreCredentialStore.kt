package com.ajinkyabadve.kmmmywatchlist.features.auth.restore

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CreateRestoreCredentialRequest
import androidx.credentials.CreateRestoreCredentialResponse
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetRestoreCredentialOption
import androidx.credentials.RestoreCredential
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.CreateCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.credentials.exceptions.restorecredential.E2eeUnavailableException
import io.github.aakira.napier.Napier
import java.security.SecureRandom

/**
 * Keeps one small payload (the TMDB session, see `UserSessionBackupCodec`) in a Restore
 * Credentials key, so a new Android phone set up from this one can sign in without asking - Google
 * Play's sign-in restore requirement (April 2027). The platform API, used as Google's guide
 * describes for an app *without* a WebAuthn server
 * (https://developer.android.com/identity/sign-in/restore-credentials-implementation): request
 * JSON built on the device ([RestoreKeyJson]), the payload in the key's `largeBlob`, which Play
 * services encrypts at rest and carries over in cloud restore and device-to-device transfer. Needs
 * Android 9+ and Play services 26.43+; anywhere else every call quietly does nothing and sign-in
 * works as before. Logs each outcome under [TAG] - never the payload.
 */
internal class RestoreCredentialStore(
    private val context: Context,
    private val credentialManager: CredentialManager = CredentialManager.create(context),
) {
    private val random = SecureRandom()

    /** Creates a fresh restore key and writes [payload] into it. False when the device can't. */
    suspend fun save(payload: ByteArray): Boolean {
        val created = createKey() ?: return false
        if (RestoreKeyJson.largeBlobResult(created.responseJson)?.supported != true) {
            Napier.i(tag = TAG) { NO_LARGE_BLOB }
            return false
        }
        val request = RestoreKeyJson.writeRequest(randomBytes(CHALLENGE_BYTES), payload)
        val written =
            getRestoreCredential(request)
                ?.let { RestoreKeyJson.largeBlobResult(it.authenticationResponseJson) }
                ?.written == true
        Napier.i(tag = TAG) { if (written) WRITTEN else NOT_WRITTEN }
        return written
    }

    /** The payload a previous device saved, or null - no key, no data, or no support here. */
    suspend fun read(): ByteArray? {
        val response = getRestoreCredential(RestoreKeyJson.readRequest(randomBytes(CHALLENGE_BYTES))) ?: return null
        val bytes = RestoreKeyJson.largeBlobResult(response.authenticationResponseJson)?.let(RestoreKeyJson::blobBytes)
        Napier.i(tag = TAG) { if (bytes != null) READ_DATA else READ_NO_DATA }
        return bytes
    }

    /** Deletes the key and its payload (sign-out). */
    suspend fun clear() {
        try {
            credentialManager.clearCredentialState(
                ClearCredentialStateRequest(ClearCredentialStateRequest.TYPE_CLEAR_RESTORE_CREDENTIAL),
            )
            Napier.i(tag = TAG) { CLEARED }
        } catch (e: ClearCredentialException) {
            // No provider (no Play services) - there is no key to clear either.
            Napier.w(tag = TAG, throwable = e) { NOT_CLEARED }
        }
    }

    private suspend fun createKey(): CreateRestoreCredentialResponse? {
        val json = RestoreKeyJson.creationOptions(randomBytes(CHALLENGE_BYTES), randomBytes(USER_ID_BYTES))
        // Cloud backup needs a screen lock and backup turned on; Google's guide: try it, and fall
        // back to device-to-device only when E2EE is unavailable.
        return try {
            create(json, cloudBackup = true)
        } catch (_: E2eeUnavailableException) {
            Napier.i(tag = TAG) { DEVICE_TRANSFER_ONLY }
            try {
                create(json, cloudBackup = false)
            } catch (e: CreateCredentialException) {
                Napier.w(tag = TAG, throwable = e) { NOT_CREATED }
                null
            }
        } catch (e: CreateCredentialException) {
            Napier.w(tag = TAG, throwable = e) { NOT_CREATED }
            null
        }
    }

    /** Null if the provider answers with anything but a restore-key response. */
    private suspend fun create(
        json: String,
        cloudBackup: Boolean,
    ): CreateRestoreCredentialResponse? =
        credentialManager.createCredential(context, CreateRestoreCredentialRequest(json, cloudBackup))
            as? CreateRestoreCredentialResponse

    private suspend fun getRestoreCredential(requestJson: String): RestoreCredential? =
        try {
            credentialManager
                .getCredential(context, GetCredentialRequest(listOf(GetRestoreCredentialOption(requestJson))))
                .credential as? RestoreCredential
        } catch (_: NoCredentialException) {
            Napier.i(tag = TAG) { NO_KEY }
            null
        } catch (e: GetCredentialException) {
            Napier.w(tag = TAG, throwable = e) { NOT_READABLE }
            null
        }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)

    private companion object {
        const val TAG = "RestoreCredentialStore"
        const val USER_ID_BYTES = 16
        const val CHALLENGE_BYTES = 32

        // maestro/backup-restore.sh greps for WRITTEN and READ_DATA - keep them in step.
        const val WRITTEN = "Restore key written: true"
        const val NOT_WRITTEN = "Restore key written: false"
        const val READ_DATA = "Restore key read, data present: true"
        const val READ_NO_DATA = "Restore key read, data present: false"
        const val NO_LARGE_BLOB = "Restore key created, but this device can't store data in it"
        const val DEVICE_TRANSFER_ONLY = "No end-to-end encrypted cloud backup here - restore key is device-to-device only"
        const val NOT_CREATED = "Restore key not created"
        const val NO_KEY = "No restore key on this device"
        const val NOT_READABLE = "Restore key not readable"
        const val CLEARED = "Restore key cleared"
        const val NOT_CLEARED = "Restore key not cleared"
    }
}
