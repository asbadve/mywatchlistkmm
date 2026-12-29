package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import com.ajinkyabadve.kmmmywatchlist.features.account.model.NetworkListItemRow
import com.ajinkyabadve.kmmmywatchlist.features.account.model.TmdbList
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The web target's in-memory copy of the user's lists and their items - what the SQLite tables are
 * on the other platforms. There, every `CustomListRepositoryImpl()` reads and writes the one
 * database, so a sync done through one instance (e.g. `ListsScreenModel`'s) is seen by every other
 * (e.g. `AddToListDialog`'s). On web each instance used to keep its own copy, so the Add to list
 * dialog never saw any lists. The web factory now hands every instance one shared store.
 *
 * Platform equivalent: none for a cross-instance in-memory cache - the app has no DI container to
 * scope a singleton repository, and SQLite on web (sql.js) was ruled out (see
 * `NetworkOnlyTrackedMediaRepositoryImpl`). Nothing here survives a page reload.
 */
internal class NetworkCustomListStore {
    val lists = MutableStateFlow<List<TmdbList>>(emptyList())
    val listItems = MutableStateFlow<Map<Long, List<NetworkListItemRow>>>(emptyMap())
}
