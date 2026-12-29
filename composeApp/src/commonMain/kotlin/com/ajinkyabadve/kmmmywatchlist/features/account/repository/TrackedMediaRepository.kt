package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import app.cash.sqldelight.async.coroutines.awaitAsList
import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.paging3.QueryPagingSource
import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.db.AppDatabaseProvider
import com.ajinkyabadve.kmmmywatchlist.db.MyDatabase
import com.ajinkyabadve.kmmmywatchlist.db.MyDatabaseQueries
import com.ajinkyabadve.kmmmywatchlist.db.SelectUpcomingTrackedMedia
import com.ajinkyabadve.kmmmywatchlist.db.TrackedMedia
import com.ajinkyabadve.kmmmywatchlist.features.account.model.QueuedToggle
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvPollCandidate
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvShowSummary
import com.ajinkyabadve.kmmmywatchlist.features.account.model.UpcomingDateKind
import com.ajinkyabadve.kmmmywatchlist.features.account.model.UpcomingMediaItem
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import com.ajinkyabadve.kmmmywatchlist.network.exception.HttpExceptions
import io.github.aakira.napier.Napier
import io.ktor.serialization.ContentConvertException
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.serialization.SerializationException
import kotlin.time.Clock

internal object TrackedMediaConstant {
    /** How far before today [TrackedMediaRepository.observeUpcoming] looks on the primary date -
     *  enough for a movie that opened elsewhere to still be listed until it reaches the viewer's
     *  region (international windows run up to a few months). */
    const val UPCOMING_LOOKBACK_DAYS = 180

    const val CATEGORY_FAVORITE = "favorite"
    const val CATEGORY_WATCHLIST = "watchlist"

    // TMDB's page size is fixed (not configurable via the API) - matching it exactly means each
    // RemoteMediator fetch lines up with one local Paging window instead of a partial one.
    const val PAGE_SIZE = 20

    /** How many pages per favorites/watchlist slice [TrackedMediaRepository.refreshAll] fetches -
     *  enough for any real account (20 per page), bounded so one visit can't fan out unbounded. */
    const val REFRESH_MAX_PAGES = 10
}

/**
 * Local SQLite mirror of a signed-in user's favorites/watchlist (see
 * `docs/local-storage-plan.html` and `shipped_features.md` item 2) - a read-cache for
 * instant local paint plus a home for shipped_features.md item 3's per-item poll state,
 * not a source of truth. [pagedFlow]/[TrackedMediaRemoteMediator] are what keep it in sync with
 * TMDB. The only writes to TMDB from here are the offline toggles [queueOfflineToggle] queued, sent
 * by [TrackedMediaOutboxFlusher] before a refresh.
 */
interface TrackedMediaRepository {
    /**
     * Paging3-backed source for the Favorites/Watchlist grid - fetches only the page the grid has
     * actually scrolled to, via [TrackedMediaRemoteMediator], and reads back through a
     * `QueryPagingSource` over the local table. One (category, mediaType) slice at a time,
     * matching the grid's Movie/TV chip - see `MyDatabase.sq`'s `selectByCategoryPaged`.
     */
    fun pagedFlow(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
    ): Flow<PagingData<SearchResultItem>>

    suspend fun updatePollState(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        nextEpisodeAirDate: String?,
        creditIds: String?,
    )

    /**
     * The notification poller's candidate set: every non-deleted tracked TV show, deduplicated
     * across favorite/watchlist (a show tracked under both is only polled once) - see
     * `MyDatabase.sq`'s `selectTrackedTvForPolling` kdoc. Empty on the web target, which has no
     * local table to enumerate - see `NetworkOnlyTrackedMediaRepositoryImpl`'s kdoc.
     */
    suspend fun trackedTvForPolling(): List<TrackedTvPollCandidate>

    /** Debug-only: forgets every tracked TV show's last-seen air date, so the next poll treats its
     *  current next-episode as newly announced again - see AccountScreen's "Poll episode
     *  notifications now" row and `MyDatabase.sq`'s `resetAllTvPollStateForDebug` kdoc. */
    suspend fun resetAllTvPollStateForDebug()

