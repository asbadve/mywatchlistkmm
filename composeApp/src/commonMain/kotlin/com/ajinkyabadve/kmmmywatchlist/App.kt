@file:OptIn(
    ExperimentalMaterial3Api::class,
    androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi::class,
)

package com.ajinkyabadve.kmmmywatchlist

import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AppBarWithSearch
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarScrollBehavior
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.scene.DialogSceneStrategy
import androidx.navigation3.ui.NavDisplay
import coil3.compose.setSingletonImageLoaderFactory
import com.ajinkyabadve.kmmmywatchlist.core.ImageConfigResolver
import com.ajinkyabadve.kmmmywatchlist.core.WindowSize
import com.ajinkyabadve.kmmmywatchlist.core.auth.rememberWebAuthLauncher
import com.ajinkyabadve.kmmmywatchlist.core.constant.MediaTypeConstant
import com.ajinkyabadve.kmmmywatchlist.core.image.newImageLoader
import com.ajinkyabadve.kmmmywatchlist.core.notification.CollectionNotificationTarget
import com.ajinkyabadve.kmmmywatchlist.core.notification.EpisodeNotificationTarget
import com.ajinkyabadve.kmmmywatchlist.core.notification.MediaDetailNotificationTarget
import com.ajinkyabadve.kmmmywatchlist.core.notification.PendingNotificationTarget
import com.ajinkyabadve.kmmmywatchlist.core.notification.PersonNotificationTarget
import com.ajinkyabadve.kmmmywatchlist.core.ui.auth.AccountAvatarButton
import com.ajinkyabadve.kmmmywatchlist.core.ui.auth.SessionExpiredDialog
import com.ajinkyabadve.kmmmywatchlist.core.ui.collapsingFooter
import com.ajinkyabadve.kmmmywatchlist.core.ui.privacy.PrivacyConsentGate
import com.ajinkyabadve.kmmmywatchlist.core.ui.rememberCollapsibleBarState
import com.ajinkyabadve.kmmmywatchlist.core.ui.splash.SplashScreen
import com.ajinkyabadve.kmmmywatchlist.design.searchbox.SearchBox
import com.ajinkyabadve.kmmmywatchlist.features.account.screen.ListDetailScreen
import com.ajinkyabadve.kmmmywatchlist.features.auth.model.UserSession
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.AuthRepository
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.AuthRepositoryImpl
import com.ajinkyabadve.kmmmywatchlist.features.auth.screen.AccountScreen
import com.ajinkyabadve.kmmmywatchlist.features.auth.viewmodel.SessionBackupScreenModel
import com.ajinkyabadve.kmmmywatchlist.features.movies.screen.MovieScreenTabs
import com.ajinkyabadve.kmmmywatchlist.features.movies.screen.detail.CollectionDetailScreen
import com.ajinkyabadve.kmmmywatchlist.features.movies.screen.detail.MovieDetailScreen
import com.ajinkyabadve.kmmmywatchlist.features.notifications.ReleaseReminderCoordinator
import com.ajinkyabadve.kmmmywatchlist.features.person.screen.detail.PersonDetailScreen
import com.ajinkyabadve.kmmmywatchlist.features.search.screen.SearchScreen
import com.ajinkyabadve.kmmmywatchlist.features.settings.repository.DynamicColorRepository
import com.ajinkyabadve.kmmmywatchlist.features.settings.repository.DynamicColorRepositoryImpl
import com.ajinkyabadve.kmmmywatchlist.features.trending.screen.MyFavScreenTab
import com.ajinkyabadve.kmmmywatchlist.features.trending.screen.PersonScreenTab
import com.ajinkyabadve.kmmmywatchlist.features.trending.screen.TrendingScreenTab
import com.ajinkyabadve.kmmmywatchlist.features.trending.screen.TvShowsScreenTab
import com.ajinkyabadve.kmmmywatchlist.features.tvshows.screen.detail.AllSeasonsScreen
import com.ajinkyabadve.kmmmywatchlist.features.tvshows.screen.detail.EpisodeDetailScreen
import com.ajinkyabadve.kmmmywatchlist.features.tvshows.screen.detail.EpisodeListScreen
import com.ajinkyabadve.kmmmywatchlist.features.tvshows.screen.detail.TvDetailScreen
import com.ajinkyabadve.kmmmywatchlist.navigation.AccountKey
import com.ajinkyabadve.kmmmywatchlist.navigation.AllSeasonsKey
import com.ajinkyabadve.kmmmywatchlist.navigation.AppKey
import com.ajinkyabadve.kmmmywatchlist.navigation.CollectionDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.EpisodeDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.EpisodeListKey
import com.ajinkyabadve.kmmmywatchlist.navigation.ListDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.LocalAppViewModelStoreOwner
import com.ajinkyabadve.kmmmywatchlist.navigation.MovieDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.MoviesKey
import com.ajinkyabadve.kmmmywatchlist.navigation.MyFavKey
import com.ajinkyabadve.kmmmywatchlist.navigation.NavigationConstants
import com.ajinkyabadve.kmmmywatchlist.navigation.PersonDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.PersonKey
import com.ajinkyabadve.kmmmywatchlist.navigation.SearchKey
import com.ajinkyabadve.kmmmywatchlist.navigation.TopLevelBackStack
import com.ajinkyabadve.kmmmywatchlist.navigation.TrendingKey
import com.ajinkyabadve.kmmmywatchlist.navigation.TvDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.TvShowsKey
import com.ajinkyabadve.kmmmywatchlist.navigation.appViewModelStoreOwner
import com.ajinkyabadve.kmmmywatchlist.navigation.bottomNavItems
import com.ajinkyabadve.kmmmywatchlist.navigation.isDetailKey
import com.ajinkyabadve.kmmmywatchlist.navigation.rememberAppEntryDecorators
import com.ajinkyabadve.kmmmywatchlist.navigation.rememberTopLevelBackStack
import com.ajinkyabadve.kmmmywatchlist.network.exception.HttpExceptions
import com.ajinkyabadve.kmmmywatchlist.theme.AppTheme
import io.github.aakira.napier.Napier
import io.ktor.serialization.ContentConvertException
import io.ktor.utils.io.errors.IOException
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import mywatchlist.composeapp.generated.resources.Res
import mywatchlist.composeapp.generated.resources.placeholder_select_season
import mywatchlist.composeapp.generated.resources.search_hint
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun App(calculateWindowSizeClass: WindowSizeClass) {
    setSingletonImageLoaderFactory { context ->
        newImageLoader(context)
    }
    // Refresh configuration dynamically on app launch
    LaunchedEffect(Unit) {
        ImageConfigResolver.refreshConfig()
    }
    // One stable owner for the whole app session, instead of relying on per-platform defaults.
    // Screens inside NavDisplay get their own per-entry store from rememberAppEntryDecorators
    // (kept while the entry is on the back stack, cleared when it is popped); this one serves
    // composables outside NavDisplay and the ScreenModels deliberately shared across screens,
    // which reach it through LocalAppViewModelStoreOwner (see sharedAuthScreenModel).
    val appViewModelStoreOwner =
        remember {
            object : ViewModelStoreOwner {
                override val viewModelStore: ViewModelStore = ViewModelStore()
            }
        }
    CompositionLocalProvider(
        LocalViewModelStoreOwner provides appViewModelStoreOwner,
        LocalAppViewModelStoreOwner provides appViewModelStoreOwner,
    ) {
        val dynamicColorRepository: DynamicColorRepository = remember { DynamicColorRepositoryImpl() }
        val dynamicColorEnabled by dynamicColorRepository.isDynamicColorEnabledFlow.collectAsState()
        AppTheme(dynamicColor = dynamicColorEnabled) {
            // Shown once per process launch, ahead of everything else - see SplashScreen's kdoc for
            // the animation this reproduces. Skipped on Android: usesNativeAnimatedSplash() is only
            // true there, where the native splash theme (styles.xml, splash_icon_animated.xml)
            // already played the same "3b" icon reveal itself before this composition even starts -
            // showing this too would be a second, redundant splash back-to-back with the first.
            // false, not disposed/removed, once finished: there is deliberately no way back to it
            // without a fresh process launch.
            var showSplash by remember { mutableStateOf(!usesNativeAnimatedSplash()) }
            if (showSplash) {
                SplashScreen(onFinished = { showSplash = false })
            } else {
                PrivacyConsentGate {
                    val windowSize = WindowSize.getWindowSize(calculateWindowSizeClass)
                    MainAppScreen(windowSize)
                }
            }
        }
    }
}

