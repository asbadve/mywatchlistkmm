package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.testing.asSnapshot
import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchPageResult
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The web Favorites/Watchlist grids filter out titles being removed ([NetworkTrackedMediaStore]),
 * as the SQLite grids skip `pendingDelete` rows - only that title, only in that list.
 */
class NetworkOnlyTrackedMediaRepositoryImplTest {
    private val account =
        FakeAccountMediaRepository().apply {
            favoriteMoviesResult = Result.success(page(MOVIE, OTHER_MOVIE))
            watchlistMoviesResult = Result.success(page(MOVIE))
        }
    private val store = NetworkTrackedMediaStore()
    private val grid = NetworkOnlyTrackedMediaRepositoryImpl(account, NetworkPagingInvalidator(), store)
    private val detailScreen = NetworkOnlyTrackedMediaRepositoryImpl(account, NetworkPagingInvalidator(), store)

    private suspend fun titles(category: AccountMediaCategory) =
        grid.pagedFlow(category, SearchMediaType.MOVIE, ACCOUNT_ID, SESSION_ID).asSnapshot().map { it.title }

    @Test
    fun testPendingRemoval_hidesOnlyThatTitleInThatList() =
        runTest {
            detailScreen.markPendingDelete(MOVIE.id, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)

            assertEquals(listOf(OTHER_MOVIE.title), titles(AccountMediaCategory.FAVORITES))
            assertEquals(listOf(MOVIE.title), titles(AccountMediaCategory.WATCHLIST))
        }

    @Test
    fun testFailedRemoval_showsTheTitleAgain() =
        runTest {
            detailScreen.markPendingDelete(MOVIE.id, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)

            detailScreen.clearPendingDelete(MOVIE.id, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)

            assertEquals(listOf(MOVIE.title, OTHER_MOVIE.title), titles(AccountMediaCategory.FAVORITES))
        }

    @Test
    fun testAddedBackAfterARemoval_showsTheTitleAgain() =
        runTest {
            detailScreen.markPendingDelete(MOVIE.id, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)

            detailScreen.trackLocally(
                TrackedMediaSnapshot(
                    id = MOVIE.id,
                    mediaType = MediaTypeConstant.MOVIE,
                    title = MOVIE.title.orEmpty(),
                    posterPath = null,
                    releaseDate = null,
                    voteAverage = 0.0,
                ),
                AccountMediaCategory.FAVORITES,
            )

            assertEquals(listOf(MOVIE.title, OTHER_MOVIE.title), titles(AccountMediaCategory.FAVORITES))
        }

    private companion object {
        const val ACCOUNT_ID = 1L
        const val SESSION_ID = "session"
        val MOVIE = SearchResultItem(id = 27205, mediaTypeRaw = MediaTypeConstant.MOVIE, title = "Inception")
        val OTHER_MOVIE = SearchResultItem(id = 155, mediaTypeRaw = MediaTypeConstant.MOVIE, title = "The Dark Knight")

        fun page(vararg items: SearchResultItem) = SearchPageResult(page = 1, list = items.toList(), totalPages = 1)
    }
}
