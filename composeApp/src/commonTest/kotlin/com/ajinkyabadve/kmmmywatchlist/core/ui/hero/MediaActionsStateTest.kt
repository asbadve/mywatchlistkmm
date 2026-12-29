package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.features.account.model.AccountStates
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeAccountMediaRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeTrackedMediaRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.network.HttpExceptionsTestFactory
import com.ajinkyabadve.kmmmywatchlist.network.exception.HttpExceptions
import io.ktor.http.HttpStatusCode
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private object MediaActionsStateTestConstant {
    const val MOVIE_ID = 42L
    const val SESSION_ID = "session_abc"
    const val ACCOUNT_ID = 100L
    const val TITLE = "Upcoming Movie"
    const val RELEASE_DATE = "2099-01-01"
    val SNAPSHOT =
        TrackedMediaSnapshot(
            id = MOVIE_ID.toInt(),
            mediaType = MediaTypeConstant.MOVIE,
            title = TITLE,
            posterPath = null,
            releaseDate = RELEASE_DATE,
            voteAverage = 0.0,
        )
}

@OptIn(ExperimentalCoroutinesApi::class)
class MediaActionsStateTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val fakeAccountMediaRepository = FakeAccountMediaRepository()
    private val fakeTrackedMediaRepository = FakeTrackedMediaRepository()
    private var scheduledSyncs = 0

    // Built in a standalone runTest{}, isolated from each test's own runTest(testDispatcher){} -
    // see MovieListScreenModelTest's identical setup for why resolving this inline inside a test
    // body confuses UnconfinedTestDispatcher's eager execution of the state holder's own launch{}.
    private lateinit var forbiddenException: HttpExceptions

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        runTest {
            forbiddenException = HttpExceptionsTestFactory.create(HttpStatusCode.Forbidden)
        }
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The [FakeTrackedMediaRepository.QueuedToggleCall] this state holder records; [isOn] null = a clear. */
    private fun queued(
        category: AccountMediaCategory,
        isOn: Boolean? = null,
    ) = FakeTrackedMediaRepository.QueuedToggleCall(
        MediaActionsStateTestConstant.MOVIE_ID.toInt(),
        MediaTypeConstant.MOVIE,
        category,
        MediaActionsStateTestConstant.ACCOUNT_ID,
        isOn,
    )

    private fun state(snapshot: TrackedMediaSnapshot? = MediaActionsStateTestConstant.SNAPSHOT) =
        MediaActionsState(
            MediaTypeConstant.MOVIE,
            MediaActionsStateTestConstant.MOVIE_ID,
            CoroutineScope(testDispatcher),
            fakeAccountMediaRepository,
            fakeTrackedMediaRepository,
            trackedMediaSnapshot = { snapshot },
            scheduleQueuedToggleSync = { scheduledSyncs++ },
        )

    private fun tvState() =
        MediaActionsState(
            MediaTypeConstant.TV,
            MediaActionsStateTestConstant.MOVIE_ID,
            CoroutineScope(testDispatcher),
            fakeAccountMediaRepository,
            fakeTrackedMediaRepository,
            scheduleQueuedToggleSync = { scheduledSyncs++ },
        )

    /** Before `load()` is ever called, the icons must show a ghost/shimmer, not a guessed state. */
    @Test
    fun testStartsLoading() {
        assertTrue(state().uiState.value.isLoading)
    }

    @Test
    fun testLoadClearsLoadingOnSuccess() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true, watchlist = false))
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isLoading)
            assertTrue(mediaActionsState.uiState.value.isFavorite)
        }

    /** A failed pre-check still clears the shimmer - it doesn't get stuck loading forever. */
    @Test
    fun testLoadClearsLoadingOnFailure() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.accountStatesResult = Result.failure(IOException("Mock network failure"))
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isLoading)
        }

    /**
     * Web keeps no local record: until TMDB answers, the icons stay a loading placeholder rather
     * than showing "off" for a title that is in your favorites (a tap then set the wrong state).
     */
    @Test
    fun testNoLocalRecordStaysLoadingUntilAccountStatesAnswers() =
        runTest(testDispatcher) {
            fakeTrackedMediaRepository.hasNoLocalRecord = true
            val answer = CompletableDeferred<Unit>()
            fakeAccountMediaRepository.accountStatesGate = answer
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true, watchlist = true))
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)
            assertTrue(mediaActionsState.uiState.value.isLoading)

            answer.complete(Unit)
            assertFalse(mediaActionsState.uiState.value.isLoading)
            assertTrue(mediaActionsState.uiState.value.isFavorite)
            assertTrue(mediaActionsState.uiState.value.isInWatchlist)
        }

    /** A device that does keep a record shows it - even "in no list" - before TMDB answers. */
    @Test
    fun testLocalRecordShowsBeforeAccountStatesAnswers() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.accountStatesGate = CompletableDeferred()
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isLoading)
            assertFalse(mediaActionsState.uiState.value.isFavorite)
        }

    /** No local record and TMDB unreachable: the placeholder still clears instead of spinning forever. */
    @Test
    fun testNoLocalRecordClearsLoadingWhenAccountStatesFails() =
        runTest(testDispatcher) {
            fakeTrackedMediaRepository.hasNoLocalRecord = true
            fakeAccountMediaRepository.accountStatesResult = Result.failure(IOException("Mock network failure"))
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isLoading)
        }

    /** Offline: the icons show the local favorites/watchlist instead of falling back to "off". */
    @Test
    fun testOfflineLoadShowsTheLocalFavoriteAndWatchlistState() =
        runTest(testDispatcher) {
            fakeTrackedMediaRepository.seedTrackedCategories(
                MediaActionsStateTestConstant.MOVIE_ID.toInt(),
                MediaTypeConstant.MOVIE,
                setOf(AccountMediaCategory.FAVORITES, AccountMediaCategory.WATCHLIST),
            )
            fakeAccountMediaRepository.accountStatesResult = Result.failure(IOException("Mock network failure"))
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            assertTrue(mediaActionsState.uiState.value.isFavorite)
            assertTrue(mediaActionsState.uiState.value.isInWatchlist)
            assertFalse(mediaActionsState.uiState.value.isLoading)
        }

    /** Online, TMDB's answer wins over the local state - e.g. a title unfavorited on the website. */
    @Test
    fun testOnlineLoadReplacesTheLocalStateWithTmdbs() =
        runTest(testDispatcher) {
            fakeTrackedMediaRepository.seedTrackedCategories(
                MediaActionsStateTestConstant.MOVIE_ID.toInt(),
                MediaTypeConstant.MOVIE,
                setOf(AccountMediaCategory.FAVORITES),
            )
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = false, watchlist = true))
            val mediaActionsState = state()

            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isFavorite)
            assertTrue(mediaActionsState.uiState.value.isInWatchlist)
        }

    /** Toggling doesn't wait on `isLoading` - an optimistic toggle updates immediately either way. */
    @Test
    fun testToggleFavoriteWorksWhileStillLoading() {
        val mediaActionsState = state()

        mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

        assertTrue(mediaActionsState.uiState.value.isFavorite)
    }

    /** Removing while offline queues the delete locally instead of bouncing the icon back. */
    @Test
    fun testTurningFavoriteOffWhileOfflineQueuesTheLocalDeleteAndKeepsTheIconOff() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true))
            fakeAccountMediaRepository.setFavoriteResult = Result.failure(IOException("Mock network failure"))
            val mediaActionsState = state()
            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isFavorite)
            assertEquals(
                listOf(Triple(MediaActionsStateTestConstant.MOVIE_ID.toInt(), MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)),
                fakeTrackedMediaRepository.markPendingDeleteCalls,
            )
            assertTrue(fakeTrackedMediaRepository.confirmDeleteCalls.isEmpty())
            assertEquals(listOf(queued(AccountMediaCategory.FAVORITES, isOn = false)), fakeTrackedMediaRepository.queueOfflineToggleCalls)
            // A send is scheduled for when the network is back.
            assertEquals(1, scheduledSyncs)
        }

    /** A real server-side rejection (not offline) rolls both the icon and the local queue back. */
    @Test
    fun testTurningFavoriteOffFailingOutrightRestoresTheIconAndClearsTheQueuedDelete() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true))
            fakeAccountMediaRepository.setFavoriteResult = Result.failure(forbiddenException)
            val mediaActionsState = state()
            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertTrue(mediaActionsState.uiState.value.isFavorite)
            assertEquals(
                listOf(Triple(MediaActionsStateTestConstant.MOVIE_ID.toInt(), MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)),
                fakeTrackedMediaRepository.clearPendingDeleteCalls,
            )
            assertTrue(fakeTrackedMediaRepository.queueOfflineToggleCalls.isEmpty())
            assertTrue(fakeTrackedMediaRepository.clearQueuedToggleCalls.isEmpty())
            assertEquals(0, scheduledSyncs)
        }

    /** A successful removal hard-deletes the queued row rather than leaving it marked pending. */
    @Test
    fun testTurningFavoriteOffSuccessfullyConfirmsTheDelete() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true))
            val mediaActionsState = state()
            mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID)

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertEquals(
                listOf(Triple(MediaActionsStateTestConstant.MOVIE_ID.toInt(), MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)),
                fakeTrackedMediaRepository.confirmDeleteCalls,
            )
            // Supersedes anything still queued for this title from an earlier offline toggle.
            assertEquals(listOf(queued(AccountMediaCategory.FAVORITES)), fakeTrackedMediaRepository.clearQueuedToggleCalls)
            assertTrue(fakeTrackedMediaRepository.queueOfflineToggleCalls.isEmpty())
            assertEquals(0, scheduledSyncs)
        }

    /** Favoriting a TV show ON is exactly the moment the episode-alerts opt-in prompt should fire. */
    @Test
    fun testFavoritingTvShowOnRequestsEpisodeAlertPrompt() {
        val mediaActionsState = tvState()

        mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

        assertTrue(mediaActionsState.shouldPromptForEpisodeAlerts.value)
    }

    /** Watchlisting a TV show ON also qualifies - either action is a valid trigger. */
    @Test
    fun testWatchlistingTvShowOnRequestsEpisodeAlertPrompt() {
        val mediaActionsState = tvState()

        mediaActionsState.toggleWatchlist(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

        assertTrue(mediaActionsState.shouldPromptForEpisodeAlerts.value)
    }

    /** Movies have no episode concept - favoriting one never requests the prompt. */
    @Test
    fun testFavoritingMovieOnNeverRequestsEpisodeAlertPrompt() {
        val mediaActionsState = state()

        mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

        assertFalse(mediaActionsState.shouldPromptForEpisodeAlerts.value)
    }

    /** Turning a TV show's favorite OFF is not a trigger - only turning it ON is. */
    @Test
    fun testUnfavoritingTvShowDoesNotRequestEpisodeAlertPrompt() {
        fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true))
        val mediaActionsState = tvState()
        runTest(testDispatcher) { mediaActionsState.load(MediaActionsStateTestConstant.SESSION_ID) }

        mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

        assertFalse(mediaActionsState.shouldPromptForEpisodeAlerts.value)
    }

    @Test
    fun testConsumeEpisodeAlertPromptResetsTheFlag() {
        val mediaActionsState = tvState()
        mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

        mediaActionsState.consumeEpisodeAlertPrompt()

        assertFalse(mediaActionsState.shouldPromptForEpisodeAlerts.value)
    }

    /** The Upcoming-timeline defect: favoriting a title for the first time must write it locally. */
    @Test
    fun testTurningFavoriteOnWritesTheTitleLocally() =
        runTest(testDispatcher) {
            val mediaActionsState = state()

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertEquals(
                listOf(MediaActionsStateTestConstant.SNAPSHOT to AccountMediaCategory.FAVORITES),
                fakeTrackedMediaRepository.trackLocallyCalls,
            )
        }

    @Test
    fun testTurningWatchlistOnWritesTheTitleLocally() =
        runTest(testDispatcher) {
            val mediaActionsState = state()

            mediaActionsState.toggleWatchlist(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertEquals(
                listOf(MediaActionsStateTestConstant.SNAPSHOT to AccountMediaCategory.WATCHLIST),
                fakeTrackedMediaRepository.trackLocallyCalls,
            )
        }

    /** Offline, the heart stays on - so the title should be on the timeline too. */
    @Test
    fun testTurningFavoriteOnWhileOfflineStillWritesTheTitleLocally() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.setFavoriteResult = Result.failure(IOException("Mock network failure"))
            val mediaActionsState = state()

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertTrue(mediaActionsState.uiState.value.isFavorite)
            assertEquals(
                listOf(MediaActionsStateTestConstant.SNAPSHOT to AccountMediaCategory.FAVORITES),
                fakeTrackedMediaRepository.trackLocallyCalls,
            )
            assertEquals(listOf(queued(AccountMediaCategory.FAVORITES, isOn = true)), fakeTrackedMediaRepository.queueOfflineToggleCalls)
        }

    /** The watchlist toggle queues under its own list, not favorites. */
    @Test
    fun testTurningWatchlistOnWhileOfflineQueuesItUnderWatchlist() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.setWatchlistResult = Result.failure(IOException("Mock network failure"))
            val mediaActionsState = state()

            mediaActionsState.toggleWatchlist(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertTrue(mediaActionsState.uiState.value.isInWatchlist)
            assertEquals(listOf(queued(AccountMediaCategory.WATCHLIST, isOn = true)), fakeTrackedMediaRepository.queueOfflineToggleCalls)
        }

    /** A real rejection rolls the heart back, so nothing may be written. */
    @Test
    fun testTurningFavoriteOnFailingOutrightWritesNothing() =
        runTest(testDispatcher) {
            fakeAccountMediaRepository.setFavoriteResult = Result.failure(forbiddenException)
            val mediaActionsState = state()

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertFalse(mediaActionsState.uiState.value.isFavorite)
            assertTrue(fakeTrackedMediaRepository.trackLocallyCalls.isEmpty())
        }

    /** Before the screen's detail has loaded there's nothing to write - only revive an existing row. */
    @Test
    fun testTurningFavoriteOnWithoutASnapshotOnlyRevivesAnExistingRow() =
        runTest(testDispatcher) {
            val mediaActionsState = state(snapshot = null)

            mediaActionsState.toggleFavorite(MediaActionsStateTestConstant.ACCOUNT_ID, MediaActionsStateTestConstant.SESSION_ID)

            assertTrue(fakeTrackedMediaRepository.trackLocallyCalls.isEmpty())
            assertEquals(
                listOf(Triple(MediaActionsStateTestConstant.MOVIE_ID.toInt(), MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)),
                fakeTrackedMediaRepository.clearPendingDeleteCalls,
            )
        }
}
