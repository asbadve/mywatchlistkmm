package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.ajinkyabadve.kmmmywatchlist.features.account.model.NetworkPendingRemoval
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
import kotlinx.coroutines.flow.update

private object NetworkOnlyTrackedMediaConstant {
    // TMDB's page size is fixed (not configurable via the API).
    const val PAGE_SIZE = 20
}

/**
 * Web-only stand-in for [SqliteTrackedMediaRepositoryImpl] - see `createTrackedMediaRepository`'s
 * kdoc (in commonMain's TrackedMediaRepository.kt) for why the web target skips SQLite entirely
 * rather than fighting sql.js/WebWorkerDriver's build and bundling cost for a platform with no
 * offline story to begin with. [pagedFlow] fetches TMDB directly, one page at a time, with no
 * local mirror behind it. In place of the SQLite row writes: [markPendingDelete]/[clearPendingDelete]
 * hide and unhide a title through [store] (see [NetworkTrackedMediaStore]), and every change
 * reloads the grids through [pagingInvalidator] (see [NetworkPagingInvalidator]). [updatePollState] is a no-op. So are
 * [queueOfflineToggle]/[clearQueuedToggle]/[observeQueuedToggles]/[sendQueuedToggles]: nothing persists across a page load to hold a queue.
 * My Fav's Upcoming tab reads [observeUpcoming]/[observeTrackedTvShows] from a [NetworkTrackedMediaMirror]
 * that [refreshAll] fills - an in-memory copy of the account lists, refetched each time the tab opens.
 * Lives in commonMain, though only the web factory creates it, so it can be unit-tested on the JVM.
 */
internal class NetworkOnlyTrackedMediaRepositoryImpl(
    private val accountMediaRepository: AccountMediaRepository,
    private val pagingInvalidator: NetworkPagingInvalidator,
    private val store: NetworkTrackedMediaStore,
) : TrackedMediaRepository {
    private val mirror = NetworkTrackedMediaMirror(accountMediaRepository)

    override fun pagedFlow(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
    ): Flow<PagingData<SearchResultItem>> {
        val gridSources =
            pagingInvalidator.register {
                NetworkPagingSource { page ->
                    val response = fetchPage(category, mediaType, accountId, sessionId, page)
                    // Skip titles being removed, as the SQLite query skips pendingDelete rows. (Not a
                    // PagingData.filter on the flow: the screen model caches it after this, and
                    // Paging only lets a filter be re-applied to cached data.)
                    val hidden = store.pendingRemovals.value
                    val shown = response.list.orEmpty().filterNot { NetworkPendingRemoval(it.id, mediaType.apiValue, category) in hidden }
                    shown to response.totalPages
                }
            }
        // initialLoadSize defaults to pageSize * 3 - see SqliteTrackedMediaRepositoryImpl's
        // identical comment for why this is pinned to one page instead.
        return Pager(
            config =
                PagingConfig(
                    pageSize = NetworkOnlyTrackedMediaConstant.PAGE_SIZE,
                    initialLoadSize = NetworkOnlyTrackedMediaConstant.PAGE_SIZE,
                ),
            // A lambda, not the factory itself: it is a function type on the JVM but not on JS.
            pagingSourceFactory = { gridSources() },
        ).flow
    }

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

    // Hides the title the moment it is tapped, as the SQLite pendingDelete flag does.
    override suspend fun markPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        store.pendingRemovals.update { it + NetworkPendingRemoval(id, mediaType, category) }
        pagingInvalidator.invalidateAll()
    }

    // The removal failed (or the title is back): show it again.
    override suspend fun clearPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        store.pendingRemovals.update { it - NetworkPendingRemoval(id, mediaType, category) }
        pagingInvalidator.invalidateAll()
    }

    // Called once TMDB has the addition (or, offline, once it is queued) - reload the grids so the
    // title shows up, as the SQLite row write does elsewhere.
    override suspend fun trackLocally(
        snapshot: TrackedMediaSnapshot,
        category: AccountMediaCategory,
    ) {
        clearPendingDelete(snapshot.id, snapshot.mediaType, category) // also reloads the grids
    }

    // No local table on web: unknown, not "in no list" - the icons wait for account_states.
    override suspend fun trackedCategories(
        id: Int,
        mediaType: String,
    ): Set<AccountMediaCategory>? = null

    // Called once TMDB has confirmed the removal. The title is already hidden (markPendingDelete) and
    // stays so; reloading brings the rest of the grid in line with TMDB.
    override suspend fun confirmDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) = pagingInvalidator.invalidateAll()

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
