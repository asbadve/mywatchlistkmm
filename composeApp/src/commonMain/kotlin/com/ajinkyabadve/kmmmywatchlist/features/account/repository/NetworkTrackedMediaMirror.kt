package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.features.account.model.AccountSlice
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvShowSummary
import com.ajinkyabadve.kmmmywatchlist.features.account.model.UpcomingDateKind
import com.ajinkyabadve.kmmmywatchlist.features.account.model.UpcomingMediaItem
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchPageResult
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import com.ajinkyabadve.kmmmywatchlist.network.exception.HttpExceptions
import io.github.aakira.napier.Napier
import io.ktor.serialization.ContentConvertException
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.serialization.SerializationException
import kotlin.time.Clock

private object NetworkTrackedMediaMirrorConstant {
    const val LOG_TAG = "NetworkTrackedMediaMirror"
}

/**
 * The account's favorites and watchlist, fetched from TMDB and held in memory, for a platform with
 * no local tracked-media table (web - see `NetworkOnlyTrackedMediaRepositoryImpl`). Gives that
 * platform the same [upcomingMovies] and [trackedTvShows] the SQLite repository reads from its
 * table, so My Fav's Upcoming tab has something to show there (it used to be always empty on web).
 *
 * Mirrors `SqliteTrackedMediaRepositoryImpl.refreshAll`: every page of each list, up to
 * [TrackedMediaConstant.REFRESH_MAX_PAGES]; a list that fails to load keeps what it had.
 */
internal class NetworkTrackedMediaMirror(
    private val accountMediaRepository: AccountMediaRepository,
    private val today: () -> LocalDate = { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) {
    private val slices = MutableStateFlow<Map<AccountSlice, List<SearchResultItem>>>(emptyMap())

    /** Tracked movies released no earlier than the look-back window, soonest first - the same
     *  rows as the `selectUpcomingTrackedMedia` query. */
    val upcomingMovies: Flow<List<UpcomingMediaItem>> =
        slices.map { all ->
            val since = today().minus(TrackedMediaConstant.UPCOMING_LOOKBACK_DAYS, DateTimeUnit.DAY)
            all
                .filterKeys { it.mediaType == SearchMediaType.MOVIE }
                .values
                .flatten()
                .distinctBy { it.id }
                .mapNotNull { movie ->
                    movie.releaseDate
                        ?.toLocalDateOrNull()
                        ?.takeIf { it >= since }
                        ?.let { movie.toUpcomingItem(it) }
                }.sortedBy { it.date }
        }

    /** Every tracked TV show, once each - the same rows as the `selectTrackedTvShows` query. */
    val trackedTvShows: Flow<List<TrackedTvShowSummary>> =
        slices.map { all ->
            all
                .filterKeys { it.mediaType == SearchMediaType.TV }
                .values
                .flatten()
                .distinctBy { it.id }
                .map { TrackedTvShowSummary(id = it.id, title = it.displayTitle, posterPath = it.imagePath) }
        }

    suspend fun refresh(
        accountId: Long,
        sessionId: String,
    ) {
        AccountMediaCategory.entries.forEach { category ->
            listOf(SearchMediaType.MOVIE, SearchMediaType.TV).forEach { mediaType ->
                val slice = AccountSlice(category, mediaType)
                fetchAll(slice, accountId, sessionId)?.let { items -> slices.update { it + (slice to items) } }
            }
        }
    }

    /** Every page of one list, or null when a page fails (the caller then keeps the old copy). */
    private suspend fun fetchAll(
        slice: AccountSlice,
        accountId: Long,
        sessionId: String,
    ): List<SearchResultItem>? {
        val items = mutableListOf<SearchResultItem>()
        var page = 1
        try {
            do {
                val response = fetchPage(slice, accountId, sessionId, page)
                items += response.list.orEmpty()
                val totalPages = response.totalPages ?: page
                page++
            } while (page <= totalPages && page <= TrackedMediaConstant.REFRESH_MAX_PAGES)
        } catch (e: HttpExceptions) {
            return logFailure(slice, e)
        } catch (e: IOException) {
            return logFailure(slice, e)
        } catch (e: ContentConvertException) {
            return logFailure(slice, e)
        } catch (e: SerializationException) {
            return logFailure(slice, e)
        }
        return items
    }

    private suspend fun fetchPage(
        slice: AccountSlice,
        accountId: Long,
        sessionId: String,
        page: Int,
    ): SearchPageResult =
        when (slice.category) {
            AccountMediaCategory.FAVORITES ->
                if (slice.mediaType == SearchMediaType.TV) {
                    accountMediaRepository.getFavoriteTv(accountId, sessionId, page)
                } else {
                    accountMediaRepository.getFavoriteMovies(accountId, sessionId, page)
                }
            AccountMediaCategory.WATCHLIST ->
                if (slice.mediaType == SearchMediaType.TV) {
                    accountMediaRepository.getWatchlistTv(accountId, sessionId, page)
                } else {
                    accountMediaRepository.getWatchlistMovies(accountId, sessionId, page)
                }
        }

    private fun logFailure(
        slice: AccountSlice,
        throwable: Throwable,
    ): List<SearchResultItem>? {
        Napier.e(tag = NetworkTrackedMediaMirrorConstant.LOG_TAG, throwable = throwable) {
            "Failed to load ${slice.category.storageValue}/${slice.mediaType.apiValue} - keeping what was loaded before"
        }
        return null
    }
}

private fun SearchResultItem.toUpcomingItem(date: LocalDate) =
    UpcomingMediaItem(
        id = id,
        mediaType = MediaTypeConstant.MOVIE,
        title = displayTitle,
        posterPath = imagePath,
        date = date,
        dateKind = UpcomingDateKind.MOVIE_RELEASE,
    )

private fun String.toLocalDateOrNull(): LocalDate? =
    try {
        LocalDate.parse(this)
    } catch (e: IllegalArgumentException) {
        null
    }
