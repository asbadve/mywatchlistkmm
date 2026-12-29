package com.ajinkyabadve.kmmmywatchlist.features.account.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbListDetail
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeCustomListRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeListsRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkCustomListStore
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkOnlyCustomListRepositoryImpl
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkPagingInvalidator
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.Movie
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

private object ListDetailScreenUiTestConstant {
    const val LIST_ID = 5861L
    const val SESSION_ID = "session_abc"
    const val WEB_LIST_NAME = "Watch on web"
    const val WEB_MOVIE_ID = 27205
    const val WEB_MOVIE_TITLE = "Inception"
}

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class ListDetailScreenUiTest {
    private lateinit var fakeListsRepository: FakeListsRepository
    private lateinit var fakeCustomListRepository: FakeCustomListRepository

    @BeforeTest
    fun setUp() {
        fakeListsRepository = FakeListsRepository()
        fakeCustomListRepository = FakeCustomListRepository()
    }

    private fun buildModel() =
        ListDetailScreenModel(
            listId = ListDetailScreenUiTestConstant.LIST_ID,
            sessionId = ListDetailScreenUiTestConstant.SESSION_ID,
            listsRepository = fakeListsRepository,
            customListRepository = fakeCustomListRepository,
        )

    /**
     * Web's repository after a page reload: its in-memory list index is empty (only a full sync
     * fills it), and the detail screen used to wait for the list to appear there - a spinner that
     * never ended. Opening a list must show it from its own details.
     */
    @Test
    fun testNetworkOnlyRepository_withEmptyIndex_showsTheList() =
        runComposeUiTest {
            fakeListsRepository.listDetailsResult =
                Result.success(
                    TmdbListDetail(
                        name = ListDetailScreenUiTestConstant.WEB_LIST_NAME,
                        items =
                            listOf(
                                Movie(
                                    id = ListDetailScreenUiTestConstant.WEB_MOVIE_ID,
                                    title = ListDetailScreenUiTestConstant.WEB_MOVIE_TITLE,
                                ),
                            ),
                    ),
                )
            val viewModel =
                ListDetailScreenModel(
                    listId = ListDetailScreenUiTestConstant.LIST_ID,
                    sessionId = ListDetailScreenUiTestConstant.SESSION_ID,
                    listsRepository = fakeListsRepository,
                    customListRepository =
                        NetworkOnlyCustomListRepositoryImpl(
                            fakeListsRepository,
                            NetworkCustomListStore(),
                            NetworkPagingInvalidator(),
                        ),
                )

            setContent {
                ListDetailScreen(
                    listId = ListDetailScreenUiTestConstant.LIST_ID,
                    sessionId = ListDetailScreenUiTestConstant.SESSION_ID,
                    onBackClicked = {},
                    onMovieClicked = {},
                    viewModel = viewModel,
                )
            }

            waitUntilExactlyOneExists(hasText(ListDetailScreenUiTestConstant.WEB_MOVIE_TITLE))
            onNodeWithText(ListDetailScreenUiTestConstant.WEB_LIST_NAME).assertIsDisplayed()
        }

    @Test
    fun testRendersListNameAndItems() =
        runComposeUiTest {
            fakeCustomListRepository.refreshListDetailResult =
                Result.success(TmdbListDetail(name = "Marvel Movies", items = listOf(Movie(id = 1, title = "Iron Man"))))
            val viewModel = buildModel()

            setContent {
                ListDetailScreen(
                    listId = ListDetailScreenUiTestConstant.LIST_ID,
                    sessionId = ListDetailScreenUiTestConstant.SESSION_ID,
                    onBackClicked = {},
                    onMovieClicked = {},
                    viewModel = viewModel,
                )
            }

            // The list loads in the ViewModel's coroutine: wait for it instead of asserting at once
            // (failed intermittently on the iOS CI simulator).
            waitUntilExactlyOneExists(hasText("Iron Man"))
            onNodeWithText("Marvel Movies").assertIsDisplayed()
            onNodeWithText("Iron Man").assertIsDisplayed()
        }

    @Test
    fun testRemovingItemDropsItFromTheList() =
        runComposeUiTest {
            fakeCustomListRepository.refreshListDetailResult =
                Result.success(
                    TmdbListDetail(name = "Marvel Movies", items = listOf(Movie(id = 1, title = "Iron Man"))),
                )
            val viewModel = buildModel()

            setContent {
                ListDetailScreen(
                    listId = ListDetailScreenUiTestConstant.LIST_ID,
                    sessionId = ListDetailScreenUiTestConstant.SESSION_ID,
                    onBackClicked = {},
                    onMovieClicked = {},
                    viewModel = viewModel,
                )
            }

            waitUntilExactlyOneExists(hasContentDescription("Remove from list"))
            onNodeWithContentDescription("Remove from list").performClick()

            waitUntil { fakeListsRepository.removeMovieFromListCalls.contains(1L) }
        }

    @Test
    fun testDeletingListInvokesOnBackClicked() =
        runComposeUiTest {
            fakeCustomListRepository.refreshListDetailResult = Result.success(TmdbListDetail(name = "Marvel Movies"))
            val viewModel = buildModel()
            var backClicked = false

            setContent {
                ListDetailScreen(
                    listId = ListDetailScreenUiTestConstant.LIST_ID,
                    sessionId = ListDetailScreenUiTestConstant.SESSION_ID,
                    onBackClicked = { backClicked = true },
                    onMovieClicked = {},
                    viewModel = viewModel,
                )
            }

            onNodeWithContentDescription("Delete list").performClick()
            onNodeWithText("Delete").performClick()
            waitForIdle()

            assertTrue(backClicked)
            assertTrue(fakeListsRepository.deleteListCalled)
        }
}
