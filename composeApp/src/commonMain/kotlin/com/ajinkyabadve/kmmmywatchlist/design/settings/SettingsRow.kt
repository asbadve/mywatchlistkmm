package com.ajinkyabadve.kmmmywatchlist.design.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * A tappable settings row: label, optional explanation underneath, optional current [value] and a
 * trailing chevron saying "this opens something".
 *
 * Built on Material 3 Expressive's [SegmentedListItem]: one segment of a [SettingsGroup], whose
 * corners ([shapes]) round only at the group's outer edges. [shapes] defaults to a standalone,
 * fully rounded segment for a row used on its own. Uses the `onClick` overload - the platform's
 * own interactive list item, so no hand-added `Modifier.clickable`.
 *
 * Colors: see [settingsRowColors].
 *
 * @param labelColor overrides the label's color - e.g. `colorScheme.error` for a destructive row
 *   such as "Log out".
 */
@Composable
fun SettingsRow(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    value: String? = null,
    labelColor: Color = MaterialTheme.colorScheme.onSurface,
    shapes: ListItemShapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
) {
    SegmentedListItem(
        onClick = onClick,
        shapes = shapes,
        modifier = modifier,
        supportingContent = description?.let { { Text(it) } },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                value?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(end = SettingsRowConstant.VALUE_END_PADDING),
                    )
                }
                Icon(imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
            }
        },
        colors = settingsRowColors(labelColor),
    ) {
        Text(label)
    }
}

/**
 * A boolean settings row - a trailing [Switch] instead of [SettingsRow]'s chevron, with an optional
 * explanation of what the toggle does. A segment of a [SettingsGroup], like [SettingsRow].
 *
 * The whole row is the toggle target (`Modifier.toggleable` with [Role.Switch]) and the [Switch]
 * itself is display-only, so a tap anywhere on the row flips it and accessibility services
 * announce one switch rather than a row plus a separate control.
 *
 * Not the `checked`/`onCheckedChange` [SegmentedListItem] overload, the platform's toggleable
 * list item: it announces the row as a Checkbox, while this row's control is a [Switch].
 */
@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    shapes: ListItemShapes = ListItemDefaults.segmentedShapes(index = 0, count = 1),
) {
    SegmentedListItem(
        shapes = shapes,
        modifier = modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        supportingContent = description?.let { { Text(it) } },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        colors = settingsRowColors(MaterialTheme.colorScheme.onSurface),
    ) {
        Text(label)
    }
}

/**
 * `surfaceContainerHigh` rather than [ListItemDefaults.segmentedColors]' default `surface`: these
 * groups sit on the screen's `background`, which in this palette is nearly the same color as
 * `surface` (#FBFDF8 vs #F8FAF5), so the default segments would not read as groups at all.
 */
@Composable
private fun settingsRowColors(labelColor: Color): ListItemColors =
    ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = labelColor,
    )

private object SettingsRowConstant {
    val VALUE_END_PADDING = 8.dp
}
