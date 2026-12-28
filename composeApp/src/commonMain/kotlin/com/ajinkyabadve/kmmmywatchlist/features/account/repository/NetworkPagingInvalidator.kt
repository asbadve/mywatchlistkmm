package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.PagingSource

/**
 * Reloads the web target's network-backed My Fav grids after a change. On SQLite platforms each
 * grid is a `QueryPagingSource` that the database invalidates when a write touches its table, so a
 * favorite, an unfavorite, a new or deleted list shows up at once. Web has no database: its grids
 * page TMDB directly ([NetworkPagingSource]) and nothing told them anything had changed, so My Fav
 * kept showing the old contents until the page was reloaded.
 *
 * The web repositories register each grid's [InvalidatingPagingSourceFactory] (paging-common's own
 * "invalidate every source this factory made" helper) and call [invalidateAll] after a change. One
 * invalidator is shared by all instances (the web factory holds it), because the change is made
 * through one repository instance (a detail screen's) and the grid reads through another.
 *
 * Factories are kept for the page's lifetime - one per `pagedFlow` call, i.e. per My Fav screen
 * model - which is a handful; invalidating a factory whose grid is gone is a no-op.
 */
internal class NetworkPagingInvalidator {
    private val factories = mutableListOf<InvalidatingPagingSourceFactory<*, *>>()

    fun <Key : Any, Value : Any> register(createSource: () -> PagingSource<Key, Value>): InvalidatingPagingSourceFactory<Key, Value> =
        InvalidatingPagingSourceFactory(createSource).also { factories += it }

    fun invalidateAll() {
        factories.forEach { it.invalidate() }
    }
}
