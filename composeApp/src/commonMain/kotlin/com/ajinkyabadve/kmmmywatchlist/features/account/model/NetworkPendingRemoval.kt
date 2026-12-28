package com.ajinkyabadve.kmmmywatchlist.features.account.model

import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory

/**
 * A title being taken off one of the user's lists on web, from the tap until TMDB no longer lists
 * it - the web stand-in for the SQLite row's `pendingDelete` flag. See
 * [com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkTrackedMediaStore].
 */
internal data class NetworkPendingRemoval(
    val id: Int,
    val mediaType: String,
    val category: AccountMediaCategory,
)
