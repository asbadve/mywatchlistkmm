package com.ajinkyabadve.kmmmywatchlist.design.choice

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ajinkyabadve.kmmmywatchlist.core.ui.mouseHorizontalScroll

/**
 * A single-choice row of options - Today/Week, the search filters, Movie/TV - as a Material 3
 * Expressive connected button group: [ToggleButton]s [ButtonGroupDefaults.ConnectedSpaceBetween]
 * apart, with the connected leading/middle/trailing shapes so the set reads as one control, and
 * the selected option filled with the theme's `primary`.
 *
 * Platform equivalent: `ButtonGroup` with `ToggleButton` items - the composable Material's own
 * connected single-select sample also builds on a plain `Row` like this one, because `ButtonGroup`'s
 * overflow menu and press-to-widen animation suit actions, not a radio-style choice. Each option is
 * announced as a radio button, and its checked state is the selection.
 *
 * Scrolls horizontally if the options don't fit (long translations, narrow windows), rather than
 * moving any of them into an overflow menu.
 *
 * @param isLoadingState shows no option as selected and ignores taps, while the content the choice
 *   filters is still loading.
 */
@Composable
fun ConnectedChoiceGroup(
    selectedIndex: Int,
    options: List<String>,
    onSelect: (index: Int) -> Unit,
    modifier: Modifier = Modifier,
    isLoadingState: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = ConnectedChoiceGroupConstant.HORIZONTAL_PADDING),
) {
    val scrollState = rememberScrollState()
    Row(
        modifier = modifier.mouseHorizontalScroll(scrollState).horizontalScroll(scrollState).padding(contentPadding),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, label ->
            ToggleButton(
                checked = !isLoadingState && index == selectedIndex,
                onCheckedChange = { if (!isLoadingState) onSelect(index) },
                shapes =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                modifier = Modifier.semantics { role = Role.RadioButton },
            ) {
                Text(label)
            }
        }
    }
}

private object ConnectedChoiceGroupConstant {
    val HORIZONTAL_PADDING = 16.dp
}
