package com.ajinkyabadve.kmmmywatchlist.design.searchbox

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The home screen's search field: a tap target that opens the Search screen, drawn as the input
 * field of Material 3 Expressive's `AppBarWithSearch` (see `App.kt`'s `AppTopBar`). The bar draws
 * the pill itself - shape, container color, width limits - so this is only the field's content:
 * a search icon and [hint], at [SearchBarDefaults.InputFieldHeight].
 *
 * Platform equivalent: [SearchBarDefaults.InputField], the editable field `AppBarWithSearch`
 * normally hosts. Not used because typing happens on the separate Search screen, which owns the
 * query, filters and results; an editable field here would take focus and raise the keyboard only
 * for the app to navigate away. Searching in place in the home bar is a planned feature
 * (future_features_checklist.md).
 *
 * One button named by [hint]: the icon is decorative (no content description), so screen readers
 * announce a single "Search for ..." button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("ktlint:standard:function-naming", "FunctionNaming")
@Composable
fun SearchBox(
    modifier: Modifier = Modifier,
    hint: String = "",
    onClick: () -> Unit,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .height(SearchBarDefaults.InputFieldHeight)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = SearchBoxConstant.HORIZONTAL_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SearchBoxConstant.ICON_TEXT_GAP),
    ) {
        Icon(imageVector = Icons.Filled.Search, contentDescription = null)
        Text(
            text = hint,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private object SearchBoxConstant {
    val HORIZONTAL_PADDING = 16.dp
    val ICON_TEXT_GAP = 16.dp
}
