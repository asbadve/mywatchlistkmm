package com.ajinkyabadve.kmmmywatchlist.design.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** One row of a [SettingsGroup]: draws a [SettingsRow]/[SettingsSwitchRow] with the shapes given. */
typealias SettingsGroupRow = @Composable (shapes: ListItemShapes) -> Unit

/**
 * A titled group of settings rows drawn as one Material 3 Expressive segmented list: rows sit
 * [ListItemDefaults.SegmentedGap] apart and only the group's outer corners are fully rounded
 * ([ListItemDefaults.segmentedShapes]). Platform equivalent: none for the grouping itself -
 * Material3 provides the segment shapes and gap, not a container that hands them out, so this
 * passes each row its index-based shapes.
 *
 * [rows] is a list rather than slot content so the group knows its row count up front - rows that a
 * platform or build type hides are simply left out of the list, and the remaining ones still get
 * the right first/middle/last corners. A group with no rows draws nothing, title included.
 *
 * @param title a short heading above the group (announced as a heading), or null for none.
 */
@Composable
fun SettingsGroup(
    title: String?,
    rows: List<SettingsGroupRow>,
    modifier: Modifier = Modifier,
) {
    if (rows.isEmpty()) return
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = SettingsGroupConstant.HORIZONTAL_PADDING)) {
        title?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier =
                    Modifier
                        .padding(
                            start = SettingsGroupConstant.TITLE_START_PADDING,
                            top = SettingsGroupConstant.TITLE_TOP_PADDING,
                            bottom = SettingsGroupConstant.TITLE_BOTTOM_PADDING,
                        ).semantics { heading() },
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
            rows.forEachIndexed { index, row ->
                row(ListItemDefaults.segmentedShapes(index = index, count = rows.size))
            }
        }
    }
}

private object SettingsGroupConstant {
    val HORIZONTAL_PADDING = 16.dp
    val TITLE_START_PADDING = 16.dp
    val TITLE_TOP_PADDING = 16.dp
    val TITLE_BOTTOM_PADDING = 8.dp
}
