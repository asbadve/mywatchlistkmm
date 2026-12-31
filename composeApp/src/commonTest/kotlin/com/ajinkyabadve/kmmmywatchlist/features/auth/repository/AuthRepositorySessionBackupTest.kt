package com.ajinkyabadve.kmmmywatchlist.features.auth.repository

import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import com.ajinkyabadve.kmmmywatchlist.network.client.TmdbClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The session reaching a new device through [SessionBackup] (Android: Restore Credentials). */
@OptIn(ExperimentalCoroutinesApi::class)
class AuthRepositorySessionBackupTest {
    private val settings = FakeSettings()
    private val backup = FakeSessionBackup()
    private var accountRequests = 0

    private fun TestScope.repository(engine: MockEngine = accountEngine()) =
        AuthRepositoryImpl(
            tmdbClient = TmdbClient(engine = engine),
            settings = settings,
            sessionBackup = backup,
            backupScope = CoroutineScope(UnconfinedTestDispatcher(testScheduler)),
        )

    private fun accountEngine(status: HttpStatusCode = HttpStatusCode.OK) =
        MockEngine { request ->
            when (request.url.encodedPath) {
                AuthTestConstant.SESSION_PATH -> respond(AuthTestConstant.SESSION_JSON, HttpStatusCode.OK, JSON_HEADERS)
                AuthTestConstant.ACCOUNT_PATH -> {
                    accountRequests++
                    if (status == HttpStatusCode.OK) respond(ACCOUNT_JSON, status, JSON_HEADERS) else respond("", status)
                }
                else -> respond("", HttpStatusCode.NotFound)
            }
        }

    private fun offlineEngine() =
        MockEngine {
            accountRequests++
            throw IOException(OFFLINE)
        }

    @Test
    fun testSigningInBacksUpTheSession() =
        runTest {
            val repository = repository()

            val session = repository.createSession(AuthTestConstant.REQUEST_TOKEN)

            assertEquals(listOf(session), backup.saved)
            assertTrue(settings.getBoolean(AuthConstant.KEY_SESSION_BACKED_UP, false))
        }

    @Test
    fun testSigningOutClearsTheBackup() =
        runTest {
            val repository = repository()
            repository.createSession(AuthTestConstant.REQUEST_TOKEN)

            repository.clearSession()

            assertEquals(1, backup.clearCalls)
            assertNull(backup.stored)
            assertFalse(settings.hasKey(AuthConstant.KEY_SESSION_BACKED_UP))
        }

    /** A new phone: nothing signed in, a session from the old phone - signed in, details fresh from TMDB. */
    @Test
    fun testStartSignsInWithTheBackedUpSessionAfterTmdbAcceptsIt() =
        runTest {
            backup.stored = STORED_SESSION
            val repository = repository()

            repository.syncSessionBackup()

            val session = repository.getUserSession()
            assertEquals(STORED_SESSION.sessionId, session?.sessionId)
            assertEquals(FRESH_NAME, session?.name)
            assertEquals(1, accountRequests)
            assertTrue(settings.getBoolean(AuthConstant.KEY_SESSION_BACKED_UP, false))
        }

    /** Revoked since it was stored: stays signed out, and the stale backup is gone. */
    @Test
    fun testStartWithARevokedSessionStaysSignedOutAndDropsTheBackup() =
        runTest {
            backup.stored = STORED_SESSION
            val repository = repository(accountEngine(HttpStatusCode.Unauthorized))

            repository.syncSessionBackup()

            assertNull(repository.getUserSession())
            assertEquals(1, backup.clearCalls)
            assertNull(backup.stored)
        }

    /** TMDB unreachable on the new phone: the stored session is trusted - same account. */
    @Test
    fun testStartOfflineSignsInWithTheStoredSession() =
        runTest {
            backup.stored = STORED_SESSION
            val repository = repository(offlineEngine())

            repository.syncSessionBackup()

            assertEquals(STORED_SESSION, repository.getUserSession())
        }

    @Test
    fun testStartWithNothingBackedUpStaysSignedOutWithoutCallingTmdb() =
        runTest {
            val repository = repository()

            repository.syncSessionBackup()

            assertNull(repository.getUserSession())
            assertEquals(0, accountRequests)
        }

    /** Signed in before backups existed: backed up on the next start, and only once. */
    @Test
    fun testStartBacksUpAnExistingSessionOnce() =
        runTest {
            val repository = repository()
            repository.saveSession(STORED_SESSION)

            repository.syncSessionBackup()
            repository.syncSessionBackup()

            assertEquals(listOf(STORED_SESSION), backup.saved)
            assertEquals(0, backup.restoreCalls)
        }

    /** The device couldn't back up (no support) - it tries again on the next start. */
    @Test
    fun testAFailedBackupIsRetriedOnTheNextStart() =
        runTest {
            val repository = repository()
            repository.saveSession(STORED_SESSION)
            backup.canSave = false
            repository.syncSessionBackup()
            assertFalse(settings.getBoolean(AuthConstant.KEY_SESSION_BACKED_UP, false))

            backup.canSave = true
            repository.syncSessionBackup()

            assertEquals(listOf(STORED_SESSION), backup.saved)
        }

    private companion object {
        const val FRESH_NAME = "John Doe"
        const val ACCOUNT_JSON =
            """{"id":789,"name":"$FRESH_NAME","username":"johndoe","avatar":{"tmdb":{"avatar_path":"/john.png"}}}"""
        const val OFFLINE = "offline"
        val JSON_HEADERS = headersOf(HttpHeaders.ContentType, AuthTestConstant.JSON_CONTENT_TYPE)
        val STORED_SESSION =
            UserSession(
                sessionId = "session_old_phone",
                accountId = 789L,
                username = "johndoe",
                name = "John",
                avatarUrl = null,
            )
    }
}
