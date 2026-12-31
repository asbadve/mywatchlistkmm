@file:Suppress("ktlint:standard:filename")

import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.ui.window.ComposeUIViewController
import com.ajinkyabadve.kmmmywatchlist.App
import com.ajinkyabadve.kmmmywatchlist.core.logging.initLogging
import com.ajinkyabadve.kmmmywatchlist.core.notification.NotificationScheduler
import com.ajinkyabadve.kmmmywatchlist.core.notification.NotificationTapDelegate
import com.ajinkyabadve.kmmmywatchlist.core.sync.QueuedToggleSyncScheduler
import com.ajinkyabadve.kmmmywatchlist.isDebugBuild
import platform.UIKit.UIViewController

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
@Suppress("ktlint:standard:function-naming")
fun MainViewController(): UIViewController {
    // Debug builds only, as on Android - a Release build logs nothing, errors included.
    if (isDebugBuild()) initLogging()
    NotificationTapDelegate.register()
    NotificationScheduler.ensureRegisteredAtLaunch()
    // Offline favorite/watchlist changes from an earlier session - see QueuedToggleSyncScheduler.
    QueuedToggleSyncScheduler.schedule()
    return ComposeUIViewController(configure = { enforceStrictPlistSanityCheck = false }) {
        App(calculateWindowSizeClass())
    }
}
