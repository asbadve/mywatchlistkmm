package com.ajinkyabadve.kmmmywatchlist.features.account.screen

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilDoesNotExist
import androidx.compose.ui.test.waitUntilExactlyOneExists
import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeAccountMediaRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeTrackedMediaRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkOnlyTrackedMediaRepositoryImpl
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkPagingInvalidator
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkTrackedMediaStore
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchPageResult
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class AccountFavoritesWatchlistTabUiTest {
    // AccountMediaListScreenModel's `pagedItems` uses `.cachedIn(viewModelScope)`, which needs a
    // live coroutine on `Dispatchers.Main` to actually pull from the upstream Flow - same reason
    // MovieDetailScreenUiTest sets this, just newly load-bearing here (the pre-Paging3 version of
    // this ScreenModel didn't depend on a long-lived Main-dispatcher coroutine the same way).

    private fun testSession() = UserSession(sessionId = "session", accountId = 1L, username = "u", name = "n")

    @Test
    fun testTappingAFavoriteMovieNavigatesToItsDetail() =
        runComposeUiTest {
            val fake = FakeTrackedMediaRepository()
            fake.seedPaged(
                AccountMediaCategory.FAVORITES,
                SearchMediaType.MOVIE,
                listOf(SearchResultItem(id = MOVIE_ID, mediaTypeRaw = MediaTypeConstant.MOVIE, title = MOVIE_TITLE)),
            )
            var selectedMovieId: Long? = null
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = { selectedMovieId = it },
                    onTvSelected = {},
                    trackedMediaRepository = fake,
                )
            }
            waitUntilExactlyOneExists(hasText(MOVIE_TITLE))

            onNodeWithText(MOVIE_TITLE).performClick()

            assertEquals(MOVIE_ID.toLong(), selectedMovieId)
        }

    /**
     * The pull-to-refresh gesture itself is threshold/velocity-based and not reliably reproducible
     * headless (a `swipeDown()` short of that threshold is a no-op no matter how it's tuned) - this
     * only proves the grid is wrapped in the drag-to-refresh surface at all. What `onRefresh`
     * actually does - `lazyPagingItems.refresh()`, discarding pagination progress and re-fetching
     * page one via `TrackedMediaRemoteMediator` - is covered directly by
     * `TrackedMediaRemoteMediatorTest.testRefreshUpsertsThePageAndStoresTheNextKey`.
     */
    @Test
    fun testGridIsWrappedInPullToRefresh() =
        runComposeUiTest {
            val fake = FakeTrackedMediaRepository()
            fake.seedPaged(
                AccountMediaCategory.FAVORITES,
                SearchMediaType.MOVIE,
                listOf(SearchResultItem(id = MOVIE_ID, mediaTypeRaw = MediaTypeConstant.MOVIE, title = MOVIE_TITLE)),
            )
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = {},
                    onTvSelected = {},
                    trackedMediaRepository = fake,
                )
            }

            onNodeWithTag(AccountFavoritesWatchlistTabConstant.PULL_TO_REFRESH_TAG).assertExists()
        }

    /**
     * `QueryPagingSource` (see `TrackedMediaRepository.pagedFlow`) auto-invalidates whenever
     * anything writes to the underlying `trackedMedia` table - this reproduces that directly: a
     * title favorited elsewhere (modeled here as a second `seedPaged` call on the same fake, while
     * this tab stays mounted and its `ScreenModel` instance unchanged) now appears without any
     * manual refresh, unlike the pre-Paging3 version of this screen which needed an explicit
     * remount-triggered `refresh()` call to pick this up.
     */
    @Test
    fun testANewlyFavoritedTitleAppearsWithoutAManualRefresh() =
        runComposeUiTest {
            val fake = FakeTrackedMediaRepository()
            fake.seedPaged(
                AccountMediaCategory.FAVORITES,
                SearchMediaType.MOVIE,
                listOf(SearchResultItem(id = 1, mediaTypeRaw = MediaTypeConstant.MOVIE, title = OLD_TITLE)),
            )
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = {},
                    onTvSelected = {},
                    trackedMediaRepository = fake,
                )
            }
            waitUntilExactlyOneExists(hasText(OLD_TITLE))

            // A different title gets favorited elsewhere (e.g. from a detail screen) - modeled as a
            // write to the same local table this tab's PagingSource reads from.
            fake.seedPaged(
                AccountMediaCategory.FAVORITES,
                SearchMediaType.MOVIE,
                listOf(SearchResultItem(id = 2, mediaTypeRaw = MediaTypeConstant.MOVIE, title = NEW_TITLE)),
            )
            waitUntilExactlyOneExists(hasText(NEW_TITLE))
        }

    @Test
    fun testUpcomingMovieShowsUpcomingBadgeAndReleasedMovieDoesNot() =
        runComposeUiTest {
            val fake = FakeTrackedMediaRepository()
            fake.seedPaged(
                AccountMediaCategory.FAVORITES,
                SearchMediaType.MOVIE,
                listOf(
                    SearchResultItem(
                        id = 1,
                        mediaTypeRaw = MediaTypeConstant.MOVIE,
                        title = UPCOMING_MOVIE_TITLE,
                        releaseDate = FAR_FUTURE_DATE,
                    ),
                    SearchResultItem(id = 2, mediaTypeRaw = MediaTypeConstant.MOVIE, title = MOVIE_TITLE, releaseDate = PAST_DATE),
                ),
            )
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = {},
                    onTvSelected = {},
                    trackedMediaRepository = fake,
                )
            }
            waitUntilExactlyOneExists(hasText(UPCOMING_BADGE_TEXT))
        }

    /**
     * The web build, where the grid pages TMDB directly: a title removed from a detail screen
     * (through its own repository instance) must leave the grid without a page reload. It used to
     * stay until the user reloaded - nothing told the network-backed grid anything had changed.
     */
    @Test
    fun testNetworkOnlyGrid_dropsATitleRemovedThroughAnotherRepository() =
        runComposeUiTest {
            val account =
                FakeAccountMediaRepository().apply {
                    favoriteMoviesResult =
                        Result.success(pageOf(SearchResultItem(id = MOVIE_ID, mediaTypeRaw = MediaTypeConstant.MOVIE, title = MOVIE_TITLE)))
                }
            val invalidator = NetworkPagingInvalidator()
            val store = NetworkTrackedMediaStore()
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = {},
                    onTvSelected = {},
                    trackedMediaRepository = NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store),
                )
            }
            waitUntilExactlyOneExists(hasText(MOVIE_TITLE))

            // Unfavorited on its detail page: TMDB no longer lists it, and the detail screen's own
            // repository confirms the removal.
            account.favoriteMoviesResult = Result.success(pageOf())
            NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store)
                .confirmDelete(MOVIE_ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)

            waitUntilDoesNotExist(hasText(MOVIE_TITLE))
        }

    /**
     * As above, but the way it happens in the app: the title is removed on a detail screen opened
     * on top of the grid, so the grid is off screen - kept only by its screen model's cache - when
     * the change lands, and must show it on coming back.
     */
    @Test
    fun testNetworkOnlyGrid_offScreenDuringTheRemoval_dropsTheTitleOnReturn() =
        runComposeUiTest {
            val account =
                FakeAccountMediaRepository().apply {
                    favoriteMoviesResult =
                        Result.success(pageOf(SearchResultItem(id = MOVIE_ID, mediaTypeRaw = MediaTypeConstant.MOVIE, title = MOVIE_TITLE)))
                }
            val invalidator = NetworkPagingInvalidator()
            val store = NetworkTrackedMediaStore()
            var gridShown by mutableStateOf(true)
            setContent {
                if (gridShown) {
                    AccountFavoritesWatchlistTab(
                        category = AccountMediaCategory.FAVORITES,
                        session = testSession(),
                        onMovieSelected = {},
                        onTvSelected = {},
                        trackedMediaRepository = NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store),
                    )
                }
            }
            waitUntilExactlyOneExists(hasText(MOVIE_TITLE))

            gridShown = false
            waitForIdle()
            account.favoriteMoviesResult = Result.success(pageOf())
            NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store)
                .confirmDelete(MOVIE_ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)
            gridShown = true

            waitUntilDoesNotExist(hasText(MOVIE_TITLE))
        }

    /**
     * Unfavoriting hides the title from the grid at once - before TMDB answers, and even if the
     * detail screen is gone before it does (its confirmation is then never run). On web it used to
     * stay until a page reload when the user went back straight after the tap.
     */
    @Test
    fun testNetworkOnlyGrid_hidesATitleTheMomentItsRemovalStarts() =
        runComposeUiTest {
            val account =
                FakeAccountMediaRepository().apply {
                    // TMDB still lists it: the removal has not reached it yet.
                    favoriteMoviesResult =
                        Result.success(pageOf(SearchResultItem(id = MOVIE_ID, mediaTypeRaw = MediaTypeConstant.MOVIE, title = MOVIE_TITLE)))
                }
            val invalidator = NetworkPagingInvalidator()
            val store = NetworkTrackedMediaStore()
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = {},
                    onTvSelected = {},
                    trackedMediaRepository = NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store),
                )
            }
            waitUntilExactlyOneExists(hasText(MOVIE_TITLE))
            val detailScreens = NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store)

            detailScreens.markPendingDelete(MOVIE_ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)
            waitUntilDoesNotExist(hasText(MOVIE_TITLE))

            // TMDB refused the removal: the title comes back.
            detailScreens.clearPendingDelete(MOVIE_ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)
            waitUntilExactlyOneExists(hasText(MOVIE_TITLE))
        }

    /** As above, for a title favorited elsewhere: it must appear without a reload. */
    @Test
    fun testNetworkOnlyGrid_showsATitleAddedThroughAnotherRepository() =
        runComposeUiTest {
            val old = SearchResultItem(id = 1, mediaTypeRaw = MediaTypeConstant.MOVIE, title = OLD_TITLE)
            val new = SearchResultItem(id = 2, mediaTypeRaw = MediaTypeConstant.MOVIE, title = NEW_TITLE)
            val account = FakeAccountMediaRepository().apply { favoriteMoviesResult = Result.success(pageOf(old)) }
            val invalidator = NetworkPagingInvalidator()
            val store = NetworkTrackedMediaStore()
            setContent {
                AccountFavoritesWatchlistTab(
                    category = AccountMediaCategory.FAVORITES,
                    session = testSession(),
                    onMovieSelected = {},
                    onTvSelected = {},
                    trackedMediaRepository = NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store),
                )
            }
            waitUntilExactlyOneExists(hasText(OLD_TITLE))

            account.favoriteMoviesResult = Result.success(pageOf(new, old))
            NetworkOnlyTrackedMediaRepositoryImpl(account, invalidator, store).trackLocally(
                TrackedMediaSnapshot(
                    id = new.id,
                    mediaType = MediaTypeConstant.MOVIE,
                    title = NEW_TITLE,
                    posterPath = null,
                    releaseDate = null,
                    voteAverage = 0.0,
                ),
                AccountMediaCategory.FAVORITES,
            )

            waitUntilExactlyOneExists(hasText(NEW_TITLE))
        }

    private fun pageOf(vararg items: SearchResultItem) = SearchPageResult(page = 1, list = items.toList(), totalPages = 1)

    private companion object {
        const val OLD_TITLE = "Old Favorite"
        const val NEW_TITLE = "New Favorite"
        const val MOVIE_ID = 11
        const val MOVIE_TITLE = "Star Wars"
        const val UPCOMING_MOVIE_TITLE = "Not Out Yet"
        const val FAR_FUTURE_DATE = "2099-01-01"
        const val PAST_DATE = "2010-01-01"
        const val UPCOMING_BADGE_TEXT = "Upcoming"
    }
}