    /** Poller-only write: updates every category row for this (id, mediaType) at once - see
     *  `updatePollStateForMediaType`'s kdoc in `MyDatabase.sq` for why category is deliberately
     *  not part of this call, unlike [updatePollState]. */
    suspend fun updatePollStateForMediaType(
        id: Int,
        mediaType: String,
        nextEpisodeAirDate: String?,
    )

    /** Poller-only write, same category-agnostic reasoning as [updatePollStateForMediaType]. */
    suspend fun updateLastKnownStatusForMediaType(
        id: Int,
        mediaType: String,
        status: String?,
    )

    /**
     * Hides [id]/[mediaType]/[category] from [pagedFlow] immediately and queues it for removal
     * from TMDB - call this right after a favorite/watchlist toggle turns a title off, before the
     * network call even resolves, so the local list drops it whether or not the device is online.
     */
    suspend fun markPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    )

    /** Undoes [markPendingDelete] - for a toggle-back-on before the removal ever reached TMDB. */
    suspend fun clearPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    )

    /**
     * Writes [snapshot] into [category] locally, right after a favorite/watchlist toggle turns a
     * title on - so screens that only read the local table (the Upcoming timeline) show it at once
     * instead of after the next [refreshAll]. Also revives a row [markPendingDelete] had queued,
     * for a toggle-back-on before that removal reached TMDB.
     *
     * The row is written as already-synced (no pending flag). An offline toggle is also queued
     * with [queueOfflineToggle], which keeps the row through a refresh until it reaches TMDB;
     * without a queued toggle, the next complete [refreshAll] drops a row TMDB doesn't have.
     */
    suspend fun trackLocally(
        snapshot: TrackedMediaSnapshot,
        category: AccountMediaCategory,
    )

    /**
     * The lists [id]/[mediaType] is in on this device - rows hidden by a pending removal excluded,
     * offline additions included. The detail screen's favorite/watchlist icons show this before
     * TMDB's `account_states` answers, and instead of it when offline. `null` when this device keeps
     * no record to answer from (web): the icons then stay a loading placeholder until TMDB answers,
     * rather than showing "off" for a title that may well be in your lists.
     */
    suspend fun trackedCategories(
        id: Int,
        mediaType: String,
    ): Set<AccountMediaCategory>?

    /** Hard-deletes a row [markPendingDelete] queued, once its removal is confirmed with TMDB. */
    suspend fun confirmDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    )

    /**
     * Queues a favorite/watchlist toggle that failed for lack of connectivity, so it is sent to
     * TMDB before the next [refreshAll] instead of being undone by it, and kept through any
     * paged-grid refresh until then - see [TrackedMediaOutboxFlusher]. Replaces any toggle already
     * queued for the same title and list.
     */
    suspend fun queueOfflineToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
        isOn: Boolean,
    )

    /** Drops a toggle [queueOfflineToggle] queued - for a later toggle that reached TMDB directly. */
    suspend fun clearQueuedToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
    )

    /**
     * The toggles still queued for [category] - drives the Favorites/Watchlist grid's "not synced"
     * markers and waiting count. Emits again whenever the queue changes, so a marker clears on its
     * own once [sendQueuedToggles] gets the change to TMDB.
     */
    fun observeQueuedToggles(
        accountId: Long,
        category: AccountMediaCategory,
    ): Flow<List<QueuedToggle>>

    /**
     * Sends every queued toggle to TMDB now - see [TrackedMediaOutboxFlusher]. Returns true when
     * nothing is left queued for this account (all sent, or dropped as rejected), false when some
     * are still waiting (offline, or the session was rejected), so a background job knows to retry.
     */
    suspend fun sendQueuedToggles(
        accountId: Long,
        sessionId: String,
    ): Boolean

    /**
     * future_features_checklist.md item 18: every tracked movie whose TMDB primary release date is
     * at most [TrackedMediaConstant.UPCOMING_LOOKBACK_DAYS] old, soonest first - the candidates
     * for the Upcoming tab, which re-dates each one to the viewer's regional release and drops the
     * ones already out there (see `MyDatabase.sq`'s `selectUpcomingTrackedMedia` kdoc). Movie-only: a TV show's *next*
     * episode date alone can't list every unreleased episode of its current season, so TV is
     * covered by [observeTrackedTvShows] instead, combined with cached season data at the
     * ScreenModel layer. Purely local/reactive, no network call. Empty on the web target, which has
     * no local table to enumerate - see `NetworkOnlyTrackedMediaRepositoryImpl`'s kdoc.
     */
    fun observeUpcoming(): Flow<List<UpcomingMediaItem>>

    /**
     * Every currently tracked TV show, regardless of poll state - see `MyDatabase.sq`'s
     * `selectTrackedTvShows` kdoc. Used to build the "Upcoming" tab's per-episode entries from
     * cached season data (`TvDetailCacheRepository.observeSeasons`), since this repository has no
     * per-episode dates of its own. Empty on the web target - see
     * `NetworkOnlyTrackedMediaRepositoryImpl`'s kdoc.
     */
    fun observeTrackedTvShows(): Flow<List<TrackedTvShowSummary>>

    /**
     * Re-syncs every favorites/watchlist slice from TMDB into the local table, so screens that only
     * read the table (the "Upcoming" tab) see changes without the user first opening the paged
     * Favorites/Watchlist grids. Writes exactly what the grids' `TrackedMediaRemoteMediator` writes.
     * Sends the toggles [queueOfflineToggle] queued first, so the refresh sees them on TMDB.
     * A slice is only pruned of removed titles when all its pages were fetched; on any network
     * failure the slice keeps whatever it already had.
     */
    suspend fun refreshAll(
        accountId: Long,
        sessionId: String,
    )
}

