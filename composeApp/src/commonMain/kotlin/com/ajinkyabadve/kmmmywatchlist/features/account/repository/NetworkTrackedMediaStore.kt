package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import com.ajinkyabadve.kmmmywatchlist.features.account.model.NetworkPendingRemoval
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The web target's shared in-memory state for My Fav's Favorites/Watchlist grids. On SQLite
 * platforms, unfavoriting marks the title's row `pendingDelete` the moment it is tapped, and the
 * grid stops showing it at once - before TMDB answers, and whether or not the screen that made the
 * change is still open when it does. Web has no row: [pendingRemovals] is that flag, and the web
 * grids filter it out of what TMDB returns.
 *
 * Without it, web hid a removal only once TMDB had answered - and then only if the detail screen
 * was still there to say so: go back straight after the tap and its scope, with the confirmation
 * still to run, was cancelled, so the title stayed in My Fav until a page reload.
 *
 * One store for the whole page (the web factory holds it), as there is one database elsewhere.
 * Platform equivalent: none for state shared across repository instances - see
 * [NetworkCustomListStore]. Nothing here survives a page reload, which is fine: a reload fetches
 * TMDB afresh.
 */
internal class NetworkTrackedMediaStore {
    val pendingRemovals = MutableStateFlow<Set<NetworkPendingRemoval>>(emptySet())
}
