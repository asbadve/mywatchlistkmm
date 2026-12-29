package com.ajinkyabadve.kmmmywatchlist.core.ui.hero

import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.core.notification.FakeNotificationPermissionRequester
import com.ajinkyabadve.kmmmywatchlist.core.notification.LocalNotificationPermissionRequester
import com.ajinkyabadve.kmmmywatchlist.features.account.model.AccountStates
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeAccountMediaRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeListsRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.repository.FakeTrackedMediaRepository
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.FakeAuthRepository
import com.ajinkyabadve.kmmmywatchlist.features.settings.repository.FakeNotificationSettingsRepository
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private object MediaActionButtonsUiTestConstant {
    const val OFFLINE = "offline"
    const val MOVIE_ID = 42L
    const val SESSION_ID = "session_abc"
    const val ACCOUNT_ID = 100L

    // Values of Res.string.favorite_content_description/watchlist_content_description/
    // action_add_to_list - what MediaActionIconButton sets as each icon's content description.
    const val FAVORITE_CONTENT_DESCRIPTION = "Favorite"
    const val WATCHLIST_CONTENT_DESCRIPTION = "Watchlist"
    const val ADD_TO_LIST_CONTENT_DESCRIPTION = "Add to list"

    const val TV_SHOW_NAME = "Severance"

    // Value of Res.string.episode_alert_prompt_title with TV_SHOW_NAME substituted, and
    // Res.string.episode_alert_prompt_confirm/_dismiss verbatim.
    const val EPISODE_ALERT_PROMPT_TITLE = "Get notified when $TV_SHOW_NAME returns?"

    // Values of Res.string.notification_opt_in_confirm/_dismiss - shared by both the episode and
    // person opt-in prompts, see NotificationOptInDialog.
    const val EPISODE_ALERT_PROMPT_CONFIRM = "Turn on notifications"
    const val EPISODE_ALERT_PROMPT_DISMISS = "Not now"
}

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class MediaActionButtonsUiTest {
    private fun colors() = HeroColors.forTheme(isDark = true, colorScheme = lightColorScheme(), hasSystemStatusBar = false)

    /** Pure component: renders exactly the booleans it's given, nothing pulled from anywhere else. */
    @Test
    fun testRendersFavoriteAndWatchlistFromPlainBooleans() =
        runComposeUiTest {
            var favoriteClicked = false
            var watchlistClicked = false
            setContent {
                MediaActionButtons(
                    isFavorite = true,
                    isInWatchlist = false,
                    showAddToList = true,
                    isLoading = false,
                    colors = colors(),
                    onFavoriteClick = { favoriteClicked = true },
                    onWatchlistClick = { watchlistClicked = true },
                    onAddToListClick = {},
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.WATCHLIST_CONTENT_DESCRIPTION).performClick()

            assertEquals(true, favoriteClicked)
            assertEquals(true, watchlistClicked)
        }

    /**
     * Favorite and Watchlist are toggle buttons: their state is exposed as checked/unchecked
     * semantics (what TalkBack, VoiceOver and Maestro read), not only as a different icon - and
     * Add to list is a plain button that still reaches its callback.
     */
    @Test
    fun testFavoriteAndWatchlistExposeCheckedStateAndAddToListClicks() =
        runComposeUiTest {
            var addToListClicked = false
            setContent {
                MediaActionButtons(
                    isFavorite = true,
                    isInWatchlist = false,
                    showAddToList = true,
                    isLoading = false,
                    colors = colors(),
                    onFavoriteClick = {},
                    onWatchlistClick = {},
                    onAddToListClick = { addToListClicked = true },
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).assertIsOn()
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.WATCHLIST_CONTENT_DESCRIPTION).assertIsOff()
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.ADD_TO_LIST_CONTENT_DESCRIPTION).performClick()

            assertEquals(true, addToListClicked)
        }

    /** `showAddToList = false` (the TV case) draws no add-to-list icon at all. */
    @Test
    fun testHidesAddToListIconWhenNotShowable() =
        runComposeUiTest {
            setContent {
                MediaActionButtons(
                    isFavorite = false,
                    isInWatchlist = false,
                    showAddToList = false,
                    isLoading = false,
                    colors = colors(),
                    onFavoriteClick = {},
                    onWatchlistClick = {},
                    onAddToListClick = {},
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.ADD_TO_LIST_CONTENT_DESCRIPTION).assertDoesNotExist()
        }

    /**
     * While `isLoading`, none of the real icons render - only shimmer placeholders (verified via
     * absence, since the placeholder is decorative and has no content description of its own).
     * This is what stops the row popping from "not favorited" to filled once the real state
     * arrives - see this composable's kdoc.
     */
    @Test
    fun testShowsNoIconsWhileLoading() =
        runComposeUiTest {
            setContent {
                MediaActionButtons(
                    isFavorite = true,
                    isInWatchlist = true,
                    showAddToList = true,
                    isLoading = true,
                    colors = colors(),
                    onFavoriteClick = {},
                    onWatchlistClick = {},
                    onAddToListClick = {},
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).assertDoesNotExist()
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.WATCHLIST_CONTENT_DESCRIPTION).assertDoesNotExist()
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.ADD_TO_LIST_CONTENT_DESCRIPTION).assertDoesNotExist()
        }
}

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
class MediaActionButtonsSectionUiTest {
    private lateinit var fakeAuthRepository: FakeAuthRepository
    private lateinit var fakeAccountMediaRepository: FakeAccountMediaRepository
    private var scheduledJobCount = 0

