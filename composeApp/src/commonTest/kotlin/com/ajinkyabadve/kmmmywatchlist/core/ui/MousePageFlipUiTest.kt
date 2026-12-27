package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals

/** GitHub issue #33, for the full-screen gallery: a mouse could not change the image. */
@OptIn(ExperimentalTestApi::class)
class MousePageFlipUiTest {
    private lateinit var pagerState: PagerState

    private fun ComposeUiTest.setPager(enabled: Boolean = true) {
        setContent {
            pagerState = rememberPagerState { PAGE_COUNT }
            HorizontalPager(
                state = pagerState,
                modifier =
                    Modifier
                        .size(PAGER_SIZE)
                        .testTag(PAGER_TAG)
                        .mousePageFlip(pagerState, isRtl = false, enabled = enabled),
            ) { page -> Text("$PAGE_PREFIX$page") }
        }
    }

    @Test
    fun testOneWheelTickTurnsOnePage() =
        runComposeUiTest {
            setPager()

            onNodeWithTag(PAGER_TAG).performMouseInput { scroll(ONE_TICK, ScrollWheel.Vertical) }
            waitForIdle()

            assertEquals(1, pagerState.currentPage)
        }

    @Test
    fun testDraggingLeftTurnsToTheNextPage() =
        runComposeUiTest {
            setPager()

            onNodeWithTag(PAGER_TAG).performMouseInput {
                moveTo(Offset(width * DRAG_START_FRACTION, centerY))
                press()
                moveBy(Offset(-width * DRAG_DISTANCE_FRACTION, 0f))
                release()
            }
            waitForIdle()

            assertEquals(1, pagerState.currentPage)
        }

    /** Ctrl + wheel zooms the image, so it must not also turn the page. */
    @Test
    fun testCtrlWheelLeavesThePageAlone() =
        runComposeUiTest {
            setPager()

            onNodeWithTag(PAGER_TAG).performMultiModalInput {
                key { keyDown(Key.CtrlLeft) }
                mouse { scroll(ONE_TICK, ScrollWheel.Vertical) }
                key { keyUp(Key.CtrlLeft) }
            }
            waitForIdle()

            assertEquals(0, pagerState.currentPage)
        }

    /** While the image is zoomed, the gallery turns this off so a drag pans instead. */
    @Test
    fun testDisabledIgnoresTheMouse() =
        runComposeUiTest {
            setPager(enabled = false)

            onNodeWithTag(PAGER_TAG).performMouseInput { scroll(ONE_TICK, ScrollWheel.Vertical) }
            waitForIdle()

            assertEquals(0, pagerState.currentPage)
        }

    private companion object {
        const val PAGER_TAG = "pager"
        const val PAGE_PREFIX = "Page "
        const val PAGE_COUNT = 5
        val PAGER_SIZE = 300.dp
        const val ONE_TICK = 1f
        const val DRAG_START_FRACTION = 0.8f
        const val DRAG_DISTANCE_FRACTION = 0.5f
    }
}