@Composable
fun MainAppScreen(windowSize: WindowSize) {
    val topLevelBackStack = rememberTopLevelBackStack(TrendingKey)
    val currentKey = topLevelBackStack.backStack.lastOrNull()

    // Fires once per genuinely new tap (see PendingNotificationTarget's kdoc for why it's a
    // consumed observable rather than a one-shot callback) - re-fires on a later tap even for the
    // exact same target, since consume() nulls it out in between.
    // Release reminders (checklist item 16): re-derive every OS-scheduled reminder from the
    // database on each launch. Android wipes alarms on force-stop (a reboot is covered by its boot
    // receiver), and iOS only holds the next 30 days' worth, so this also tops that window up.
    LaunchedEffect(Unit) {
        if (isMobilePlatform()) ReleaseReminderCoordinator().rescheduleAll()
    }

    val pendingNotificationTarget = PendingNotificationTarget.current
    LaunchedEffect(pendingNotificationTarget) {
        when (val target = pendingNotificationTarget) {
            is EpisodeNotificationTarget -> {
                topLevelBackStack.add(TvDetailKey(target.tvShowId))
                topLevelBackStack.add(EpisodeDetailKey(target.tvShowId, target.seasonNumber, target.episodeNumber))
                PendingNotificationTarget.consume()
            }
            is PersonNotificationTarget -> {
                topLevelBackStack.add(PersonDetailKey(target.personId))
                PendingNotificationTarget.consume()
            }
            is CollectionNotificationTarget -> {
                topLevelBackStack.add(CollectionDetailKey(target.collectionId))
                PendingNotificationTarget.consume()
            }
            is MediaDetailNotificationTarget -> {
                if (target.mediaType == MediaTypeConstant.TV) {
                    topLevelBackStack.add(TvDetailKey(target.mediaId))
                } else {
                    topLevelBackStack.add(MovieDetailKey(target.mediaId))
                }
                PendingNotificationTarget.consume()
            }
            null -> Unit
        }
    }

    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    // M3 Expressive navigation: the short navigation bar (vertical items when compact, horizontal
    // when medium) and the collapsed wide navigation rail, as picked by navigationSuiteType() -
    // the baseline NavigationBar/NavigationRail are "no longer recommended" by the guidelines.
    // Expanded windows always get the rail, except tabletop posture, where the top half is too
    // short for one.
    val layoutType =
        if (windowSize.isExpanded() && !adaptiveInfo.windowPosture.isTabletop) {
            NavigationSuiteType.WideNavigationRailCollapsed
        } else {
            NavigationSuiteScaffoldDefaults.navigationSuiteType(adaptiveInfo)
        }

    Row(modifier = Modifier.fillMaxSize()) {
        if (layoutType.isRail()) {
            WideNavigationRail(
                colors = WideNavigationRailDefaults.colors(containerColor = MaterialTheme.colorScheme.background),
                arrangement = Arrangement.Center,
            ) {
                bottomNavItems.forEach { item ->
                    WideNavigationRailItem(
                        selected = topLevelBackStack.topLevelKey == item.key,
                        onClick = { topLevelBackStack.switchTopLevel(item.key) },
                        icon = {
                            // null: the label right beside it already names the item - a description here
                            // makes TalkBack read it twice and gives Maestro a second "Trending" to match.
                            Icon(
                                painter = painterResource(item.icon),
                                contentDescription = null,
                            )
                        },
                        label = { Text(item.label) },
                        railExpanded = false,
                        modifier = Modifier.padding(vertical = NavigationConstants.NAVIGATION_RAIL_ITEM_VERTICAL_PADDING),
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            MainAppScaffoldContent(
                windowSize = windowSize,
                topLevelBackStack = topLevelBackStack,
                layoutType = layoutType,
                currentKey = currentKey,
            )
        }
    }
}

@Composable
private fun MainAppScaffoldContent(
    windowSize: WindowSize,
    topLevelBackStack: TopLevelBackStack,
    layoutType: NavigationSuiteType,
    currentKey: AppKey?,
) {
    val authRepository: AuthRepository = remember { AuthRepositoryImpl() }
    val session by authRepository.sessionState.collectAsState()
    val showSessionExpiredDialog = remember { androidx.compose.runtime.mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val webAuthLauncher = rememberWebAuthLauncher()
    LaunchedEffect(webAuthLauncher) {
        webAuthLauncher.checkPendingAuth { token, approved ->
            if (approved && token.isNotEmpty()) {
                coroutineScope.launch {
                    try {
                        authRepository.createSession(token)
                    } catch (e: HttpExceptions) {
                        Napier.e(tag = "MainAppScaffoldContent", throwable = e) { "Http error creating session from web callback" }
                    } catch (e: IOException) {
                        Napier.e(tag = "MainAppScaffoldContent", throwable = e) { "Network error creating session from web callback" }
                    } catch (e: ContentConvertException) {
                        Napier.e(
                            tag = "MainAppScaffoldContent",
                            throwable = e,
                        ) { "Content conversion error creating session from web callback" }
                    } catch (e: SerializationException) {
                        Napier.e(tag = "MainAppScaffoldContent", throwable = e) { "Serialization error creating session from web callback" }
                    }
                }
            }
        }
    }

    // At app start, not per composition - see SessionBackupScreenModel.
    viewModel(viewModelStoreOwner = appViewModelStoreOwner(), key = SessionBackupScreenModel.KEY) {
        SessionBackupScreenModel(authRepository)
    }

    LaunchedEffect(authRepository) {
        authRepository.sessionExpiredEvent.collect {
            showSessionExpiredDialog.value = true
        }
    }

    // Account behaves differently by presentation: as a compact full-screen page it brings its own
    // header (same as Search/detail screens) and the shared top bar hides. As an expanded dialog it
    // floats over the tab content, so the shared top bar underneath stays visible and reachable.
    val showTopBar =
        when (currentKey) {
            TrendingKey, MoviesKey, TvShowsKey, PersonKey, MyFavKey -> true
            AccountKey -> !windowSize.isCompact()
            else -> false
        }

    val isDetailScreen = currentKey.isDetailKey()

    // Every scrolling screen hands its chrome back to the reader: the search bar and the nav bar
    // both leave on the way down and return on the way up. Detail screens have no app-level top bar
    // of their own to collapse - they bring their own, which collapses the same way.
    //
    // The search bar lives in Scaffold's topBar slot, so Material3 can drive it and we get its
    // fling/settling animation for free. NavigationBar has no scrollBehavior parameter of its own
    // (and NavigationSuiteScaffoldState does not exist in Compose Multiplatform yet), so the nav
    // bar is the one that still needs a hand-rolled connection.
    val topBarScrollBehavior = SearchBarDefaults.enterAlwaysSearchBarScrollBehavior()
    val bottomBarState = rememberCollapsibleBarState()
    LaunchedEffect(currentKey) {
        topBarScrollBehavior.scrollState.scrollOffset = 0f
        bottomBarState.reset()
    }

    val topBarContent: @Composable () -> Unit =
        if (showTopBar) {
            {
                AppTopBar(
                    session = session,
                    onSearchClicked = { topLevelBackStack.add(SearchKey) },
                    onAccountClicked = {
                        // Tapping the avatar again while Account is already open closes it,
                        // instead of pushing a second copy onto the back stack.
                        if (currentKey == AccountKey) {
                            topLevelBackStack.removeLast()
                        } else {
                            topLevelBackStack.add(AccountKey)
                        }
                    },
                    scrollBehavior = topBarScrollBehavior,
                )
            }
        } else {
            {}
        }

    Scaffold(
        // Order matters: the nav bar's connection is outermost so it sees the whole delta, while
        // the search bar's enterAlways behaviour consumes what it uses to move the bar.
        modifier =
            Modifier
                .nestedScroll(bottomBarState.nestedScrollConnection)
                .nestedScroll(topBarScrollBehavior.nestedScrollConnection),
        topBar = topBarContent,
        bottomBar = {
            if (!layoutType.isRail()) {
                // Medium windows (e.g. a phone in landscape) get the short bar's horizontal items,
                // grouped in the middle rather than stretched across the whole width.
                val isMediumBar = layoutType == NavigationSuiteType.ShortNavigationBarMedium
                ShortNavigationBar(
                    // Collapse only the bar's own chrome: ShortNavigationBar is what consumes the
                    // bottom system inset, so letting it reach zero would slide the content
                    // under the gesture bar.
                    modifier =
                        Modifier.collapsingFooter(
                            state = bottomBarState,
                            minVisibleHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(),
                        ),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    arrangement =
                        if (isMediumBar) ShortNavigationBarArrangement.Centered else ShortNavigationBarArrangement.EqualWeight,
                ) {
                    bottomNavItems.forEach { item ->
                        ShortNavigationBarItem(
                            selected = topLevelBackStack.topLevelKey == item.key,
                            onClick = { topLevelBackStack.switchTopLevel(item.key) },
                            icon = {
                                // null: the label right beside it already names the item - a description here
                                // makes TalkBack read it twice and gives Maestro a second "Trending" to match.
                                Icon(
                                    painter = painterResource(item.icon),
                                    contentDescription = null,
                                )
                            },
                            label = { Text(item.label) },
                            iconPosition = if (isMediumBar) NavigationItemIconPosition.Start else NavigationItemIconPosition.Top,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        val listDetailStrategy = rememberListDetailSceneStrategy<AppKey>()
        // Overlay strategies (Dialog) must come before non-overlay ones so they get first refusal
        // on rendering an entry - see DialogSceneStrategy's kdoc.
        val dialogStrategy = remember { DialogSceneStrategy<AppKey>() }
        NavDisplay(
            backStack = topLevelBackStack.backStack,
            onBack = { topLevelBackStack.removeLast() },
            // A ScreenModel per back-stack entry, cleared on pop - see rememberAppEntryDecorators.
            entryDecorators = rememberAppEntryDecorators(),
            sceneStrategies = listOf(dialogStrategy, listDetailStrategy),
            // Both bars shrink their reported height as they collapse, so innerPadding already
            // tracks them and the content grows into the space instead of leaving a dead strip.
            modifier =
                Modifier.padding(
                    top = if (isDetailScreen) 0.dp else innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding(),
                ),
            entryProvider =
                entryProvider {
                    entry<TrendingKey> {
                        TrendingScreenTab(
                            onMovieSelected = { movieId ->
                                topLevelBackStack.add(MovieDetailKey(movieId))
                            },
                            onTvShowSelected = { tvShowId ->
                                topLevelBackStack.add(TvDetailKey(tvShowId))
                            },
                            onPersonSelected = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                        )
                    }
                    entry<MoviesKey> {
                        MovieScreenTabs(
                            modifier = Modifier,
                            onMovieSelected = { movieId ->
                                topLevelBackStack.add(MovieDetailKey(movieId))
                            },
                        )
                    }
                    entry<TvShowsKey> {
                        TvShowsScreenTab(
                            onTvShowSelected = { tvShowId ->
                                topLevelBackStack.add(TvDetailKey(tvShowId))
                            },
                        )
                    }
                    entry<PersonKey> {
                        PersonScreenTab(
                            onPersonSelected = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                        )
                    }
                    entry<MyFavKey> {
                        MyFavScreenTab(
                            windowSize = windowSize,
                            authRepository = authRepository,
                            onMovieSelected = { movieId ->
                                topLevelBackStack.add(MovieDetailKey(movieId))
                            },
                            onTvSelected = { tvId ->
                                topLevelBackStack.add(TvDetailKey(tvId))
                            },
                            onListSelected = { listId ->
                                topLevelBackStack.add(ListDetailKey(listId))
                            },
                            onCollectionSelected = { collectionId ->
                                topLevelBackStack.add(CollectionDetailKey(collectionId))
                            },
                        )
                    }
                    entry<SearchKey> {
                        SearchScreen(
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onMovieSelected = { movieId ->
                                topLevelBackStack.add(MovieDetailKey(movieId))
                            },
                            onTvShowSelected = { tvShowId ->
                                topLevelBackStack.add(TvDetailKey(tvShowId))
                            },
                            onPersonSelected = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                        )
                    }
                    entry<AccountKey>(
                        // Compact: a full-screen settings-style page that slides in from the left,
                        // matching the "there will be more options here" brief. Expanded: centered
                        // dialog instead - DialogScene renders a real Dialog and never reads
                        // TransitionKey/PopTransitionKey, so this metadata is inert on that path.
                        metadata =
                            if (windowSize.isCompact()) {
                                NavDisplay.transitionSpec {
                                    slideInHorizontally(initialOffsetX = { -it }) togetherWith
                                        slideOutHorizontally(targetOffsetX = { it })
                                } +
                                    NavDisplay.popTransitionSpec {
                                        slideInHorizontally(initialOffsetX = { it }) togetherWith
                                            slideOutHorizontally(targetOffsetX = { -it })
                                    }
                            } else {
                                DialogSceneStrategy.dialog()
                            },
                    ) {
                        AccountScreen(
                            isDialogPresentation = !windowSize.isCompact(),
                            onBackClicked = { topLevelBackStack.removeLast() },
                            webAuthLauncher = webAuthLauncher,
                            authRepository = authRepository,
                        )
                    }
                    entry<ListDetailKey> { key ->
                        session?.let { activeSession ->
                            ListDetailScreen(
                                listId = key.listId,
                                sessionId = activeSession.sessionId,
                                onBackClicked = { topLevelBackStack.removeLast() },
                                onMovieClicked = { movieId ->
                                    topLevelBackStack.add(MovieDetailKey(movieId))
                                },
                            )
                        }
                    }
                    entry<MovieDetailKey> { key ->
                        MovieDetailScreen(
                            movieId = key.movieId,
                            windowSize = windowSize,
                            authRepository = authRepository,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onMovieClicked = { nextMovieId ->
                                topLevelBackStack.add(MovieDetailKey(nextMovieId))
                            },
                            onPersonClicked = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                            onCollectionClicked = { collectionId ->
                                topLevelBackStack.add(CollectionDetailKey(collectionId))
                            },
                        )
                    }
                    entry<CollectionDetailKey> { key ->
                        CollectionDetailScreen(
                            collectionId = key.collectionId,
                            windowSize = windowSize,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onMovieClicked = { movieId ->
                                topLevelBackStack.add(MovieDetailKey(movieId))
                            },
                            onPersonClicked = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                        )
                    }
                    entry<TvDetailKey> { key ->
                        TvDetailScreen(
                            tvShowId = key.tvShowId,
                            windowSize = windowSize,
                            authRepository = authRepository,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onTvShowClicked = { nextTvShowId ->
                                topLevelBackStack.add(TvDetailKey(nextTvShowId))
                            },
                            onViewAllSeasonsClick = { seasonsTvShowId ->
                                topLevelBackStack.add(AllSeasonsKey(seasonsTvShowId))
                            },
                            onCurrentSeasonClick = { seasonsTvShowId, seasonNumber ->
                                // Push both keys so back from the episode list lands on the season
                                // list rather than straight back to the show, matching the path
                                // "View All Seasons" would have taken to get there.
                                topLevelBackStack.add(AllSeasonsKey(seasonsTvShowId))
                                topLevelBackStack.add(EpisodeListKey(seasonsTvShowId, seasonNumber))
                            },
                            onPersonClicked = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                        )
                    }
                    entry<PersonDetailKey> { key ->
                        PersonDetailScreen(
                            personId = key.personId,
                            windowSize = windowSize,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onMovieClicked = { movieId ->
                                topLevelBackStack.add(MovieDetailKey(movieId))
                            },
                            onTvShowClicked = { tvShowId ->
                                topLevelBackStack.add(TvDetailKey(tvShowId))
                            },
                        )
                    }
                    entry<AllSeasonsKey>(
                        metadata =
                            ListDetailSceneStrategy.listPane(
                                detailPlaceholder = {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(stringResource(Res.string.placeholder_select_season))
                                    }
                                },
                            ),
                    ) { key ->
                        AllSeasonsScreen(
                            tvShowId = key.tvShowId,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onSeasonClicked = { seasonNumber ->
                                topLevelBackStack.add(EpisodeListKey(key.tvShowId, seasonNumber))
                            },
                        )
                    }
                    entry<EpisodeListKey>(
                        metadata = ListDetailSceneStrategy.detailPane(),
                    ) { key ->
                        EpisodeListScreen(
                            tvShowId = key.tvShowId,
                            seasonNumber = key.seasonNumber,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onEpisodeClicked = { episodeNumber ->
                                topLevelBackStack.add(EpisodeDetailKey(key.tvShowId, key.seasonNumber, episodeNumber))
                            },
                        )
                    }
                    entry<EpisodeDetailKey> { key ->
                        EpisodeDetailScreen(
                            tvShowId = key.tvShowId,
                            seasonNumber = key.seasonNumber,
                            episodeNumber = key.episodeNumber,
                            windowSize = windowSize,
                            onBackClicked = { topLevelBackStack.removeLast() },
                            onPersonClicked = { personId ->
                                topLevelBackStack.add(PersonDetailKey(personId))
                            },
                        )
                    }
                },
        )
        SessionExpiredDialog(
            isVisible = showSessionExpiredDialog.value,
            onSignInClick = {
                showSessionExpiredDialog.value = false
                topLevelBackStack.switchTopLevel(MyFavKey)
            },
            onDismiss = {
                showSessionExpiredDialog.value = false
            },
        )
    }
}

/**
 * The home screens' top bar: Material 3 Expressive's [AppBarWithSearch], with [SearchBox] as its
 * field - a tap opens the Search screen - and the account avatar as its action. The bar sizes and
 * centres the field (Material's 360-720dp search bar width), so wide windows no longer need a
 * hand-picked width fraction.
 *
 * The status bar inset is applied outside the bar, not through its `windowInsets`: the bar's
 * scroll behaviour collapses everything inside its own modifier chain, inset included, so
 * scrolling down slid the screen's content up under the status bar - over the clock, and on iOS
 * into the strip where taps go to the system instead of the app. Kept outside, the inset stays
 * reserved while the bar itself scrolls away, as the old `TopAppBar` did.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppTopBar(
    session: UserSession?,
    onSearchClicked: () -> Unit,
    onAccountClicked: () -> Unit,
    scrollBehavior: SearchBarScrollBehavior? = null,
) {
    val barInsets = SearchBarDefaults.windowInsets
    AppBarWithSearch(
        state = rememberSearchBarState(),
        modifier = Modifier.windowInsetsPadding(barInsets.only(WindowInsetsSides.Top)),
        windowInsets = barInsets.only(WindowInsetsSides.Horizontal),
        inputField = {
            SearchBox(
                hint = stringResource(Res.string.search_hint),
                onClick = onSearchClicked,
            )
        },
        actions = {
            AccountAvatarButton(session = session, onClick = onAccountClicked)
        },
        colors =
            SearchBarDefaults.appBarWithSearchColors(
                appBarContainerColor = Color.Transparent,
                scrolledAppBarContainerColor = Color.Transparent,
            ),
        scrollBehavior = scrollBehavior,
    )
}

internal expect fun openUrl(url: String?)

/** Whether this layout shows a navigation rail at the side rather than a bar at the bottom. */
private fun NavigationSuiteType.isRail(): Boolean =
    this == NavigationSuiteType.WideNavigationRailCollapsed || this == NavigationSuiteType.WideNavigationRailExpanded
