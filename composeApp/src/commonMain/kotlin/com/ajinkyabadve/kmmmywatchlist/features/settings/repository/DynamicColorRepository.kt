package com.ajinkyabadve.kmmmywatchlist.features.settings.repository

import com.ajinkyabadve.kmmmywatchlist.core.constant.DynamicColorConstant
import com.ajinkyabadve.kmmmywatchlist.createSettings
import com.russhwolf.settings.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

interface DynamicColorRepository {
    fun isDynamicColorEnabled(): Boolean

    fun setDynamicColorEnabled(enabled: Boolean)

    val isDynamicColorEnabledFlow: StateFlow<Boolean>
}

/**
 * Persists the "use wallpaper colours" switch and exposes it as a [StateFlow], so the app's theme
 * recolours the moment the Settings switch (or a backup restore) changes it.
 *
 * Platform equivalent: multiplatform-settings' `ObservableSettings` - not usable in common code
 * because the web target's `StorageSettings` doesn't implement it; same reasoning and same
 * one-flow-per-[Settings] approach as [TrendingAutoScrollRepositoryImpl].
 *
 * Only writes made through [setDynamicColorEnabled] reach the flow: anything that changes the
 * setting (e.g. `BackupRepositoryImpl.restore`) must go through this repository.
 */
class DynamicColorRepositoryImpl(
    private val settings: Settings = createSettings(),
) : DynamicColorRepository {
    private val flow = getOrCreateFlow(settings, isDynamicColorEnabled())
    override val isDynamicColorEnabledFlow: StateFlow<Boolean> = flow.asStateFlow()

    override fun isDynamicColorEnabled(): Boolean =
        settings.getBoolean(
            DynamicColorConstant.KEY_DYNAMIC_COLOR_ENABLED,
            DynamicColorConstant.DEFAULT_DYNAMIC_COLOR_ENABLED,
        )

    override fun setDynamicColorEnabled(enabled: Boolean) {
        settings.putBoolean(DynamicColorConstant.KEY_DYNAMIC_COLOR_ENABLED, enabled)
        flowsBySettings.value[settings]?.value = enabled
    }

    private companion object {
        private val flowsBySettings = MutableStateFlow<Map<Settings, MutableStateFlow<Boolean>>>(emptyMap())

        private fun getOrCreateFlow(
            settings: Settings,
            initial: Boolean,
        ): MutableStateFlow<Boolean> {
            flowsBySettings.value[settings]?.let { return it }
            val newFlow = MutableStateFlow(initial)
            flowsBySettings.update { current ->
                if (current.containsKey(settings)) current else current + (settings to newFlow)
            }
            return flowsBySettings.value[settings] ?: newFlow
        }
    }
}