/**
 * [TrackedMediaRepository] resolves to [SqliteTrackedMediaRepositoryImpl] everywhere except the
 * web target, which skips local storage entirely - see jsMain's `NetworkOnlyTrackedMediaRepositoryImpl`
 * kdoc for why (sql.js/WebWorkerDriver's build/bundling cost wasn't worth it for a platform with no
 * offline story to begin with). Callers never see the difference - same public class name, same
 * constructor, chosen per-platform via this `expect`/`actual` factory.
 */
internal expect fun createTrackedMediaRepository(
    accountMediaRepository: AccountMediaRepository,
    databaseProvider: suspend () -> MyDatabase,
): TrackedMediaRepository

class TrackedMediaRepositoryImpl(
    accountMediaRepository: AccountMediaRepository = AccountMediaRepositoryImpl(),
    // Test-only seam, same shape as this app's other `expect`/`actual`-backed dependencies (e.g.
    // RegionRepositoryImpl's `settings` param) - lets a test point at an isolated in-memory
    // database instead of the shared app-wide singleton. Driver creation is suspend (the JS
    // WebWorkerDriver needs to await schema creation), so this can't be a plain default value the
    // way `Settings` is - it has to stay a suspend factory.
    databaseProvider: suspend () -> MyDatabase = { AppDatabaseProvider.get() },
) : TrackedMediaRepository by createTrackedMediaRepository(accountMediaRepository, databaseProvider)

