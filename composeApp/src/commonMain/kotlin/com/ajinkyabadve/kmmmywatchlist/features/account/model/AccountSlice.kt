package com.ajinkyabadve.kmmmywatchlist.features.account.model

import com.ajinkyabadve.kmmmywatchlist.features.account.screen.AccountMediaCategory
import com.ajinkyabadve.kmmmywatchlist.features.search.model.SearchMediaType

/** One of the four account lists: favorite or watchlist, movies or TV. */
internal data class AccountSlice(
    val category: AccountMediaCategory,
    val mediaType: SearchMediaType,
)
