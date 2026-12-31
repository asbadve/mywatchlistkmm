package com.ajinkyabadve.kmmmywatchlist

import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * iOS reads the build type off the Kotlin/Native binary (`Platform.isDebugBinary`). Test binaries
 * are debug builds, so this must be true - otherwise logging and the debug-only settings rows would
 * be off under test, and AccountScreenUiTest's debug-row checks would fail on iOS for a misleading
 * reason. (A Release build's `false` can only be seen in a Release app, not from a test.)
 */
class IsDebugBuildTest {
    @Test
    fun testADebugTestBinaryCountsAsADebugBuild() {
        assertTrue(isDebugBuild())
    }
}
