package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.isMetaPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lets a mouse turn the pages of a full-screen pager: one wheel tick, or a click-and-drag past a
 * short distance, moves one page; pass [isRtl] so a drag follows a right-to-left pager's direction.
 * Off while [enabled] is false (e.g. while the page is zoomed, so
 * dragging pans the image instead), and Ctrl/Cmd + wheel is left alone because that zooms.
 *
 * Platform equivalent: `HorizontalPager`'s own `userScrollEnabled` scrolling, which ignores a mouse
 * for the same reasons as every scrollable (see [mouseHorizontalScroll], GitHub issue #33). A pager
 * needs whole-page moves rather than [mouseHorizontalScroll]'s raw scrolling, which would leave it
 * stopped between two pages. Only for pagers that fill the screen: there the wheel has nothing else
 * to scroll, so no Shift is needed.
 */
fun Modifier.mousePageFlip(
    state: PagerState,
    isRtl: Boolean,
    enabled: Boolean = true,
): Modifier =
    if (!enabled) {
        this
    } else {
        pointerInput(state, isRtl) {
            coroutineScope {
                val pageScope = this

                fun flip(towardNext: Boolean) {
                    val target = (state.currentPage + if (towardNext) 1 else -1).coerceIn(0, state.pageCount - 1)
                    if (target != state.currentPage) pageScope.launch { state.animateScrollToPage(target) }
                }
                launch(start = CoroutineStart.UNDISPATCHED) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val zooming = event.keyboardModifiers.isCtrlPressed || event.keyboardModifiers.isMetaPressed
                            if (event.type != PointerEventType.Scroll || zooming) continue
                            if (event.changes.any { it.type != PointerType.Mouse || it.isConsumed }) continue
                            val delta = event.changes.fold(Offset.Zero) { sum, change -> sum + change.scrollDelta }
                            val ticks = if (abs(delta.x) > abs(delta.y)) delta.x else delta.y
                            if (ticks == 0f) continue
                            flip(towardNext = ticks > 0)
                            event.changes.forEach { it.consume() }
                        }
                    }
                }
                launch(start = CoroutineStart.UNDISPATCHED) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // Right- and middle-button drags are for menus and the like; anything else drags.
                        // (Not "primary pressed": some injected mouse events, such as adb's, report no button.)
                        val buttons = currentEvent.buttons
                        if (down.type != PointerType.Mouse ||
                            buttons.isSecondaryPressed ||
                            buttons.isTertiaryPressed
                        ) {
                            return@awaitEachGesture
                        }
                        var dragged = 0f
                        val drag =
                            awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                                dragged += overSlop
                                change.consume()
                            } ?: return@awaitEachGesture
                        horizontalDrag(drag.id) { change ->
                            dragged += change.position.x - change.previousPosition.x
                            change.consume()
                        }
                        if (abs(dragged) >=
                            MousePageFlipConstant.FLIP_DISTANCE.toPx()
                        ) {
                            flip(towardNext = if (isRtl) dragged > 0 else dragged < 0)
                        }
                    }
                }
            }
        }
    }

private object MousePageFlipConstant {
    /** How far a mouse drag must travel to turn the page. */
    val FLIP_DISTANCE = 48.dp
}
