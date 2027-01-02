package com.ajinkyabadve.kmmmywatchlist.features.movies.screen.detail

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.ajinkyabadve.kmmmywatchlist.core.constant.RegionConstant
import com.ajinkyabadve.kmmmywatchlist.core.ui.hero.HeroTestConstant
import com.ajinkyabadve.kmmmywatchlist.core.ui.hero.HeroTestSurface
import com.ajinkyabadve.kmmmywatchlist.core.ui.hero.textLayout
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.MovieDetail
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.RegionWatchProviders
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.ReleaseDateItem
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.ReleaseDatesResponse
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.ReleaseDatesResult
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.VideoResponse
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.VideoResult
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.WatchProvider
import com.ajinkyabadve.kmmmywatchlist.features.movies.model.WatchProvidersResponse
import com.ajinkyabadve.kmmmywatchlist.theme.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

@OptIn(ExperimentalTestApi::class)
class MovieHeroSectionUiTest {
    /**
     * Providers live under US only, so the resolver's US fallback makes these assertions hold
     * whatever region the machine running the tests reports.
     */
    private fun usProviders(vararg names: String) =
        WatchProvidersResponse(
            results =
                mapOf(
                    RegionConstant.US to
                        RegionWatchProviders(
                            link = HeroTestConstant.MOVIE_WATCH_PAGE_LINK,
                            flatrate = names.mapIndexed { index, name -> WatchProvider(providerId = index, providerName = name) },
                        ),
                ),
        )

    private fun movie(
        title: String = DEFAULT_TITLE,
        releaseDate: String = "2010-07-16",
        runtime: Int? = 148,
        voteAverage: Double = 8.4,
        certification: String? = "PG-13",
        watchProviders: WatchProvidersResponse? = null,
        videos: VideoResponse? = null,
    ) = MovieDetail(
        id = 1,
        title = title,
        releaseDate = releaseDate,
        runtime = runtime,
        voteAverage = voteAverage,
        watchProviders = watchProviders,
        videos = videos,
        releaseDates =
            certification?.let {
                ReleaseDatesResponse(
                    results =
                        listOf(
                            ReleaseDatesResult(
                                iso3166 = RegionConstant.US,
                                releaseDates = listOf(ReleaseDateItem(certification = it)),
                            ),
                        ),
                )
            },
    )

    private fun trailer() =
        VideoResponse(
            results =
                listOf(
                    VideoResult(
                        key = HeroTestConstant.TRAILER_KEY,
                        site = HeroTestConstant.YOUTUBE_SITE,
                        type = HeroTestConstant.TRAILER_TYPE,
                    ),
                ),
        )

    @Test
    fun testRendersTitleAndTheFactsRow() =
        runComposeUiTest {
            setContent {
                MovieHeroSection(
                    detail = movie(title = "Inception"),
                    regionCode = RegionConstant.US,
                    fallbackRegionCode = RegionConstant.US,
                ) {}
            }

            onNodeWithText("Inception").assertExists()
            onNodeWithText("2010", substring = true).assertExists()
            onNodeWithText("2h 28m", substring = true).assertExists()
            onNodeWithText("8.4", substring = true).assertExists()
            onNodeWithText("PG-13").assertExists()
        }

    /** Under an hour the hero drops the hours entirely rather than printing "0h". */
    @Test
    fun testShortRuntimesRenderWithoutAnHoursPart() =
        runComposeUiTest {
            setContent {
                MovieHeroSection(
                    detail = movie(runtime = 45),
                    regionCode = RegionConstant.US,
                    fallbackRegionCode = RegionConstant.US,
                ) {}
            }

            onNodeWithText("45m", substring = true).assertExists()
            onAllNodesWithText("0h", substring = true).assertCountEquals(0)
        }

    /** Missing facts are dropped, not rendered as empty separators or zeroes. */
    @Test
    fun testOmitsFactsTmdbHasNoDataFor() =
        runComposeUiTest {
            setContent {
                MovieHeroSection(
                    detail = movie(releaseDate = "", runtime = null, voteAverage = 0.0, certification = null),
                    regionCode = RegionConstant.US,
                    fallbackRegionCode = RegionConstant.US,
                ) {}
            }

            onNodeWithText(DEFAULT_TITLE).assertExists()
            onAllNodesWithText("0.0", substring = true).assertCountEquals(0)
            // The star prefixes the rating and the separator joins facts; neither can appear when
            // there are no facts to show.
            onAllNodesWithText(HeroTestConstant.RATING_STAR, substring = true).assertCountEquals(0)
            onAllNodesWithText(HeroTestConstant.FACT_SEPARATOR, substring = true).assertCountEquals(0)
        }

