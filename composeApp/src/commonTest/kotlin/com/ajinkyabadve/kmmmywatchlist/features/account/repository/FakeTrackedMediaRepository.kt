package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.PagingData
import com.ajinkyabadve.kmmmywatchlist.features.account.model.QueuedToggle
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvPollCandidate
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedTvShowSummary
import com.ajinkyabadve.kmmmywatchlist.features.account.model.UpcomingMediaItem
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchResultItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory stand-in for [TrackedMediaRepository] - screen model tests need this so they never
 * touch [com.ajinkyabadve.kmmmywatchlist.db.AppDatabaseProvider]'s real platform driver (which
 * would mean real disk I/O from a unit test). Repository-level behavior itself (upsert/delete
 * reconciliation, poll-state preservation) is covered against a real in-memory SQLite database in
 * `desktopTest`'s `TrackedMediaRepositoryImplTest` instead - this fake is deliberately dumb.
 */
class FakeTrackedMediaRepository : TrackedMediaRepository {
    val markPendingDeleteCalls = mutableListOf<Triple<Int, String, AccountMediaCategory>>()
    val clearPendingDeleteCalls = mutableListOf<Triple<Int, String, AccountMediaCategory>>()
    val confirmDeleteCalls = mutableListOf<Triple<Int, String, AccountMediaCategory>>()
    val trackLocallyCalls = mutableListOf<Pair<TrackedMediaSnapshot, AccountMediaCategory>>()

    private val trackedTv = mutableMapOf<Int, TrackedTvPollCandidate>()

    /** Seeds a show [TvEpisodeNotificationPollerTest] can poll - see [trackedTvForPolling]. */
    fun seedTrackedTv(candidate: TrackedTvPollCandidate) {
        trackedTv[candidate.id] = candidate
    }

    private val pagedFlows = mutableMapOf<Pair<AccountMediaCategory, SearchMediaType>, MutableStateFlow<List<SearchResultItem>>>()

    /** Seeds what [pagedFlow] emits for (category, mediaType) - dumb, no RemoteMediator/network
     *  simulation. `TrackedMediaRemoteMediator`'s own fetch/upsert behavior is covered against a
     *  real in-memory database in `desktopTest` instead. */
    fun seedPaged(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        items: List<SearchResultItem>,
    ) {
        pagedFlowFor(category, mediaType).value = items
    }

    val pagedFlowCalls = mutableListOf<PagedFlowCall>()

    data class PagedFlowCall(
        val category: AccountMediaCategory,
        val mediaType: SearchMediaType,
        val accountId: Long,
        val sessionId: String,
    )

    override fun pagedFlow(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
        accountId: Long,
        sessionId: String,
    ): Flow<PagingData<SearchResultItem>> {
        pagedFlowCalls.add(PagedFlowCall(category, mediaType, accountId, sessionId))
        return pagedFlowFor(category, mediaType).map { PagingData.from(it) }
    }

    private fun pagedFlowFor(
        category: AccountMediaCategory,
        mediaType: SearchMediaType,
    ): MutableStateFlow<List<SearchResultItem>> = pagedFlows.getOrPut(category to mediaType) { MutableStateFlow(emptyList()) }

    override suspend fun updatePollState(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        nextEpisodeAirDate: String?,
        creditIds: String?,
    ) {
        // Not needed by any current screen model test - the poll-state contract itself is covered
        // against a real database in TrackedMediaRepositoryImplTest.
    }

    override suspend fun trackedTvForPolling(): List<TrackedTvPollCandidate> = trackedTv.values.toList()

    override suspend fun resetAllTvPollStateForDebug() {
        trackedTv.keys.toList().forEach { id ->
            trackedTv[id]?.let { trackedTv[id] = it.copy(lastKnownNextEpisodeAirDate = null) }
        }
    }

    override suspend fun updatePollStateForMediaType(
        id: Int,
        mediaType: String,
        nextEpisodeAirDate: String?,
    ) {
        trackedTv[id]?.let { trackedTv[id] = it.copy(lastKnownNextEpisodeAirDate = nextEpisodeAirDate) }
    }

    override suspend fun updateLastKnownStatusForMediaType(
        id: Int,
        mediaType: String,
        status: String?,
    ) {
        trackedTv[id]?.let { trackedTv[id] = it.copy(lastKnownStatus = status) }
    }

