package com.ajinkyabadve.kmmmywatchlist.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * The status bar icons turn light while a dark hero is behind them and go back to what they were
 * after - Android only, since iOS picks its status bar colour from the content behind it.
 */
@OptIn(ExperimentalTestApi::class)
class StatusBarOverDarkBackdropTest {
    @Test
    fun testIconsTurnLightWhileActiveAndAreRestoredAfter() =
        runComposeUiTest {
            var active by mutableStateOf(false)
            var view: View? = null
            setContent {
                view = LocalView.current
                StatusBarOverDarkBackdrop(active = active)
            }

            fun controller(): WindowInsetsControllerCompat {
                val host = assertNotNull(view)
                val window = assertNotNull(host.context.findActivity()?.window)
                return WindowCompat.getInsetsController(window, host)
            }

            // A light page: dark icons.
            runOnIdle { controller().isAppearanceLightStatusBars = true }

            active = true
            runOnIdle { assertEquals(false, controller().isAppearanceLightStatusBars, "icons should be light over the hero") }

            active = false
            runOnIdle { assertEquals(true, controller().isAppearanceLightStatusBars, "icons should be restored past the hero") }
        }

    private tailrec fun Context.findActivity(): Activity? =
        when (this) {
            is Activity -> this
            is ContextWrapper -> baseContext.findActivity()
            else -> null
        }
}
