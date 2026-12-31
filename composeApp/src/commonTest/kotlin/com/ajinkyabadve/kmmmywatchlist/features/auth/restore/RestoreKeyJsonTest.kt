package com.ajinkyabadve.kmmmywatchlist.features.auth.restore

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The WebAuthn JSON Play services reads (https://www.w3.org/TR/webauthn-3/). The key names are the
 * contract, so they are spelled out here rather than taken from the models under test.
 */
class RestoreKeyJsonTest {
    private fun parse(json: String): JsonObject = Json.parseToJsonElement(json).jsonObject

    private fun JsonObject.obj(key: String): JsonObject = getValue(key).jsonObject

    private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

    @Test
    fun testTheCreateRequestHasTheWebAuthnShape() {
        val json = parse(RestoreKeyJson.creationOptions(CHALLENGE, USER_ID))

        assertEquals(CHALLENGE_BASE64URL, json.text("challenge"))
        assertEquals(RestoreKeyJson.RP_ID, json.obj("rp").text("id"))
        assertEquals(USER_ID_BASE64URL, json.obj("user").text("id"))
        assertTrue(json.obj("user").containsKey("name"))
        assertTrue(json.obj("user").containsKey("displayName"))
        val param =
            json
                .getValue("pubKeyCredParams")
                .jsonArray
                .single()
                .jsonObject
        assertEquals("public-key", param.text("type"))
        assertEquals(ES256, param.getValue("alg").jsonPrimitive.int)
    }

    /** Only `support` at creation: Play services rejects a read or write there. */
    @Test
    fun testTheCreateRequestOnlyAsksForLargeBlobSupport() {
        val largeBlob = parse(RestoreKeyJson.creationOptions(CHALLENGE, USER_ID)).obj("extensions").obj("largeBlob")

        assertEquals(setOf("support"), largeBlob.keys)
        assertEquals("preferred", largeBlob.text("support"))
    }

    @Test
    fun testAWriteRequestCarriesOnlyTheData() {
        val json = parse(RestoreKeyJson.writeRequest(CHALLENGE, PAYLOAD))

        assertEquals(RestoreKeyJson.RP_ID, json.text("rpId"))
        val largeBlob = json.obj("extensions").obj("largeBlob")
        assertEquals(setOf("write"), largeBlob.keys)
        assertEquals(PAYLOAD_BASE64URL, largeBlob.text("write"))
    }

    @Test
    fun testAReadRequestOnlyAsksToRead() {
        val largeBlob = parse(RestoreKeyJson.readRequest(CHALLENGE)).obj("extensions").obj("largeBlob")

        assertEquals(setOf("read"), largeBlob.keys)
        assertTrue(largeBlob.getValue("read").jsonPrimitive.boolean)
    }

    @Test
    fun testDataOverTheKeyLimitIsRefused() {
        assertFailsWith<IllegalArgumentException> {
            RestoreKeyJson.writeRequest(CHALLENGE, ByteArray(RestoreKeyJson.MAX_BLOB_BYTES + 1))
        }
    }

    @Test
    fun testResponsesAreRead() {
        assertEquals(true, RestoreKeyJson.largeBlobResult(CREATE_RESPONSE)?.supported)
        assertEquals(true, RestoreKeyJson.largeBlobResult(WRITE_RESPONSE)?.written)
        val read = RestoreKeyJson.largeBlobResult(READ_RESPONSE)
        assertContentEquals(PAYLOAD, read?.let(RestoreKeyJson::blobBytes))
    }

    /** No data written (or Play services too old): no blob, not an error. */
    @Test
    fun testAReadWithNoDataGivesNothing() {
        val read = RestoreKeyJson.largeBlobResult(READ_NO_DATA_RESPONSE)

        assertNull(read?.let(RestoreKeyJson::blobBytes))
        assertFalse(read?.supported == true)
    }

    @Test
    fun testAnUnreadableResponseGivesNothing() {
        assertNull(RestoreKeyJson.largeBlobResult(NOT_JSON))
    }

    private companion object {
        val CHALLENGE = byteArrayOf(1, 2, 3)
        const val CHALLENGE_BASE64URL = "AQID"
        val USER_ID = byteArrayOf(-1, -2)
        const val USER_ID_BASE64URL = "__4" // URL-safe alphabet, no padding
        val PAYLOAD = "session".encodeToByteArray()
        const val PAYLOAD_BASE64URL = "c2Vzc2lvbg"
        const val ES256 = -7
        const val CREATE_RESPONSE = """{"id":"k","clientExtensionResults":{"largeBlob":{"supported":true}}}"""
        const val WRITE_RESPONSE = """{"id":"k","clientExtensionResults":{"largeBlob":{"written":true}}}"""
        const val READ_RESPONSE = """{"id":"k","clientExtensionResults":{"largeBlob":{"blob":"$PAYLOAD_BASE64URL"}}}"""
        const val READ_NO_DATA_RESPONSE = """{"id":"k","clientExtensionResults":{"largeBlob":{}}}"""
        const val NOT_JSON = "not json"
    }
}
