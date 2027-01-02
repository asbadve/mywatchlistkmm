package com.ajinkyabadve.kmmmywatchlist

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Desktop's dev/release split: only the packaged app's jpackage launcher sets [JPACKAGE_APP_PATH]. */
class DesktopIsDebugBuildTest {
    @AfterTest
    fun tearDown() {
        System.clearProperty(JPACKAGE_APP_PATH)
    }

    /** Tests, `./gradlew run` and IDE runs start the JVM directly - dev builds. */
    @Test
    fun testAJvmStartedDirectlyIsADevBuild() {
        assertTrue(isDebugBuild())
    }

    @Test
    fun testThePackagedAppIsAReleaseBuild() {
        System.setProperty(JPACKAGE_APP_PATH, PACKAGED_LAUNCHER)

        assertFalse(isDebugBuild())
    }

    private companion object {
        // The contract under test, so spelled out rather than imported.
        const val JPACKAGE_APP_PATH = "jpackage.app-path"
        const val PACKAGED_LAUNCHER = "/Applications/MyWatchList.app/Contents/MacOS/MyWatchList"
    }
}
