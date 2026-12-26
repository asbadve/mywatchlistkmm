package com.ajinkyabadve.kmmmywatchlist.core.ui

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class AppLoadingIndicatorUiTest {
    @Test
    fun testIndicatorIsAnnouncedAsIndeterminateProgress() =
        runComposeUiTest {
            setContent { AppLoadingIndicator() }

            onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertExists()
        }
}