internal class SqliteTrackedMediaRepositoryImpl(
    private val accountMediaRepository: AccountMediaRepository,
    private val databaseProvider: suspend () -> MyDatabase,
) : TrackedMediaRepository {
    @OptIn(ExperimentalPagingApi::class)
    override fun pagedFlow(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
    ): Flow<PagingData<SearchResultItem>> =
        flow {
            // Resolved once per collector, not per pagingSourceFactory call - Pager's factory must
            // be synchronous, but AppDatabaseProvider.get() is suspend (JS's WebWorkerDriver needs
            // to await schema creation) - same reason every other method here uses databaseProvider.
            val database = databaseProvider()
            val queries = database.myDatabaseQueries
            val queryKey = "${category.storageValue}_${mediaType.apiValue}"
            val pager =
                Pager(
                    // initialLoadSize defaults to pageSize * 3, which would fetch 3 remote pages
                    // before the grid ever paints - fixing it to one page keeps the first paint
                    // to a single network call and makes append (scroll-triggered) loading, and
                    // its loader, actually visible instead of front-loading everything upfront.
                    config = PagingConfig(pageSize = TrackedMediaConstant.PAGE_SIZE, initialLoadSize = TrackedMediaConstant.PAGE_SIZE),
                    remoteMediator =
                        TrackedMediaRemoteMediator(
                            queryKey = queryKey,
                            category = category,
                            mediaType = mediaType,
                            accountId = accountId,
                            sessionId = sessionId,
                            accountMediaRepository = accountMediaRepository,
                            database = database,
                        ),
                ) {
                    QueryPagingSource(
                        countQuery = queries.countByCategory(category.storageValue, mediaType.apiValue),
                        transacter = queries,
                        context = Dispatchers.Default,
                        queryProvider = {
                            limit,
                            offset,
                            ->
                            queries.selectByCategoryPaged(category.storageValue, mediaType.apiValue, limit, offset)
                        },
                    )
                }
            emitAll(pager.flow.map { pagingData -> pagingData.map { it.toSearchResultItem() } })
        }

    override suspend fun updatePollState(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        nextEpisodeAirDate: String?,
        creditIds: String?,
    ) {
        databaseProvider().myDatabaseQueries.updatePollState(
            lastKnownNextEpisodeAirDate = nextEpisodeAirDate,
            lastKnownCreditIds = creditIds,
            id = id.toLong(),
            mediaType = mediaType,
            category = category.storageValue,
        )
    }

    override suspend fun trackedTvForPolling(): List<TrackedTvPollCandidate> =
        databaseProvider()
            .myDatabaseQueries
            .selectTrackedTvForPolling()
            .awaitAsList()
            .map { row -> TrackedTvPollCandidate(row.id.toInt(), row.lastKnownNextEpisodeAirDate, row.lastKnownStatus) }

    override suspend fun resetAllTvPollStateForDebug() {
        databaseProvider().myDatabaseQueries.resetAllTvPollStateForDebug()
    }

    override suspend fun updatePollStateForMediaType(
        id: Int,
        mediaType: String,
        nextEpisodeAirDate: String?,
    ) {
        databaseProvider().myDatabaseQueries.updatePollStateForMediaType(nextEpisodeAirDate, id.toLong(), mediaType)
    }

    override suspend fun updateLastKnownStatusForMediaType(
        id: Int,
        mediaType: String,
        status: String?,
    ) {
        databaseProvider().myDatabaseQueries.updateLastKnownStatusForMediaType(status, id.toLong(), mediaType)
    }

    override suspend fun markPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        databaseProvider().myDatabaseQueries.markTrackedMediaPendingDelete(id.toLong(), mediaType, category.storageValue)
    }

    override suspend fun clearPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        databaseProvider().myDatabaseQueries.clearTrackedMediaPendingDelete(id.toLong(), mediaType, category.storageValue)
    }

    override suspend fun trackLocally(
        snapshot: TrackedMediaSnapshot,
        category: AccountMediaCategory,
    ) {
        val queries = databaseProvider().myDatabaseQueries
        val now = Clock.System.now().toEpochMilliseconds()
        queries.transaction {
            // Same columns refreshAll writes; the upsert leaves addedAt alone on an existing row.
            queries.upsertTrackedMedia(
                id = snapshot.id.toLong(),
                mediaType = snapshot.mediaType,
                category = category.storageValue,
                title = snapshot.title,
                posterPath = snapshot.posterPath,
                releaseDate = snapshot.releaseDate,
                voteAverage = snapshot.voteAverage,
                addedAt = now,
                lastSyncedAt = now,
            )
            // The upsert doesn't touch isDeleted/pendingSync - revive a row queued for removal.
            queries.clearTrackedMediaPendingDelete(snapshot.id.toLong(), snapshot.mediaType, category.storageValue)
        }
    }

    override suspend fun trackedCategories(
        id: Int,
        mediaType: String,
    ): Set<AccountMediaCategory>? {
        val stored =
            databaseProvider()
                .myDatabaseQueries
                .selectTrackedCategories(id.toLong(), mediaType)
                .awaitAsList()
                .toSet()
        return AccountMediaCategory.entries.filter { it.storageValue in stored }.toSet()
    }

    override suspend fun confirmDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        databaseProvider().myDatabaseQueries.deleteTrackedMediaRow(id.toLong(), mediaType, category.storageValue)
    }

    override suspend fun queueOfflineToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
        isOn: Boolean,
    ) {
        databaseProvider().myDatabaseQueries.upsertOutboxEntry(
            id = id.toLong(),
            mediaType = mediaType,
            category = category.storageValue,
            accountId = accountId,
            desiredState = TrackedMediaOutboxConstant.desiredStateOf(isOn),
            queuedAt = Clock.System.now().toEpochMilliseconds(),
        )
    }

    override suspend fun clearQueuedToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
    ) {
        databaseProvider().myDatabaseQueries.deleteOutboxEntry(id.toLong(), mediaType, category.storageValue, accountId)
    }

    override fun observeQueuedToggles(
        accountId: Long,
        category: AccountMediaCategory,
    ): Flow<List<QueuedToggle>> =
        flow {
            emitAll(
                databaseProvider()
                    .myDatabaseQueries
                    .selectOutboxEntriesForCategory(category.storageValue, accountId)
                    .asFlow()
                    .mapToList(Dispatchers.Default)
                    .map { rows ->
                        rows.map { row ->
                            QueuedToggle(
                                id = row.id.toInt(),
                                mediaType = row.mediaType,
                                isOn = row.desiredState == TrackedMediaOutboxConstant.DESIRED_ADD,
                            )
                        }
                    },
            )
        }

    override suspend fun sendQueuedToggles(
        accountId: Long,
        sessionId: String,
    ): Boolean = TrackedMediaOutboxFlusher(accountMediaRepository, databaseProvider().myDatabaseQueries).flush(accountId, sessionId)

    override fun observeUpcoming(): Flow<List<UpcomingMediaItem>> =
        flow {
            val since =
                Clock.System
                    .todayIn(TimeZone.currentSystemDefault())
                    .minus(TrackedMediaConstant.UPCOMING_LOOKBACK_DAYS, DateTimeUnit.DAY)
                    .toString()
            emitAll(
                databaseProvider()
                    .myDatabaseQueries
                    .selectUpcomingTrackedMedia(since)
                    .asFlow()
                    .mapToList(Dispatchers.Default)
                    // SQL's DISTINCT only collapses a favorite+watchlist pair when every selected
                    // column matches exactly - a stale title/posterPath from a sync that ran at a
                    // different time for the two rows defeats that and produces a genuine duplicate
                    // id (confirmed 2026-09-28: a real "movie:<id>:null:null" key collision on
                    // desktop). id alone is the real identity for a movie row here, so dedup on it
                    // explicitly rather than trusting DISTINCT to have already done so.
                    .map { rows -> rows.map { it.toUpcomingMediaItem() }.distinctBy { it.id } },
            )
        }

    override fun observeTrackedTvShows(): Flow<List<TrackedTvShowSummary>> =
        flow {
            emitAll(
                databaseProvider()
                    .myDatabaseQueries
                    .selectTrackedTvShows()
                    .asFlow()
                    .mapToList(Dispatchers.Default)
                    .map { rows -> rows.map { TrackedTvShowSummary(id = it.id.toInt(), title = it.title, posterPath = it.posterPath) } },
            )
        }

    override suspend fun refreshAll(
        accountId: Long,
        sessionId: String,
    ) {
        sendQueuedToggles(accountId, sessionId)
        val queries = databaseProvider().myDatabaseQueries
        AccountMediaCategory.entries.forEach { category ->
            listOf(SearchMediaType.MOVIE, SearchMediaType.TV).forEach { mediaType ->
                refreshSlice(queries, category, mediaType, accountId, sessionId)
            }
        }
    }

    private suspend fun refreshSlice(
        queries: MyDatabaseQueries,
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
    ) {
        val items = mutableListOf<SearchResultItem>()
        var page = 1
        var totalPages: Int
        try {
            do {
                val response = fetchAccountPage(category, mediaType, accountId, sessionId, page)
                items += response.list.orEmpty()
                totalPages = response.totalPages ?: page
                page++
            } while (page <= totalPages && page <= TrackedMediaConstant.REFRESH_MAX_PAGES)
        } catch (e: HttpExceptions) {
            logRefreshFailure(category, mediaType, e)
            return
        } catch (e: IOException) {
            logRefreshFailure(category, mediaType, e)
            return
        } catch (e: ContentConvertException) {
            logRefreshFailure(category, mediaType, e)
            return
        } catch (e: SerializationException) {
            logRefreshFailure(category, mediaType, e)
            return
        }
        val fetchedEverything = page > totalPages
        val now = Clock.System.now().toEpochMilliseconds()
        queries.transaction {
            if (fetchedEverything) queries.deleteTrackedMediaPagedRefresh(category.storageValue, mediaType.apiValue)
            items.forEach { item ->
                queries.upsertTrackedMedia(
                    id = item.id.toLong(),
                    mediaType = mediaType.apiValue,
                    category = category.storageValue,
                    title = item.displayTitle,
                    posterPath = item.imagePath,
                    releaseDate = item.releaseDate ?: item.firstAirDate,
                    voteAverage = item.voteAverage,
                    addedAt = now,
                    lastSyncedAt = now,
                )
            }
        }
    }

    private suspend fun fetchAccountPage(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
        page: Int,
    ) = when (category) {
        AccountMediaCategory.FAVORITES ->
            if (mediaType == SearchMediaType.TV) {
                accountMediaRepository.getFavoriteTv(accountId, sessionId, page)
            } else {
                accountMediaRepository.getFavoriteMovies(accountId, sessionId, page)
            }
        AccountMediaCategory.WATCHLIST ->
            if (mediaType == SearchMediaType.TV) {
                accountMediaRepository.getWatchlistTv(accountId, sessionId, page)
            } else {
                accountMediaRepository.getWatchlistMovies(accountId, sessionId, page)
            }
    }

    private fun logRefreshFailure(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        throwable: Throwable,
    ) {
        Napier.e(tag = TRACKED_MEDIA_REFRESH_TAG, throwable = throwable) {
            "Failed to refresh ${category.storageValue}/${mediaType.apiValue} - keeping the cached rows"
        }
    }
}

