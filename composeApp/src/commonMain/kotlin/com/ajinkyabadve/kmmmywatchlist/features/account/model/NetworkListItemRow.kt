package com.ajinkyabadve.kmmmywatchlist.features.account.model

import com.ajinkyabadve.kmmmywatchlist.features.movies.model.Movie

/**
 * One movie in one of the user's lists, as the web target keeps it in memory (its stand-in for the
 * SQLite `list_item` row) - see [com.ajinkyabadve.kmmmywatchlist.features.account.repository.NetworkCustomListStore].
 */
internal data class NetworkListItemRow(
    val movieId: Int,
    val movie: Movie,
    val pendingDelete: Boolean = false,
)
