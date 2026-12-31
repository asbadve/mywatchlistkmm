package com.ajinkyabadve.kmmmywatchlist.features.auth.screen

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import com.ajinkyabadve.kmmmywatchlist.core.auth.FakeWebAuthLauncher
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.FakeAuthRepository
import com.ajinkyabadve.kmmmywatchlist.features.auth.viewmodel.SessionBackupScreenModel
import kotlin.test.Test

/** A new phone opening signed in with the session its old phone backed up. */
@OptIn(ExperimentalTestApi::class)
class SessionRestoreUiTest {
    private val fakeAuthRepository = FakeAuthRepository()
    private val fixture = AccountTestFixture()

    @Test
    fun testARestoredSessionSignsTheAccountScreenIn() =
        runComposeUiTest {
            fakeAuthRepository.sessionToRestore = AccountScreenTestConstant.SESSION
            val screenModel = AuthScreenModel(authRepository = fakeAuthRepository)
            setContent {
                AccountScreen(
                    isDialogPresentation = false,
                    onBackClicked = {},
                    webAuthLauncher = FakeWebAuthLauncher(),
                    accountScreenModel = fixture.screenModel,
                    screenModel = screenModel,
                )
            }
            onNodeWithText(AccountScreenTestConstant.SIGN_IN_TITLE).assertIsDisplayed()

            // What App.kt creates at start. It signs in off the test's clock (Dispatchers.Main), and the
            // screen then animates from signed out to signed in - wait for that to settle.
            SessionBackupScreenModel(fakeAuthRepository)
            waitUntil { onAllNodesWithText(AccountScreenTestConstant.SIGN_IN_TITLE).fetchSemanticsNodes().isEmpty() }

            onNodeWithText(AccountScreenTestConstant.WELCOME).assertIsDisplayed()
            onNodeWithText(AccountScreenTestConstant.USERNAME_HANDLE).assertIsDisplayed()
        }
}
