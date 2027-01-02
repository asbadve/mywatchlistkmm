package com.ajinkyabadve.kmmmywatchlist.features.auth.viewmodel

import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.FakeAuthRepository
import com.ajinkyabadve.kmmmywatchlist.features.auth.screen.AccountScreenTestConstant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class SessionBackupScreenModelTest {
    private val fakeAuthRepository = FakeAuthRepository()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    /** The ScreenModel, not a composable, decides the sync runs - once, when it's created. */
    @Test
    fun testCreatingItSyncsTheSessionBackupOnce() {
        SessionBackupScreenModel(fakeAuthRepository)

        assertEquals(1, fakeAuthRepository.syncSessionBackupCalls)
    }

    @Test
    fun testARestoredSessionBecomesTheSignedInSession() {
        fakeAuthRepository.sessionToRestore = AccountScreenTestConstant.SESSION

        SessionBackupScreenModel(fakeAuthRepository)

        assertEquals(AccountScreenTestConstant.SESSION, fakeAuthRepository.sessionState.value)
    }
}
