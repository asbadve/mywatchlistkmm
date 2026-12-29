package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbList
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TrackedMediaSnapshot
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The web My Fav grids reload after a change through [NetworkPagingInvalidator]: every grid's
 * source factory is registered with it, and each confirmed change - made through any repository
 * instance sharing it - invalidates them all.
 */
class NetworkPagingInvalidatorTest {
    private val invalidator = NetworkPagingInvalidator()

    /** A grid's current source, as its Pager would get it from the registered factory. */
    private fun liveGridSource(): PagingSource<Int, Int> = invalidator.register { EmptySource() }()

    @Test
    fun testInvalidateAll_invalidatesTheSourcesOfEveryRegisteredGrid() {
        val favorites = liveGridSource()
        val watchlist = liveGridSource()

        invalidator.invalidateAll()

        assertTrue(favorites.invalid)
        assertTrue(watchlist.invalid)
    }

    @Test
    fun testNothingIsInvalidatedWithoutAChange() {
        assertFalse(liveGridSource().invalid)
    }

    @Test
    fun testTrackedMedia_confirmedRemovalAndAddition_reloadTheGrids() =
        runTest {
            val repository = NetworkOnlyTrackedMediaRepositoryImpl(FakeAccountMediaRepository(), invalidator, NetworkTrackedMediaStore())
            val beforeRemoval = liveGridSource()
            repository.confirmDelete(ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)
            assertTrue(beforeRemoval.invalid)

            val beforeAddition = liveGridSource()
            repository.trackLocally(SNAPSHOT, AccountMediaCategory.WATCHLIST)
            assertTrue(beforeAddition.invalid)
        }

    @Test
    fun testTrackedMedia_removalStartingOrFailing_reloadsTheGrids() =
        runTest {
            // The grids re-read with the title hidden (or shown again), as SQLite re-queries on the
            // pendingDelete flag changing.
            val repository = NetworkOnlyTrackedMediaRepositoryImpl(FakeAccountMediaRepository(), invalidator, NetworkTrackedMediaStore())
            val beforeHide = liveGridSource()
            repository.markPendingDelete(ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)
            assertTrue(beforeHide.invalid)

            val beforeUnhide = liveGridSource()
            repository.clearPendingDelete(ID, MediaTypeConstant.MOVIE, AccountMediaCategory.FAVORITES)
            assertTrue(beforeUnhide.invalid)
        }

    @Test
    fun testCustomLists_createDeleteAndItemRemoval_reloadTheGrid() =
        runTest {
            val repository = NetworkOnlyCustomListRepositoryImpl(FakeListsRepository(), NetworkCustomListStore(), invalidator)

            val beforeCreate = liveGridSource()
            repository.upsertListLocally(LIST)
            assertTrue(beforeCreate.invalid)

            val beforeItemRemoval = liveGridSource()
            repository.confirmItemDelete(LIST.id, ID.toLong())
            assertTrue(beforeItemRemoval.invalid)

            val beforeDelete = liveGridSource()
            repository.removeListLocally(LIST.id)
            assertTrue(beforeDelete.invalid)
        }

    private class EmptySource : PagingSource<Int, Int>() {
        override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Int> =
            LoadResult.Page(emptyList(), prevKey = null, nextKey = null)

        override fun getRefreshKey(state: PagingState<Int, Int>): Int? = null
    }

    private companion object {
        const val ID = 27205
        val SNAPSHOT =
            TrackedMediaSnapshot(
                id = ID,
                mediaType = MediaTypeConstant.MOVIE,
                title = "Inception",
                posterPath = null,
                releaseDate = null,
                voteAverage = 0.0,
            )
        val LIST = TmdbList(id = 555L, name = "New on web")
    }
}