    override suspend fun markPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        markPendingDeleteCalls.add(Triple(id, mediaType, category))
    }

    override suspend fun clearPendingDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        clearPendingDeleteCalls.add(Triple(id, mediaType, category))
    }

    override suspend fun trackLocally(
        snapshot: TrackedMediaSnapshot,
        category: AccountMediaCategory,
    ) {
        trackLocallyCalls.add(snapshot to category)
    }

    private val trackedCategoriesById = mutableMapOf<Pair<Int, String>, Set<AccountMediaCategory>>()

    /** Seeds what [trackedCategories] returns for a title - the local favorite/watchlist state. */
    fun seedTrackedCategories(
        id: Int,
        mediaType: String,
        categories: Set<AccountMediaCategory>,
    ) {
        trackedCategoriesById[id to mediaType] = categories
    }

    /** Set to model a repository with no local record (web): [trackedCategories] answers null. */
    var hasNoLocalRecord = false

    override suspend fun trackedCategories(
        id: Int,
        mediaType: String,
    ): Set<AccountMediaCategory>? = if (hasNoLocalRecord) null else trackedCategoriesById[id to mediaType].orEmpty()

    override suspend fun confirmDelete(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
    ) {
        confirmDeleteCalls.add(Triple(id, mediaType, category))
    }

    val queueOfflineToggleCalls = mutableListOf<QueuedToggleCall>()
    val clearQueuedToggleCalls = mutableListOf<QueuedToggleCall>()

    /** One [queueOfflineToggle]/[clearQueuedToggle] call; [isOn] is null for a clear. */
    data class QueuedToggleCall(
        val id: Int,
        val mediaType: String,
        val category: AccountMediaCategory,
        val accountId: Long,
        val isOn: Boolean? = null,
    )

    override suspend fun queueOfflineToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
        isOn: Boolean,
    ) {
        queueOfflineToggleCalls.add(QueuedToggleCall(id, mediaType, category, accountId, isOn))
    }

    override suspend fun clearQueuedToggle(
        id: Int,
        mediaType: String,
        category: AccountMediaCategory,
        accountId: Long,
    ) {
        clearQueuedToggleCalls.add(QueuedToggleCall(id, mediaType, category, accountId))
    }

    private val queuedToggles = mutableMapOf<AccountMediaCategory, MutableStateFlow<List<QueuedToggle>>>()

    /** Seeds what [observeQueuedToggles] emits for [category] - dumb, no outbox simulation. */
    fun seedQueuedToggles(
        category: AccountMediaCategory,
        toggles: List<QueuedToggle>,
    ) {
        queuedTogglesFor(category).value = toggles
    }

    private fun queuedTogglesFor(category: AccountMediaCategory) = queuedToggles.getOrPut(category) { MutableStateFlow(emptyList()) }

    override fun observeQueuedToggles(
        accountId: Long,
        category: AccountMediaCategory,
    ): Flow<List<QueuedToggle>> = queuedTogglesFor(category)

    val sendQueuedTogglesCalls = mutableListOf<Pair<Long, String>>()

    /** What [sendQueuedToggles] reports - true means nothing left queued. */
    var sendQueuedTogglesResult = true

    override suspend fun sendQueuedToggles(
        accountId: Long,
        sessionId: String,
    ): Boolean {
        sendQueuedTogglesCalls.add(accountId to sessionId)
        return sendQueuedTogglesResult
    }

    private val upcomingFlow = MutableStateFlow<List<UpcomingMediaItem>>(emptyList())

    /** Seeds what [observeUpcoming] emits - dumb, no SQL sort/filter simulation. That logic is
     *  covered against a real in-memory database in `desktopTest`'s `TrackedMediaRepositoryImplTest`. */
    fun seedUpcoming(items: List<UpcomingMediaItem>) {
        upcomingFlow.value = items
    }

    override fun observeUpcoming(): Flow<List<UpcomingMediaItem>> = upcomingFlow

    private val trackedTvShowsFlow = MutableStateFlow<List<TrackedTvShowSummary>>(emptyList())

    fun seedTrackedTvShows(shows: List<TrackedTvShowSummary>) {
        trackedTvShowsFlow.value = shows
    }

    override fun observeTrackedTvShows(): Flow<List<TrackedTvShowSummary>> = trackedTvShowsFlow

    val refreshAllCalls = mutableListOf<Pair<Long, String>>()

    override suspend fun refreshAll(
        accountId: Long,
        sessionId: String,
    ) {
        refreshAllCalls.add(accountId to sessionId)
    }
}
