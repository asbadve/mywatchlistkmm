package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.ScrollWheel
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performMultiModalInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** GitHub issue #33: a mouse could not move any horizontal row. */
@OptIn(ExperimentalTestApi::class)
class MouseHorizontalScrollUiTest {
    private lateinit var rowState: LazyListState

    private fun androidx.compose.ui.test.ComposeUiTest.setRow(onItemClick: (Int) -> Unit = {}) {
        setContent {
            rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                modifier = Modifier.width(ROW_WIDTH).testTag(ROW_TAG).mouseHorizontalScroll(rowState),
            ) {
                items(ITEM_COUNT) { index ->
                    Text(
                        text = "$ITEM_PREFIX$index",
                        modifier = Modifier.size(ITEM_SIZE).clickable { onItemClick(index) },
                    )
                }
            }
        }
    }

    private fun scrolledPastStart() = rowState.firstVisibleItemIndex > 0 || rowState.firstVisibleItemScrollOffset > 0

    @Test
    fun testShiftWheelScrollsTheRowSideways() =
        runComposeUiTest {
            setRow()

            onNodeWithTag(ROW_TAG).performMultiModalInput {
                key { keyDown(Key.ShiftLeft) }
                mouse { scroll(WHEEL_TICKS, ScrollWheel.Vertical) }
                key { keyUp(Key.ShiftLeft) }
            }
            waitForIdle()

            assertTrue(scrolledPastStart(), "Shift + wheel should move the row toward its end")
        }

    /** A plain wheel turn belongs to the page; the row must not take it. */
    @Test
    fun testPlainWheelLeavesTheRowAlone() =
        runComposeUiTest {
            setRow()

            onNodeWithTag(ROW_TAG).performMouseInput { scroll(WHEEL_TICKS, ScrollWheel.Vertical) }
            waitForIdle()

            assertEquals(0, rowState.firstVisibleItemIndex)
            assertEquals(0, rowState.firstVisibleItemScrollOffset)
        }

    @Test
    fun testMouseDragScrollsTheRow() =
        runComposeUiTest {
            setRow()

            onNodeWithTag(ROW_TAG).performMouseInput {
                moveTo(Offset(width * DRAG_START_FRACTION, centerY))
                press()
                moveBy(Offset(-width * DRAG_DISTANCE_FRACTION, 0f))
                release()
            }
            waitForIdle()

            assertTrue(scrolledPastStart(), "Dragging left with the mouse should move the row toward its end")
        }

    /** The drag only starts past the touch slop, so a plain mouse click still reaches the item. */
    @Test
    fun testMouseClickStillReachesTheItem() =
        runComposeUiTest {
            var clicked: Int? = null
            setRow(onItemClick = { clicked = it })

            onNodeWithText("${ITEM_PREFIX}0").performMouseInput { click() }

            assertEquals(0, clicked)
        }

    private companion object {
        const val ROW_TAG = "row"
        const val ITEM_PREFIX = "Item "
        const val ITEM_COUNT = 30
        val ROW_WIDTH = 300.dp
        val ITEM_SIZE = 100.dp
        const val WHEEL_TICKS = 3f
        const val DRAG_START_FRACTION = 0.8f
        const val DRAG_DISTANCE_FRACTION = 0.5f
    }
}
