package com.ajinkyabadve.kmmmywatchlist.features.account.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.waitUntilExactlyOneExists
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbList
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbListPageResult
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeListsRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkCustomListStore
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkOnlyCustomListRepositoryImpl
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkPagingInvalidator
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import kotlin.test.Test

/**
 * Add to list, wired the way the web build wires it: the dialog reads lists from its own
 * repository instance while `ListsScreenModel` syncs through another, both on one shared store.
 * Before the shared store each web instance had its own copy and the dialog said
 * "You have no custom lists yet." whatever lists the account had.
 */
@OptIn(ExperimentalTestApi::class)
class AddToListDialogUiTest {
    private val fakeListsRepository =
        FakeListsRepository().apply {
            listsResult = Result.success(TmdbListPageResult(page = 1, list = listOf(LIST), totalPages = 1))
        }
    private val session = UserSession(sessionId = SESSION_ID, accountId = ACCOUNT_ID, username = USERNAME, name = NAME)

    @Test
    fun testNetworkOnlyRepositories_showTheAccountsListsAndAddToOne() =
        runComposeUiTest {
            val store = NetworkCustomListStore()
            val screenModel =
                ListsScreenModel(
                    accountId = ACCOUNT_ID,
                    sessionId = SESSION_ID,
                    listsRepository = fakeListsRepository,
                    customListRepository = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator()),
                )

            setContent {
                AddToListDialog(
                    session = session,
                    movieId = MOVIE_ID,
                    onDismiss = {},
                    listsRepository = fakeListsRepository,
                    customListRepository = NetworkOnlyCustomListRepositoryImpl(fakeListsRepository, store, NetworkPagingInvalidator()),
                    listsScreenModel = screenModel,
                )
            }

            // The sync runs on the real main dispatcher - wait for it rather than asserting at once.
            waitUntilExactlyOneExists(hasText(LIST.name))
            onNodeWithText(NO_LISTS_MESSAGE).assertDoesNotExist()

            // The row's button shares the dialog title's text; once tapped it turns into a tick.
            onAllNodesWithText(ADD_TO_LIST)[ROW_BUTTON_INDEX].performClick()
            waitUntilExactlyOneExists(hasText(ADD_TO_LIST))
        }

    private companion object {
        const val ACCOUNT_ID = 100L
        const val SESSION_ID = "session_abc"
        const val USERNAME = "jane_doe"
        const val NAME = "Jane Doe"
        const val MOVIE_ID = 27205L
        const val ADD_TO_LIST = "Add to list"
        const val NO_LISTS_MESSAGE = "You have no custom lists yet."
        const val ROW_BUTTON_INDEX = 1
        val LIST = TmdbList(id = 1L, name = "Marvel Movies", itemCount = 12)
    }
}
