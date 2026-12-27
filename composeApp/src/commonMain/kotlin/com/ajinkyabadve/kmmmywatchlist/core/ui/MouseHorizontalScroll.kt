package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isShiftPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lets a mouse scroll a horizontal row: Shift + wheel moves it sideways, and click-and-drag moves
 * it the way a finger would. Apply it to every horizontally scrolling row, passing the row's own
 * state ([androidx.compose.foundation.lazy.LazyListState], `ScrollState`, `CarouselState`, ...).
 *
 * Why this exists (GitHub issue #33, a tablet with a mouse): Compose's own scrolling leaves a mouse
 * with no way to move a horizontal row.
 * - A wheel turn is vertical, and a horizontal scrollable only takes a wheel event whose horizontal
 *   part is the larger one (`NonTouchScrollingLogic`, foundation 1.13.0), so the page scrolls instead.
 *   Nothing on Android maps Shift + wheel to horizontal; Compose Desktop does
 *   (`ComposeSceneMediator`), which is why this only acts on a Shift + wheel that is still mostly
 *   vertical - an already-converted event is left to the row's own scrolling, so nothing doubles.
 * - Scrollables ignore mouse drags on purpose (`CanDragCalculation` in `AbstractScrollableNode`).
 *
 * Platform equivalent: the `scrollable`/`horizontalScroll` the rows already have, which handle touch
 * and trackpad; there is no parameter to opt mouse input in, so this adds only the two mouse cases
 * and leaves everything else to them. A plain wheel turn keeps scrolling the page.
 *
 * Mouse drags move the row without a fling on release, as on desktop. Taps on the row's items still
 * work: a drag starts only past the touch slop, and only then are the events consumed.
 */
fun Modifier.mouseHorizontalScroll(state: ScrollableState): Modifier = this then MouseHorizontalScrollElement(state)

private object MouseHorizontalScrollConstant {
    /** One wheel tick; Android's own fallback when `ViewConfiguration` has no scroll factor. */
    val WHEEL_TICK = 64.dp
    const val INSPECTOR_NAME = "mouseHorizontalScroll"
    const val INSPECTOR_STATE = "state"
}

private data class MouseHorizontalScrollElement(
    val state: ScrollableState,
) : ModifierNodeElement<MouseHorizontalScrollNode>() {
    override fun create() = MouseHorizontalScrollNode(state)

    override fun update(node: MouseHorizontalScrollNode) = node.update(state)

    override fun InspectorInfo.inspectableProperties() {
        name = MouseHorizontalScrollConstant.INSPECTOR_NAME
        properties[MouseHorizontalScrollConstant.INSPECTOR_STATE] = state
    }
}

private class MouseHorizontalScrollNode(
    private var state: ScrollableState,
) : DelegatingNode(),
    CompositionLocalConsumerModifierNode {
    private val pointerInput = delegate(SuspendingPointerInputModifierNode { handleMouse() })

    fun update(newState: ScrollableState) {
        if (newState != state) {
            state = newState
            pointerInput.resetPointerInputHandler()
        }
    }

    /** Positive moves toward the row's end; a right-to-left row's end is on the left. */
    private fun towardEnd(dragX: Float): Float = if (currentValueOf(LocalLayoutDirection) == LayoutDirection.Rtl) dragX else -dragX

    private suspend fun PointerInputScope.handleMouse() =
        coroutineScope {
            // Undispatched, so both are already listening when the event that started this
            // handler is delivered - a queued launch misses a press or wheel tick that arrives
            // without a hover event before it.
            launch(start = CoroutineStart.UNDISPATCHED) { awaitPointerEventScope { scrollOnShiftWheel() } }
            launch(start = CoroutineStart.UNDISPATCHED) { dragWithMouse() }
        }

    private suspend fun AwaitPointerEventScope.scrollOnShiftWheel() {
        while (true) {
            val event = awaitPointerEvent()
            val delta = event.shiftWheelDelta() ?: continue
            // A tick down (positive y) moves toward the end, like Shift + wheel on desktop.
            val consumed = state.dispatchRawDelta(delta.y * MouseHorizontalScrollConstant.WHEEL_TICK.toPx())
            if (consumed != 0f) event.changes.forEach { it.consume() }
        }
    }

    private fun PointerEvent.shiftWheelDelta(): Offset? {
        if (type != PointerEventType.Scroll || !keyboardModifiers.isShiftPressed) return null
        if (changes.any { it.type != PointerType.Mouse || it.isConsumed }) return null
        val delta = changes.fold(Offset.Zero) { sum, change -> sum + change.scrollDelta }
        return delta.takeIf { abs(it.y) > abs(it.x) }
    }

    private suspend fun PointerInputScope.dragWithMouse() =
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            // Right- and middle-button drags are for menus and the like; anything else drags.
            // (Not "primary pressed": some injected mouse events, such as adb's, report no button.)
            val buttons = currentEvent.buttons
            if (down.type != PointerType.Mouse || buttons.isSecondaryPressed || buttons.isTertiaryPressed) return@awaitEachGesture
            val drag =
                awaitHorizontalTouchSlopOrCancellation(down.id) { change, overSlop ->
                    state.dispatchRawDelta(towardEnd(overSlop))
                    change.consume()
                } ?: return@awaitEachGesture
            horizontalDrag(drag.id) { change ->
                state.dispatchRawDelta(towardEnd(change.positionChange().x))
                change.consume()
            }
        }
}
