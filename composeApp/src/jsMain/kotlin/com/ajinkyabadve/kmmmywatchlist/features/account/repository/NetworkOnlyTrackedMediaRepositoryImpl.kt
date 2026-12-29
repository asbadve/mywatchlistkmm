package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.ajinkyabadve.kmmmywatchlist.features.account.model.QueuedToggle
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvPollCandidate
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvShowSummary
import com.ajinkyabadve.kmmmywatchlist.features.account.model.UpcomingMediaItem
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchPageResult
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private object NetworkOnlyTrackedMediaConstant {
    // TMDB's page size is fixed (not configurable via the API).
    const val PAGE_SIZE = 20
}

/**
 * Web-only stand-in for [SqliteTrackedMediaRepositoryImpl] - see `createTrackedMediaRepository`'s
 * kdoc (in commonMain's TrackedMediaRepository.kt) for why the web target skips SQLite entirely
 * rather than fighting sql.js/WebWorkerDriver's build and bundling cost for a platform with no
 * offline story to begin with. [pagedFlow] fetches TMDB directly, one page at a time, with no
 * local mirror behind it - so there's nothing for [markPendingDelete]/[clearPendingDelete]/
 * [trackLocally]/[confirmDelete]/[updatePollState] to update either; they're no-ops here. So are
 * [queueOfflineToggle]/[clearQueuedToggle]/[observeQueuedToggles]/[sendQueuedToggles]: nothing persists across a page load to hold a queue.
 * My Fav's Upcoming tab reads [observeUpcoming]/[observeTrackedTvShows] from a [NetworkTrackedMediaMirror]
 * that [refreshAll] fills - an in-memory copy of the account lists, refetched each time the tab opens.
 */
internal class NetworkOnlyTrackedMediaRepositoryImpl(
    private val accountMediaRepository: AccountMediaRepository,
) : TrackedMediaRepository {
    private val mirror = NetworkTrackedMediaMirror(accountMediaRepository)

    override fun pagedFlow(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
    ): Flow<PagingData<SearchResultItem>> =
        // initialLoadSize defaults to pageSize * 3 - see SqliteTrackedMediaRepositoryImpl's
        // identical comment for why this is pinned to one page instead.
        Pager(
            PagingConfig(
                pageSize = NetworkOnlyTrackedMediaConstant.PAGE_SIZE,
                initialLoadSize = NetworkOnlyTrackedMediaConstant.PAGE_SIZE,
            ),
        ) {
            NetworkPagingSource { page ->
                val response = fetchPage(category, mediaType, accountId, sessionId, page)
                response.list.orEmpty() to response.totalPages
            }
        }.flow

    override suspend fun updatePollState(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        nextEpisodeAirDate: String?,
        creditIds: String?,
    ) = Unit

    // No local table to enumerate on web - the notification poller simply has nothing to poll here.
    override suspend fun trackedTvForPolling(): List<TrackedTvPollCandidate> = emptyList()

    override suspend fun resetAllTvPollStateForDebug() = Unit

    override suspend fun updatePollStateForMediaType(
        id: Int,
        mediaType: String,
        nextEpisodeAirDate: String?,
    ) = Unit

    override suspend fun updateLastKnownStatusForMediaType(
        id: Int,
        mediaType: String,
        status: String?,
    ) = Unit

    override suspend fun markPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) = Unit

    override suspend fun clearPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) = Unit

    override suspend fun trackLocally(
        snapshot: TrackedMediaSnapshot,
        category: AccountMediaCategory,
    ) = Unit

    // No local table on web - the icons rely on account_states alone, as before.
    override suspend fun trackedCategories(
        id: Int,
        mediaType: String,
    ): Set<AccountMediaCategory> = emptySet()

    override suspend fun confirmDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) = Unit

    override suspend fun queueOfflineToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
        isOn: Boolean,
    ) = Unit

    override suspend fun clearQueuedToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
    ) = Unit

    override fun observeQueuedToggles(
        accountId: Long,
        category: AccountMediaCategory,
    ): Flow<List<QueuedToggle>> = flowOf(emptyList())

    // Nothing is ever queued on web, so there's never anything left to send.
    override suspend fun sendQueuedToggles(
        accountId: Long,
        sessionId: String,
    ): Boolean = true

    // Upcoming tab: from the in-memory copy [refreshAll] fetches. These used to return empty lists
    // for want of a local table, which left the tab always empty on web.
    override fun observeUpcoming(): Flow<List<UpcomingMediaItem>> = mirror.upcomingMovies

    override fun observeTrackedTvShows(): Flow<List<TrackedTvShowSummary>> = mirror.trackedTvShows

    override suspend fun refreshAll(
        accountId: Long,
        sessionId: String,
    ) = mirror.refresh(accountId, sessionId)

    private suspend fun fetchPage(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
        page: Int,
    ): SearchPageResult =
        when (category) {
            AccountMediaCategory.FAVORITES ->
                when (mediaType) {
                    SearchMediaType.MOVIE -> accountMediaRepository.getFavoriteMovies(accountId, sessionId, page)
                    SearchMediaType.TV -> accountMediaRepository.getFavoriteTv(accountId, sessionId, page)
                    SearchMediaType.PERSON -> error("Favorites has no person media type")
                }

            AccountMediaCategory.WATCHLIST ->
                when (mediaType) {
                    SearchMediaType.MOVIE -> accountMediaRepository.getWatchlistMovies(accountId, sessionId, page)
                    SearchMediaType.TV -> accountMediaRepository.getWatchlistTv(accountId, sessionId, page)
                    SearchMediaType.PERSON -> error("Watchlist has no person media type")
                }
        }
}
