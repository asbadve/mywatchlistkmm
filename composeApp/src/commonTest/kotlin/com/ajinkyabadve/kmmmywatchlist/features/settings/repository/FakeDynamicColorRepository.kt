package com.ajinkyabadve.kmmmywatchlist.features.settings.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeDynamicColorRepository(
    initialEnabled: Boolean = false,
) : DynamicColorRepository {
    var enabled: Boolean = initialEnabled
        private set
    val setEnabledCalls = mutableListOf<Boolean>()

    private val flow = MutableStateFlow(initialEnabled)
    override val isDynamicColorEnabledFlow: StateFlow<Boolean> = flow.asStateFlow()

    override fun isDynamicColorEnabled(): Boolean = enabled

    override fun setDynamicColorEnabled(enabled: Boolean) {
        this.enabled = enabled
        setEnabledCalls.add(enabled)
        flow.value = enabled
    }
}
