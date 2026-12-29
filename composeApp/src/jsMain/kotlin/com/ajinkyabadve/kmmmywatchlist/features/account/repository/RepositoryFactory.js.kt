package com.ajinkyabadve.kmmmywatchlist.features.account.repository

import com.ajinkyabadve.kmmmywatchlist.db.MyDatabase

// The web target never touches [databaseProvider] - see NetworkOnlyTrackedMediaRepositoryImpl's
// kdoc for why it skips SQLite entirely rather than fighting sql.js/WebWorkerDriver's build cost.
internal actual fun createTrackedMediaRepository(
    accountMediaRepository: AccountMediaRepository,
    databaseProvider: suspend () -> MyDatabase,
): TrackedMediaRepository =
    NetworkOnlyTrackedMediaRepositoryImpl(accountMediaRepository, sharedTrackedMediaInvalidator, sharedTrackedMediaStore)

// One store and one invalidator per kind for the whole page, as there is one database elsewhere -
// see NetworkCustomListStore, NetworkTrackedMediaStore and NetworkPagingInvalidator.
private val sharedCustomListStore = NetworkCustomListStore()
private val sharedCustomListInvalidator = NetworkPagingInvalidator()
private val sharedTrackedMediaInvalidator = NetworkPagingInvalidator()
private val sharedTrackedMediaStore = NetworkTrackedMediaStore()

internal actual fun createCustomListRepository(
    listsRepository: ListsRepository,
    databaseProvider: suspend () -> MyDatabase,
): CustomListRepository = NetworkOnlyCustomListRepositoryImpl(listsRepository, sharedCustomListStore, sharedCustomListInvalidator)
