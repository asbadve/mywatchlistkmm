package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.ajinkyabadve.kmmmywatchlist.features.account.model.NetworkListItemRow
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbList
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbListDetail
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update

private object NetworkOnlyCustomListConstant {
    // TMDB's page size is fixed (not configurable via the API).
    const val PAGE_SIZE = 20
}

/**
 * Web-only stand-in for [SqliteCustomListRepositoryImpl] - see `NetworkOnlyTrackedMediaRepositoryImpl`
 * (jsMain) for why web skips SQLite. Keeps the lists in [store], an in-memory mirror shared by every
 * instance (see [NetworkCustomListStore]); [pagedFlow] fetches TMDB directly rather than reading it.
 * Lives in commonMain, though only the web factory creates it, so it can be unit-tested on the JVM.
 */
internal class NetworkOnlyCustomListRepositoryImpl(
    private val listsRepository: ListsRepository,
    private val store: NetworkCustomListStore,
    private val pagingInvalidator: NetworkPagingInvalidator,
) : CustomListRepository {
    private val lists get() = store.lists
    private val listItems get() = store.listItems

    override fun observeLists(): Flow<List<TmdbList>> = lists

    override fun pagedFlow(
        accountId: Long,
        sessionId: String,
    ): Flow<PagingData<TmdbList>> {
        val gridSources =
            pagingInvalidator.register {
                NetworkPagingSource { page ->
                    val response = listsRepository.getLists(accountId, sessionId, page)
                    response.list.orEmpty() to response.totalPages
                }
            }
        // initialLoadSize defaults to pageSize * 3 - see SqliteTrackedMediaRepositoryImpl's
        // identical comment for why this is pinned to one page instead.
        return Pager(
            config =
                PagingConfig(
                    pageSize = NetworkOnlyCustomListConstant.PAGE_SIZE,
                    initialLoadSize = NetworkOnlyCustomListConstant.PAGE_SIZE,
                ),
            // A lambda, not the factory itself: it is a function type on the JVM but not on JS.
            pagingSourceFactory = { gridSources() },
        ).flow
    }

    // Called once TMDB has created the list. This and the other changes below reload the Lists
    // grid (see NetworkPagingInvalidator), as the SQLite write does elsewhere.
    override suspend fun upsertListLocally(list: TmdbList) {
        lists.update { current -> listOf(list) + current.filterNot { it.id == list.id } }
        pagingInvalidator.invalidateAll()
    }

    override fun observeListDetail(listId: Long): Flow<TmdbListDetail?> =
        combine(lists, listItems) { allLists, itemsByList ->
            val list = allLists.find { it.id == listId } ?: return@combine null
            val items = itemsByList[listId].orEmpty().filterNot { it.pendingDelete }.map { it.movie }
            TmdbListDetail(name = list.name, description = list.description, items = items)
        }

    override suspend fun sync(
        accountId: Long,
        sessionId: String,
    ) {
        val fetched = fetchAllLists(accountId, sessionId)
        lists.value = fetched
        fetched.forEach { list -> writeListDetail(list.id, listsRepository.getListDetails(list.id, sessionId)) }
    }

    override suspend fun refreshListDetail(
        listId: Long,
        sessionId: String,
    ): TmdbListDetail {
        val detail = listsRepository.getListDetails(listId, sessionId)
        writeListDetail(listId, detail)
        // observeListDetail only shows a list that is in the index. On SQLite platforms the Lists
        // grid has already written its row; on web the grid reads TMDB directly, so after a page
        // reload only a full sync() fills the index - and a list opened from the grid would spin
        // forever. Record it here from its own details.
        lists.update { current ->
            if (current.any { it.id == listId }) {
                current
            } else {
                current + TmdbList(id = listId, name = detail.name, description = detail.description, itemCount = detail.items.size)
            }
        }
        return detail
    }

    override suspend fun removeListLocally(listId: Long) {
        lists.update { current -> current.filterNot { it.id == listId } }
        listItems.update { current -> current - listId }
        pagingInvalidator.invalidateAll()
    }

    override suspend fun markItemPendingDelete(
        listId: Long,
        movieId: Long,
    ) {
        updateItem(listId, movieId) { it.copy(pendingDelete = true) }
    }

    override suspend fun clearItemPendingDelete(
        listId: Long,
        movieId: Long,
    ) {
        updateItem(listId, movieId) { it.copy(pendingDelete = false) }
    }

    override suspend fun confirmItemDelete(
        listId: Long,
        movieId: Long,
    ) {
        listItems.update { current ->
            current + (listId to current[listId].orEmpty().filterNot { it.movieId == movieId.toInt() })
        }
        pagingInvalidator.invalidateAll() // the grid shows each list's item count
    }

    private fun updateItem(
        listId: Long,
        movieId: Long,
        transform: (NetworkListItemRow) -> NetworkListItemRow,
    ) {
        listItems.update { current ->
            val items = current[listId].orEmpty().map { row -> if (row.movieId == movieId.toInt()) transform(row) else row }
            current + (listId to items)
        }
    }

    private fun writeListDetail(
        listId: Long,
        detail: TmdbListDetail,
    ) {
        listItems.update { current -> current + (listId to detail.items.map { NetworkListItemRow(it.id, it) }) }
    }

    private suspend fun fetchAllLists(
        accountId: Long,
        sessionId: String,
    ): List<TmdbList> {
        val result = mutableListOf<TmdbList>()
        var page = 1
        var totalPages = 1
        do {
            val response = listsRepository.getLists(accountId, sessionId, page)
            response.list?.let { result.addAll(it) }
            totalPages = response.totalPages ?: page
            page++
        } while (page <= totalPages)
        return result
    }
}