internal val AccountMediaCategory.storageValue: String
    get() =
        when (this) {
            AccountMediaCategory.FAVORITES -> TrackedMediaConstant.CATEGORY_FAVORITE
            AccountMediaCategory.WATCHLIST -> TrackedMediaConstant.CATEGORY_WATCHLIST
        }

private fun SelectUpcomingTrackedMedia.toUpcomingMediaItem(): UpcomingMediaItem =
    UpcomingMediaItem(
        id = id.toInt(),
        mediaType = MediaTypeConstant.MOVIE,
        title = title,
        posterPath = posterPath,
        // Guaranteed non-null here: selectUpcomingTrackedMedia's WHERE clause only admits rows
        // where releaseDate is non-null - upcomingDate is only String? because it's aliased in
        // the SELECT rather than selected as the plain (non-null) column directly.
        date = LocalDate.parse(upcomingDate!!),
        dateKind = UpcomingDateKind.MOVIE_RELEASE,
    )

private fun TrackedMedia.toSearchResultItem(): SearchResultItem =
    if (mediaType == MediaTypeConstant.TV) {
        SearchResultItem(
            id = id.toInt(),
            mediaTypeRaw = mediaType,
            name = title,
            firstAirDate = releaseDate,
            posterPath = posterPath,
            voteAverage = voteAverage,
        )
    } else {
        SearchResultItem(
            id = id.toInt(),
            mediaTypeRaw = mediaType,
            title = title,
            releaseDate = releaseDate,
            posterPath = posterPath,
            voteAverage = voteAverage,
        )
    }

private const val TRACKED_MEDIA_REFRESH_TAG = "TrackedMediaRefresh"
