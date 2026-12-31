package com.ajinkyabadve.kmmmywatchlist.features.auth.viewmodel

import androidx.lifecycle.ViewModel
import com.ajinkyabadve.kmmmywatchlist.features.auth.repository.AuthRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Runs [AuthRepository.syncSessionBackup] when the app starts: a new phone set up from an old one
 * opens signed in (Android: Restore Credentials), and a session signed in before backups existed
 * gets backed up once. App.kt keeps it in the app-wide ViewModelStore under [KEY], so recomposition
 * and rotation (the Activity handles those config changes itself) don't run it again. An Activity
 * recreation, such as a dark-mode switch, builds a new store and runs it once more - harmless:
 * signed in it's a settings read, signed out a silent restore-key read. Exposes no state: a
 * restored session reaches the UI through [AuthRepository.sessionState] like any sign-in.
 */
class SessionBackupScreenModel(
    authRepository: AuthRepository,
) : ViewModel() {
    private val viewModelScope = CoroutineScope(Dispatchers.Main)

    init {
        viewModelScope.launch { authRepository.syncSessionBackup() }
    }

    override fun onCleared() {
        viewModelScope.cancel()
        super.onCleared()
    }

    companion object {
        const val KEY = "SessionBackupScreenModel"
    }
}
