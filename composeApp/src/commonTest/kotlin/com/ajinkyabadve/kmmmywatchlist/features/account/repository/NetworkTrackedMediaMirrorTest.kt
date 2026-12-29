package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchPageResult
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

/** The web Upcoming tab's data: it was always empty, as web keeps no local account lists. */
class NetworkTrackedMediaMirrorTest {
    private val accountMedia = FakeAccountMediaRepository()
    private val mirror = NetworkTrackedMediaMirror(accountMedia, today = { TODAY })

    private fun page(vararg items: SearchResultItem) = Result.success(SearchPageResult(list = items.toList(), totalPages = 1))

    private fun movie(
        id: Int,
        releaseDate: String?,
    ) = SearchResultItem(id = id, title = "$MOVIE_PREFIX$id", releaseDate = releaseDate)

    private fun show(id: Int) = SearchResultItem(id = id, name = "$SHOW_PREFIX$id", firstAirDate = OLD_DATE)

    @Test
    fun testUpcomingMoviesComeFromBothListsOnceEachSoonestFirst() =
        runTest {
            accountMedia.favoriteMoviesResult = page(movie(LATER_ID, LATER_DATE), movie(SOON_ID, SOON_DATE))
            accountMedia.watchlistMoviesResult = page(movie(SOON_ID, SOON_DATE), movie(RECENT_ID, RECENT_DATE))

            mirror.refresh(ACCOUNT_ID, SESSION_ID)

            assertEquals(listOf(RECENT_ID, SOON_ID, LATER_ID), mirror.upcomingMovies.first().map { it.id })
        }

    /** Same window as the SQLite query: released within the look-back period, or still to come. */
    @Test
    fun testMoviesOutsideTheLookBackOrWithoutADateAreLeftOut() =
        runTest {
            accountMedia.favoriteMoviesResult =
                page(movie(OLD_ID, OLD_DATE), movie(BLANK_ID, ""), movie(NULL_ID, null), movie(SOON_ID, SOON_DATE))

            mirror.refresh(ACCOUNT_ID, SESSION_ID)

            assertEquals(listOf(SOON_ID), mirror.upcomingMovies.first().map { it.id })
        }

    @Test
    fun testTrackedShowsComeFromBothListsOnceEachAndNotAsMovies() =
        runTest {
            accountMedia.favoriteTvResult = page(show(SHOW_A_ID), show(SHOW_B_ID))
            accountMedia.watchlistTvResult = page(show(SHOW_B_ID))

            mirror.refresh(ACCOUNT_ID, SESSION_ID)

            assertEquals(listOf(SHOW_A_ID, SHOW_B_ID), mirror.trackedTvShows.first().map { it.id })
            assertEquals(
                "$SHOW_PREFIX$SHOW_A_ID",
                mirror.trackedTvShows
                    .first()
                    .first()
                    .title,
            )
            assertEquals(emptyList(), mirror.upcomingMovies.first())
        }

    /** A list that fails to load keeps what the last refresh found, rather than emptying the tab. */
    @Test
    fun testAListThatFailsToLoadKeepsItsPreviousCopy() =
        runTest {
            accountMedia.favoriteMoviesResult = page(movie(SOON_ID, SOON_DATE))
            mirror.refresh(ACCOUNT_ID, SESSION_ID)

            accountMedia.favoriteMoviesResult = Result.failure(IOException(NETWORK_ERROR))
            mirror.refresh(ACCOUNT_ID, SESSION_ID)

            assertEquals(listOf(SOON_ID), mirror.upcomingMovies.first().map { it.id })
        }

    private companion object {
        const val ACCOUNT_ID = 1L
        const val SESSION_ID = "session"
        val TODAY = LocalDate(2026, 12, 27)
        const val MOVIE_PREFIX = "Movie "
        const val SHOW_PREFIX = "Show "
        const val SOON_ID = 1
        const val SOON_DATE = "2027-01-16"
        const val LATER_ID = 2
        const val LATER_DATE = "2028-10-01"
        const val RECENT_ID = 3

        // Within the 180-day look-back: opened elsewhere, maybe not yet in the viewer's region.
        const val RECENT_DATE = "2026-10-01"
        const val OLD_ID = 4
        const val OLD_DATE = "2020-01-01"
        const val BLANK_ID = 5
        const val NULL_ID = 6
        const val SHOW_A_ID = 10
        const val SHOW_B_ID = 11
        const val NETWORK_ERROR = "offline"
    }
}