    @Test
    fun testNamesTheStreamingServiceOnThePrimaryButton() =
        runComposeUiTest {
            setContent {
                MovieHeroSection(
                    detail = movie(watchProviders = usProviders(HeroTestConstant.PROVIDER_NETFLIX)),
                    regionCode = RegionConstant.US,
                    fallbackRegionCode = RegionConstant.US,
                ) {}
            }

            onNodeWithText(HeroTestConstant.WATCH_ON_NETFLIX).assertExists()
        }

    /** The button promises a destination, so it must open TMDB's watch page for the title. */
    @Test
    fun testWatchButtonOpensTheWatchPage() =
        runComposeUiTest {
            var opened: String? = null
            setContent {
                HeroTestSurface {
                    MovieHeroSection(
                        detail = movie(watchProviders = usProviders(HeroTestConstant.PROVIDER_NETFLIX)),
                        regionCode = RegionConstant.US,
                        fallbackRegionCode = RegionConstant.US,
                        onOpenUrl = { opened = it },
                    ) {}
                }
            }

            onNodeWithText(HeroTestConstant.WATCH_ON_NETFLIX).performClick()

            assertEquals(HeroTestConstant.MOVIE_WATCH_PAGE_LINK, opened)
        }

    /** Beyond two, the chips wrap and start competing with the button they sit above. */
    @Test
    fun testShowsAtMostTwoProviderChips() =
        runComposeUiTest {
            setContent {
                MovieHeroSection(
                    detail = movie(watchProviders = usProviders(HeroTestConstant.PROVIDER_NETFLIX, "Prime Video", "Disney+")),
                    regionCode = RegionConstant.US,
                    fallbackRegionCode = RegionConstant.US,
                ) {}
            }

            onNodeWithText(HeroTestConstant.PROVIDER_NETFLIX).assertExists()
            onNodeWithText("Prime Video").assertExists()
            onAllNodesWithText("Disney+").assertCountEquals(0)
        }

    /**
     * With nowhere to stream it, the trailer is all that is left to offer, so it takes the labelled
     * slot rather than leaving the row as one unexplained icon.
     */
    @Test
    fun testTrailerBecomesTheLabelledActionWhenNothingStreamsIt() =
        runComposeUiTest {
            var opened: String? = null
            setContent {
                HeroTestSurface {
                    MovieHeroSection(
                        detail = movie(videos = trailer()),
                        regionCode = RegionConstant.US,
                        fallbackRegionCode = RegionConstant.US,
                        onOpenUrl = { opened = it },
                    ) {}
                }
            }

            onNodeWithText(HeroTestConstant.PLAY_TRAILER).performClick()

            assertEquals(HeroTestConstant.TRAILER_URL, opened)
        }

    /** Watching the thing beats watching an advert for it, so the trailer demotes to an icon. */
    @Test
    fun testTrailerDemotesToAnIconWhenThereIsSomewhereToWatch() =
        runComposeUiTest {
            var opened: String? = null
            setContent {
                HeroTestSurface {
                    MovieHeroSection(
                        detail = movie(watchProviders = usProviders(HeroTestConstant.PROVIDER_NETFLIX), videos = trailer()),
                        regionCode = RegionConstant.US,
                        fallbackRegionCode = RegionConstant.US,
                        onOpenUrl = { opened = it },
                    ) {}
                }
            }

            onAllNodesWithText(HeroTestConstant.PLAY_TRAILER).assertCountEquals(0)
            onNodeWithContentDescription(HeroTestConstant.PLAY_TRAILER).performClick()

            assertEquals(HeroTestConstant.TRAILER_URL, opened)
        }

    /** Neither a provider nor a trailer means no action row at all - not an empty strip of buttons. */
    @Test
    fun testDrawsNoActionsWhenThereIsNothingToOpen() =
        runComposeUiTest {
            setContent { MovieHeroSection(detail = movie(), regionCode = RegionConstant.US, fallbackRegionCode = RegionConstant.US) {} }

            onAllNodesWithText(HeroTestConstant.PLAY_TRAILER).assertCountEquals(0)
            onAllNodesWithText(HeroTestConstant.WATCH_ON_PREFIX, substring = true).assertCountEquals(0)
        }

