package com.ajinkyabadve.kmmmywatchlist.network.client

import com.ajinkyabadve.kmmmywatchlist.features.person.model.PersonDetail
import com.ajinkyabadve.kmmmywatchlist.features.tvshows.model.Translation
import com.ajinkyabadve.kmmmywatchlist.network.exception.HttpExceptions
import io.ktor.client.call.body
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TmdbClientTest {
    /**
     * Regression test: TmdbClient used to set `expectSuccess = true`, which made Ktor install its
     * own default response validation on top of this client's custom one. That default validation
     * always wins the race and throws its own ClientRequestException/ServerResponseException, so
     * the client's own HttpExceptions (with the friendly per-status failure message) was never
     * actually thrown by a real request. See the `expectSuccess = false` comment in TmdbClient.
     */
    @Test
    fun testNonSuccessResponseThrowsHttpExceptionsWithFriendlyMessage() =
        runTest {
            val mockEngine = MockEngine { respond(content = "", status = HttpStatusCode.NotFound, headers = headersOf()) }
            val tmdbClient = TmdbClient(mockEngine)

            val exception =
                assertFailsWith<HttpExceptions> {
                    tmdbClient.client.get("https://mock.test/x")
                }

            assertEquals("Status: 404 Not Found. Failure: Invalid Request", exception.message)
        }

    /**
     * Regression test: the retry plugin used to be configured with
     * `retryOnServerErrors(HttpStatusCode.InternalServerError.value)`. That parameter is
     * `maxRetries`, not a status code, so passing 500 asked for *500 retries* on every 5xx and
     * silently overrode the `maxRetries = 3` set on the line above it.
     */
    @Test
    fun testServerErrorsAreRetriedThreeTimesNotFiveHundred() =
        runTest {
            var attempts = 0
            val mockEngine =
                MockEngine {
                    attempts++
                    respond(content = "", status = HttpStatusCode.InternalServerError, headers = headersOf())
                }
            val tmdbClient = TmdbClient(mockEngine)

            assertFailsWith<HttpExceptions> {
                tmdbClient.client.get("https://mock.test/x")
            }

            // 1 initial attempt + 3 retries.
            assertEquals(4, attempts)
        }

    /**
     * Regression test: TMDB returned Jack Black's Japanese translation with `"biography": null`.
     * The model's biography is a non-null String, so the whole person response failed to parse and
     * his page showed only an error. A null in a defaulted field must take the default instead.
     */
    @Test
    fun testNullTranslationBiographyFallsBackToEmptyInsteadOfFailingThePerson() =
        runTest {
            val person: PersonDetail = jsonClient(PERSON_WITH_NULL_BIOGRAPHY).client.get(MOCK_URL).body()

            assertEquals(PERSON_NAME, person.name)
            val translation =
                person.translations
                    ?.translations
                    ?.single()
                    ?.data
            assertEquals(TRANSLATED_NAME, translation?.name)
            assertEquals("", translation?.biography)
        }

    /** The same coercion covers movie and TV translations, which share the null-field risk. */
    @Test
    fun testNullTranslationOverviewFallsBackToEmpty() =
        runTest {
            val translation: Translation = jsonClient(TRANSLATION_WITH_NULL_OVERVIEW).client.get(MOCK_URL).body()

            assertEquals(TRANSLATED_NAME, translation.data.name)
            assertEquals("", translation.data.overview)
        }

    private fun jsonClient(body: String) =
        TmdbClient(
            MockEngine {
                respond(
                    content = body,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
                )
            },
        )

    private companion object {
        const val MOCK_URL = "https://mock.test/x"
        const val PERSON_NAME = "Jack Black"
        const val TRANSLATED_NAME = "ジャック・ブラック"
        const val PERSON_WITH_NULL_BIOGRAPHY =
            """{"id":70851,"name":"$PERSON_NAME","translations":{"translations":[""" +
                """{"iso_3166_1":"JP","iso_639_1":"ja","data":{"biography":null,"name":"$TRANSLATED_NAME"}}]}}"""
        const val TRANSLATION_WITH_NULL_OVERVIEW =
            """{"iso_3166_1":"JP","iso_639_1":"ja","data":{"name":"$TRANSLATED_NAME","overview":null}}"""
    }
}
