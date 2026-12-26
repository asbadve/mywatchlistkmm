package com.ajinkyabadve.kmmmywatchlist.features.settings.repository

import com.ajinkyabadve.kmmmywatchlist.core.constant.DynamicColorConstant
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.FakeSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DynamicColorRepositoryImplTest {
    /** Off out of the box: the app's own green theme is the default, wallpaper colours are opt-in. */
    @Test
    fun testDefaultsToOffWhenNothingStored() {
        val repository = DynamicColorRepositoryImpl(FakeSettings())

        assertFalse(repository.isDynamicColorEnabled())
        assertFalse(repository.isDynamicColorEnabledFlow.value)
    }

    @Test
    fun testTurningOnPersistsAndUpdatesTheFlow() {
        val settings = FakeSettings()
        val repository = DynamicColorRepositoryImpl(settings)

        repository.setDynamicColorEnabled(true)

        assertTrue(repository.isDynamicColorEnabled())
        assertTrue(repository.isDynamicColorEnabledFlow.value)
        assertEquals(true, settings.getBooleanOrNull(DynamicColorConstant.KEY_DYNAMIC_COLOR_ENABLED))
    }

    /** The theme in `App` and the Settings screen hold separate instances over the same store. */
    @Test
    fun testAWriteThroughOneInstanceReachesAnotherInstancesFlow() {
        val settings = FakeSettings()
        val themeSide = DynamicColorRepositoryImpl(settings)
        val settingsSide = DynamicColorRepositoryImpl(settings)

        settingsSide.setDynamicColorEnabled(true)

        assertTrue(themeSide.isDynamicColorEnabledFlow.value)
    }
}