    /** A provider named on the button that opens nothing would be worse than no button. */
    @Test
    fun testRegionWithNoProvidersDrawsNoWatchButton() =
        runComposeUiTest {
            var opened: String? = null
            setContent {
                MovieHeroSection(
                    detail = movie(watchProviders = WatchProvidersResponse(results = emptyMap())),
                    regionCode = RegionConstant.US,
                    fallbackRegionCode = RegionConstant.US,
                    onOpenUrl = { opened = it },
                ) {}
            }

            onAllNodesWithText(HeroTestConstant.WATCH_ON_PREFIX, substring = true).assertCountEquals(0)
            assertNull(opened)
        }

    /**
     * The light theme the hero used to lose its lower half in, driven explicitly rather than left to
     * whatever the test machine's system setting happens to be.
     *
     * This proves the light branch composes and that `LocalIsDarkTheme` reaches the hero. It cannot
     * prove the content is *visible* - a Compose UI test asserts nodes, and white-on-white nodes
     * exist. `HeroColorsTest` is what holds the contrast.
     */
    @Test
    fun testRendersTheWholeHeroInLightTheme() =
        runComposeUiTest {
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) {
                    HeroTestSurface {
                        MovieHeroSection(
                            detail =
                                movie(
                                    title = "Inception",
                                    watchProviders = usProviders(HeroTestConstant.PROVIDER_NETFLIX),
                                    videos = trailer(),
                                ),
                            regionCode = RegionConstant.US,
                            fallbackRegionCode = RegionConstant.US,
                        ) {}
                    }
                }
            }

            onNodeWithText("Inception").assertIsDisplayed()
            onNodeWithText("2010", substring = true).assertIsDisplayed()
            onNodeWithText("PG-13").assertIsDisplayed()
            onNodeWithText(HeroTestConstant.PROVIDER_NETFLIX).assertIsDisplayed()
            onNodeWithText(HeroTestConstant.WATCH_ON_NETFLIX).assertIsDisplayed()
            onNodeWithContentDescription(HeroTestConstant.PLAY_TRAILER).assertIsDisplayed()
        }

    /**
     * Regression test for GitHub issue #36: setting a release reminder adds a caption to the
     * actions, and on a hero with a two-line title and a streaming row the like/watchlist/list
     * buttons below it vanished. The hero had a fixed aspect ratio, so content taller than the
     * box left the last item with no room. The ratio is now a minimum and the hero grows.
     */
    @Test
    fun testActionsStayVisibleWhenTheHeroContentIsTallerThanItsAspectRatio() =
        runComposeUiTest {
            setContent {
                Box(modifier = Modifier.width(NARROW_PANE_WIDTH)) {
                    MovieHeroSection(
                        detail =
                            movie(
                                title = LONG_TITLE,
                                watchProviders = usProviders(HeroTestConstant.PROVIDER_NETFLIX),
                                videos = trailer(),
                            ),
                        regionCode = RegionConstant.US,
                        fallbackRegionCode = RegionConstant.US,
                    ) {
                        // Stands in for the reminder (button + caption) and the action buttons.
                        Column {
                            Spacer(modifier = Modifier.height(TALL_ACTIONS_HEIGHT))
                            Text(ACTIONS_MARKER)
                        }
                    }
                }
            }

            onNodeWithText(ACTIONS_MARKER).assertIsDisplayed()
        }

    /**
     * In light theme the hero still draws in the dark palette - white title with a drop shadow -
     * instead of near-black text on an 80% white veil that fogged the artwork.
     */
    @Test
    fun testTheHeroStaysDarkInLightTheme() =
        runComposeUiTest {
            setContent {
                AppTheme(useDarkTheme = false, dynamicColor = false) {
                    MovieHeroSection(
                        detail = movie(title = LIGHT_THEME_TITLE),
                        regionCode = RegionConstant.US,
                        fallbackRegionCode = RegionConstant.US,
                    ) {}
                }
            }

            val style = onNodeWithText(LIGHT_THEME_TITLE).textLayout().layoutInput.style
            assertEquals(Color.White, style.color)
            assertNotNull(style.shadow, "the dark hero's title has a drop shadow")
        }

    private companion object {
        const val LIGHT_THEME_TITLE = "A Film In Daylight"
        val NARROW_PANE_WIDTH = 280.dp
        val TALL_ACTIONS_HEIGHT = 160.dp
        const val LONG_TITLE = "A Very Long Film Title That Wraps Onto Two Lines"
        const val ACTIONS_MARKER = "Like, watchlist and list buttons"

        /** Asserted on where the title itself is not what the case is about. */
        const val DEFAULT_TITLE = "A Film"
    }
}