    @BeforeTest
    fun setUp() {
        scheduledJobCount = 0
        fakeAuthRepository = FakeAuthRepository()
        fakeAuthRepository.saveSession(
            UserSession(
                sessionId = MediaActionButtonsUiTestConstant.SESSION_ID,
                accountId = MediaActionButtonsUiTestConstant.ACCOUNT_ID,
                username = "jane",
                name = "Jane",
            ),
        )
        fakeAccountMediaRepository = FakeAccountMediaRepository()
    }

    private fun colors() = HeroColors.forTheme(isDark = true, colorScheme = lightColorScheme(), hasSystemStatusBar = false)

    /** Mirrors what the owning ScreenModel does in production before the section ever renders. */
    private fun preloadedMediaActionsState(
        favorite: Boolean,
        watchlist: Boolean,
    ): MediaActionsState {
        fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = favorite, watchlist = watchlist))
        val state =
            MediaActionsState(
                MediaTypeConstant.MOVIE,
                MediaActionButtonsUiTestConstant.MOVIE_ID,
                CoroutineScope(UnconfinedTestDispatcher()),
                fakeAccountMediaRepository,
                FakeTrackedMediaRepository(),
            )
        state.load(MediaActionButtonsUiTestConstant.SESSION_ID)
        return state
    }

    /**
     * Pre-checked as favorited from `account_states` - tapping it should turn favorite OFF, not on,
     * proving the section reads the `ViewModel`-owned state rather than starting unset.
     */
    @Test
    fun testPreChecksFavoriteFromAccountStates() =
        runComposeUiTest {
            val mediaActionsState = preloadedMediaActionsState(favorite = true, watchlist = false)
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = fakeAuthRepository,
                    mediaActionsState = mediaActionsState,
                    listsRepository = FakeListsRepository(),
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            assertEquals(listOf(false), fakeAccountMediaRepository.setFavoriteCalls)
        }

    /**
     * Offline (account_states fails) with the title in the local favorites: the heart starts on, so
     * tapping it turns favorite OFF - not on, as it did when an offline load fell back to "off".
     */
    @Test
    fun testOfflineHeartStartsFromTheLocalFavorites() =
        runComposeUiTest {
            fakeAccountMediaRepository.accountStatesResult = Result.failure(IOException(MediaActionButtonsUiTestConstant.OFFLINE))
            val trackedMediaRepository =
                FakeTrackedMediaRepository().apply {
                    seedTrackedCategories(
                        MediaActionButtonsUiTestConstant.MOVIE_ID.toInt(),
                        MediaTypeConstant.MOVIE,
                        setOf(AccountMediaCategory.FAVORITES),
                    )
                }
            val mediaActionsState =
                MediaActionsState(
                    MediaTypeConstant.MOVIE,
                    MediaActionButtonsUiTestConstant.MOVIE_ID,
                    CoroutineScope(UnconfinedTestDispatcher()),
                    fakeAccountMediaRepository,
                    trackedMediaRepository,
                    scheduleQueuedToggleSync = {},
                ).apply { load(MediaActionButtonsUiTestConstant.SESSION_ID) }
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = fakeAuthRepository,
                    mediaActionsState = mediaActionsState,
                    listsRepository = FakeListsRepository(),
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            assertEquals(listOf(false), fakeAccountMediaRepository.setFavoriteCalls)
        }

    /**
     * No local record (web) and TMDB not answered yet: no Favorite/Watchlist buttons to tap, only
     * the placeholder - they used to show "off" and a tap favorited a title that already was.
     * Once TMDB answers, the heart is on and a tap turns favorite OFF.
     */
    @Test
    fun testNoLocalRecordShowsNoButtonsUntilAccountStatesAnswers() =
        runComposeUiTest {
            val answer = CompletableDeferred<Unit>()
            fakeAccountMediaRepository.accountStatesGate = answer
            fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = true, watchlist = false))
            val mediaActionsState =
                MediaActionsState(
                    MediaTypeConstant.MOVIE,
                    MediaActionButtonsUiTestConstant.MOVIE_ID,
                    CoroutineScope(UnconfinedTestDispatcher()),
                    fakeAccountMediaRepository,
                    FakeTrackedMediaRepository().apply { hasNoLocalRecord = true },
                    scheduleQueuedToggleSync = {},
                ).apply { load(MediaActionButtonsUiTestConstant.SESSION_ID) }
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = fakeAuthRepository,
                    mediaActionsState = mediaActionsState,
                    listsRepository = FakeListsRepository(),
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).assertDoesNotExist()
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.WATCHLIST_CONTENT_DESCRIPTION).assertDoesNotExist()

            answer.complete(Unit)
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            assertEquals(listOf(false), fakeAccountMediaRepository.setFavoriteCalls)
        }

    /** Signed out: `MediaActionButtonsSection` renders nothing rather than a disabled row. */
    @Test
    fun testRendersNothingWhenSignedOut() =
        runComposeUiTest {
            val loggedOutAuthRepository = FakeAuthRepository()
            val mediaActionsState = preloadedMediaActionsState(favorite = false, watchlist = false)
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = loggedOutAuthRepository,
                    mediaActionsState = mediaActionsState,
                    listsRepository = FakeListsRepository(),
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).assertDoesNotExist()
        }

    private fun preloadedTvMediaActionsState(): MediaActionsState {
        fakeAccountMediaRepository.accountStatesResult = Result.success(AccountStates(favorite = false, watchlist = false))
        val state =
            MediaActionsState(
                MediaTypeConstant.TV,
                MediaActionButtonsUiTestConstant.MOVIE_ID,
                CoroutineScope(UnconfinedTestDispatcher()),
                fakeAccountMediaRepository,
                FakeTrackedMediaRepository(),
            )
        state.load(MediaActionButtonsUiTestConstant.SESSION_ID)
        return state
    }

    /** Favoriting a TV show pops the episode-alerts opt-in prompt with its name substituted in. */
    @Test
    fun testFavoritingTvShowShowsEpisodeAlertPrompt() =
        runComposeUiTest {
            val mediaActionsState = preloadedTvMediaActionsState()
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = fakeAuthRepository,
                    mediaActionsState = mediaActionsState,
                    tvShowName = MediaActionButtonsUiTestConstant.TV_SHOW_NAME,
                    listsRepository = FakeListsRepository(),
                    notificationSettingsRepository = FakeNotificationSettingsRepository(),
                    scheduleNotificationJob = { scheduledJobCount++ },
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            onNodeWithText(MediaActionButtonsUiTestConstant.EPISODE_ALERT_PROMPT_TITLE).assertExists()
        }

    /** No `tvShowName` (the movie case) means the prompt can never show, even after favoriting. */
    @Test
    fun testFavoritingMovieNeverShowsEpisodeAlertPrompt() =
        runComposeUiTest {
            val mediaActionsState = preloadedMediaActionsState(favorite = false, watchlist = false)
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = fakeAuthRepository,
                    mediaActionsState = mediaActionsState,
                    listsRepository = FakeListsRepository(),
                    notificationSettingsRepository = FakeNotificationSettingsRepository(),
                    scheduleNotificationJob = { scheduledJobCount++ },
                )
            }

            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            onNodeWithText(MediaActionButtonsUiTestConstant.EPISODE_ALERT_PROMPT_CONFIRM).assertDoesNotExist()
        }

    /** "Not now" records the seen flag and closes the prompt without touching notification settings. */
    @Test
    fun testDismissingEpisodeAlertPromptMarksItSeenAndHidesIt() =
        runComposeUiTest {
            val mediaActionsState = preloadedTvMediaActionsState()
            val fakeNotificationSettingsRepository = FakeNotificationSettingsRepository()
            setContent {
                MediaActionButtonsSection(
                    mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                    colors = colors(),
                    showAddToList = false,
                    authRepository = fakeAuthRepository,
                    mediaActionsState = mediaActionsState,
                    tvShowName = MediaActionButtonsUiTestConstant.TV_SHOW_NAME,
                    listsRepository = FakeListsRepository(),
                    notificationSettingsRepository = fakeNotificationSettingsRepository,
                    scheduleNotificationJob = { scheduledJobCount++ },
                )
            }
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            onNodeWithText(MediaActionButtonsUiTestConstant.EPISODE_ALERT_PROMPT_DISMISS).performClick()

            assertTrue(fakeNotificationSettingsRepository.hasSeenEpisodeAlertOptInPrompt())
            assertEquals(emptyList(), fakeNotificationSettingsRepository.setEpisodeNotificationsEnabledCalls)
            onNodeWithText(MediaActionButtonsUiTestConstant.EPISODE_ALERT_PROMPT_TITLE).assertDoesNotExist()
        }

    /** "Turn on episode alerts" records seen and closes the prompt (permission request/schedule
     *  happen inside a launched coroutine per the desktop test's fake-permission-granted path). */
    @Test
    fun testConfirmingEpisodeAlertPromptMarksItSeenAndHidesIt() =
        runComposeUiTest {
            val mediaActionsState = preloadedTvMediaActionsState()
            val fakeNotificationSettingsRepository = FakeNotificationSettingsRepository()
            setContent {
                CompositionLocalProvider(LocalNotificationPermissionRequester provides FakeNotificationPermissionRequester()) {
                    MediaActionButtonsSection(
                        mediaId = MediaActionButtonsUiTestConstant.MOVIE_ID,
                        colors = colors(),
                        showAddToList = false,
                        authRepository = fakeAuthRepository,
                        mediaActionsState = mediaActionsState,
                        tvShowName = MediaActionButtonsUiTestConstant.TV_SHOW_NAME,
                        listsRepository = FakeListsRepository(),
                        notificationSettingsRepository = fakeNotificationSettingsRepository,
                        scheduleNotificationJob = { scheduledJobCount++ },
                    )
                }
            }
            onNodeWithContentDescription(MediaActionButtonsUiTestConstant.FAVORITE_CONTENT_DESCRIPTION).performClick()

            onNodeWithText(MediaActionButtonsUiTestConstant.EPISODE_ALERT_PROMPT_CONFIRM).performClick()
            // onConfirm marks "seen" only after the launched coroutine's permission-request +
            // enable round trip completes - wait for that before asserting, unlike "Not now"
            // (dismiss) which marks it synchronously on click.
            waitForIdle()

            assertTrue(fakeNotificationSettingsRepository.hasSeenEpisodeAlertOptInPrompt())
            assertEquals(1, scheduledJobCount)
            onNodeWithText(MediaActionButtonsUiTestConstant.EPISODE_ALERT_PROMPT_TITLE).assertDoesNotExist()
        }
}
