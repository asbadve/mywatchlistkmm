package com.ajinkyabadve.kmmmywatchlist.features.person.screen.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.ajinkyabadve.kmmmywatchlist.core.WindowSize
import com.ajinkyabadve.kmmmywatchlist.features.person.model.PersonCombinedCredits
import com.ajinkyabadve.kmmmywatchlist.features.person.model.PersonCredit
import com.ajinkyabadve.kmmmywatchlist.features.person.model.PersonDetail
import com.ajinkyabadve.kmmmywatchlist.features.person.repository.FakeFavoritePersonRepository
import com.ajinkyabadve.kmmmywatchlist.features.person.screen.FakePersonRepository
import com.ajinkyabadve.kmmmywatchlist.features.settings.repository.FakeNotificationSettingsRepository
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class PersonDetailScreenUiTest {
    private val longBiography =
        "A remarkably long biography sentence describing a whole career. ".repeat(20)

    private fun successfulPersonDetail() =
        PersonDetail(
            id = 1,
            name = "Fake Person",
            biography = longBiography,
            combinedCredits =
                PersonCombinedCredits(
                    cast =
                        listOf(
                            PersonCredit(id = 401, mediaType = "movie", title = "Known Movie", voteCount = 100),
                        ),
                    crew =
                        listOf(
                            PersonCredit(
                                id = 402,
                                mediaType = "tv",
                                name = "Directed Show",
                                job = "Director",
                                department = "Directing",
                                voteCount = 50,
                            ),
                        ),
                ),
        )

    @Test
    fun testPersonDetailScreen_errorState_showsMessageAndRetrySucceeds() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.failure(IOException("boom"))
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = {},
                    onTvShowClicked = {},
                    viewModel = viewModel,
                )
            }

            onNodeWithText("Network Connection Error. Please check your internet connectivity.").assertExists()

            fakeRepository.getPersonDetailsResult = Result.success(successfulPersonDetail())
            onNodeWithText("Retry").performClick()

            onAllNodesWithText("Fake Person")[0].assertExists()
        }

    /**
     * The profile photo (cropped to Material's Cookie9Sided shape) is drawn and named after the
     * person - the shape is a clip, so the image node and its label must survive it.
     */
    @Test
    fun testPersonDetailScreen_profilePhotoIsShownAndNamedAfterThePerson() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)

            setContent {
                Box(modifier = Modifier.size(PHONE_WIDTH, PHONE_HEIGHT)) {
                    PersonDetailScreen(
                        personId = 1,
                        windowSize = WindowSize.COMPACT,
                        onBackClicked = {},
                        onMovieClicked = {},
                        onTvShowClicked = {},
                        viewModel = viewModel,
                    )
                }
            }

            onNodeWithContentDescription(PERSON_NAME).assertExists()
        }

    @Test
    fun testPersonDetailScreen_biographyReadMore_expandsAndCollapses() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)

            setContent {
                // Phone-sized whatever the device: on a tablet/foldable the whole biography fits and
                // there is no "Read more" to test.
                Box(modifier = Modifier.size(PHONE_WIDTH, PHONE_HEIGHT)) {
                    PersonDetailScreen(
                        personId = 1,
                        windowSize = WindowSize.COMPACT,
                        onBackClicked = {},
                        onMovieClicked = {},
                        onTvShowClicked = {},
                        viewModel = viewModel,
                    )
                }
            }

            // The hero banner fills the first screenful, so the biography is below the fold and the
            // lazy list has to be scrolled before its nodes exist. Index 0 is that vertical list -
            // the horizontal credits row also reports a scroll action.
            onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Read more"))
            onNodeWithText("Read more").assertExists()
            onNodeWithText("Read more").performClick()
            // Expanded, the biography pushes its link below a phone-sized viewport, and a click on an
            // off-screen node silently does nothing (testing-conventions skill) - scroll to it first.
            onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Read less"))
            onNodeWithText("Read less").performClick()
            // Collapsing shrinks the item and leaves it above a phone-sized viewport, where
            // performScrollToNode (which scrolls forward) can't find it - jump back by index.
            onAllNodes(hasScrollAction())[0].performScrollToIndex(BIOGRAPHY_ITEM_INDEX)
            onNodeWithText("Read more").assertExists()
        }

    @Test
    fun testPersonDetailScreen_knownForCreditClick_invokesOnMovieClicked() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)
            var clickedMovieId: Long? = null

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = { clickedMovieId = it },
                    onTvShowClicked = {},
                    viewModel = viewModel,
                )
            }

            onAllNodes(hasScrollAction())[0].performScrollToNode(hasText("Known Movie", substring = true))
            onAllNodesWithText("Known Movie")[0].performClick()
            assertEquals(401L, clickedMovieId)
        }

    @Test
    fun testPersonDetailScreen_filmographyRowClick_invokesOnTvShowClicked() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)
            var clickedTvShowId: Long? = null

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = {},
                    onTvShowClicked = { clickedTvShowId = it },
                    viewModel = viewModel,
                )
            }

            onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(FILMOGRAPHY_ITEM_INDEX)
            onNodeWithText("Directed Show").performClick()
            assertEquals(402L, clickedTvShowId)
        }

    @Test
    fun testPersonDetailScreen_filmographyMediaFilter_moviesOnlyHidesTvCredits() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = {},
                    onTvShowClicked = {},
                    viewModel = viewModel,
                )
            }

            onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(FILMOGRAPHY_ITEM_INDEX)
            onNodeWithText("Directed Show").assertExists()
            onNodeWithText("Movies").performClick()
            onNodeWithText("Directed Show").assertDoesNotExist()
        }

    @Test
    fun testPersonDetailScreen_filmographyFilters_showDistinctCategoryLabels() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult =
                        Result.success(
                            successfulPersonDetail().copy(
                                combinedCredits =
                                    successfulPersonDetail().combinedCredits?.copy(
                                        crew =
                                            listOf(
                                                PersonCredit(
                                                    id = 402,
                                                    mediaType = "tv",
                                                    name = "Directed Show",
                                                    job = "Director",
                                                    department = "Directing",
                                                    voteCount = 50,
                                                ),
                                                PersonCredit(
                                                    id = 403,
                                                    mediaType = "tv",
                                                    name = "Written Show",
                                                    job = "Writer",
                                                    department = "Writing",
                                                    voteCount = 40,
                                                ),
                                            ),
                                    ),
                            ),
                        )
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = {},
                    onTvShowClicked = {},
                    viewModel = viewModel,
                )
            }

            onAllNodes(hasScrollToIndexAction())[0].performScrollToIndex(FILMOGRAPHY_ITEM_INDEX)
            onNodeWithText("Type").assertExists()
            onNodeWithText("Department").assertExists()
        }

    @Test
    fun testPersonDetailScreen_backClicked_invokesOnBackClicked() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(personId = 1, personRepository = fakeRepository)
            var backClicked = false

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = { backClicked = true },
                    onMovieClicked = {},
                    onTvShowClicked = {},
                    viewModel = viewModel,
                )
            }

            onNodeWithContentDescription("Back").performClick()
            assertEquals(true, backClicked)
        }

    /** Following a person while notifications are off shows the same opt-in prompt shape TV
     *  favorites/watchlist already get (see NotificationOptInDialog). */
    @Test
    fun testPersonDetailScreen_followClick_showsNotificationOptInPrompt() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(1, fakeRepository, FakeFavoritePersonRepository())

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = {},
                    onTvShowClicked = {},
                    viewModel = viewModel,
                    notificationSettingsRepository = FakeNotificationSettingsRepository(),
                )
            }

            onNodeWithText("Follow").performClick()

            onNodeWithText("Get notified when Fake Person has a new credit?").assertExists()
        }

    /** "Not now" marks the prompt seen (so it never shows again) without touching the
     *  notification setting. */
    @Test
    fun testPersonDetailScreen_dismissingNotificationOptInPrompt_marksItSeen() =
        runComposeUiTest {
            val fakeRepository =
                FakePersonRepository().apply {
                    getPersonDetailsResult = Result.success(successfulPersonDetail())
                }
            val viewModel = PersonDetailScreenModel(1, fakeRepository, FakeFavoritePersonRepository())
            val fakeNotificationSettingsRepository = FakeNotificationSettingsRepository()

            setContent {
                PersonDetailScreen(
                    personId = 1,
                    windowSize = WindowSize.COMPACT,
                    onBackClicked = {},
                    onMovieClicked = {},
                    onTvShowClicked = {},
                    viewModel = viewModel,
                    notificationSettingsRepository = fakeNotificationSettingsRepository,
                )
            }
            onNodeWithText("Follow").performClick()

            onNodeWithText("Not now").performClick()

            assertEquals(true, fakeNotificationSettingsRepository.hasSeenEpisodeAlertOptInPrompt())
            onNodeWithText("Get notified when Fake Person has a new credit?").assertDoesNotExist()
        }

    private companion object {
        const val PERSON_NAME = "Fake Person"

        // CompactPersonDetailContent's LazyColumn item order: header, links, biography, known
        // for, photos, filmography - the last of which isn't composed within the default test
        // viewport, so it must be scrolled into view before its contents can be interacted with.
        const val FILMOGRAPHY_ITEM_INDEX = 5
        const val BIOGRAPHY_ITEM_INDEX = 2
        val PHONE_WIDTH = 360.dp
        val PHONE_HEIGHT = 640.dp
    }
}
