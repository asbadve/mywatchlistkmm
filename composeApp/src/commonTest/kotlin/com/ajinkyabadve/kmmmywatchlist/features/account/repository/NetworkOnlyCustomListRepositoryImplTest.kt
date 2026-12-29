package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbList
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbListDetail
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbListPageResult
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The web repository's instances must share one in-memory store, as the SQLite repositories share
 * one database: on web, Add to list's own instance used to see no lists because only
 * `ListsScreenModel`'s instance was ever synced.
 */
class NetworkOnlyCustomListRepositoryImplTest {
    private val fakeListsRepository = FakeListsRepository()

    @Test
    fun testSyncThroughOneInstance_isSeenByAnotherSharingTheStore() =
        runTest {
            val store = NetworkCustomListStore()
            fakeListsRepository.listsResult = Result.success(TmdbListPageResult(page = 1, list = LISTS, totalPages = 1))
            val syncing = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())
            val reading = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())

            syncing.sync(ACCOUNT_ID, SESSION_ID)

            assertEquals(LISTS, reading.observeLists().first())
        }

    @Test
    fun testListCreatedThroughOneInstance_isSeenByAnother() =
        runTest {
            val store = NetworkCustomListStore()
            val creating = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())
            val reading = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())

            creating.upsertListLocally(NEW_LIST)

            assertEquals(listOf(NEW_LIST), reading.observeLists().first())
        }

    @Test
    fun testListDetailRefreshedThroughOneInstance_isSeenByAnother() =
        runTest {
            val store = NetworkCustomListStore()
            fakeListsRepository.listsResult = Result.success(TmdbListPageResult(page = 1, list = LISTS, totalPages = 1))
            fakeListsRepository.listDetailsResult = Result.success(TmdbListDetail(name = FIRST_LIST_NAME))
            val writing = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())
            val reading = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())

            writing.sync(ACCOUNT_ID, SESSION_ID)
            writing.refreshListDetail(FIRST_LIST_ID, SESSION_ID)

            assertEquals(FIRST_LIST_NAME, reading.observeListDetail(FIRST_LIST_ID).first()?.name)
        }

    @Test
    fun testListDetailRefreshedWithEmptyIndex_addsTheListToIt() =
        runTest {
            // After a web page reload nothing has synced the index; opening a list must still show it.
            fakeListsRepository.listDetailsResult = Result.success(TmdbListDetail(name = FIRST_LIST_NAME))
            val repository = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, NetworkCustomListStore(), NetworkPagingInvalidator())

            repository.refreshListDetail(FIRST_LIST_ID, SESSION_ID)

            assertEquals(FIRST_LIST_NAME, repository.observeListDetail(FIRST_LIST_ID).first()?.name)
            assertEquals(listOf(FIRST_LIST_ID), repository.observeLists().first().map { it.id })
        }

    @Test
    fun testListRemovedThroughOneInstance_isGoneForAnother() =
        runTest {
            val store = NetworkCustomListStore()
            val writing = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())
            val reading = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator())
            writing.upsertListLocally(NEW_LIST)

            writing.removeListLocally(NEW_LIST.id)

            assertEquals(emptyList(), reading.observeLists().first())
            assertNull(reading.observeListDetail(NEW_LIST.id).first())
        }

    private companion object {
        const val ACCOUNT_ID = 100L
        const val SESSION_ID = "session_abc"
        const val FIRST_LIST_ID = 1L
        const val FIRST_LIST_NAME = "Marvel Movies"
        val LISTS =
            listOf(
                TmdbList(id = FIRST_LIST_ID, name = FIRST_LIST_NAME, itemCount = 12),
                TmdbList(id = 2L, name = "Watch with family", itemCount = 3),
            )
        val NEW_LIST = TmdbList(id = 555L, name = "New on web")
    }
}
